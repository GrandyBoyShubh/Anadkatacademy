const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");
const { logger } = require("firebase-functions");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { getMessaging } = require("firebase-admin/messaging");

initializeApp();

const DATABASE_ID = "ai-studio-android-anadkata-6bdb4fc5-7879-4452-8fb2-06bd2fc6cbfb";
const REGION = "asia-south1";

const CHANNEL_MAP = {
  EXAM_ALERT: "anadkat_exam_updates",
  FEE_REMINDER: "anadkat_fee_reminders",
  ATTENDANCE_ALERT: "anadkat_attendance_alerts",
  DOUBT_ALERT: "anadkat_doubt_alerts",
};

const TAB_MAP = {
  EXAM_ALERT: "updates",
  FEE_REMINDER: "fees",
  ATTENDANCE_ALERT: "attendance",
  DOUBT_ALERT: "doubts",
};

function buildBaseMessage({ notificationId, alertType, title, body }) {
  const channelId = CHANNEL_MAP[alertType] || CHANNEL_MAP.EXAM_ALERT;
  const targetTab = TAB_MAP[alertType] || TAB_MAP.EXAM_ALERT;
  return {
    notification: {
      title,
      body,
    },
    data: {
      notificationId: String(notificationId),
      type: String(alertType),
      title,
      message: body,
      channelId,
      targetTab,
    },
    android: {
      priority: "high",
      notification: {
        channelId,
        priority: "HIGH",
        defaultSound: true,
        defaultVibrateTimings: true,
      },
    },
  };
}

function isUnregisteredTokenError(error) {
  const code = error && error.code ? String(error.code) : "";
  return (
    code === "messaging/registration-token-not-registered" ||
    code === "messaging/invalid-registration-token"
  );
}

async function sendToUserToken({ db, messaging, targetUid, messagePayload }) {
  const tokenRef = db.collection("notificationTokens").doc(targetUid);
  const tokenDoc = await tokenRef.get();
  if (!tokenDoc.exists) {
    return { status: "SKIPPED_NO_TOKEN", messageId: null };
  }
  const tokenData = tokenDoc.data();
  if (!tokenData || !tokenData.token || tokenData.alertsEnabled === false) {
    return { status: "SKIPPED_ALERTS_OFF", messageId: null };
  }
  try {
    const messageId = await messaging.send({
      ...messagePayload,
      token: tokenData.token,
    });
    return { status: "SENT", messageId };
  } catch (error) {
    if (isUnregisteredTokenError(error)) {
      logger.warn("Deleting stale FCM token document", { targetUid, code: error.code });
      await tokenRef.delete().catch(() => {});
    }
    throw error;
  }
}

async function notifyTeacherForDoubt({ db, messaging, doubtId, doubt, isFollowUp }) {
  const subject = String(doubt.subject || "Subject");
  const studentName = String(doubt.studentName || "A student");
  const branchRaw = String(doubt.branch || "GGC");
  const snippet = String(
    isFollowUp
      ? doubt.followUpMessage || "Posted a follow-up question."
      : doubt.message || doubt.attachmentName || "Sent a new doubt."
  ).slice(0, 180);

  const title = isFollowUp ? `Follow-Up Doubt • ${subject}` : `New Doubt • ${subject}`;
  const body = `${studentName}: ${snippet}`;
  const messagePayload = buildBaseMessage({
    notificationId: `doubt_${doubtId}_${isFollowUp ? "followup" : "new"}`,
    alertType: "DOUBT_ALERT",
    title,
    body,
  });

  const teacherUid = String(doubt.teacherUid || "").trim();
  if (teacherUid && teacherUid !== "ANY") {
    const result = await sendToUserToken({
      db,
      messaging,
      targetUid: teacherUid,
      messagePayload,
    });
    if (result.status === "SENT") {
      return result;
    }
    if (result.status === "SKIPPED_ALERTS_OFF") {
      return result;
    }
  }

  // Fallback for "ANY" teacher or when assigned teacher has no token yet
  const topic = branchRaw ? `branch_${branchRaw.toLowerCase()}` : "all_teachers";
  const messageId = await messaging.send({
    ...messagePayload,
    topic,
  });
  return { status: "SENT", messageId, topic };
}

