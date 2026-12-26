/**
 * MIT Sir's Anadkat Academy — Secure Razorpay Tuition Fee Bridge (Google Apps Script)
 *
 * ZERO PC / ZERO FIREBASE CLI NEEDED!
 * Keeps RAZORPAY_KEY_SECRET safely on Google's server (NEVER inside the Android APK).
 *
 * ONE-TIME SETUP (2 minutes):
 * 1. Open https://script.google.com on your academy Google account -> New project.
 * 2. Paste this entire file into Code.gs and save (Ctrl+S).
 * 3. Click Project Settings (gear icon) -> Script Properties -> Add these 3 properties:
 *      - RAZORPAY_KEY_ID       : rzp_test_... (or rzp_live_... for real payments)
 *      - RAZORPAY_KEY_SECRET   : your Razorpay Key Secret (from Razorpay Dashboard -> Settings -> API Keys)
 *      - ADMIN_BRIDGE_SECRET   : paste the generated secret from Admin -> Fees -> Razorpay Setup
 * 4. Deploy -> New deployment -> Select type: Web app
 *      - Execute as: Me
 *      - Who has access: Anyone
 * 5. Copy the Web App URL (ends in /exec) and paste it into Admin -> Fees -> Razorpay Setup -> Test & Save.
 */

function jsonOut(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function getProp(name) {
  return String(PropertiesService.getScriptProperties().getProperty(name) || "").trim();
}

function constantTimeEquals(a, b) {
  const sa = String(a || "");
  const sb = String(b || "");
  if (sa.length !== sb.length || sa.length === 0) return false;
  let diff = 0;
  for (let i = 0; i < sa.length; i++) {
    diff |= sa.charCodeAt(i) ^ sb.charCodeAt(i);
  }
  return diff === 0;
}

function bytesToHex(bytes) {
  return bytes.map(function (b) {
    const v = b < 0 ? b + 256 : b;
    return (v < 16 ? "0" : "") + v.toString(16);
  }).join("");
}

function razorpayAuthHeader(keyId, keySecret) {
  return "Basic " + Utilities.base64Encode(keyId + ":" + keySecret);
}

function fetchRazorpayPayment(paymentId, keyId, keySecret) {
  const res = UrlFetchApp.fetch(
    "https://api.razorpay.com/v1/payments/" + encodeURIComponent(paymentId),
    {
      method: "get",
      headers: { Authorization: razorpayAuthHeader(keyId, keySecret) },
      muteHttpExceptions: true,
    }
  );
  const code = res.getResponseCode();
  const data = JSON.parse(res.getContentText() || "{}");
  if (code < 200 || code >= 300) {
    throw new Error(data.error && data.error.description ? data.error.description : ("Razorpay lookup failed (" + code + ")"));
  }
  return data;
}

function doPost(e) {
  try {
    const body = JSON.parse((e && e.postData && e.postData.contents) || "{}");
    const keyId = getProp("RAZORPAY_KEY_ID");
    const keySecret = getProp("RAZORPAY_KEY_SECRET");
    const adminSecret = getProp("ADMIN_BRIDGE_SECRET");

    if (!keyId || !keySecret) {
      return jsonOut({ ok: false, error: "Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET in Script Properties." });
    }

    const action = String(body.action || "").trim();
    const mode = keyId.indexOf("rzp_live_") === 0 ? "live" : "test";

    if (action === "ping") {
      return jsonOut({
        ok: true,
        keyId: keyId,
        mode: mode,
        message: "Connected to Razorpay (" + mode.toUpperCase() + " mode).",
      });
    }

    if (action === "createOrder") {
      const amountInr = Math.floor(Number(body.amountInr || 0));
      if (!isFinite(amountInr) || amountInr < 1 || amountInr > 500000) {
        return jsonOut({ ok: false, error: "Amount must be between ₹1 and ₹5,00,000." });
      }
      const studentId = String(body.studentId || "").slice(0, 64);
      const studentOwnerUid = String(body.studentOwnerUid || "").slice(0, 64);
      const studentName = String(body.studentName || "Student").slice(0, 80);
      const installmentLabel = String(body.installmentLabel || "Tuition Fee").slice(0, 80);
      const amountPaise = amountInr * 100;
      const receipt = ("AA_" + Date.now()).slice(0, 40);

      const orderRes = UrlFetchApp.fetch("https://api.razorpay.com/v1/orders", {
        method: "post",
        contentType: "application/json",
        headers: { Authorization: razorpayAuthHeader(keyId, keySecret) },
        payload: JSON.stringify({
          amount: amountPaise,
          currency: "INR",
          receipt: receipt,
          notes: {
            studentId: studentId,
            studentOwnerUid: studentOwnerUid,
            studentName: studentName,
            installmentLabel: installmentLabel,
          },
        }),
        muteHttpExceptions: true,
      });
      const oCode = orderRes.getResponseCode();
      const order = JSON.parse(orderRes.getContentText() || "{}");
      if (oCode < 200 || oCode >= 300 || !order.id) {
        const msg = order.error && order.error.description ? order.error.description : ("Order creation failed (" + oCode + ")");
        return jsonOut({ ok: false, error: msg });
      }
      return jsonOut({
        ok: true,
        orderId: order.id,
        amountPaise: order.amount,
        currency: order.currency || "INR",
        keyId: keyId,
        mode: mode,
      });
    }

    if (action === "verifyPayment") {
      const orderId = String(body.orderId || "").trim();
      const paymentId = String(body.paymentId || "").trim();
      const signature = String(body.signature || "").trim();
      const expectedAmountInr = Math.floor(Number(body.amountInr || 0));

      if (!/^order_[A-Za-z0-9]+$/.test(orderId) || !/^pay_[A-Za-z0-9]+$/.test(paymentId) || !signature) {
        return jsonOut({ ok: false, error: "Invalid Razorpay payment details." });
      }

      const expectedSig = bytesToHex(
        Utilities.computeHmacSha256Signature(orderId + "|" + paymentId, keySecret)
      );
      if (!constantTimeEquals(expectedSig, signature.toLowerCase())) {
        return jsonOut({ ok: false, error: "Payment signature verification failed." });
      }

      const pay = fetchRazorpayPayment(paymentId, keyId, keySecret);
      const status = String(pay.status || "");
      const paidPaise = Number(pay.amount || 0);
      if (pay.order_id !== orderId) {
        return jsonOut({ ok: false, error: "Order ID mismatch during verification." });
      }
      if (status !== "captured" && status !== "authorized") {
        return jsonOut({ ok: false, error: "Payment status is '" + status + "' (not captured)." });
      }
      if (expectedAmountInr > 0 && paidPaise !== expectedAmountInr * 100) {
        return jsonOut({ ok: false, error: "Payment amount mismatch." });
      }

      return jsonOut({
        ok: true,
        verified: true,
        paymentId: paymentId,
        orderId: orderId,
        amountInr: Math.round(paidPaise / 100),
        method: String(pay.method || "online"),
        status: status,
      });
    }

    // Admin-only server-side re-verification directly against Razorpay API before issuing official receipt.
    if (action === "adminVerifyPayment") {
      if (!adminSecret || adminSecret.length < 12) {
        return jsonOut({ ok: false, error: "ADMIN_BRIDGE_SECRET is not configured in Script Properties." });
      }
      if (!constantTimeEquals(body.adminSecret, adminSecret)) {
        return jsonOut({ ok: false, error: "Unauthorized admin secret." });
      }
      const paymentId = String(body.paymentId || "").trim();
      const orderId = String(body.orderId || "").trim();
      const expectedAmountInr = Math.floor(Number(body.amountInr || 0));
      if (!/^pay_[A-Za-z0-9]+$/.test(paymentId)) {
        return jsonOut({ ok: false, error: "Invalid Razorpay Payment ID." });
      }
      const pay = fetchRazorpayPayment(paymentId, keyId, keySecret);
      const status = String(pay.status || "");
      const paidPaise = Number(pay.amount || 0);
      if (orderId && pay.order_id && pay.order_id !== orderId) {
        return jsonOut({ ok: false, error: "Order ID mismatch on Razorpay server." });
      }
      if (status !== "captured" && status !== "authorized") {
        return jsonOut({ ok: false, error: "Razorpay reports status '" + status + "'." });
      }
      if (expectedAmountInr > 0 && paidPaise !== expectedAmountInr * 100) {
        return jsonOut({ ok: false, error: "Razorpay amount (₹" + Math.round(paidPaise / 100) + ") does not match ₹" + expectedAmountInr + "." });
      }
      return jsonOut({
        ok: true,
        verified: true,
        paymentId: paymentId,
        orderId: String(pay.order_id || orderId),
        amountInr: Math.round(paidPaise / 100),
        method: String(pay.method || "online"),
        status: status,
      });
    }

    return jsonOut({ ok: false, error: "Unknown action: " + action });
  } catch (err) {
    return jsonOut({ ok: false, error: String(err && err.message ? err.message : err) });
  }
}
