const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { onSchedule } = require("firebase-functions/v2/scheduler");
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