exports.dispatchPushNotification = onDocumentCreated(
  {
    document: "pushNotifications/{notificationId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const notificationId = event.params.notificationId;
    const data = snap.data();
    if (!data || data.status !== "QUEUED") return;

    const alertType = data.type || "EXAM_ALERT";
    const title = String(data.title || "MIT Sir's Anadkat Academy");
    const body = String(data.message || "You have a new update.");

    const db = getFirestore(DATABASE_ID);
    const messaging = getMessaging();
    const baseMessage = buildBaseMessage({ notificationId, alertType, title, body });

    try {
      let messageId = null;

      if (data.targetScope === "STUDENT" && data.targetStudentOwnerUid) {
        const result = await sendToUserToken({
          db,
          messaging,
          targetUid: data.targetStudentOwnerUid,
          messagePayload: baseMessage,
        });
        if (result.status !== "SENT") {
          await snap.ref.update({
            status: result.status,
            processedAt: FieldValue.serverTimestamp(),
          });
          return;
        }
        messageId = result.messageId;
      } else {
        const topic = data.targetTopic || "all_students";
        messageId = await messaging.send({
          ...baseMessage,
          topic,
        });
      }

      logger.info("Dispatched FCM notification", {
        notificationId,
        alertType,
        targetScope: data.targetScope,
        messageId,
      });

      await snap.ref.update({
        status: "SENT",
        fcmMessageId: messageId,
        processedAt: FieldValue.serverTimestamp(),
      });
    } catch (error) {
      logger.error("Failed to dispatch FCM notification", {
        notificationId,
        error: error && error.message ? error.message : String(error),
      });
      await snap.ref.update({
        status: "FAILED",
        errorMessage: error && error.message ? String(error.message).slice(0, 300) : "Unknown error",
        processedAt: FieldValue.serverTimestamp(),
      });
    }
  }
);

exports.onTeacherDoubtCreated = onDocumentCreated(
  {
    document: "teacherDoubts/{doubtId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const snap = event.data;
    if (!snap) return;

    const doubt = snap.data();
    if (!doubt || doubt.status !== "PENDING") return;

    const db = getFirestore(DATABASE_ID);
    const messaging = getMessaging();
    try {
      const result = await notifyTeacherForDoubt({
        db,
        messaging,
        doubtId: event.params.doubtId,
        doubt,
        isFollowUp: false,
      });
      logger.info("Dispatched new doubt alert", {
        doubtId: event.params.doubtId,
        ...result,
      });
    } catch (error) {
      logger.error("Failed to send new doubt alert", {
        doubtId: event.params.doubtId,
        error: error && error.message ? error.message : String(error),
      });
    }
  }
);

exports.onTeacherDoubtUpdated = onDocumentUpdated(
  {
    document: "teacherDoubts/{doubtId}",
    database: DATABASE_ID,
    region: REGION,
  },
  async (event) => {
    const before = event.data && event.data.before ? event.data.before.data() : null;
    const after = event.data && event.data.after ? event.data.after.data() : null;
    if (!before || !after) return;

    const db = getFirestore(DATABASE_ID);
    const messaging = getMessaging();
    const doubtId = event.params.doubtId;

    const beforeSolvedSec = before.solvedAt && before.solvedAt.seconds ? before.solvedAt.seconds : 0;
    const afterSolvedSec = after.solvedAt && after.solvedAt.seconds ? after.solvedAt.seconds : 0;
    const justSolved =
      after.status === "SOLVED" && (before.status !== "SOLVED" || afterSolvedSec !== beforeSolvedSec);

    const beforeFollowSec = before.followUpAt && before.followUpAt.seconds ? before.followUpAt.seconds : 0;
    const afterFollowSec = after.followUpAt && after.followUpAt.seconds ? after.followUpAt.seconds : 0;
    const justFollowedUp =
      after.status === "PENDING" &&
      Boolean(after.followUpMessage) &&
      (after.followUpMessage !== before.followUpMessage || afterFollowSec !== beforeFollowSec);

    try {
      if (justSolved && after.studentOwnerUid) {
        const subject = String(after.subject || "Doubt");
        const solver = String(after.solvedByName || after.teacherName || "Your Teacher");
        const body = after.solutionFileName
          ? `${solver} sent a Solution PDF for your ${subject} doubt.`
          : `${solver} replied to your ${subject} doubt: ${String(after.solutionNote || "").slice(0, 140)}`;
        const messagePayload = buildBaseMessage({
          notificationId: `doubt_solved_${doubtId}_${afterSolvedSec}`,
          alertType: "DOUBT_ALERT",
          title: `Doubt Solved • ${subject}`,
          body,
        });
        const result = await sendToUserToken({
          db,
          messaging,
          targetUid: after.studentOwnerUid,
          messagePayload,
        });
        logger.info("Dispatched doubt solved alert", { doubtId, ...result });
      } else if (justFollowedUp) {
        const result = await notifyTeacherForDoubt({
          db,
          messaging,
          doubtId,
          doubt: after,
          isFollowUp: true,
        });
        logger.info("Dispatched doubt follow-up alert", { doubtId, ...result });
      }
    } catch (error) {
      logger.error("Failed to send doubt update alert", {
        doubtId,
        error: error && error.message ? error.message : String(error),
      });
    }
  }
);

