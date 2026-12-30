const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TEACHER_UID = "teacher_mit";
const PENDING_TEACHER_UID = "teacher_pending";
const MAIN_ADMIN_UID = "main_admin_uid";
const MAIN_ADMIN_EMAIL = "akashedit11@gmail.com";
const STUDENT_A_UID = "student_aarav";
const STUDENT_B_UID = "student_diya";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

async function seedTeacherAndStudents() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      role: "TEACHER",
      roleStatus: "APPROVED",
      displayName: "Mit Sir",
      email: "mit@anadkat.edu",
      subjects: "Maths, Physics",
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(5000),
      updatedAt: pastTime(5000),
    });
    await db.collection("users").doc(STUDENT_A_UID).set({
      uid: STUDENT_A_UID,
      role: "STUDENT",
      roleStatus: "APPROVED",
      displayName: "Aarav Patel",
      email: "aarav@example.com",
      studentPhone: "9876543210",
      parentPhone: "9876543211",
      address: "B-402 Godrej Garden City, Jagatpur, Ahmedabad",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      rollNumber: "10A-01",
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(5000),
      updatedAt: pastTime(5000),
    });
    await db.collection("students").doc(STUDENT_A_UID).set({
      ownerUid: STUDENT_A_UID,
      fullName: "Aarav Patel",
      rollNumber: "10A-01",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      batchId: "class_10_cbse",
      studentPhone: "9876543210",
      parentName: "Ramesh Patel",
      parentPhone: "9876543211",
      address: "B-402 Godrej Garden City, Jagatpur, Ahmedabad",
      totalAnnualFee: 40000,
      paidFee: 20000,
      feeStatus: "PARTIAL",
      attendancePresent: 18,
      attendanceTotal: 20,
      createdAt: pastTime(5000),
      updatedAt: pastTime(5000),
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(STUDENT_A_UID).get());
  await assertFails(unauth.collection("students").get());
  await assertFails(unauth.collection("homework").get());
  await assertFails(unauth.collection("examUpdates").get());
});

