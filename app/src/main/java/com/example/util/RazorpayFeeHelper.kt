package com.example.util

import android.app.Activity
import com.example.BuildConfig
import com.razorpay.Checkout
import com.razorpay.PaymentData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom

data class RazorpayPublicConfig(
    val webAppUrl: String = "",
    val keyId: String = "",
    val mode: String = "test"
) {
    val isConfigured: Boolean
        get() = webAppUrl.startsWith("https://script.google.com/macros/s/")
}

data class RazorpayAdminConfig(
    val webAppUrl: String = "",
    val adminSecret: String = "",
    val keyId: String = "",
    val mode: String = "test"
) {
    val isConfigured: Boolean
        get() = webAppUrl.startsWith("https://script.google.com/macros/s/") && adminSecret.length >= 12
}

data class RazorpayOrderInfo(
    val orderId: String,
    val amountPaise: Long,
    val currency: String,
    val keyId: String,
    val mode: String
)

data class VerifiedRazorpayPayment(
    val paymentId: String,
    val orderId: String,
    val amountInr: Long,
    val method: String,
    val status: String
)

sealed interface RazorpayCheckoutCallbackEvent {
    data class Success(val paymentId: String, val orderId: String, val signature: String) : RazorpayCheckoutCallbackEvent
    data class Error(val code: Int, val description: String) : RazorpayCheckoutCallbackEvent
}

/**
 * Lightweight Activity -> Compose event bridge for Razorpay's PaymentResultWithDataListener.
 */
object RazorpayCheckoutBus {
    @Volatile
    private var activeListener: ((RazorpayCheckoutCallbackEvent) -> Unit)? = null

    fun setListener(listener: ((RazorpayCheckoutCallbackEvent) -> Unit)?) {
        activeListener = listener
    }

    fun dispatchSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        val payId = razorpayPaymentId?.trim().orEmpty()
        val ordId = paymentData?.orderId?.trim().orEmpty()
        val sig = paymentData?.signature?.trim().orEmpty()
        activeListener?.invoke(RazorpayCheckoutCallbackEvent.Success(payId, ordId, sig))
    }

    fun dispatchError(code: Int, description: String?) {
        activeListener?.invoke(
            RazorpayCheckoutCallbackEvent.Error(
                code = code,
                description = description?.takeIf { it.isNotBlank() } ?: "Payment cancelled or failed."
            )
        )
    }
}

/**
 * Client helper for the owner-deployed Google Apps Script Razorpay Fee Bridge.
 * - RAZORPAY_KEY_SECRET NEVER enters the APK; all order creation and HMAC-SHA256 verification
 *   run server-side on Google Apps Script.
 */
object RazorpayFeeHelper {

    fun generateStrongSecret(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
        val rng = SecureRandom()
        return buildString(28) {
            repeat(28) { append(alphabet[rng.nextInt(alphabet.length)]) }
        }
    }

    fun configuredKeyIdFallback(): String {
        val k = runCatching { BuildConfig.RAZORPAY_KEY_ID }.getOrDefault("").trim()
        return if (k.startsWith("rzp_") && !k.contains("REPLACE")) k else ""
    }

    private fun readErrorBody(conn: HttpURLConnection): String = runCatching {
        conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty().take(300)
    }.getOrDefault("")

    private fun postToBridge(webAppUrl: String, payload: JSONObject): JSONObject {
        require(webAppUrl.startsWith("https://script.google.com/macros/s/")) {
            "Razorpay online payments are not configured yet. Ask the Admin to complete setup in Fees → Razorpay Setup."
        }
        val conn = (URL(webAppUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            instanceFollowRedirects = false
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            connectTimeout = 25_000
            readTimeout = 30_000
        }
        val responseBody: String
        try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            responseBody = if (code in listOf(301, 302, 303, 307, 308)) {
                val redirectUrl = conn.getHeaderField("Location")
                    ?: throw IllegalStateException("Apps Script redirect missing Location header.")
                conn.disconnect()
                val getConn = (URL(redirectUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 25_000
                    readTimeout = 30_000
                }
                try {
                    val gCode = getConn.responseCode
                    if (gCode !in 200..299) {
                        throw IllegalStateException("Razorpay bridge error ($gCode): ${readErrorBody(getConn)}")
                    }
                    getConn.inputStream.bufferedReader().use { it.readText() }
                } finally {
                    getConn.disconnect()
                }
            } else if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                throw IllegalStateException("Razorpay bridge error ($code): ${readErrorBody(conn)}")
            }
        } finally {
            conn.disconnect()
        }

        val json = runCatching { JSONObject(responseBody) }.getOrElse {
            throw IllegalStateException("Invalid response from Razorpay Apps Script. Check that access is set to 'Anyone' and URL ends in /exec.")
        }
        if (!json.optBoolean("ok", false)) {
            throw IllegalStateException(json.optString("error").ifBlank { "Razorpay bridge request failed." })
        }
        return json
    }