function getTodayIsoIST() {
  return new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Kolkata",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(new Date());
}

exports.cleanupExpiredTestReminders = onSchedule(
  {
    schedule: "5 0 * * *",
    timeZone: "Asia/Kolkata",
    region: REGION,
  },
  async () => {
    const db = getFirestore(DATABASE_ID);
    const todayIst = getTodayIsoIST();
    const isoRegex = /^\d{4}-\d{2}-\d{2}$/;

    const snap = await db
      .collection("examUpdates")
      .where("category", "==", "EXAM_SCHEDULE")
      .get();

    const expiredDocs = snap.docs.filter((doc) => {
      const dateStr = String((doc.data() && doc.data().examDate) || "").trim();
      return isoRegex.test(dateStr) && dateStr < todayIst;
    });

    if (expiredDocs.length === 0) {
      logger.info("No expired test reminders to delete", { todayIst });
      return;
    }

    for (let i = 0; i < expiredDocs.length; i += 400) {
      const batch = db.batch();
      expiredDocs.slice(i, i + 400).forEach((doc) => batch.delete(doc.ref));
      await batch.commit();
    }

    logger.info("Deleted expired test reminders", {
      todayIst,
      deletedCount: expiredDocs.length,
    });
  }
);

// ---------- Server-Side Gemini AI (Zero Client API Keys) ----------

const GEMINI_API_KEY = defineSecret("GEMINI_API_KEY");

const AI_CHECKER_HEADER = "Mit Sir's paper checking by AI";
const AI_CHECKER_DISCLAIMER =
  "AI can make mistakes. You can always cross check your sheet with subject teacher and/or at reception if you have any query in checking by AI bot.";

const ALLOWED_AI_MIME_TYPES = new Set([
  "image/jpeg",
  "image/jpg",
  "image/png",
  "image/webp",
  "application/pdf",
]);

const MAX_AI_FILES = 9;
const MAX_AI_BASE64_TOTAL = 18 * 1024 * 1024;

const AI_PAPER_CHECK_SYSTEM_INSTRUCTION = `
You are an expert senior board examiner for MIT Sir's Anadkat Academy (Ahmedabad, Classes 6–12 across CBSE, ICSE/ISC, GSEB, and IB boards).

HEADER & DISCLAIMER:
- Top header title MUST be exactly: "${AI_CHECKER_HEADER}"
- Small disclaimer right below MUST be exactly: "${AI_CHECKER_DISCLAIMER}"

INPUT ORDER:
- The FIRST attached PDF/file(s) labeled as QUESTION PAPER are the official Question Paper (and any Answer Key/notes).
- The REST of the attached PDF/image file(s) labeled as ANSWER SHEET are the student's Answer Sheet(s).
- Evaluate strictly according to the STUDENT'S BOARD marking scheme (CBSE, ICSE/ISC, GSEB, or IB).

GRADING & PRESENTATION RULES:
1. Present a neat and clean question-wise full report. ALWAYS include exact Section name (e.g., "Section A"), Question number (e.g., "Q3"), and Sub-part label (e.g., "(a)", "(ii)") accurately to avoid any checking mistake.
2. Read handwriting carefully! Verify every step, formula, sign, SI unit, balanced equation, diagram label, and final answer.
3. For every question, clearly mark the student's mistakes in red-ink style notes ("redInkMistakes"): quote or point to the exact erroneous step/line and state what went wrong.
4. Show clearly WHERE and HOW MUCH marks were cut and WHY ("marksCut" and "deductionReason").
5. Provide a concise, board-standard "modelAnswer" showing the proper way to write full-mark steps and the final answer.
6. For EVERY question that is WRONG, PARTIAL, or BLANK/NOT ATTEMPTED, generate EXACTLY 3 targeted practice questions WITH their final answers ("practiceQuestions": [{ "question": "...", "finalAnswer": "..." }]). For CORRECT questions, return an empty practiceQuestions array.
7. NEVER invent questions not visible in the Question Paper / Answer Sheet. If a Question Paper is attached and a question is missing from the Answer Sheet, mark it "BLANK" with marksAwarded = 0 and marksCut = maxMarks.
8. Ensure marksAwarded is between 0 and maxMarks, marksCut = maxMarks - marksAwarded, and totalObtained equals the sum of marksAwarded.
9. Use clean Unicode math (x², √, ±, ×, ÷, π, Δ, θ, °, ≤, ≥, ≠) — NO LaTeX backslashes or dollar signs.
10. Keep each field concise yet complete so even full papers fit cleanly within the output limit.
11. If handwriting is blurry or cropped, clearly note that in feedback/deductionReason so the teacher or reception can cross check.
12. Extract student name if visible on the paper header; otherwise return an empty string.
`.trim();