test("Student onboarding requires full phone, parent phone, and full address", async () => {
  const db = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  // Missing parent phone and address -> denied
  await assertFails(
    db.collection("users").doc(STUDENT_B_UID).set({
      uid: STUDENT_B_UID,
      role: "STUDENT",
      roleStatus: "APPROVED",
      displayName: "Diya Shah",
      board: "ICSE_ISC",
      grade: 11,
      stream: "SCIENCE",
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Complete profile -> allowed
  await assertSucceeds(
    db.collection("users").doc(STUDENT_B_UID).set({
      uid: STUDENT_B_UID,
      role: "STUDENT",
      roleStatus: "APPROVED",
      displayName: "Diya Shah",
      email: "diya@example.com",
      studentPhone: "9898989898",
      parentPhone: "9898989899",
      address: "12 City Square Residency, Chandkheda, Ahmedabad",
      board: "ICSE_ISC",
      grade: 11,
      stream: "SCIENCE",
      rollNumber: "11S-05",
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Student cannot escalate their role to TEACHER on update
  await assertFails(
    db.collection("users").doc(STUDENT_B_UID).update({
      role: "TEACHER",
      updatedAt: pastTime(500),
    })
  );
});

test("Cross-user isolation: Student B cannot read Student A PII, fees, or student doc", async () => {
  await seedTeacherAndStudents();
  const studentB = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();

  await assertFails(studentB.collection("users").doc(STUDENT_A_UID).get());
  await assertFails(studentB.collection("students").doc(STUDENT_A_UID).get());
  await assertFails(studentB.collection("students").get());

  // Student A can query their own student doc
  await assertSucceeds(
    studentA.collection("students").where("ownerUid", "==", STUDENT_A_UID).get()
  );

  // Student A cannot spoof their own paidFee
  await assertFails(
    studentA.collection("students").doc(STUDENT_A_UID).update({
      paidFee: 40000,
      feeStatus: "PAID",
      updatedAt: pastTime(500),
    })
  );
});

test("Teacher can create batches, homework with chunks, fee receipts, and exam updates", async () => {
  await seedTeacherAndStudents();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();

  await assertSucceeds(
    teacher.collection("batches").doc("class_10_cbse").set({
      name: "Class 10 Boards • CBSE",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      schedule: "Mon–Sat 5:45 PM",
      subjects: "Maths, Science",
      teacherUid: TEACHER_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    teacher.collection("homework").doc("hw_1").set({
      title: "Quadratic Equations Sheet",
      instructions: "Solve all 10 sums and upload PDF.",
      subject: "Mathematics",
      batchId: "class_10_cbse",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      dueDate: "2026-12-25",
      submissionType: "HOME_PDF_REQUIRED",
      attachmentName: "worksheet.jpg",
      attachmentMimeType: "image/jpeg",
      attachmentSizeBytes: 120000,
      attachmentChunkCount: 1,
      authorUid: TEACHER_UID,
      authorName: "Mit Sir",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    teacher.collection("homework").doc("hw_1").collection("chunks").doc("chunk_0").set({
      index: 0,
      data: "AAAA",
      ownerUid: TEACHER_UID,
      createdAt: pastTime(),
    })
  );

  // Student CANNOT create homework
  await assertFails(
    studentA.collection("homework").doc("hw_fake").set({
      title: "Fake HW",
      instructions: "Nope",
      subject: "Maths",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      dueDate: "2026-12-25",
      submissionType: "NOTEBOOK_ONLY",
      attachmentSizeBytes: 0,
      attachmentChunkCount: 0,
      authorUid: STUDENT_A_UID,
      authorName: "Aarav",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Regular faculty teacher CANNOT create or read fee receipts
  await assertFails(
    teacher.collection("feePayments").doc("pay_faculty_denied").set({
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      batchId: "class_10_cbse",
      amountInr: 10000,
      paymentMode: "UPI",
      installmentLabel: "Installment 2",
      receiptNumber: "AA-123456",
      recordedByUid: TEACHER_UID,
      paidAt: pastTime(),
    })
  );

  // Immutable fee receipt created by Main Admin
  const mainAdminDb = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();
  await assertSucceeds(
    mainAdminDb.collection("feePayments").doc("pay_1").set({
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      batchId: "class_10_cbse",
      amountInr: 10000,
      paymentMode: "UPI",
      installmentLabel: "Installment 2",
      receiptNumber: "AA-123456",
      recordedByUid: MAIN_ADMIN_UID,
      paidAt: pastTime(),
    })
  );
  // Faculty teacher cannot read fee receipts created by Admin
  await assertFails(teacher.collection("feePayments").doc("pay_1").get());
  await assertFails(teacher.collection("feePayments").get());
  // Receipts are immutable even for Main Admin
  await assertFails(mainAdminDb.collection("feePayments").doc("pay_1").delete());
});

test("Homework PDF submission enforces PDF MIME type and cross-student privacy", async () => {
  await seedTeacherAndStudents();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentB = testEnv.authenticatedContext(STUDENT_B_UID).firestore();

  const subId = `hw_1_${STUDENT_A_UID}`;

  // Reject non-PDF MIME type
  await assertFails(
    studentA.collection("homeworkSubmissions").doc(subId).set({
      homeworkId: "hw_1",
      batchId: "class_10_cbse",
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      fileName: "hack.exe",
      mimeType: "application/octet-stream",
      fileSizeBytes: 5000,
      chunkCount: 1,
      status: "SUBMITTED",
      submittedAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Valid PDF submission succeeds
  await assertSucceeds(
    studentA.collection("homeworkSubmissions").doc(subId).set({
      homeworkId: "hw_1",
      batchId: "class_10_cbse",
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      rollNumber: "10A-01",
      fileName: "aarav_hw1.pdf",
      mimeType: "application/pdf",
      fileSizeBytes: 42000,
      chunkCount: 1,
      studentNote: "Done all 10 questions",
      status: "SUBMITTED",
      submittedAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    studentA.collection("homeworkSubmissions").doc(subId).collection("chunks").doc("chunk_0").set({
      index: 0,
      data: "JVBERi0xLjQ=",
      ownerUid: STUDENT_A_UID,
      createdAt: pastTime(),
    })
  );

  // Student B cannot read Student A's submission or PDF chunk
  await assertFails(studentB.collection("homeworkSubmissions").doc(subId).get());
  await assertFails(
    studentB.collection("homeworkSubmissions").doc(subId).collection("chunks").doc("chunk_0").get()
  );

  // Teacher can review & give feedback
  await assertSucceeds(
    teacher.collection("homeworkSubmissions").doc(subId).update({
      status: "REVIEWED",
      teacherFeedback: "Well solved! Neat steps.",
      reviewedAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
});

test("Future timestamps are rejected across collections", async () => {
  const db = testEnv.authenticatedContext(TEACHER_UID).firestore();
  await assertFails(
    db.collection("users").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      role: "TEACHER",
      roleStatus: "PENDING",
      displayName: "Future Teacher",
      profileComplete: true,
      alertsEnabled: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Teacher access gate: non-admin teachers require Main Admin approval", async () => {
  await seedTeacherAndStudents();
  const pendingDb = testEnv.authenticatedContext(PENDING_TEACHER_UID, {
    email: "applicant@example.com",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: MAIN_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const mainAdminDb = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // Non-admin cannot self-approve TEACHER on create
  await assertFails(
    pendingDb.collection("users").doc(PENDING_TEACHER_UID).set({
      uid: PENDING_TEACHER_UID,
      role: "TEACHER",
      roleStatus: "APPROVED",
      displayName: "Sneaky Teacher",
      email: "applicant@example.com",
      subjects: "Maths",
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Non-admin can create TEACHER only as PENDING
  await assertSucceeds(
    pendingDb.collection("users").doc(PENDING_TEACHER_UID).set({
      uid: PENDING_TEACHER_UID,
      role: "TEACHER",
      roleStatus: "PENDING",
      displayName: "New Faculty",
      email: "applicant@example.com",
      subjects: "Chemistry",
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Pending teacher cannot read students or post homework
  await assertFails(pendingDb.collection("students").get());
  await assertFails(pendingDb.collection("users").doc(STUDENT_A_UID).get());
  await assertFails(
    pendingDb.collection("homework").doc("hw_unauth").set({
      title: "Blocked HW",
      instructions: "Should fail",
      subject: "Chemistry",
      board: "CBSE",
      grade: 11,
      stream: "SCIENCE",
      dueDate: "2026-12-25",
      submissionType: "NOTEBOOK_ONLY",
      attachmentSizeBytes: 0,
      attachmentChunkCount: 0,
      authorUid: PENDING_TEACHER_UID,
      authorName: "New Faculty",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Pending teacher cannot self-approve via update
  await assertFails(
    pendingDb.collection("users").doc(PENDING_TEACHER_UID).update({
      roleStatus: "APPROVED",
      updatedAt: pastTime(500),
    })
  );

  // Spoofed unverified admin email cannot approve teachers or read students
  await assertFails(spoofedAdminDb.collection("students").get());
  await assertFails(
    spoofedAdminDb.collection("users").doc(PENDING_TEACHER_UID).update({
      roleStatus: "APPROVED",
      updatedAt: pastTime(500),
    })
  );

  // Verified Main Admin can list requests and approve the teacher
  await assertSucceeds(mainAdminDb.collection("users").where("role", "==", "TEACHER").get());
  await assertSucceeds(
    mainAdminDb.collection("users").doc(PENDING_TEACHER_UID).update({
      roleStatus: "APPROVED",
      updatedAt: pastTime(500),
    })
  );

  // Once approved by Main Admin, teacher can read students and post homework
  await assertSucceeds(pendingDb.collection("students").get());
  await assertSucceeds(
    pendingDb.collection("homework").doc("hw_approved").set({
      title: "Organic Chemistry Sheet",
      instructions: "Solve page 1.",
      subject: "Chemistry",
      board: "CBSE",
      grade: 11,
      stream: "SCIENCE",
      dueDate: "2026-12-25",
      submissionType: "NOTEBOOK_ONLY",
      attachmentSizeBytes: 0,
      attachmentChunkCount: 0,
      authorUid: PENDING_TEACHER_UID,
      authorName: "New Faculty",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("Fresh student registration can preflight-get non-existent student and submission docs then batch-create", async () => {
  const newUid = "freshStudent123";
  const db = testEnv.authenticatedContext(newUid, {
    email: "fresh@student.com",
    email_verified: true,
  }).firestore();

  // Exact sequence from AcademyRepository.saveStudentProfileAndEnrollment
  const existingSnap = await assertSucceeds(db.collection("students").doc(newUid).get());
  if (existingSnap.exists) throw new Error("Expected student doc not to exist yet");

  // Other student still cannot probe non-existent doc of another uid
  const otherDb = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  await assertFails(otherDb.collection("students").doc(newUid).get());

  const batch = db.batch();
  batch.set(db.collection("users").doc(newUid), {
    uid: newUid,
    role: "STUDENT",
    roleStatus: "APPROVED",
    displayName: "Riya Desai",
    email: "fresh@student.com",
    studentPhone: "9876543210",
    parentPhone: "9876543211",
    address: "A-101 Godrej Garden City, Jagatpur, Ahmedabad",
    board: "CBSE",
    grade: 10,
    stream: "FOUNDATION",
    rollNumber: "",
    profileComplete: true,
    alertsEnabled: true,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  });
  batch.set(db.collection("students").doc(newUid), {
    ownerUid: newUid,
    fullName: "Riya Desai",
    rollNumber: "",
    board: "CBSE",
    grade: 10,
    stream: "FOUNDATION",
    batchId: "",
    studentPhone: "9876543210",
    parentName: "",
    parentPhone: "9876543211",
    address: "A-101 Godrej Garden City, Jagatpur, Ahmedabad",
    totalAnnualFee: 0,
    paidFee: 0,
    feeStatus: "PENDING",
    attendancePresent: 0,
    attendanceTotal: 0,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  });
  await assertSucceeds(batch.commit());

  // Exact preflight-get from submitHomeworkPdf on first upload
  const subSnap = await assertSucceeds(db.collection("homeworkSubmissions").doc(`hw_1_${newUid}`).get());
  if (subSnap.exists) throw new Error("Expected submission doc not to exist yet");
  await assertFails(otherDb.collection("homeworkSubmissions").doc(`hw_1_${newUid}`).get());
});

test("Password provider cannot impersonate Main Admin and username accounts register as students", async () => {
  await seedTeacherAndStudents();
  const passwordAdminSpoof = testEnv.authenticatedContext("pw_admin_spoof", {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "password" },
  }).firestore();
  const googleMainAdmin = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();
  const usernameStudentUid = "user_aarav_pw";
  const usernameStudent = testEnv.authenticatedContext(usernameStudentUid, {
    email: "aarav.patel@users.anadkatacademy.app",
    email_verified: false,
    firebase: { sign_in_provider: "password" },
  }).firestore();

  // Even if email_verified were true, password provider CANNOT act as Main Admin
  await assertFails(passwordAdminSpoof.collection("students").get());
  await assertSucceeds(googleMainAdmin.collection("students").get());

  // Username-registered student can preflight-get and register cleanly
  await assertSucceeds(usernameStudent.collection("students").doc(usernameStudentUid).get());
  const batch = usernameStudent.batch();
  batch.set(usernameStudent.collection("users").doc(usernameStudentUid), {
    uid: usernameStudentUid,
    role: "STUDENT",
    roleStatus: "APPROVED",
    displayName: "Aarav Patel",
    email: "aarav.patel@users.anadkatacademy.app",
    studentPhone: "9898012345",
    parentPhone: "9898012346",
    address: "15 City Square, Jagatpur, Ahmedabad",
    board: "CBSE",
    grade: 9,
    stream: "FOUNDATION",
    rollNumber: "",
    profileComplete: true,
    alertsEnabled: true,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  });
  batch.set(usernameStudent.collection("students").doc(usernameStudentUid), {
    ownerUid: usernameStudentUid,
    fullName: "Aarav Patel",
    rollNumber: "",
    board: "CBSE",
    grade: 9,
    stream: "FOUNDATION",
    batchId: "",
    studentPhone: "9898012345",
    parentName: "",
    parentPhone: "9898012346",
    address: "15 City Square, Jagatpur, Ahmedabad",
    totalAnnualFee: 0,
    paidFee: 0,
    feeStatus: "PENDING",
    attendancePresent: 0,
    attendanceTotal: 0,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  });
  await assertSucceeds(batch.commit());
});

test("Branch validation and branch-specific batches (GGC, Gota, New Ranip)", async () => {
  await seedTeacherAndStudents();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const gotaUid = "student_gota_11_gseb";
  const gotaStudent = testEnv.authenticatedContext(gotaUid).firestore();

  // Separate 11th GSEB batches per branch all succeed
  for (const [id, branch, label] of [
    ["class_11_sci_gseb_ggc", "GGC", "GGC"],
    ["class_11_sci_gseb_gota", "GOTA", "Gota"],
    ["class_11_sci_gseb_new_ranip", "NEW_RANIP", "New Ranip"],
  ]) {
    await assertSucceeds(
      teacher.collection("batches").doc(id).set({
        name: `Class 11 Science • GSEB (${label})`,
        board: "GSEB",
        grade: 11,
        stream: "SCIENCE",
        branch,
        schedule: "Mon–Sat 5:45 PM",
        subjects: "Physics, Chemistry, Maths / Biology",
        teacherUid: TEACHER_UID,
        createdAt: pastTime(),
        updatedAt: pastTime(),
      })
    );
  }

  // Invalid branch value rejected on batches
  await assertFails(
    teacher.collection("batches").doc("class_11_sci_gseb_bad").set({
      name: "Class 11 Science • GSEB (Unknown)",
      board: "GSEB",
      grade: 11,
      stream: "SCIENCE",
      branch: "INVALID_BRANCH",
      schedule: "Mon–Sat 5:45 PM",
      subjects: "Physics, Chemistry",
      teacherUid: TEACHER_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Student registering for Gota branch saves cleanly
  const okBatch = gotaStudent.batch();
  okBatch.set(gotaStudent.collection("users").doc(gotaUid), {
    uid: gotaUid,
    role: "STUDENT",
    roleStatus: "APPROVED",
    displayName: "Krish Mehta",
    email: "krish@example.com",
    studentPhone: "9898111222",
    parentPhone: "9898111223",
    address: "B-304 Shukan Gold, Gota, Ahmedabad",
    board: "GSEB",
    grade: 11,
    stream: "SCIENCE",
    branch: "GOTA",
    rollNumber: "",
    profileComplete: true,
    alertsEnabled: true,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  });
  okBatch.set(gotaStudent.collection("students").doc(gotaUid), {
    ownerUid: gotaUid,
    fullName: "Krish Mehta",
    rollNumber: "",
    board: "GSEB",
    grade: 11,
    stream: "SCIENCE",
    branch: "GOTA",
    batchId: "class_11_sci_gseb_gota",
    studentPhone: "9898111222",
    parentName: "",
    parentPhone: "9898111223",
    address: "B-304 Shukan Gold, Gota, Ahmedabad",
    totalAnnualFee: 0,
    paidFee: 0,
    feeStatus: "PENDING",
    attendancePresent: 0,
    attendanceTotal: 0,
    createdAt: pastTime(),
    updatedAt: pastTime(),
  });
  await assertSucceeds(okBatch.commit());

  // Invalid branch rejected on user update and student update
  await assertFails(
    gotaStudent.collection("users").doc(gotaUid).update({
      branch: "SOLA",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    gotaStudent.collection("students").doc(gotaUid).update({
      branch: "SOLA",
      updatedAt: pastTime(500),
    })
  );
});

test("FCM notificationTokens and pushNotifications enforce owner & teacher security rules", async () => {
  await seedTeacherAndStudents();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentB = testEnv.authenticatedContext(STUDENT_B_UID).firestore();

  const validToken = "fcm_token_example_1234567890_abcdef";

  // Owner can save and read their own FCM token
  await assertSucceeds(
    studentA.collection("notificationTokens").doc(STUDENT_A_UID).set({
      uid: STUDENT_A_UID,
      token: validToken,
      role: "STUDENT",
      branch: "GGC",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      alertsEnabled: true,
      platform: "android",
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(studentA.collection("notificationTokens").doc(STUDENT_A_UID).get());

  // Short invalid token rejected
  await assertFails(
    studentB.collection("notificationTokens").doc(STUDENT_B_UID).set({
      uid: STUDENT_B_UID,
      token: "too_short",
      platform: "android",
      updatedAt: pastTime(),
    })
  );

  // Cross-user cannot read or overwrite another student's FCM token
  await assertFails(studentB.collection("notificationTokens").doc(STUDENT_A_UID).get());
  await assertFails(
    studentB.collection("notificationTokens").doc(STUDENT_A_UID).set({
      uid: STUDENT_A_UID,
      token: validToken,
      platform: "android",
      updatedAt: pastTime(),
    })
  );

  // Teacher can list FCM tokens
  await assertSucceeds(teacher.collection("notificationTokens").get());

  // Student cannot queue push notifications
  await assertFails(
    studentA.collection("pushNotifications").doc("push_fake").set({
      type: "EXAM_ALERT",
      title: "Fake Exam Alert",
      message: "Exam cancelled!",
      targetScope: "ALL",
      targetBranch: "ALL",
      targetBoard: "ALL",
      targetGrade: 0,
      targetTopic: "all_students",
      senderUid: STUDENT_A_UID,
      senderName: "Aarav",
      status: "QUEUED",
      createdAt: pastTime(),
    })
  );

  // Teacher queues personal FEE_REMINDER, ATTENDANCE_ALERT, and broadcast EXAM_ALERT
  await assertSucceeds(
    teacher.collection("pushNotifications").doc("push_fee_a").set({
      type: "FEE_REMINDER",
      title: "Fee Reminder • Aarav Patel",
      message: "Pending tuition balance is ₹20,000.",
      targetScope: "STUDENT",
      targetStudentOwnerUid: STUDENT_A_UID,
      targetStudentId: STUDENT_A_UID,
      targetBranch: "GGC",
      targetBoard: "CBSE",
      targetGrade: 10,
      senderUid: TEACHER_UID,
      senderName: "Mit Sir",
      status: "QUEUED",
      createdAt: pastTime(),
    })
  );

  await assertSucceeds(
    teacher.collection("pushNotifications").doc("push_att_a").set({
      type: "ATTENDANCE_ALERT",
      title: "Absent Alert • Aarav Patel",
      message: "Aarav was marked absent on 2026-12-19.",
      targetScope: "STUDENT",
      targetStudentOwnerUid: STUDENT_A_UID,
      targetStudentId: STUDENT_A_UID,
      targetBranch: "GGC",
      targetBoard: "CBSE",
      targetGrade: 10,
      senderUid: TEACHER_UID,
      senderName: "Mit Sir",
      status: "QUEUED",
      createdAt: pastTime(),
    })
  );

  await assertSucceeds(
    teacher.collection("pushNotifications").doc("push_exam_all").set({
      type: "EXAM_ALERT",
      title: "Board Mock Test Tomorrow",
      message: "Report by 5:30 PM at GGC branch.",
      targetScope: "BRANCH_BATCH",
      targetBranch: "GGC",
      targetBoard: "CBSE",
      targetGrade: 10,
      targetTopic: "batch_ggc_cbse_10",
      senderUid: TEACHER_UID,
      senderName: "Mit Sir",
      status: "QUEUED",
      createdAt: pastTime(),
    })
  );

  await assertSucceeds(
    teacher.collection("pushNotifications").doc("push_doubt_a").set({
      type: "DOUBT_ALERT",
      title: "Doubt Solved • Mathematics",
      message: "Mit Sir sent a Solution PDF for your quadratic doubt.",
      targetScope: "STUDENT",
      targetStudentOwnerUid: STUDENT_A_UID,
      targetStudentId: STUDENT_A_UID,
      targetBranch: "GGC",
      targetBoard: "CBSE",
      targetGrade: 10,
      senderUid: TEACHER_UID,
      senderName: "Mit Sir",
      status: "QUEUED",
      createdAt: pastTime(),
    })
  );

  // Target student can read own personal alerts and broadcast alerts
  await assertSucceeds(studentA.collection("pushNotifications").doc("push_fee_a").get());
  await assertSucceeds(studentA.collection("pushNotifications").doc("push_att_a").get());
  await assertSucceeds(studentA.collection("pushNotifications").doc("push_exam_all").get());

  // Cross-student CANNOT read another student's personal fee or attendance alert
  await assertFails(studentB.collection("pushNotifications").doc("push_fee_a").get());
  await assertFails(studentB.collection("pushNotifications").doc("push_att_a").get());
  // Broadcast alert is readable by signed-in student
  await assertSucceeds(studentB.collection("pushNotifications").doc("push_exam_all").get());

  // pushNotifications are immutable from clients
  await assertFails(
    teacher.collection("pushNotifications").doc("push_fee_a").update({ status: "SENT" })
  );
  await assertFails(teacher.collection("pushNotifications").doc("push_fee_a").delete());

  // Owner can delete their own token on sign-out / reset
  await assertSucceeds(studentA.collection("notificationTokens").doc(STUDENT_A_UID).delete());
});

test("Main Admin can delete student accounts but cannot delete teacher accounts via users", async () => {
  await seedTeacherAndStudents();
  const mainAdminDb = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();

  // Regular teacher and student cannot delete user profile docs
  await assertFails(teacherDb.collection("users").doc(STUDENT_A_UID).delete());
  await assertFails(studentDb.collection("users").doc(STUDENT_A_UID).delete());

  // Main Admin cannot delete a teacher's user profile doc
  await assertFails(mainAdminDb.collection("users").doc(TEACHER_UID).delete());

  // Main Admin can delete a student's user profile doc and student record
  await assertSucceeds(mainAdminDb.collection("users").doc(STUDENT_A_UID).delete());
  await assertSucceeds(mainAdminDb.collection("students").doc(STUDENT_A_UID).delete());

  // Regular teacher can still delete homework and examUpdates
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("homework").doc("hw_del").set({
      title: "Temp HW",
      instructions: "Delete me",
      subject: "Maths",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      dueDate: "2026-12-25",
      submissionType: "NOTEBOOK_ONLY",
      attachmentSizeBytes: 0,
      attachmentChunkCount: 0,
      authorUid: TEACHER_UID,
      authorName: "Mit Sir",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    });
    await db.collection("examUpdates").doc("upd_del").set({
      title: "Temp Update",
      message: "Delete me",
      category: "GENERAL",
      targetBoard: "ALL",
      targetGrade: 0,
      targetStream: "ALL",
      authorUid: TEACHER_UID,
      authorName: "Mit Sir",
      important: false,
      createdAt: pastTime(),
    });
  });
  await assertSucceeds(teacherDb.collection("homework").doc("hw_del").delete());
  // Regular teacher cannot delete examUpdates; Main Admin can
  await assertFails(teacherDb.collection("examUpdates").doc("upd_del").delete());
  await assertSucceeds(mainAdminDb.collection("examUpdates").doc("upd_del").delete());
});

test("AI MIT Sir doubt history enforces per-student privacy, immutability, and attachment constraints", async () => {
  await seedTeacherAndStudents();
  const unauth = testEnv.unauthenticatedContext().firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentB = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();

  // Unauthenticated access denied
  await assertFails(unauth.collection("aiDoubts").get());

  // Valid text + PDF doubt saved by Student A with language & threadJson succeeds
  await assertSucceeds(
    studentA.collection("aiDoubts").doc("doubt_1").set({
      ownerUid: STUDENT_A_UID,
      subject: "Mathematics",
      questionText: "Solve x^2 - 5x + 6 = 0 step by step.",
      answerText: "Step 1: Factorise into (x - 2)(x - 3) = 0.\nFinal Answer: x = 2 or x = 3.",
      language: "GUJARATI",
      threadJson: "[]",
      attachmentName: "algebra_sheet.pdf",
      attachmentMimeType: "application/pdf",
      attachmentSizeBytes: 512000,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Image-only doubt without question text succeeds
  await assertSucceeds(
    studentA.collection("aiDoubts").doc("doubt_2").set({
      ownerUid: STUDENT_A_UID,
      subject: "Physics",
      questionText: "",
      answerText: "Step 1: Apply Newton's second law F = ma.\nFinal Answer: 10 N.",
      attachmentName: "doubt_photo.jpg",
      attachmentMimeType: "image/jpeg",
      attachmentSizeBytes: 240000,
      createdAt: pastTime(),
    })
  );

  // Reject empty question AND no attachment
  await assertFails(
    studentA.collection("aiDoubts").doc("doubt_empty").set({
      ownerUid: STUDENT_A_UID,
      subject: "Physics",
      questionText: "",
      answerText: "Some answer",
      createdAt: pastTime(),
    })
  );

  // Reject invalid MIME type
  await assertFails(
    studentA.collection("aiDoubts").doc("doubt_bad_mime").set({
      ownerUid: STUDENT_A_UID,
      subject: "Physics",
      questionText: "Check this file",
      answerText: "Answer",
      attachmentName: "bad.exe",
      attachmentMimeType: "application/octet-stream",
      attachmentSizeBytes: 1000,
      createdAt: pastTime(),
    })
  );

  // Reject attachment over 10 MB
  await assertFails(
    studentA.collection("aiDoubts").doc("doubt_too_big").set({
      ownerUid: STUDENT_A_UID,
      subject: "Chemistry",
      questionText: "Solve worksheet",
      answerText: "Answer",
      attachmentName: "huge.pdf",
      attachmentMimeType: "application/pdf",
      attachmentSizeBytes: 10485761,
      createdAt: pastTime(),
    })
  );

  // Reject invalid language value
  await assertFails(
    studentA.collection("aiDoubts").doc("doubt_bad_lang").set({
      ownerUid: STUDENT_A_UID,
      subject: "Chemistry",
      questionText: "Explain mole concept",
      answerText: "Answer",
      language: "FRENCH",
      createdAt: pastTime(),
    })
  );

  // Reject spoofed ownerUid
  await assertFails(
    studentB.collection("aiDoubts").doc("doubt_spoof").set({
      ownerUid: STUDENT_A_UID,
      subject: "Biology",
      questionText: "Fake",
      answerText: "Fake",
      createdAt: pastTime(),
    })
  );

  // Student A can read & list own doubts
  await assertSucceeds(studentA.collection("aiDoubts").doc("doubt_1").get());
  await assertSucceeds(
    studentA.collection("aiDoubts").where("ownerUid", "==", STUDENT_A_UID).get()
  );

  // Cross-user privacy: Student B and Teacher cannot read, list all, update, or delete Student A's doubts
  await assertFails(studentB.collection("aiDoubts").doc("doubt_1").get());
  await assertFails(teacher.collection("aiDoubts").doc("doubt_1").get());
  await assertFails(studentB.collection("aiDoubts").get());
  await assertFails(
    studentB.collection("aiDoubts").doc("doubt_1").update({
      answerText: "Hijacked",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(studentB.collection("aiDoubts").doc("doubt_1").delete());

  // Owner CAN append follow-up chat thread fields
  await assertSucceeds(
    studentA.collection("aiDoubts").doc("doubt_1").update({
      answerText: "Follow-up explanation in Hindi.",
      language: "HINDI",
      threadJson: '[{"role":"user","text":"Why?"},{"role":"model","text":"Because..."}]',
      updatedAt: pastTime(500),
    })
  );

  // Owner CANNOT tamper with immutable subject or questionText
  await assertFails(
    studentA.collection("aiDoubts").doc("doubt_1").update({
      subject: "Tampered Subject",
      updatedAt: pastTime(400),
    })
  );
  await assertFails(
    studentA.collection("aiDoubts").doc("doubt_1").update({
      questionText: "Tampered Question",
      updatedAt: pastTime(400),
    })
  );

  // Owner can delete own doubt
  await assertSucceeds(studentA.collection("aiDoubts").doc("doubt_1").delete());
});

test("Faculty teacher isolation and testRequests approval workflow", async () => {
  await seedTeacherAndStudents();
  const OTHER_TEACHER_UID = "teacher_other";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(OTHER_TEACHER_UID).set({
      uid: OTHER_TEACHER_UID,
      role: "TEACHER",
      roleStatus: "APPROVED",
      displayName: "Patel Ma'am",
      email: "patel@anadkat.edu",
      subjects: "Biology",
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(5000),
      updatedAt: pastTime(5000),
    });
  });

  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const otherTeacher = testEnv.authenticatedContext(OTHER_TEACHER_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const mainAdmin = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // Faculty teacher can update attendance counters on students
  await assertSucceeds(
    teacher.collection("students").doc(STUDENT_A_UID).update({
      attendancePresent: 19,
      attendanceTotal: 21,
      updatedAt: pastTime(500),
    })
  );

  // Faculty teacher CANNOT modify student fee fields or delete students
  await assertFails(
    teacher.collection("students").doc(STUDENT_A_UID).update({
      paidFee: 40000,
      feeStatus: "PAID",
      updatedAt: pastTime(400),
    })
  );
  await assertFails(
    teacher.collection("students").doc(STUDENT_A_UID).update({
      totalAnnualFee: 1000,
      updatedAt: pastTime(400),
    })
  );
  await assertFails(teacher.collection("students").doc(STUDENT_A_UID).delete());

  // Faculty teacher CANNOT post official examUpdates directly
  await assertFails(
    teacher.collection("examUpdates").doc("upd_teacher_denied").set({
      title: "Unofficial Test Notice",
      message: "Should fail",
      category: "EXAM_SCHEDULE",
      targetBoard: "CBSE",
      targetGrade: 10,
      targetStream: "FOUNDATION",
      examDate: "2026-12-28",
      authorUid: TEACHER_UID,
      authorName: "Mit Sir",
      important: true,
      createdAt: pastTime(),
    })
  );

  // Student CANNOT create testRequests
  await assertFails(
    studentA.collection("testRequests").doc("req_student").set({
      requesterUid: STUDENT_A_UID,
      requesterName: "Aarav",
      testTitle: "Fake Test",
      subject: "Maths",
      proposedDate: "2026-12-28",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      status: "PENDING",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Faculty teacher CANNOT create request directly as APPROVED or with spoofed requesterUid
  await assertFails(
    teacher.collection("testRequests").doc("req_auto_approve").set({
      requesterUid: TEACHER_UID,
      requesterName: "Mit Sir",
      testTitle: "Quadratic Test",
      subject: "Mathematics",
      proposedDate: "2026-12-28",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      status: "APPROVED",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertFails(
    teacher.collection("testRequests").doc("req_spoof").set({
      requesterUid: OTHER_TEACHER_UID,
      requesterName: "Mit Sir",
      testTitle: "Quadratic Test",
      subject: "Mathematics",
      proposedDate: "2026-12-28",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      status: "PENDING",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Valid PENDING request created by faculty teacher succeeds
  await assertSucceeds(
    teacher.collection("testRequests").doc("req_1").set({
      requesterUid: TEACHER_UID,
      requesterName: "Mit Sir",
      testTitle: "Chapter 4 Quadratic Test",
      subject: "Mathematics",
      proposedDate: "2026-12-28",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      message: "Ex 4.1 to 4.4, 30 marks",
      status: "PENDING",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Second PENDING request to test teacher withdraw
  await assertSucceeds(
    teacher.collection("testRequests").doc("req_withdraw").set({
      requesterUid: TEACHER_UID,
      requesterName: "Mit Sir",
      testTitle: "Temp Test Request",
      subject: "Mathematics",
      proposedDate: "2026-12-29",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      status: "PENDING",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Owner teacher can query own requests; other teacher cannot read/list/delete
  await assertSucceeds(
    teacher.collection("testRequests").where("requesterUid", "==", TEACHER_UID).get()
  );
  await assertFails(otherTeacher.collection("testRequests").doc("req_1").get());
  await assertFails(otherTeacher.collection("testRequests").doc("req_1").delete());
  await assertFails(studentA.collection("testRequests").doc("req_1").get());

  // Faculty teacher CANNOT self-approve
  await assertFails(
    teacher.collection("testRequests").doc("req_1").update({
      status: "APPROVED",
      updatedAt: pastTime(500),
    })
  );

  // Main Admin can list all requests, cannot mutate immutable testTitle, and can approve
  await assertSucceeds(mainAdmin.collection("testRequests").get());
  await assertFails(
    mainAdmin.collection("testRequests").doc("req_1").update({
      testTitle: "Altered Title",
      status: "APPROVED",
      updatedAt: pastTime(400),
    })
  );
  await assertSucceeds(
    mainAdmin.collection("testRequests").doc("req_1").update({
      status: "APPROVED",
      adminNote: "Confirmed for 5:45 PM slot.",
      updatedAt: pastTime(400),
    })
  );

  // Faculty teacher CAN withdraw own PENDING request, but CANNOT delete APPROVED request
  await assertSucceeds(teacher.collection("testRequests").doc("req_withdraw").delete());
  await assertFails(teacher.collection("testRequests").doc("req_1").delete());

  // Main Admin can broadcast approved exam update
  await assertSucceeds(
    mainAdmin.collection("examUpdates").doc("upd_from_req_1").set({
      title: "Chapter 4 Quadratic Test",
      message: "Mathematics test on 28 Dec 2026.",
      category: "EXAM_SCHEDULE",
      targetBoard: "CBSE",
      targetGrade: 10,
      targetStream: "FOUNDATION",
      examDate: "2026-12-28",
      authorUid: MAIN_ADMIN_UID,
      authorName: "Academy Admin",
      important: true,
      createdAt: pastTime(),
    })
  );
});

test("Co-Admin creation, Google verification, revocation, and Primary Owner protection", async () => {
  await seedTeacherAndStudents();
  const CO_ADMIN_UID = "co_admin_rakesh";
  const CO_ADMIN_EMAIL = "rakesh.patel@gmail.com";
  const CO_ADMIN_DOC_ID = "rakesh_patel_gmail_com";

  const owner = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const coAdminGoogle = testEnv.authenticatedContext(CO_ADMIN_UID, {
    email: CO_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const coAdminPasswordSpoof = testEnv.authenticatedContext("spoof_pw_coadmin", {
    email: CO_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "password" },
  }).firestore();

  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();

  // Teacher & student cannot create/list adminAccounts
  await assertFails(
    teacher.collection("adminAccounts").doc(CO_ADMIN_DOC_ID).set({
      email: CO_ADMIN_EMAIL,
      displayName: "Rakesh Patel",
      branch: "ALL",
      active: true,
      addedByUid: TEACHER_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertFails(studentA.collection("adminAccounts").get());

  // Owner cannot add Primary Owner email or mismatched doc ID
  await assertFails(
    owner.collection("adminAccounts").doc("akashedit11_gmail_com").set({
      email: MAIN_ADMIN_EMAIL,
      displayName: "Owner",
      branch: "ALL",
      active: true,
      addedByUid: MAIN_ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertFails(
    owner.collection("adminAccounts").doc("wrong_doc_id").set({
      email: CO_ADMIN_EMAIL,
      displayName: "Rakesh Patel",
      branch: "ALL",
      active: true,
      addedByUid: MAIN_ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Owner creates Co-Admin account
  await assertSucceeds(
    owner.collection("adminAccounts").doc(CO_ADMIN_DOC_ID).set({
      email: CO_ADMIN_EMAIL,
      displayName: "Rakesh Patel",
      branch: "GOTA",
      note: "Gota Branch Admin",
      active: true,
      addedByUid: MAIN_ADMIN_UID,
      addedByName: "Academy Owner",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Co-Admin can read their own grant doc, NOT list or manage adminAccounts
  await assertSucceeds(coAdminGoogle.collection("adminAccounts").doc(CO_ADMIN_DOC_ID).get());
  await assertFails(coAdminGoogle.collection("adminAccounts").get());
  await assertFails(
    coAdminGoogle.collection("adminAccounts").doc("another_gmail_com").set({
      email: "another@gmail.com",
      displayName: "Unauthorized Admin",
      branch: "ALL",
      active: true,
      addedByUid: CO_ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertFails(coAdminGoogle.collection("adminAccounts").doc(CO_ADMIN_DOC_ID).delete());

  // Active verified Google Co-Admin gets full Admin access (feePayments, examUpdates, students)
  await assertSucceeds(coAdminGoogle.collection("feePayments").get());
  await assertSucceeds(
    coAdminGoogle.collection("feePayments").doc("pay_coadmin").set({
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      batchId: "class_10_cbse",
      amountInr: 5000,
      paymentMode: "CASH",
      installmentLabel: "Installment 3",
      receiptNumber: "AA-778899",
      recordedByUid: CO_ADMIN_UID,
      paidAt: pastTime(),
    })
  );
  await assertSucceeds(
    coAdminGoogle.collection("examUpdates").doc("upd_coadmin").set({
      title: "Gota Test Notice",
      message: "Physics test on Saturday.",
      category: "EXAM_SCHEDULE",
      targetBoard: "CBSE",
      targetGrade: 10,
      targetStream: "FOUNDATION",
      authorUid: CO_ADMIN_UID,
      authorName: "Rakesh Patel",
      important: true,
      createdAt: pastTime(),
    })
  );

  // Password-provider spoof with identical email is DENIED
  await assertFails(coAdminPasswordSpoof.collection("feePayments").get());
  await assertFails(coAdminPasswordSpoof.collection("adminAccounts").doc(CO_ADMIN_DOC_ID).get());

  // Owner revokes Co-Admin (active: false) -> Co-Admin loses Admin access immediately
  await assertSucceeds(
    owner.collection("adminAccounts").doc(CO_ADMIN_DOC_ID).update({
      active: false,
      updatedAt: pastTime(200),
    })
  );
  await assertFails(coAdminGoogle.collection("feePayments").get());
  await assertFails(coAdminGoogle.collection("students").doc(STUDENT_A_UID).delete());

  // Owner deletes Co-Admin account
  await assertSucceeds(owner.collection("adminAccounts").doc(CO_ADMIN_DOC_ID).delete());
});

test("Username/password academy accounts can hold Co-Admin perms only when explicitly granted", async () => {
  await seedTeacherAndStudents();
  const STAFF_UID = "staff_desk_1";
  const STAFF_EMAIL = "desk_staff@users.anadkatacademy.app";
  const STAFF_DOC_ID = "desk_staff_users_anadkatacademy_app";

  const owner = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const staffPasswordUser = testEnv.authenticatedContext(STAFF_UID, {
    email: STAFF_EMAIL,
    email_verified: false,
    firebase: { sign_in_provider: "password" },
  }).firestore();

  const randomUsernameUser = testEnv.authenticatedContext("random_user_1", {
    email: "random_student@users.anadkatacademy.app",
    email_verified: false,
    firebase: { sign_in_provider: "password" },
  }).firestore();

  const googleSpoofDomain = testEnv.authenticatedContext("spoof_domain_google", {
    email: STAFF_EMAIL,
    email_verified: false,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // Before Owner grants access -> feePayments denied, cannot read another user's grant doc, own grant doc check returns non-existent
  await assertFails(staffPasswordUser.collection("feePayments").get());
  await assertFails(staffPasswordUser.collection("adminAccounts").doc("someone_else_users_anadkatacademy_app").get());
  const preGrantSnap = await assertSucceeds(staffPasswordUser.collection("adminAccounts").doc(STAFF_DOC_ID).get());
  if (preGrantSnap.exists) {
    throw new Error("Expected pre-grant adminAccounts doc not to exist");
  }

  // Owner grants Co-Admin to username/password account
  await assertSucceeds(
    owner.collection("adminAccounts").doc(STAFF_DOC_ID).set({
      email: STAFF_EMAIL,
      displayName: "Reception Desk",
      branch: "GGC",
      note: "Username/password admin",
      active: true,
      addedByUid: MAIN_ADMIN_UID,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Granted username/password account can read own grant doc and perform Co-Admin ops
  await assertSucceeds(staffPasswordUser.collection("adminAccounts").doc(STAFF_DOC_ID).get());
  await assertSucceeds(staffPasswordUser.collection("feePayments").get());
  await assertSucceeds(staffPasswordUser.collection("students").get());

  // Cannot list/manage adminAccounts (Primary Owner only)
  await assertFails(staffPasswordUser.collection("adminAccounts").get());
  await assertFails(staffPasswordUser.collection("adminAccounts").doc(STAFF_DOC_ID).delete());

  // Other username/password user and unverified non-password user are denied
  await assertFails(randomUsernameUser.collection("feePayments").get());
  await assertFails(googleSpoofDomain.collection("feePayments").get());

  // Owner revokes -> immediately loses access
  await assertSucceeds(
    owner.collection("adminAccounts").doc(STAFF_DOC_ID).update({
      active: false,
      updatedAt: pastTime(200),
    })
  );
  await assertFails(staffPasswordUser.collection("feePayments").get());
});

test("Faculty directory and student-to-teacher doubts with PDF chunks enforce zero-trust rules", async () => {
  await seedTeacherAndStudents();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentB = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const unauth = testEnv.unauthenticatedContext().firestore();

  // Unauthenticated cannot read directory or doubts
  await assertFails(unauth.collection("facultyDirectory").get());
  await assertFails(unauth.collection("teacherDoubts").get());

  // Student cannot write to facultyDirectory
  await assertFails(
    studentA.collection("facultyDirectory").doc(STUDENT_A_UID).set({
      uid: STUDENT_A_UID,
      displayName: "Fake Teacher",
      subjects: "Physics",
      branch: "GGC",
      active: true,
      updatedAt: pastTime(),
    })
  );

  // Approved teacher publishes own PII-free facultyDirectory entry with multiple branches
  await assertSucceeds(
    teacher.collection("facultyDirectory").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      displayName: "Mit Sir",
      subjects: "Mathematics, Physics",
      branch: "GGC",
      branches: ["GGC", "GOTA"],
      active: true,
      updatedAt: pastTime(),
    })
  );

  // Reject empty or invalid branch list in facultyDirectory
  await assertFails(
    teacher.collection("facultyDirectory").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      displayName: "Mit Sir",
      subjects: "Mathematics, Physics",
      branch: "GGC",
      branches: [],
      active: true,
      updatedAt: pastTime(),
    })
  );
  await assertFails(
    teacher.collection("facultyDirectory").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      displayName: "Mit Sir",
      subjects: "Mathematics, Physics",
      branch: "GGC",
      branches: ["GGC", "INVALID_BRANCH"],
      active: true,
      updatedAt: pastTime(),
    })
  );

  // Approved teacher can update own user profile with multiple branches
  await assertSucceeds(
    teacher.collection("users").doc(TEACHER_UID).update({
      branch: "GOTA",
      branches: ["GOTA", "NEW_RANIP"],
      updatedAt: pastTime(),
    })
  );
  await assertFails(
    teacher.collection("users").doc(TEACHER_UID).update({
      branches: [],
      updatedAt: pastTime(),
    })
  );
  await assertFails(
    studentA.collection("users").doc(STUDENT_A_UID).update({
      branches: ["GGC", "GOTA"],
      updatedAt: pastTime(),
    })
  );

  // Student cannot inject email/phone PII into facultyDirectory even if teacher
  await assertFails(
    teacher.collection("facultyDirectory").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      displayName: "Mit Sir",
      subjects: "Mathematics",
      branch: "GGC",
      active: true,
      email: "mit@anadkat.edu",
      updatedAt: pastTime(),
    })
  );

  // Students can read facultyDirectory
  await assertSucceeds(studentA.collection("facultyDirectory").get());
  await assertSucceeds(studentB.collection("facultyDirectory").doc(TEACHER_UID).get());

  // Student A cannot spoof another owner or create doubt pre-marked SOLVED
  await assertFails(
    studentA.collection("teacherDoubts").doc("doubt_spoof").set({
      studentOwnerUid: STUDENT_B_UID,
      studentName: "Aarav Patel",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      subject: "Mathematics",
      teacherUid: TEACHER_UID,
      teacherName: "Mit Sir",
      message: "Help me with this sum",
      attachmentSizeBytes: 0,
      attachmentChunkCount: 0,
      status: "PENDING",
      solutionSizeBytes: 0,
      solutionChunkCount: 0,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertFails(
    studentA.collection("teacherDoubts").doc("doubt_solved").set({
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      subject: "Mathematics",
      teacherUid: TEACHER_UID,
      teacherName: "Mit Sir",
      message: "Help me",
      attachmentSizeBytes: 0,
      attachmentChunkCount: 0,
      status: "SOLVED",
      solutionSizeBytes: 0,
      solutionChunkCount: 0,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );

  // Student A submits valid doubt with question PDF chunk
  await assertSucceeds(
    studentA.collection("teacherDoubts").doc("doubt_math_1").set({
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      subject: "Mathematics",
      teacherUid: TEACHER_UID,
      teacherName: "Mit Sir",
      message: "Please explain step 3 of quadratic derivation.",
      attachmentName: "quadratic_page.pdf",
      attachmentMimeType: "application/pdf",
      attachmentSizeBytes: 24500,
      attachmentChunkCount: 1,
      status: "PENDING",
      solutionSizeBytes: 0,
      solutionChunkCount: 0,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    studentA.collection("teacherDoubts").doc("doubt_math_1").collection("questionChunks").doc("chunk_0").set({
      index: 0,
      data: "JVBERi0xLjQK",
      ownerUid: STUDENT_A_UID,
      createdAt: pastTime(),
    })
  );

  // Cross-student isolation: Student B cannot read Student A's doubt or question chunk
  await assertFails(studentB.collection("teacherDoubts").doc("doubt_math_1").get());
  await assertFails(
    studentB.collection("teacherDoubts").doc("doubt_math_1").collection("questionChunks").doc("chunk_0").get()
  );

  // Student A cannot mark own doubt SOLVED or upload solutionChunks
  await assertFails(
    studentA.collection("teacherDoubts").doc("doubt_math_1").update({
      status: "SOLVED",
      solutionNote: "Self solved",
      updatedAt: pastTime(200),
    })
  );
  await assertFails(
    studentA.collection("teacherDoubts").doc("doubt_math_1").collection("solutionChunks").doc("chunk_0").set({
      index: 0,
      data: "ZmFrZQ==",
      ownerUid: STUDENT_A_UID,
      createdAt: pastTime(),
    })
  );

  // Teacher reads all doubts and questionChunks
  await assertSucceeds(teacher.collection("teacherDoubts").get());
  await assertSucceeds(
    teacher.collection("teacherDoubts").doc("doubt_math_1").collection("questionChunks").get()
  );

  // Teacher cannot mutate immutable student message or subject while solving
  await assertFails(
    teacher.collection("teacherDoubts").doc("doubt_math_1").update({
      subject: "Biology",
      status: "SOLVED",
      updatedAt: pastTime(200),
    })
  );

  // Teacher uploads Solution PDF chunk and marks doubt SOLVED
  await assertSucceeds(
    teacher.collection("teacherDoubts").doc("doubt_math_1").collection("solutionChunks").doc("chunk_0").set({
      index: 0,
      data: "JVBERi0xLjQK",
      ownerUid: TEACHER_UID,
      createdAt: pastTime(),
    })
  );
  await assertSucceeds(
    teacher.collection("teacherDoubts").doc("doubt_math_1").update({
      status: "SOLVED",
      solutionNote: "Use completing the square after dividing by a.",
      solutionFileName: "Mathematics_Solution_Aarav.pdf",
      solutionMimeType: "application/pdf",
      solutionSizeBytes: 18200,
      solutionChunkCount: 1,
      solvedByUid: TEACHER_UID,
      solvedByName: "Mit Sir",
      solvedAt: pastTime(150),
      updatedAt: pastTime(150),
    })
  );

  // Student A can read own solutionChunks, Student B cannot
  await assertSucceeds(
    studentA.collection("teacherDoubts").doc("doubt_math_1").collection("solutionChunks").get()
  );
  await assertFails(
    studentB.collection("teacherDoubts").doc("doubt_math_1").collection("solutionChunks").get()
  );

  // Student A CANNOT delete a SOLVED doubt, but CAN withdraw a PENDING doubt
  await assertFails(studentA.collection("teacherDoubts").doc("doubt_math_1").delete());
  await assertSucceeds(
    studentA.collection("teacherDoubts").doc("doubt_withdraw").set({
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      subject: "Physics",
      teacherUid: "ANY",
      teacherName: "Any Available Teacher",
      message: "Temp doubt",
      attachmentSizeBytes: 0,
      attachmentChunkCount: 0,
      status: "PENDING",
      solutionSizeBytes: 0,
      solutionChunkCount: 0,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(studentA.collection("teacherDoubts").doc("doubt_withdraw").delete());

  // Follow-up replies: Student A can reopen own SOLVED doubt with followUpMessage + followUpAt
  await assertSucceeds(
    studentA.collection("teacherDoubts").doc("doubt_math_1").update({
      followUpMessage: "Still confused on how the middle term splits here.",
      followUpAt: pastTime(100),
      status: "PENDING",
      updatedAt: pastTime(100),
    })
  );

  // Student A cannot alter solutionNote or self-mark SOLVED during follow-up
  await assertFails(
    studentA.collection("teacherDoubts").doc("doubt_math_1").update({
      followUpMessage: "Trying to overwrite solution",
      followUpAt: pastTime(90),
      solutionNote: "Tampered",
      status: "PENDING",
      updatedAt: pastTime(90),
    })
  );
  await assertFails(
    studentA.collection("teacherDoubts").doc("doubt_math_1").update({
      followUpMessage: "Trying to self-solve",
      followUpAt: pastTime(90),
      status: "SOLVED",
      updatedAt: pastTime(90),
    })
  );

  // Student B cannot post a follow-up on Student A's doubt
  await assertFails(
    studentB.collection("teacherDoubts").doc("doubt_math_1").update({
      followUpMessage: "Unauthorized follow-up",
      followUpAt: pastTime(90),
      status: "PENDING",
      updatedAt: pastTime(90),
    })
  );

  // Teacher can re-solve the reopened doubt cleanly
  await assertSucceeds(
    teacher.collection("teacherDoubts").doc("doubt_math_1").update({
      status: "SOLVED",
      solutionNote: "Divide by a first, then add (b/2a)^2 on both sides.",
      solvedByUid: TEACHER_UID,
      solvedByName: "Mit Sir",
      solvedAt: pastTime(60),
      updatedAt: pastTime(60),
    })
  );
});

test("Lecture quizzes: teachers manage quizzes, students read only, students get single locked attempt with anti-cheat auto-submit", async () => {
  await seedTeacherAndStudents();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentB = testEnv.authenticatedContext(STUDENT_B_UID).firestore();
  const futureDeadline = new Date(Date.now() + 3 * 60 * 60 * 1000);
  const questionsJson = JSON.stringify([
    {
      id: "q1",
      text: "What is the derivative of x^2?",
      marks: 2,
      options: ["x", "2x", "x^2", "2"],
      correctIndex: 1,
    },
    {
      id: "q2",
      text: "What is 15% of 200?",
      marks: 3,
      options: ["15", "20", "30", "35"],
      correctIndex: 2,
    },
  ]);

  // Student cannot create a lecture quiz
  await assertFails(
    studentA.collection("lectureQuizzes").doc("quiz_math_1").set({
      title: "Fake Quiz",
      subject: "Maths",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "ALL",
      durationMinutes: 10,
      availableUntil: futureDeadline,
      totalMarks: 5,
      questionsJson,
      questionCount: 2,
      status: "ACTIVE",
      authorUid: STUDENT_A_UID,
      authorName: "Aarav Patel",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );

  // Teacher creates lecture quiz with future deadline
  await assertSucceeds(
    teacher.collection("lectureQuizzes").doc("quiz_math_1").set({
      title: "Quadratics Exit Check",
      subject: "Maths",
      instructions: "Complete before 10:00 PM. Do not leave the app.",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "ALL",
      durationMinutes: 10,
      availableUntil: futureDeadline,
      totalMarks: 5,
      questionsJson,
      questionCount: 2,
      status: "ACTIVE",
      authorUid: TEACHER_UID,
      authorName: "Mit Sir",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );

  // Student can read active quiz
  await assertSucceeds(studentA.collection("lectureQuizzes").doc("quiz_math_1").get());

  // Student cannot close or edit teacher quiz
  await assertFails(
    studentA.collection("lectureQuizzes").doc("quiz_math_1").update({
      status: "CLOSED",
      updatedAt: pastTime(50),
    })
  );

  const attemptIdA = `quiz_math_1_${STUDENT_A_UID}`;
  const attemptDeadline = new Date(Date.now() + 10 * 60 * 1000);

  // Wrong attempt doc ID (bypassing single-attempt lock) is denied
  await assertFails(
    studentA.collection("quizAttempts").doc("quiz_math_1_custom_bypass").set({
      quizId: "quiz_math_1",
      quizTitle: "Quadratics Exit Check",
      subject: "Maths",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "ALL",
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      status: "IN_PROGRESS",
      answersJson: "{}",
      score: 0,
      maxMarks: 5,
      percentage: 0,
      gradeLabel: "In Progress",
      submitReason: "IN_PROGRESS",
      leftAppDetected: false,
      startedAt: pastTime(100),
      deadlineAt: attemptDeadline,
      updatedAt: pastTime(100),
    })
  );

  // Student A starts deterministic attempt
  await assertSucceeds(
    studentA.collection("quizAttempts").doc(attemptIdA).set({
      quizId: "quiz_math_1",
      quizTitle: "Quadratics Exit Check",
      subject: "Maths",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "ALL",
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav Patel",
      rollNumber: "10A-01",
      status: "IN_PROGRESS",
      answersJson: "{}",
      score: 0,
      maxMarks: 5,
      percentage: 0,
      gradeLabel: "In Progress",
      submitReason: "IN_PROGRESS",
      leftAppDetected: false,
      startedAt: pastTime(100),
      deadlineAt: attemptDeadline,
      updatedAt: pastTime(100),
    })
  );

  // Student B cannot read Student A's attempt
  await assertFails(studentB.collection("quizAttempts").doc(attemptIdA).get());

  // Student A auto-submits due to LEFT_APP anti-cheat trigger
  await assertSucceeds(
    studentA.collection("quizAttempts").doc(attemptIdA).update({
      answersJson: JSON.stringify({ q1: 1 }),
      score: 2,
      percentage: 40,
      gradeLabel: "Needs Focus",
      status: "SUBMITTED",
      submitReason: "LEFT_APP",
      leftAppDetected: true,
      submittedAt: pastTime(50),
      updatedAt: pastTime(50),
    })
  );

  // Student A CANNOT reopen or alter a SUBMITTED attempt
  await assertFails(
    studentA.collection("quizAttempts").doc(attemptIdA).update({
      answersJson: JSON.stringify({ q1: 1, q2: 2 }),
      score: 5,
      percentage: 100,
      gradeLabel: "A+",
      status: "SUBMITTED",
      submitReason: "MANUAL",
      leftAppDetected: false,
      updatedAt: pastTime(20),
    })
  );
  await assertFails(
    studentA.collection("quizAttempts").doc(attemptIdA).update({
      status: "IN_PROGRESS",
      submitReason: "IN_PROGRESS",
      updatedAt: pastTime(20),
    })
  );

  // Teacher can inspect and reset attempt if needed
  await assertSucceeds(teacher.collection("quizAttempts").doc(attemptIdA).get());
  await assertSucceeds(teacher.collection("quizAttempts").doc(attemptIdA).delete());
});

test("Academy expansion modules enforce role-based access for papers, online tests, inbox, leave, timetable, popups, and usage logs", async () => {
  await seedTeacherAndStudents();
  const mainAdmin = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const studentA = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const studentB = testEnv.authenticatedContext(STUDENT_B_UID).firestore();

  // 1. Uniform practice deadline rule: Admin writes, signed-in reads
  await assertFails(
    teacher.collection("academyConfig").doc("practiceRule").set({
      mode: "RELATIVE_HOURS",
      deadlineHours: 24,
      updatedByUid: TEACHER_UID,
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(
    mainAdmin.collection("academyConfig").doc("practiceRule").set({
      mode: "RELATIVE_HOURS",
      deadlineHours: 48,
      note: "Uniform 48h rule",
      updatedByUid: MAIN_ADMIN_UID,
      updatedByName: "Main Admin",
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(studentA.collection("academyConfig").doc("practiceRule").get());

  // 2. Checked Papers & AI Practice Loop
  await assertSucceeds(
    teacher.collection("checkedPapers").doc("paper_1").set({
      testTitle: "Unit Test 1",
      subject: "Mathematics",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav",
      marksObtained: 18,
      maxMarks: 25,
      percentage: 72,
      gradeLabel: "B+",
      questionsJson: "[]",
      practiceQuestionsJson: "[]",
      practiceCount: 3,
      practiceStatus: "PENDING",
      publishedByUid: TEACHER_UID,
      publishedByName: "Mit Sir",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(studentA.collection("checkedPapers").doc("paper_1").get());
  await assertFails(studentB.collection("checkedPapers").doc("paper_1").get());
  // Student A cannot tamper with marks
  await assertFails(
    studentA.collection("checkedPapers").doc("paper_1").update({
      marksObtained: 25,
      updatedAt: pastTime(50),
    })
  );
  // Student A can update practice PDF verification fields
  await assertSucceeds(
    studentA.collection("checkedPapers").doc("paper_1").update({
      practicePdfName: "solved.pdf",
      practicePdfSizeBytes: 12000,
      practicePdfChunkCount: 1,
      practiceStatus: "COMPLETED",
      aiVerificationSummary: "All 3 practice questions solved correctly.",
      aiVerifiedAt: pastTime(40),
      updatedAt: pastTime(40),
    })
  );

  // 3. Online Home Tests
  const futureDue = new Date(Date.now() + 86_400_000);
  await assertSucceeds(
    teacher.collection("onlineTests").doc("ot_1").set({
      title: "Home Algebra Test",
      subject: "Mathematics",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "ALL",
      durationMinutes: 45,
      dueAt: futureDue,
      totalMarks: 20,
      questionsJson: "[]",
      questionCount: 5,
      status: "ACTIVE",
      authorUid: TEACHER_UID,
      authorName: "Mit Sir",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(studentA.collection("onlineTests").doc("ot_1").get());
  await assertSucceeds(
    studentA.collection("onlineTestSubmissions").doc(`ot_1_${STUDENT_A_UID}`).set({
      testId: "ot_1",
      testTitle: "Home Algebra Test",
      subject: "Mathematics",
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav",
      answersJson: "{}",
      autoScore: 10,
      totalScore: 10,
      maxMarks: 20,
      percentage: 50,
      status: "SUBMITTED",
      submittedAt: pastTime(50),
      updatedAt: pastTime(50),
    })
  );
  await assertFails(studentB.collection("onlineTestSubmissions").doc(`ot_1_${STUDENT_A_UID}`).get());

  // 4. Admin Inbox: students can only post allowed automated alert types, cannot list
  await assertSucceeds(
    studentA.collection("adminInbox").doc("inbox_done_1").set({
      type: "PRACTICE_COMPLETED",
      severity: "INFO",
      title: "Practice Verified",
      message: "Student A completed all practice questions.",
      resolved: false,
      createdByUid: STUDENT_A_UID,
      createdAt: pastTime(40),
      updatedAt: pastTime(40),
    })
  );
  await assertFails(studentA.collection("adminInbox").get());
  await assertSucceeds(teacher.collection("adminInbox").doc("inbox_done_1").update({
    resolved: true,
    resolvedByName: "Mit Sir",
    updatedAt: pastTime(30),
  }));

  // 5. Role-split Leave Management: students only STUDENT_ADVANCE + PENDING, cannot approve
  await assertFails(
    studentA.collection("leaveRequests").doc("lv_bad").set({
      applicantUid: STUDENT_A_UID,
      applicantName: "Aarav",
      category: "CASUAL",
      startDate: "2026-12-28",
      endDate: "2026-12-29",
      reason: "Family trip",
      status: "PENDING",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(
    studentA.collection("leaveRequests").doc("lv_ok").set({
      applicantUid: STUDENT_A_UID,
      applicantName: "Aarav",
      category: "STUDENT_ADVANCE",
      startDate: "2026-12-28",
      endDate: "2026-12-29",
      reason: "Family trip",
      status: "PENDING",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
  await assertFails(
    studentA.collection("leaveRequests").doc("lv_ok").update({
      status: "APPROVED",
      updatedAt: pastTime(50),
    })
  );
  await assertSucceeds(
    teacher.collection("leaveRequests").doc("lv_ok").update({
      status: "APPROVED",
      reviewerNote: "Enjoy safely",
      reviewedByUid: TEACHER_UID,
      reviewedByName: "Mit Sir",
      updatedAt: pastTime(50),
    })
  );

  // 6. Timetable: Admin write only, students/teachers read-only
  await assertFails(
    teacher.collection("timetableSlots").doc("tt_1").set({
      day: "MON",
      subject: "Physics",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(
    mainAdmin.collection("timetableSlots").doc("tt_1").set({
      day: "MON",
      subject: "Physics",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      branch: "GGC",
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(studentA.collection("timetableSlots").doc("tt_1").get());

  // 7. Popups: Admin write only, everyone reads
  await assertFails(
    teacher.collection("academyPopups").doc("pop_1").set({
      kind: "EVENT",
      audience: "ALL",
      frequency: "ONCE_PER_USER",
      title: "Science Fair",
      message: "Join us this Saturday!",
      active: true,
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(
    mainAdmin.collection("academyPopups").doc("pop_1").set({
      kind: "EVENT",
      audience: "ALL",
      frequency: "ONCE_PER_USER",
      title: "Science Fair",
      message: "Join us this Saturday!",
      active: true,
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    })
  );
  await assertSucceeds(studentA.collection("academyPopups").doc("pop_1").get());

  // 8. Usage Logs: signed-in create own log, Admin read only
  await assertSucceeds(
    studentA.collection("usageLogs").doc("log_1").set({
      userUid: STUDENT_A_UID,
      featureKey: "HOME",
      createdAt: pastTime(100),
    })
  );
  await assertFails(studentA.collection("usageLogs").get());
  await assertFails(teacher.collection("usageLogs").get());
  await assertSucceeds(mainAdmin.collection("usageLogs").get());
});

test("Parent Portal read-only isolation, admin linking, link requests, and absent alert metadata", async () => {
  await seedTeacherAndStudents();
  const PARENT_UID = "parent_aarav_uid";
  const parent = testEnv.authenticatedContext(PARENT_UID, {
    email: "parent.aarav@example.com",
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();
  const teacher = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const mainAdmin = testEnv.authenticatedContext(MAIN_ADMIN_UID, {
    email: MAIN_ADMIN_EMAIL,
    email_verified: true,
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  // 1. Parent self-signup cannot pre-link to a student
  await assertFails(
    parent.collection("users").doc(PARENT_UID).set({
      uid: PARENT_UID,
      role: "PARENT",
      roleStatus: "APPROVED",
      displayName: "Rajesh Patel",
      email: "parent.aarav@example.com",
      parentPhone: "9876543210",
      branch: "GGC",
      linkedStudentIds: [STUDENT_A_UID],
      linkedStudentOwnerUids: [STUDENT_A_UID],
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(200),
      updatedAt: pastTime(200),
    })
  );

  // Valid parent signup with empty linked arrays
  await assertSucceeds(
    parent.collection("users").doc(PARENT_UID).set({
      uid: PARENT_UID,
      role: "PARENT",
      roleStatus: "APPROVED",
      displayName: "Rajesh Patel",
      email: "parent.aarav@example.com",
      parentPhone: "9876543210",
      branch: "GGC",
      childHint: "Aarav Patel",
      linkedStudentIds: [],
      linkedStudentOwnerUids: [],
      profileComplete: true,
      alertsEnabled: true,
      createdAt: pastTime(200),
      updatedAt: pastTime(200),
    })
  );

  // 2. Unlinked parent cannot read Student A or Student B
  await assertFails(parent.collection("students").doc(STUDENT_A_UID).get());
  await assertFails(parent.collection("students").doc(STUDENT_B_UID).get());

  // 3. Parent can send a PARENT_LINK_REQUEST to Admin Inbox
  await assertSucceeds(
    parent.collection("adminInbox").doc("parent_req_1").set({
      type: "PARENT_LINK_REQUEST",
      severity: "INFO",
      title: "Parent Link Request: Rajesh Patel",
      message: "Please link me to Aarav Patel.",
      branch: "GGC",
      referenceId: PARENT_UID,
      resolved: false,
      createdByUid: PARENT_UID,
      createdAt: pastTime(150),
      updatedAt: pastTime(150),
    })
  );

  // Seed academic records for Student A and Student B
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("attendance").doc("att_a_1").set({
      batchId: "batch_1",
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav",
      date: "2026-12-20",
      status: "ABSENT",
      subject: "Maths",
      markedByUid: TEACHER_UID,
      updatedAt: pastTime(100),
    });
    await db.collection("attendance").doc("att_b_1").set({
      batchId: "batch_1",
      studentId: STUDENT_B_UID,
      studentOwnerUid: STUDENT_B_UID,
      studentName: "Bina",
      date: "2026-12-20",
      status: "PRESENT",
      subject: "Maths",
      markedByUid: TEACHER_UID,
      updatedAt: pastTime(100),
    });
    await db.collection("feePayments").doc("pay_a_1").set({
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav",
      amountInr: 15000,
      paymentMode: "UPI",
      installmentLabel: "Term 1",
      receiptNumber: "RCPT-101",
      recordedByUid: MAIN_ADMIN_UID,
      paidAt: pastTime(100),
    });
    await db.collection("testResults").doc("res_a_1").set({
      testTitle: "Unit 1",
      subject: "Maths",
      board: "CBSE",
      grade: 10,
      stream: "FOUNDATION",
      studentId: STUDENT_A_UID,
      studentOwnerUid: STUDENT_A_UID,
      studentName: "Aarav",
      marksObtained: 42,
      maxMarks: 50,
      percentage: 84,
      gradeLabel: "A",
      examDate: "2026-12-18",
      publishedByUid: TEACHER_UID,
      createdAt: pastTime(100),
      updatedAt: pastTime(100),
    });
  });

  // 4. Parent CANNOT self-update linkedStudentOwnerUids
  await assertFails(
    parent.collection("users").doc(PARENT_UID).update({
      linkedStudentIds: [STUDENT_A_UID],
      linkedStudentOwnerUids: [STUDENT_A_UID],
      updatedAt: pastTime(90),
    })
  );

  // 5. Main Admin links Parent to Student A atomically
  await assertSucceeds(
    mainAdmin.collection("students").doc(STUDENT_A_UID).update({
      parentOwnerUid: PARENT_UID,
      parentEmail: "parent.aarav@example.com",
      updatedAt: pastTime(80),
    })
  );
  await assertSucceeds(
    mainAdmin.collection("users").doc(PARENT_UID).update({
      linkedStudentIds: [STUDENT_A_UID],
      linkedStudentOwnerUids: [STUDENT_A_UID],
      updatedAt: pastTime(80),
    })
  );

  // 6. Linked parent CAN read Student A's profile, attendance, fees, test results
  await assertSucceeds(parent.collection("students").where("parentOwnerUid", "==", PARENT_UID).get());
  await assertSucceeds(parent.collection("attendance").where("studentOwnerUid", "==", STUDENT_A_UID).get());
  await assertSucceeds(parent.collection("feePayments").where("studentOwnerUid", "==", STUDENT_A_UID).get());
  await assertSucceeds(parent.collection("testResults").where("studentOwnerUid", "==", STUDENT_A_UID).get());

  // 7. Linked parent CANNOT read Student B's records or modify Student A's records
  await assertFails(parent.collection("students").doc(STUDENT_B_UID).get());
  await assertFails(parent.collection("attendance").where("studentOwnerUid", "==", STUDENT_B_UID).get());
  await assertFails(
    parent.collection("attendance").doc("att_a_1").update({ status: "PRESENT", updatedAt: pastTime(70) })
  );
  await assertFails(
    parent.collection("students").doc(STUDENT_A_UID).update({ paidFee: 99999, updatedAt: pastTime(70) })
  );

  // 8. Teacher creates ATTENDANCE_ALERT with parent UID & gateway-ready metadata
  await assertSucceeds(
    teacher.collection("pushNotifications").doc("alert_absent_1").set({
      type: "ATTENDANCE_ALERT",
      title: "Attendance Alert: Absent",
      message: "Aarav was marked Absent for Maths on 20 Dec 2026.",
      targetScope: "STUDENT",
      targetStudentOwnerUid: STUDENT_A_UID,
      targetStudentId: STUDENT_A_UID,
      targetParentUid: PARENT_UID,
      parentPhone: "9876543210",
      dispatchChannel: "IN_APP_AND_GATEWAY_READY",
      gatewayStatus: "GATEWAY_NOT_CONFIGURED",
      targetBranch: "GGC",
      targetBoard: "CBSE",
      targetGrade: 10,
      senderUid: TEACHER_UID,
      senderName: "MIT Sir's Faculty",
      status: "QUEUED",
      createdAt: pastTime(60),
    })
  );

  // Parent can read their targeted absent alert
  await assertSucceeds(
    parent.collection("pushNotifications").where("targetParentUid", "==", PARENT_UID).get()
  );

  // 9. Parent can submit a STUDENT_ADVANCE leave request & Admin can post PARENTS popup
  await assertSucceeds(
    parent.collection("leaveRequests").doc("leave_parent_1").set({
      applicantUid: PARENT_UID,
      applicantName: "Aarav (via Rajesh Patel)",
      applicantRole: "PARENT",
      branch: "GGC",
      category: "STUDENT_ADVANCE",
      startDate: "2026-12-28",
      endDate: "2026-12-29",
      reason: "Family wedding",
      status: "PENDING",
      createdAt: pastTime(50),
      updatedAt: pastTime(50),
    })
  );
  await assertSucceeds(
    mainAdmin.collection("academyPopups").doc("pop_parents_1").set({
      kind: "ANNOUNCEMENT",
      audience: "PARENTS",
      frequency: "ONCE_PER_USER",
      title: "PTM Schedule",
      message: "Parent-Teacher Meeting this Sunday.",
      active: true,
      createdAt: pastTime(40),
      updatedAt: pastTime(40),
    })
  );
});