    suspend fun testConnection(webAppUrl: String): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val res = postToBridge(webAppUrl.trim(), JSONObject().put("action", "ping"))
            val keyId = res.optString("keyId").ifBlank { configuredKeyIdFallback() }
            val mode = res.optString("mode").ifBlank { if (keyId.startsWith("rzp_live_")) "live" else "test" }
            val msg = res.optString("message").ifBlank { "Connected to Razorpay (${mode.uppercase()} mode)." }
            msg to "$keyId|$mode"
        }
    }

    suspend fun createOrder(
        webAppUrl: String,
        amountInr: Long,
        studentId: String,
        studentOwnerUid: String,
        studentName: String,
        installmentLabel: String
    ): Result<RazorpayOrderInfo> = withContext(Dispatchers.IO) {
        runCatching {
            require(amountInr in 1L..500_000L) { "Amount must be between ₹1 and ₹5,00,000." }
            val res = postToBridge(
                webAppUrl.trim(),
                JSONObject()
                    .put("action", "createOrder")
                    .put("amountInr", amountInr)
                    .put("studentId", studentId)
                    .put("studentOwnerUid", studentOwnerUid)
                    .put("studentName", studentName)
                    .put("installmentLabel", installmentLabel)
            )
            val keyId = res.optString("keyId").ifBlank { configuredKeyIdFallback() }
            require(keyId.startsWith("rzp_")) { "Razorpay Key ID is missing from server response." }
            RazorpayOrderInfo(
                orderId = res.getString("orderId"),
                amountPaise = res.getLong("amountPaise"),
                currency = res.optString("currency").ifBlank { "INR" },
                keyId = keyId,
                mode = res.optString("mode").ifBlank { if (keyId.startsWith("rzp_live_")) "live" else "test" }
            )
        }
    }

    suspend fun verifyPayment(
        webAppUrl: String,
        orderId: String,
        paymentId: String,
        signature: String,
        expectedAmountInr: Long
    ): Result<VerifiedRazorpayPayment> = withContext(Dispatchers.IO) {
        runCatching {
            val res = postToBridge(
                webAppUrl.trim(),
                JSONObject()
                    .put("action", "verifyPayment")
                    .put("orderId", orderId)
                    .put("paymentId", paymentId)
                    .put("signature", signature)
                    .put("amountInr", expectedAmountInr)
            )
            require(res.optBoolean("verified", false)) { "Payment verification failed." }
            VerifiedRazorpayPayment(
                paymentId = res.getString("paymentId"),
                orderId = res.getString("orderId"),
                amountInr = res.getLong("amountInr"),
                method = res.optString("method").ifBlank { "online" },
                status = res.optString("status").ifBlank { "captured" }
            )
        }
    }

    suspend fun adminVerifyPayment(
        config: RazorpayAdminConfig,
        paymentId: String,
        orderId: String,
        expectedAmountInr: Long
    ): Result<VerifiedRazorpayPayment> = withContext(Dispatchers.IO) {
        runCatching {
            require(config.isConfigured) { "Set up Razorpay Bridge URL & Admin Secret first." }
            val res = postToBridge(
                config.webAppUrl.trim(),
                JSONObject()
                    .put("action", "adminVerifyPayment")
                    .put("adminSecret", config.adminSecret.trim())
                    .put("paymentId", paymentId)
                    .put("orderId", orderId)
                    .put("amountInr", expectedAmountInr)
            )
            require(res.optBoolean("verified", false)) { "Razorpay server did not verify this payment." }
            VerifiedRazorpayPayment(
                paymentId = res.getString("paymentId"),
                orderId = res.optString("orderId").ifBlank { orderId },
                amountInr = res.getLong("amountInr"),
                method = res.optString("method").ifBlank { "online" },
                status = res.optString("status").ifBlank { "captured" }
            )
        }
    }

    fun openCheckout(
        activity: Activity,
        order: RazorpayOrderInfo,
        studentName: String,
        studentEmail: String,
        studentPhone: String,
        installmentLabel: String
    ): Result<Unit> = runCatching {
        Checkout.preload(activity.applicationContext)
        val checkout = Checkout()
        checkout.setKeyID(order.keyId)

        val options = JSONObject().apply {
            put("name", "Anadkat Academy")
            put("description", installmentLabel.take(120))
            put("order_id", order.orderId)
            put("currency", order.currency)
            put("amount", order.amountPaise)
            put("theme", JSONObject().put("color", "#1E3A8A"))
            put("prefill", JSONObject().apply {
                if (studentEmail.isNotBlank() && !studentEmail.endsWith(".local")) put("email", studentEmail)
                val cleanPhone = studentPhone.filter { it.isDigit() }.takeLast(10)
                if (cleanPhone.length == 10) put("contact", cleanPhone)
            })
            put("notes", JSONObject().apply {
                put("student_name", studentName.take(60))
                put("installment", installmentLabel.take(60))
            })
        }
        checkout.open(activity, options)
    }

    const val APPS_SCRIPT_SETUP_CODE = """function jsonOut(o){return ContentService.createTextOutput(JSON.stringify(o)).setMimeType(ContentService.MimeType.JSON);}
function getProp(k){return String(PropertiesService.getScriptProperties().getProperty(k)||"").trim();}
function eq(a,b){a=String(a||"");b=String(b||"");if(a.length!==b.length||!a.length)return false;let d=0;for(let i=0;i<a.length;i++)d|=a.charCodeAt(i)^b.charCodeAt(i);return d===0;}
function hex(bytes){return bytes.map(function(b){b=b<0?b+256:b;return(b<16?"0":"")+b.toString(16);}).join("");}
function auth(id,sec){return "Basic "+Utilities.base64Encode(id+":"+sec);}
function getPay(pid,id,sec){
  const r=UrlFetchApp.fetch("https://api.razorpay.com/v1/payments/"+encodeURIComponent(pid),{method:"get",headers:{Authorization:auth(id,sec)},muteHttpExceptions:true});
  const d=JSON.parse(r.getContentText()||"{}");
  if(r.getResponseCode()<200||r.getResponseCode()>=300)throw new Error((d.error&&d.error.description)||"Payment lookup failed");
  return d;
}
function doPost(e){
  try{
    const b=JSON.parse((e&&e.postData&&e.postData.contents)||"{}");
    const id=getProp("RAZORPAY_KEY_ID"),sec=getProp("RAZORPAY_KEY_SECRET"),adm=getProp("ADMIN_BRIDGE_SECRET");
    if(!id||!sec)return jsonOut({ok:false,error:"Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in Script Properties."});
    const a=String(b.action||"").trim(),mode=id.indexOf("rzp_live_")===0?"live":"test";
    if(a==="ping")return jsonOut({ok:true,keyId:id,mode:mode,message:"Connected to Razorpay ("+mode.toUpperCase()+" mode)."});
    if(a==="createOrder"){
      const inr=Math.floor(Number(b.amountInr||0));
      if(!isFinite(inr)||inr<1||inr>500000)return jsonOut({ok:false,error:"Amount must be 1-500000 INR."});
      const r=UrlFetchApp.fetch("https://api.razorpay.com/v1/orders",{method:"post",contentType:"application/json",headers:{Authorization:auth(id,sec)},payload:JSON.stringify({amount:inr*100,currency:"INR",receipt:("AA_"+Date.now()).slice(0,40),notes:{studentId:String(b.studentId||"").slice(0,64),studentOwnerUid:String(b.studentOwnerUid||"").slice(0,64),studentName:String(b.studentName||"Student").slice(0,80),installmentLabel:String(b.installmentLabel||"Tuition Fee").slice(0,80)}}),muteHttpExceptions:true});
      const o=JSON.parse(r.getContentText()||"{}");
      if(r.getResponseCode()<200||r.getResponseCode()>=300||!o.id)return jsonOut({ok:false,error:(o.error&&o.error.description)||"Order creation failed"});
      return jsonOut({ok:true,orderId:o.id,amountPaise:o.amount,currency:o.currency||"INR",keyId:id,mode:mode});
    }
    if(a==="verifyPayment"){
      const oid=String(b.orderId||"").trim(),pid=String(b.paymentId||"").trim(),sig=String(b.signature||"").trim(),exp=Math.floor(Number(b.amountInr||0));
      if(!/^order_[A-Za-z0-9]+$/.test(oid)||!/^pay_[A-Za-z0-9]+$/.test(pid)||!sig)return jsonOut({ok:false,error:"Invalid payment details."});
      if(!eq(hex(Utilities.computeHmacSha256Signature(oid+"|"+pid,sec)),sig.toLowerCase()))return jsonOut({ok:false,error:"Signature verification failed."});
      const p=getPay(pid,id,sec),st=String(p.status||""),pa=Number(p.amount||0);
      if(p.order_id!==oid||(st!=="captured"&&st!=="authorized")||(exp>0&&pa!==exp*100))return jsonOut({ok:false,error:"Payment verification mismatch."});
      return jsonOut({ok:true,verified:true,paymentId:pid,orderId:oid,amountInr:Math.round(pa/100),method:String(p.method||"online"),status:st});
    }
    if(a==="adminVerifyPayment"){
      if(!adm||adm.length<12||!eq(b.adminSecret,adm))return jsonOut({ok:false,error:"Unauthorized admin secret."});
      const pid=String(b.paymentId||"").trim(),oid=String(b.orderId||"").trim(),exp=Math.floor(Number(b.amountInr||0));
      if(!/^pay_[A-Za-z0-9]+$/.test(pid))return jsonOut({ok:false,error:"Invalid Payment ID."});
      const p=getPay(pid,id,sec),st=String(p.status||""),pa=Number(p.amount||0);
      if((oid&&p.order_id&&p.order_id!==oid)||(st!=="captured"&&st!=="authorized")||(exp>0&&pa!==exp*100))return jsonOut({ok:false,error:"Razorpay verification mismatch."});
      return jsonOut({ok:true,verified:true,paymentId:pid,orderId:String(p.order_id||oid),amountInr:Math.round(pa/100),method:String(p.method||"online"),status:st});
    }
    return jsonOut({ok:false,error:"Unknown action"});
  }catch(err){return jsonOut({ok:false,error:String(err&&err.message?err.message:err)});}
}"""
}