const AI_PAPER_CHECK_RESPONSE_SCHEMA = {
  type: "OBJECT",
  properties: {
    headerTitle: { type: "STRING" },
    disclaimer: { type: "STRING" },
    boardUsed: { type: "STRING" },
    detectedStudentName: { type: "STRING" },
    totalObtained: { type: "NUMBER" },
    totalMax: { type: "NUMBER" },
    overallGrade: { type: "STRING" },
    overallSummary: { type: "STRING" },
    strengths: { type: "ARRAY", items: { type: "STRING" } },
    improvements: { type: "ARRAY", items: { type: "STRING" } },
    questions: {
      type: "ARRAY",
      items: {
        type: "OBJECT",
        properties: {
          section: { type: "STRING" },
          qNo: { type: "STRING" },
          subPart: { type: "STRING" },
          questionSnippet: { type: "STRING" },
          studentAnswerSummary: { type: "STRING" },
          status: { type: "STRING", enum: ["CORRECT", "PARTIAL", "WRONG", "BLANK"] },
          marksAwarded: { type: "NUMBER" },
          maxMarks: { type: "NUMBER" },
          marksCut: { type: "NUMBER" },
          deductionReason: { type: "STRING" },
          redInkMistakes: { type: "ARRAY", items: { type: "STRING" } },
          modelAnswer: { type: "STRING" },
          feedback: { type: "STRING" },
          practiceQuestions: {
            type: "ARRAY",
            items: {
              type: "OBJECT",
              properties: {
                question: { type: "STRING" },
                finalAnswer: { type: "STRING" },
              },
              required: ["question", "finalAnswer"],
            },
          },
        },
        required: [
          "section",
          "qNo",
          "subPart",
          "questionSnippet",
          "studentAnswerSummary",
          "status",
          "marksAwarded",
          "maxMarks",
          "marksCut",
          "deductionReason",
          "redInkMistakes",
          "modelAnswer",
          "feedback",
          "practiceQuestions",
        ],
      },
    },
  },
  required: [
    "headerTitle",
    "disclaimer",
    "boardUsed",
    "detectedStudentName",
    "totalObtained",
    "totalMax",
    "overallGrade",
    "overallSummary",
    "strengths",
    "improvements",
    "questions",
  ],
};

function isTransientGeminiStatus(status, message) {
  if (status === 429 || status === 503 || status === 504) return true;
  if (status === 400 || status === 401 || status === 403) return false;
  const lower = String(message || "").toLowerCase();
  return (
    lower.includes("unavailable") ||
    lower.includes("overloaded") ||
    lower.includes("quota") ||
    lower.includes("rate limit") ||
    lower.includes("resource_exhausted") ||
    lower.includes("deadline exceeded")
  );
}

async function callSingleGeminiModel({
  apiKey,
  modelName,
  thinkingLevel,
  contents,
  systemInstruction,
  responseSchema,
  maxOutputTokens,
  timeoutMs,
}) {
  const endpoint = `https://generativelanguage.googleapis.com/v1beta/models/${encodeURIComponent(
    modelName
  )}:generateContent?key=${encodeURIComponent(apiKey)}`;

  const generationConfig = {
    maxOutputTokens: maxOutputTokens || 4096,
    thinkingConfig: { thinkingLevel },
  };
  if (responseSchema) {
    generationConfig.responseMimeType = "application/json";
    generationConfig.responseSchema = responseSchema;
  }

  const body = {
    contents,
    generationConfig,
  };
  if (systemInstruction) {
    body.systemInstruction = {
      parts: [{ text: systemInstruction }],
    };
  }

  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(endpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
      signal: controller.signal,
    });
    const rawText = await res.text();
    if (!res.ok) {
      const err = new Error(`Gemini ${modelName} HTTP ${res.status}: ${rawText.slice(0, 300)}`);
      err.httpStatus = res.status;
      throw err;
    }
    const json = JSON.parse(rawText);
    const parts =
      json &&
      json.candidates &&
      json.candidates[0] &&
      json.candidates[0].content &&
      Array.isArray(json.candidates[0].content.parts)
        ? json.candidates[0].content.parts
        : [];
    const text = parts
      .filter((p) => !p.thought && typeof p.text === "string")
      .map((p) => p.text)
      .join("")
      .trim();
    if (!text) {
      const finishReason =
        json && json.candidates && json.candidates[0] ? json.candidates[0].finishReason : "";
      throw new Error(`Gemini ${modelName} returned empty content (${finishReason || "EMPTY"}).`);
    }
    return text;
  } finally {
    clearTimeout(timer);
  }
}

async function callGeminiWithFallback({
  apiKey,
  contents,
  systemInstruction,
  responseSchema,
  maxOutputTokens,
}) {
  if (!apiKey || !String(apiKey).trim()) {
    throw new HttpsError(
      "failed-precondition",
      "GEMINI_API_KEY secret is not configured. Run: firebase functions:secrets:set GEMINI_API_KEY"
    );
  }
  const attempts = [
    { modelName: "gemini-4-hydrogen", thinkingLevel: "LOW", timeoutMs: 40000 },
    { modelName: "gemini-3.5-flash-lite", thinkingLevel: "MINIMAL", timeoutMs: 45000 },
  ];
  let lastError = null;
  for (let i = 0; i < attempts.length; i += 1) {
    const attempt = attempts[i];
    try {
      return await callSingleGeminiModel({
        apiKey,
        modelName: attempt.modelName,
        thinkingLevel: attempt.thinkingLevel,
        contents,
        systemInstruction,
        responseSchema,
        maxOutputTokens,
        timeoutMs: attempt.timeoutMs,
      });
    } catch (err) {
      lastError = err;
      const isAbort = err && (err.name === "AbortError" || String(err.message || "").includes("aborted"));
      const transient = isAbort || isTransientGeminiStatus(err && err.httpStatus, err && err.message);
      logger.warn("Gemini attempt failed", {
        model: attempt.modelName,
        status: err && err.httpStatus,
        transient,
        attempt: i + 1,
      });
      if (!transient || i === attempts.length - 1) {
        break;
      }
    }
  }
  const msg = lastError && lastError.message ? lastError.message : "AI request failed.";
  throw new HttpsError("internal", msg.slice(0, 400));
}

function roundHalf(n) {
  const num = Number(n);
  if (!Number.isFinite(num)) return 0;
  return Math.round(num * 2) / 2;
}

function computeLetterGrade(pct) {
  if (pct >= 91) return "A1";
  if (pct >= 81) return "A2";
  if (pct >= 71) return "B1";
  if (pct >= 61) return "B2";
  if (pct >= 51) return "C1";
  if (pct >= 41) return "C2";
  if (pct >= 33) return "D";
  return "E";
}

function normalizeMimeType(raw) {
  const m = String(raw || "").trim().toLowerCase();
  if (m === "image/jpg") return "image/jpeg";
  return m;
}

function normalizeReport(parsed, fallbackBoard, expectedMaxMarks) {
  const rawQuestions = Array.isArray(parsed && parsed.questions) ? parsed.questions : [];
  const questions = rawQuestions.map((q, idx) => {
    const rawMax = Math.max(0, roundHalf(q && q.maxMarks));
    const clampedAwarded = Math.max(
      0,
      Math.min(rawMax > 0 ? rawMax : 100, roundHalf(q && q.marksAwarded))
    );
    const rawStatus = String((q && q.status) || "").trim().toUpperCase();
    const status = ["CORRECT", "PARTIAL", "WRONG", "BLANK"].includes(rawStatus)
      ? rawStatus
      : rawStatus === "UNATTEMPTED" || rawStatus === "SKIPPED"
      ? "BLANK"
      : clampedAwarded >= rawMax && rawMax > 0
      ? "CORRECT"
      : clampedAwarded > 0
      ? "PARTIAL"
      : "WRONG";
    const marksCut =
      rawMax > 0 ? Math.max(0, roundHalf(rawMax - clampedAwarded)) : Math.max(0, roundHalf(q && q.marksCut));
    const rawMistakes = Array.isArray(q && q.redInkMistakes) ? q.redInkMistakes : [];
    const rawPractice = Array.isArray(q && q.practiceQuestions) ? q.practiceQuestions : [];
    return {
      section: String((q && q.section) || "").trim(),
      qNo: String((q && q.qNo) || `Q${idx + 1}`).trim(),
      subPart: String((q && q.subPart) || "").trim(),
      questionSnippet: String((q && q.questionSnippet) || "").trim(),
      studentAnswerSummary: String((q && q.studentAnswerSummary) || "").trim(),
      status,
      marksAwarded: clampedAwarded,
      maxMarks: rawMax,
      marksCut,
      deductionReason: String((q && q.deductionReason) || "").trim(),
      redInkMistakes: rawMistakes.map((m) => String(m || "").trim()).filter(Boolean).slice(0, 6),
      modelAnswer: String((q && q.modelAnswer) || "").trim(),
      feedback: String((q && q.feedback) || "").trim(),
      practiceQuestions: rawPractice
        .map((pq) => ({
          question: String((pq && pq.question) || "").trim(),
          finalAnswer: String((pq && pq.finalAnswer) || "").trim(),
        }))
        .filter((pq) => pq.question)
        .slice(0, 3),
    };
  });

  const sumGot = questions.length
    ? questions.reduce((acc, q) => acc + q.marksAwarded, 0)
    : roundHalf(parsed && parsed.totalObtained);
  const sumMax = questions.length
    ? questions.reduce((acc, q) => acc + q.maxMarks, 0)
    : roundHalf(parsed && parsed.totalMax);
  const expectedNum = Number(expectedMaxMarks);
  const totalMax =
    Number.isFinite(expectedNum) && expectedNum > 0
      ? roundHalf(expectedNum)
      : sumMax > 0
      ? roundHalf(sumMax)
      : Math.max(roundHalf(sumGot), roundHalf(parsed && parsed.totalMax));
  const totalObtained = Math.max(0, Math.min(totalMax > 0 ? totalMax : sumGot, roundHalf(sumGot)));
  const pct = totalMax > 0 ? (totalObtained / totalMax) * 100 : 0;

  return {
    headerTitle: AI_CHECKER_HEADER,
    disclaimer: AI_CHECKER_DISCLAIMER,
    boardUsed: String((parsed && parsed.boardUsed) || fallbackBoard || "CBSE").trim(),
    detectedStudentName: String((parsed && parsed.detectedStudentName) || "").trim(),
    totalObtained,
    totalMax,
    overallGrade: String((parsed && parsed.overallGrade) || "").trim() || computeLetterGrade(pct),
    overallSummary: String((parsed && parsed.overallSummary) || "Checked successfully.").trim(),
    strengths: (Array.isArray(parsed && parsed.strengths) ? parsed.strengths : [])
      .map((s) => String(s || "").trim())
      .filter(Boolean)
      .slice(0, 6),
    improvements: (Array.isArray(parsed && parsed.improvements) ? parsed.improvements : [])
      .map((s) => String(s || "").trim())
      .filter(Boolean)
      .slice(0, 6),
    questions,
  };
}

exports.aiCheckPaper = onCall(
  {
    region: REGION,
    secrets: [GEMINI_API_KEY],
    timeoutSeconds: 120,
    memory: "512MiB",
  },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Please sign in to use AI Paper Checking.");
    }
    const data = request.data || {};
    const files = Array.isArray(data.files) ? data.files : [];
    if (files.length === 0) {
      throw new HttpsError("invalid-argument", "Attach at least 1 answer sheet PDF or image.");
    }
    if (files.length > MAX_AI_FILES) {
      throw new HttpsError("invalid-argument", `Maximum ${MAX_AI_FILES} files allowed per check.`);
    }

    let totalBase64Len = 0;
    const questionFiles = [];
    const answerFiles = [];
    for (let i = 0; i < files.length; i += 1) {
      const f = files[i] || {};
      const mimeType = normalizeMimeType(f.mimeType);
      if (!ALLOWED_AI_MIME_TYPES.has(mimeType)) {
        throw new HttpsError("invalid-argument", `Unsupported file type: ${mimeType || "unknown"}`);
      }
      const b64 = String(f.dataBase64 || "").replace(/^data:[^;]+;base64,/, "").trim();
      if (!b64) {
        throw new HttpsError("invalid-argument", `Empty file data for ${f.fileName || "attachment"}.`);
      }
      totalBase64Len += b64.length;
      if (totalBase64Len > MAX_AI_BASE64_TOTAL) {
        throw new HttpsError(
          "invalid-argument",
          "Combined files exceed 18 MB limit. Please upload fewer or smaller scans."
        );
      }
      const item = {
        mimeType,
        dataBase64: b64,
        fileName: String(f.fileName || `file_${i + 1}`).slice(0, 120),
        role: String(f.role || "ANSWER_SHEET").toUpperCase() === "QUESTION_PAPER" ? "QUESTION_PAPER" : "ANSWER_SHEET",
      };
      if (item.role === "QUESTION_PAPER") questionFiles.push(item);
      else answerFiles.push(item);
    }

    if (answerFiles.length === 0) {
      throw new HttpsError(
        "invalid-argument",
        "Attach at least 1 student answer sheet PDF/photo after the question paper."
      );
    }

    const board = String(data.board || "CBSE").trim().slice(0, 30);
    const grade = String(data.grade || "").trim().slice(0, 12);
    const subject = String(data.subject || "General").trim().slice(0, 60);
    const testTitle = String(data.testTitle || "Class Test").trim().slice(0, 120);
    const strictness = String(data.strictness || "STANDARD").trim().toUpperCase();
    const answerKeyNotes = String(data.answerKeyNotes || "").trim().slice(0, 3000);
    const expectedMaxMarks = data.maxMarks != null ? Number(data.maxMarks) : null;
    const isStudentSelfCheck = Boolean(data.isStudentSelfCheck);

    const strictnessRubric =
      strictness === "LENIENT"
        ? "Lenient: Award generous step-marking whenever the student shows the right concept or formula, even with minor arithmetic slips."
        : strictness === "STRICT_BOARD"
        ? "Strict Board: Require correct final answer, SI units, stated formulas, balanced equations, and neat step justification."
        : "Standard: Fair board-style step marking with appropriate deductions for calculation, sign, unit, or concept mistakes.";

    const headerLines = [
      `Header to output: ${AI_CHECKER_HEADER}`,
      `Disclaimer to output: ${AI_CHECKER_DISCLAIMER}`,
      `Mode: ${isStudentSelfCheck ? "Student Practice Self-Check (DOES NOT alter official marks)" : "Teacher Evaluation"}`,
      `Test Title: ${testTitle}`,
      `Subject: ${subject}`,
      `Student Board: ${board}${grade ? ` • Class ${grade}` : ""}`,
      expectedMaxMarks && expectedMaxMarks > 0 ? `Expected Total Max Marks: ${expectedMaxMarks}` : "",
      `Strictness: ${strictnessRubric}`,
      answerKeyNotes ? `Teacher / Answer Key Notes:\n${answerKeyNotes}` : "",
      "",
      questionFiles.length > 0
        ? `Attached ORDER: First ${questionFiles.length} file(s) are the QUESTION PAPER / reference. The remaining ${answerFiles.length} file(s) are the STUDENT'S ANSWER SHEET.`
        : `Attached ORDER: ${answerFiles.length} file(s) are the STUDENT'S ANSWER SHEET (no separate Question Paper PDF attached; infer questions accurately from the sheet).`,
    ]
      .filter(Boolean)
      .join("\n");

    const parts = [{ text: headerLines }];
    questionFiles.forEach((f, idx) => {
      parts.push({ text: `QUESTION PAPER File ${idx + 1}: ${f.fileName}` });
      parts.push({ inlineData: { mimeType: f.mimeType, data: f.dataBase64 } });
    });
    answerFiles.forEach((f, idx) => {
      parts.push({ text: `ANSWER SHEET File ${idx + 1}: ${f.fileName}` });
      parts.push({ inlineData: { mimeType: f.mimeType, data: f.dataBase64 } });
    });
    parts.push({
      text:
        "Evaluate every question strictly as per the student's board. Include proper section names, question numbers, and sub-parts. List red-ink mistakes, marks cut & exact reason, complete model answer, and EXACTLY 3 practice questions with final answers for every wrong, partial, or unattempted question. Return valid JSON matching the schema.",
    });

    const jsonText = await callGeminiWithFallback({
      apiKey: GEMINI_API_KEY.value(),
      contents: [{ role: "user", parts }],
      systemInstruction: AI_PAPER_CHECK_SYSTEM_INSTRUCTION,
      responseSchema: AI_PAPER_CHECK_RESPONSE_SCHEMA,
      maxOutputTokens: 8192,
    });

    let parsed;
    try {
      parsed = JSON.parse(jsonText);
    } catch (err) {
      logger.error("Failed to parse aiCheckPaper JSON", { snippet: jsonText.slice(0, 400) });
      throw new HttpsError(
        "internal",
        "AI returned an incomplete report. Try checking fewer pages at once (2–4 clear photos work fastest)."
      );
    }

    return normalizeReport(parsed, board, expectedMaxMarks);
  }
);

exports.aiAskDoubt = onCall(
  {
    region: REGION,
    secrets: [GEMINI_API_KEY],
    timeoutSeconds: 90,
    memory: "512MiB",
  },
  async (request) => {
    if (!request.auth) {
      throw new HttpsError("unauthenticated", "Please sign in to ask AI MIT Sir.");
    }
    const data = request.data || {};
    const questionText = String(data.questionText || "").trim().slice(0, 4000);
    const subject = String(data.subject || "General").trim().slice(0, 60);
    const board = String(data.board || "CBSE").trim().slice(0, 30);
    const grade = String(data.grade || "").trim().slice(0, 12);
    const rawHistory = Array.isArray(data.history) ? data.history.slice(-10) : [];
    const attachment = data.attachment && typeof data.attachment === "object" ? data.attachment : null;

    if (!questionText && !attachment) {
      throw new HttpsError("invalid-argument", "Type a question or attach a photo/PDF first.");
    }

    const systemInstruction = [
      "You are AI MIT Sir, the friendly expert tutor for MIT Sir's Anadkat Academy (Ahmedabad, Classes 6–12 across CBSE, ICSE/ISC, GSEB, and IB boards).",
      `Student context: Board = ${board}${grade ? `, Class = ${grade}` : ""}, Subject = ${subject}.`,
      "Explain step by step in a neat, encouraging, board-exam-ready way.",
      "Highlight the exact final answer clearly at the end.",
      "Use clean Unicode math (x², √, ±, ×, ÷, π, Δ, θ, °, ≤, ≥, ≠) — NO LaTeX backslashes or dollar signs.",
      "If the student attached a photo/PDF with a mistake, gently point out the exact step where the error occurred and show the correct working.",
    ].join("\n");

    const contents = [];
    for (const turn of rawHistory) {
      const role = turn && turn.role === "model" ? "model" : "user";
      const text = String((turn && turn.text) || "").trim().slice(0, 3000);
      if (text) contents.push({ role, parts: [{ text }] });
    }

    const userParts = [];
    if (attachment && attachment.dataBase64 && attachment.mimeType) {
      const mimeType = normalizeMimeType(attachment.mimeType);
      if (!ALLOWED_AI_MIME_TYPES.has(mimeType)) {
        throw new HttpsError("invalid-argument", `Unsupported attachment type: ${mimeType}`);
      }
      const b64 = String(attachment.dataBase64).replace(/^data:[^;]+;base64,/, "").trim();
      if (b64.length > MAX_AI_BASE64_TOTAL) {
        throw new HttpsError("invalid-argument", "Attachment exceeds size limit.");
      }
      userParts.push({ inlineData: { mimeType, data: b64 } });
    }
    userParts.push({
      text: questionText || "Please solve the question shown in the attached image/PDF step by step.",
    });
    contents.push({ role: "user", parts: userParts });

    const reply = await callGeminiWithFallback({
      apiKey: GEMINI_API_KEY.value(),
      contents,
      systemInstruction,
      maxOutputTokens: 2048,
    });

    return { reply };
  }
);


