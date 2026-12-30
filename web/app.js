// MIT Sir's Anadkat Academy — Dual-Mode iOS Mobile Web App & Desktop Computer Admin Panel
// Shares the exact named Firestore database, Auth rules, Razorpay bridge, Drive 5 TB bridge,
// and Obsidian & Electric Signal design system with the Android app.
import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.1/firebase-app.js";
import {
  getAuth, onAuthStateChanged, signInWithEmailAndPassword,
  createUserWithEmailAndPassword, GoogleAuthProvider, signInWithPopup,
  signInWithRedirect, getRedirectResult, signOut, updateProfile
} from "https://www.gstatic.com/firebasejs/11.6.1/firebase-auth.js";
import {
  getFirestore, doc, getDoc, setDoc, addDoc, updateDoc, deleteDoc,
  collection, query, where, orderBy, getDocs, onSnapshot, writeBatch,
  runTransaction, serverTimestamp, Timestamp, arrayUnion, arrayRemove
} from "https://www.gstatic.com/firebasejs/11.6.1/firebase-firestore.js";
import { getFunctions, httpsCallable } from "https://www.gstatic.com/firebasejs/11.6.1/firebase-functions.js";

import { FIREBASE_CONFIG, FIRESTORE_DATABASE_ID, isFirebaseConfigured } from "./firebase-config.js";
import {
  MAIN_ADMIN_EMAIL, isPrimaryAdminEmail, isHiddenDevAdminEmail, BRANCHES, BOARDS, streamsForGrade,
  esc, branchLabel, profileBranches, branchesLabel, streamLabel, displayStreamFor, seniorStreamOrNull, batchDisplayLabel,
  normalizeUsername, isValidUsername, usernameToAuthEmail, isAcademyUsernameEmail, emailToAdminDocId,
  todayIso, formatInr, formatDisplayDate, computeFeeStatus, computeGradeLabel,
  attendancePercent, sanitizeId, encodeFileToChunks, openBase64Chunks,
  buildTextSolutionPdf, downloadCsv, parseCsvLine, printReportHtml,
  printFeeReceiptHtml, printQuestionPaperHtml, browserNotify,
  generateBridgeSecret, isValidAppsScriptUrl, postToBridge,
  extractDriveFileId, uploadVideoToDriveBridge, loadRazorpayCheckoutScript, tsMillis,
  generateInviteCode6, installmentStatusInfo, buildPdfChunksFromImages
} from "./data.js?v=28";
import { renderStudentView, studentDockItems } from "./student-ui.js?v=24";
import { renderTeacherView, teacherDockItems } from "./teacher-ui.js?v=28";
import { renderParentView, parentDockItems } from "./parent-ui.js?v=24";
import {
  renderActivePopupOverlay, todayDayId, safeParseJsonArray, formatRemainingSeconds
} from "./student-features.js";
import {
  renderAboutModal, renderNotifModal, renderRazorpaySettingsModal,
  renderDriveBridgeSettingsModal, renderAiBridgeSettingsModal, renderVideoPlayerModal,
  renderEditStudentProfileModal, renderEditStudentModal,
  renderEditTeacherProfileModal, renderBatchesModal, renderExportModal,
  renderCreateAdminModal, renderUploadSubmissionModal, renderCreateHomeworkModal,
  renderReviewHomeworkModal, renderPublishResultModal, renderEditResultModal,
  renderPostUpdateModal, renderEditUpdateModal, renderRequestTestModal,
  renderAddStudentModal, renderStudentDetailModal, renderFollowUpModal,
  renderSolveDoubtModal, renderAddQuestionModal, renderImportQuestionsCsvModal,
  renderPrintPaperModal, renderAbsentAlertsSummaryModal,
  renderUploadPracticePdfModal, renderMessagingGatewayModal
} from "./modals.js?v=28";
import {
  renderQuizEditorModal, renderQuizResultsModal,
  decodeQuizQuestions, gradeQuizQuestions, quizDeadlineMillis, formatQuizCountdown
} from "./quiz-module.js?v=16";
import { evaluateAtRiskStudents } from "./at-risk-module.js";
import { svgIcon } from "./icons.js";
import {
  AI_CHECKER_HEADER,
  readFilesAsAiPayload,
  readSingleFileForAi,
  generateRedInkAnnotatedSheets,
  printAiCheckedReportHtml
} from "./ai-module.js?v=26";
import {
  renderCreateOnlineTestModal, renderGradeOnlineTestSubmissionsModal,
  renderPublishCheckedPaperModal, renderPracticeRuleModal,
  renderTimetableSlotModal, renderCreatePopupModal,
  renderInboxNoteModal, renderApplyStaffLeaveModal
} from "./admin-features.js";
import {
  renderReceptionQrModal, buildEnquiryUrl, printReceptionQrStandee
} from "./enquiry-admin.js?v=27";
import { generateQrPngDataUrl } from "./qr.js?v=27";

const appEl = document.getElementById("app");
const modalRoot = document.getElementById("modal-root");
const toastRoot = document.getElementById("toast-root");

const state = {
  dark: localStorage.getItem("academy_theme") === "dark",
  authMode: "SIGN_IN",
  authBusy: false,
  authError: "",
  onboardRole: "STUDENT",
  onboardGrade: 10,
  user: null,
  profile: null,
  loadingProfile: false,
  isPrimaryAdmin: false,
  isCoAdmin: false,
  isMainAdmin: false,
  studentTab: "HOME",
  teacherTab: "HOME",
  studySubTab: "HW",
  alertsSubTab: "UPDATES",
  tasksSubTab: "HW",
  showAskTeacher: false,
  doubtSubject: "",
  doubtFilter: "",
  unreadSolutions: 0,
  attBranch: "",
  attBoard: "ALL",
  attDate: todayIso(),
  attBatchId: "",
  attSubject: "",
  attSortMode: "NAME",
  attStreamFilters: {},
  attExpanded: {},
  attMarks: {},
  dirViewMode: "TABLE",
  dirFilterBranch: "ALL",
  dirFilterStatus: "ALL",
  dirBranch: null,
  dirGrade: null,
  dirStream: null,
  dirSearch: "",
  editingBatch: null,
  videoMode: "INSTANT",
  rzpAmount: "",
  rzpNote: "Tuition Fee Installment",
  rzpBusy: false,
  razorpayPublic: null,
  razorpayAdminSecret: "",
  driveBridge: null,
  aiBridge: null,
  onlinePaymentLogs: [],
  questionBank: [],
  qbGrade: "ALL",
  qbSubject: "ALL",
  qbSection: "ALL",
  qbSearch: "",
  paperCartIds: [],
  batches: [],
  student: null,
  students: [],
  attendance: [],
  payments: [],
  homework: [],
  submissions: [],
  results: [],
  updates: [],
  pushAlerts: [],
  testRequests: [],
  teacherRequests: [],
  adminAccounts: [],
  faculty: [],
  doubts: [],
  showLectureQuizzes: false,
  lectureQuizzes: [],
  quizAttempts: [],
  quizDraftQuestions: [{ id: "q1", text: "", marks: 1, options: ["", "", "", ""], correctIndex: 0 }],
  activeQuiz: null,
  activeQuizAttempt: null,
  activeQuizAnswers: {},
  activeQuizIndex: 0,
  quizResultView: null,
  showAtRisk: false,
  atRiskFilter: "AT_RISK",
  atRiskBranch: "ALL",
  atRiskSearch: "",
  atRiskPerfThreshold: 60,
  atRiskAttThreshold: 75,
  parentTab: "HOME",
  parentSubView: null,
  linkedChildren: [],
  selectedChildId: null,
  checkedPapers: [],
  onlineTests: [],
  onlineTestSubmissions: [],
  timetableSlots: [],
  leaveRequests: [],
  academyPopups: [],
  practiceRule: null,
  dismissedPopupIds: new Set(),
  ttDay: todayDayId(),
  activeOnlineTest: null,
  activeOnlineAnswers: {},
  activeOnlineRemainingSec: 0,
  adminInbox: [],
  inboxTypeFilter: "ALL",
  inboxShowResolved: false,
  cpFilter: "ALL",
  ttBranchFilter: "ALL",
  leaveFilter: "ALL",
  usageLogs: [],
  feeInstallments: [],
  parentInviteCodes: [],
  aiCheckerBusy: false,
  aiCheckerError: "",
  aiCheckerReport: null,
  aiCheckerMeta: null,
  aiAnnotatedUrls: [],
  aiCheckerTestTitle: "",
  aiCheckerSubject: "",
  aiCheckerMaxMarks: "25",
  aiCheckerStrictness: "STANDARD",
  aiCheckerBoard: "",
  aiCheckerStudentId: "",
  aiCheckerNotes: "",
  aiDoubtMessages: [],
  aiDoubtBusy: false,
  aiDoubtError: "",
  aiDoubtSubject: "",
  admissionEnquiries: [],
  enqBranchFilter: "ALL",
  enqStatusFilter: "ALL",
  enqSearch: "",
  qrBranch: "GGC",
  modal: null,
  modalPayload: null
};

let auth = null;
let db = null;
let functions = null;
let unsubs = [];
let parentChildUnsubs = [];
let onlineTestTimer = null;
let autoFlagTimer = null;
let autoFlagAttemptedIds = new Set();
let profileUnsub = null;
let doubtsSeeded = false;
let lastDoubtStates = new Map();
let enquiriesSeeded = false;
let seenEnquiryIds = new Set();
let lastRenderedModal = null;

function renderModalIfIdle() {
  const active = document.activeElement;
  const editingModalField =
    state.modal &&
    state.modal === lastRenderedModal &&
    active &&
    modalRoot.contains(active) &&
    /^(INPUT|TEXTAREA|SELECT)$/.test(active.tagName);
  if (editingModalField) return;
  renderModal();
}

function clearParentChildSubs() {
  parentChildUnsubs.forEach((fn) => { try { fn(); } catch (_) {} });
  parentChildUnsubs = [];
}

function clearOnlineTestTimer() {
  if (onlineTestTimer) {
    clearInterval(onlineTestTimer);
    onlineTestTimer = null;
  }
}

function applyTheme() {
  document.documentElement.setAttribute("data-theme", state.dark ? "dark" : "light");
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.setAttribute("content", state.dark ? "#072128" : "#F5F7F7");
}
applyTheme();

function toast(msg, isError = false) {
  const el = document.createElement("div");
  el.className = `toast${isError ? " error" : ""}`;
  el.textContent = msg;
  toastRoot.appendChild(el);
  setTimeout(() => el.remove(), 3800);
}

function clearSubs() {
  unsubs.forEach((fn) => { try { fn(); } catch (_) {} });
  unsubs = [];
  clearParentChildSubs();
  clearOnlineTestTimer();
  if (autoFlagTimer) { clearInterval(autoFlagTimer); autoFlagTimer = null; }
  autoFlagAttemptedIds = new Set();
  doubtsSeeded = false;
  lastDoubtStates = new Map();
}

function isGoogleVerified(u) {
  if (!u || !u.email || !u.emailVerified) return false;
  return (u.providerData || []).some((p) => p.providerId === "google.com");
}

function isEligibleCoAdminUser(u) {
  if (!u || !u.email) return false;
  if (isGoogleVerified(u)) return true;
  const isPasswordProvider = (u.providerData || []).some((p) => p.providerId === "password");
  return isPasswordProvider && isAcademyUsernameEmail(u.email);
}

function renderSetupScreen() {
  appEl.innerHTML = `
    <div class="auth-bg">
      <div class="auth-container setup-box">
        <div class="auth-brand">
          <div class="auth-logo"><img src="./icon-512.png" alt="Anadkat Academy" /></div>
          <span class="mono-label auth-accent">IOS & DESKTOP PWA SETUP</span>
          <h1 style="font-size:26px">Connect Firebase Web App</h1>
          <p class="auth-sub" style="font-size:13.5px">
            This web portal shares the exact live database with the Android app. Add your Web App keys once to go live.
          </p>
        </div>
        <div class="auth-card">
          <strong>Step 1 — Register a Web App</strong>
          <p class="auth-sub">
            Open Firebase Console &rarr; Project <code>gen-lang-client-0151247578</code> &rarr; Project Settings &rarr; Your apps &rarr; click <code>&lt;/&gt;</code> Web.
          </p>
          <strong>Step 2 — Paste keys into config</strong>
          <p class="auth-sub">
            Paste <code>apiKey</code> and <code>appId</code> into <code>web/firebase-config.js</code>.
          </p>
          <strong>Step 3 — Open on iPhone & Computers</strong>
          <p class="auth-sub">
            Host <code>/web/</code> over HTTPS (Firebase Hosting / Netlify / Vercel). On iPhone Safari &rarr; <strong>Share &rarr; Add to Home Screen</strong>. On desktop &rarr; full Admin Control Panel loads automatically!
          </p>
        </div>
      </div>
    </div>`;
}

function renderAuthScreen() {
  const isSignUp = state.authMode === "SIGN_UP";
  appEl.innerHTML = `
    <div class="auth-bg">
      <div class="auth-container">
        <div class="auth-top">
          <span class="mono-label auth-accent">AHMEDABAD • IOS & DESKTOP</span>
          <div class="row">
            <button class="icon-btn" data-act="open-about" title="About academy" aria-label="About academy">${svgIcon("info", 18)}</button>
            <button class="icon-btn" data-act="toggle-theme" title="Toggle theme" aria-label="Toggle theme">${svgIcon(state.dark ? "sun" : "moon", 18)}</button>
          </div>
        </div>
        <div class="auth-brand">
          <div class="auth-logo"><img src="./icon-512.png" alt="Anadkat Academy" /></div>
          <h1 style="font-size:28px">MIT Sir's Anadkat Academy</h1>
          <p class="auth-sub">iOS Student Portal & Desktop Computer Admin Panel</p>
        </div>
        <div class="auth-card">
          <div class="auth-seg">
            <button type="button" class="${!isSignUp ? "active" : ""}" data-act="auth-mode" data-val="SIGN_IN">Sign In</button>
            <button type="button" class="${isSignUp ? "active" : ""}" data-act="auth-mode" data-val="SIGN_UP">Create Account</button>
          </div>
          <form class="col" id="form-auth">
            ${isSignUp ? `<input class="auth-field" name="displayName" placeholder="Full Name" required minlength="2" maxlength="80" />` : ""}
            <input class="auth-field" name="username" autocomplete="username" autocapitalize="none" placeholder="Username (letters, numbers, . _ -)" required />
            <input class="auth-field" name="password" type="password" autocomplete="${isSignUp ? "new-password" : "current-password"}" placeholder="Password (min 6 characters)" required minlength="6" />
            ${state.authError ? `<div class="notice error">${esc(state.authError)}</div>` : ""}
            <button class="auth-btn-volt" type="submit" ${state.authBusy ? "disabled" : ""}>
              ${state.authBusy ? "Please wait…" : isSignUp ? "Create Account" : "Sign In"}
            </button>
          </form>
          <div class="row" style="opacity:.6;font-size:11px;justify-content:center">OR</div>
          <button class="auth-btn-google" type="button" data-act="google-signin" ${state.authBusy ? "disabled" : ""}>
            <span>G</span> Continue with Google
          </button>
          <p class="auth-sub" style="font-size:11.5px;text-align:center">
            Owner Admin & Co-Admins sign in with their verified Google email.
          </p>
        </div>
      </div>
    </div>`;
}

function renderOnboardingScreen() {
  const isTeacher = state.onboardRole === "TEACHER";
  const isParent = state.onboardRole === "PARENT";
  const g = Number(state.onboardGrade) || 10;
  appEl.innerHTML = `
    <div class="auth-bg">
      <div class="auth-container">
        <div class="auth-top">
          <span class="mono-label auth-accent">COMPLETE SETUP</span>
          <button class="icon-btn" data-act="sign-out" title="Sign out" aria-label="Sign out">${svgIcon("logout", 18)}</button>
        </div>
        <div class="auth-brand">
          <h1 style="font-size:25px">Welcome to Anadkat Academy</h1>
          <p class="auth-sub">Select your role to finish connecting your account.</p>
        </div>
        <div class="auth-card">
          <div class="auth-seg">
            <button type="button" class="${!isTeacher && !isParent ? "active" : ""}" data-act="onboard-role" data-val="STUDENT">Student</button>
            <button type="button" class="${isParent ? "active" : ""}" data-act="onboard-role" data-val="PARENT">Parent</button>
            <button type="button" class="${isTeacher ? "active" : ""}" data-act="onboard-role" data-val="TEACHER">Faculty</button>
          </div>
          <form class="col" id="form-onboarding">
            <input class="auth-field" name="displayName" required minlength="2" maxlength="100" placeholder="Full Name" value="${esc(state.user?.displayName || "")}" />
            ${isTeacher ? `
              <div>
                <label class="field-label" style="margin-bottom:6px">Branches (select 1 or more)</label>
                <div class="stream-check-grid" data-min-one="teacherBranches">
                  ${Object.keys(BRANCHES).map((k, idx) => `
                    <label class="stream-check-pill">
                      <input type="checkbox" name="teacherBranches" value="${k}" ${idx === 0 ? "checked" : ""} />
                      <span>${esc(branchLabel(k))}</span>
                    </label>
                  `).join("")}
                </div>
              </div>
              <input class="auth-field" name="subjects" maxlength="200" placeholder="Subjects taught (e.g., Mathematics, Physics)" />
              <p class="auth-sub" style="font-size:12px">${state.isMainAdmin ? "Verified Admin detected — instant access enabled." : `New faculty accounts require Owner Admin approval (${esc(MAIN_ADMIN_EMAIL)}).`}</p>
            ` : `
              <select class="auth-field" name="branch">
                ${Object.keys(BRANCHES).map((k) => `<option value="${k}" style="color:#000">${esc(branchLabel(k, false))}</option>`).join("")}
              </select>
            `}${isTeacher ? "" : isParent ? `
              <input class="auth-field" name="parentPhone" required minlength="10" maxlength="20" placeholder="Parent Phone (10+ digits)" />
              <input class="auth-field" name="childHint" maxlength="200" placeholder="Child's name / roll number / email (Optional)" />
              <p class="auth-sub" style="font-size:12px">Your Parent Portal is strictly read-only. An academy admin will link your child's profile after setup.</p>
            ` : `
              <div class="grid-2">
                <select class="auth-field" name="board">
                  ${BOARDS.map((b) => `<option value="${b.id}" style="color:#000">${esc(b.label)}</option>`).join("")}
                </select>
                <select class="auth-field" name="grade" id="onboard-grade">
                  ${[6,7,8,9,10,11,12].map((n) => `<option value="${n}" style="color:#000" ${g === n ? "selected" : ""}>Class ${n}</option>`).join("")}
                </select>
              </div>
              ${g >= 11 ? `
                <select class="auth-field" name="stream" id="onboard-stream">
                  ${streamsForGrade(g).map((s) => `<option value="${s}" style="color:#000">${esc(streamLabel(s))}</option>`).join("")}
                </select>` : `<input type="hidden" name="stream" value="FOUNDATION" />`}
              <input class="auth-field" name="studentPhone" required minlength="10" maxlength="20" placeholder="Student Phone (10+ digits)" />
              <input class="auth-field" name="parentPhone" required minlength="10" maxlength="20" placeholder="Parent Phone (10+ digits)" />
              <input class="auth-field" name="rollNumber" maxlength="30" placeholder="Roll Number (Optional)" />
              <textarea class="auth-field" name="address" required minlength="10" maxlength="400" placeholder="Full Home Address (min 10 characters)" rows="2"></textarea>
            `}
            <button class="auth-btn-volt" type="submit">Finish Setup</button>
          </form>
        </div>
      </div>
    </div>`;
}

function renderPendingFacultyScreen(rejected = false) {
  appEl.innerHTML = `
    <div class="auth-bg">
      <div class="auth-container" style="text-align:center">
        <div class="auth-logo" style="margin:24px auto 0"><img src="./icon-512.png" alt="Anadkat Academy" /></div>
        <h1 style="font-size:24px">${rejected ? "Access Request Declined" : "Approval Pending"}</h1>
        <div class="auth-card">
          <p class="auth-sub" style="font-size:13.5px">
            ${rejected
              ? "Your faculty request was declined by the Admin. Contact MIT Sir's Anadkat Academy office for assistance."
              : `Your faculty account is waiting for Owner Admin approval (${esc(MAIN_ADMIN_EMAIL)}). This page updates automatically the moment you are approved.`}
          </p>
          <button class="auth-btn-volt" data-act="sign-out">Sign Out</button>
        </div>
      </div>
    </div>`;
}

function pageHeading(isTeacher, tab, isParent = false) {
  if (isParent) {
    const pMap = {
      HOME: "Parent Portal",
      ACADEMICS: "Child Academics (Read-Only)",
      FINANCE: "Fees & Receipts",
      MORE: "More & Notices"
    };
    return pMap[tab] || "Parent Portal";
  }
  const map = {
    HOME: isTeacher ? "Command Center" : "Student Dashboard",
    ACADEMICS: "Academics Hub",
    CLASSES: "Classes Hub",
    TESTS_AI: "Tests & AI Hub",
    INBOX: "Admin Inbox",
    LEARN: "Learn Hub",
    MORE: "More & Settings",
    ATTENDANCE: "Attendance Tracker",
    FEES: isTeacher ? "Finance, Fees & Directory" : "Tuition Fees & Razorpay",
    STUDY: "Homework & Exam Results",
    ONLINE_TESTS: "Online Home Tests",
    CHECKED_PAPERS: "Checked Papers & Practice",
    TIMETABLE: "Class Timetable",
    PERFORMANCE: "Performance Graphs",
    LEAVE: "Leave Management",
    POPUPS: "Announcement Popups",
    USAGE: "Usage Monitoring",
    TASKS: "Homework, Results & Notices",
    DOUBTS: "Doubts & Video Explanations",
    PAPER_STUDIO: "NCERT Paper Studio",
    AI_CHECKER: "AI Test Paper Checker",
    AI_SELF_CHECK: "AI Paper Self-Check",
    ASK_AI: "Ask AI MIT Sir",
    ALERTS: "Notices & Profile"
  };
  return state.showAskTeacher ? "Ask a Teacher" : (map[tab] || "Anadkat Academy");
}

function parentHighlightTab(isTeacher, isMainAdmin, tab, isParent = false) {
  if (isParent) return tab;
  if (isTeacher) {
    if (isMainAdmin) {
      if (["ATTENDANCE", "TASKS", "DOUBTS", "PAPER_STUDIO", "AI_CHECKER", "ONLINE_TESTS", "CHECKED_PAPERS", "TIMETABLE"].includes(tab)) return "ACADEMICS";
      if (["LEAVE", "POPUPS", "USAGE"].includes(tab)) return "MORE";
      return tab;
    }
    if (["ATTENDANCE", "TASKS", "TIMETABLE"].includes(tab)) return "CLASSES";
    if (["DOUBTS", "PAPER_STUDIO", "AI_CHECKER", "ONLINE_TESTS", "CHECKED_PAPERS"].includes(tab)) return "TESTS_AI";
    if (["LEAVE"].includes(tab)) return "MORE";
    return tab;
  }
  if (["ATTENDANCE", "STUDY", "ONLINE_TESTS", "CHECKED_PAPERS", "TIMETABLE", "PERFORMANCE", "AI_SELF_CHECK"].includes(tab)) return "LEARN";
  if (["ASK_AI"].includes(tab)) return "DOUBTS";
  if (["FEES", "ALERTS", "LEAVE"].includes(tab)) return "MORE";
  return tab;
}

function renderSidebarNav(navItems, activeTab) {
  const sections = [...new Set(navItems.map((i) => i.section || "MENU"))];
  return sections.map((sec) => {
    const items = navItems.filter((i) => (i.section || "MENU") === sec);
    return `
      <div class="sb-section-lbl">${esc(sec)}</div>
      ${items.map((it) => `
        <button class="sb-btn ${activeTab === it.id ? "active" : ""}" data-nav="${esc(it.id)}" ${it.tag ? `data-testid="${esc(it.tag)}"` : ""}>
          <span style="font-size:16px">${it.icon}</span>
          <span>${esc(it.label)}</span>
          ${it.badge > 0 ? `<span class="sb-btn-badge">${it.badge}</span>` : ""}
        </button>`).join("")}
    `;
  }).join("");
}

let bootOverlayDismissed = false;
function dismissBootOverlay() {
  if (bootOverlayDismissed) return;
  bootOverlayDismissed = true;
  const overlay = document.getElementById("boot-overlay");
  if (!overlay) return;
  overlay.classList.add("is-exiting");
  setTimeout(() => { try { overlay.remove(); } catch {} }, 320);
}

function renderLiquidSplashInline(label = "Loading your portal") {
  return `
    <div class="liquid-splash inline-splash" role="status" aria-label="${esc(label)}">
      <div class="splash-ambient" aria-hidden="true"></div>
      <div class="splash-stack">
        <div class="splash-crest-stage">
          <svg class="splash-ring-svg" viewBox="0 0 136 136" aria-hidden="true">
            <circle class="splash-ring-track" cx="68" cy="68" r="63" />
            <circle class="splash-ring-glow" cx="68" cy="68" r="63" />
            <circle class="splash-ring-arc" cx="68" cy="68" r="63" />
          </svg>
          <div class="splash-glass-orb">
            <div class="splash-crest-inner">
              <img src="./icon-512.png" alt="MIT Sir's Anadkat Academy" class="splash-crest-img" />
            </div>
          </div>
        </div>
        <div class="splash-wordmark">MIT SIR'S ANADKAT ACADEMY</div>
        <div class="splash-pill">
          <span class="splash-shimmer-track" aria-hidden="true"><span class="splash-shimmer-bar"></span></span>
          <span class="splash-pill-label">${esc(label)}</span>
        </div>
      </div>
    </div>`;
}

function render() {
  if (!isFirebaseConfigured()) { renderSetupScreen(); dismissBootOverlay(); return; }
  if (!state.user) { renderAuthScreen(); renderModal(); dismissBootOverlay(); return; }
  if (state.loadingProfile) {
    if (!document.getElementById("boot-overlay")) {
      appEl.innerHTML = renderLiquidSplashInline("Loading your portal");
    }
    return;
  }
  if (!state.profile || !state.profile.profileComplete) {
    renderOnboardingScreen(); renderModal(); dismissBootOverlay(); return;
  }
  if (state.profile.role === "TEACHER" && !state.isMainAdmin && state.profile.roleStatus !== "APPROVED") {
    renderPendingFacultyScreen(state.profile.roleStatus === "REJECTED"); renderModal(); return;
  }

  const isParent = state.profile.role === "PARENT" && !state.isMainAdmin;
  const isTeacher = !isParent && (state.profile.role === "TEACHER" || state.isMainAdmin);
  if (isParent && (!state.linkedChildren || state.linkedChildren.length === 0)) {
    appEl.innerHTML = `
      <main class="main-pane" style="min-height:100vh">
        <div class="content-max col-lg">${renderParentView(state)}</div>
      </main>`;
    renderModal();
    return;
  }
  const activeTab = isParent ? state.parentTab : isTeacher ? state.teacherTab : state.studentTab;
  const pendingDoubts = state.doubts.filter((d) => d.status === "PENDING").length;
  const pendingOnline = state.onlinePaymentLogs.filter((l) => l.status === "PENDING_ADMIN_CONFIRM").length;
  const absentAlertsCount = isParent
    ? (state.pushAlerts || []).filter((a) => a.type === "ATTENDANCE_ALERT").length
    : 0;
  const openInboxCount = state.isMainAdmin ? (state.adminInbox || []).filter((i) => !i.resolved).length : 0;
  const navItems = isParent
    ? parentDockItems(absentAlertsCount)
    : isTeacher
      ? teacherDockItems(state.isMainAdmin, pendingDoubts, pendingOnline, openInboxCount)
      : studentDockItems(state.unreadSolutions);
  const teacherBackMeta = isTeacher && !state.showLectureQuizzes && !state.showAtRisk
    ? ({
        ATTENDANCE: { parent: state.isMainAdmin ? "ACADEMICS" : "CLASSES", label: state.isMainAdmin ? "Academics" : "Classes", title: "Attendance" },
        TASKS: { parent: state.isMainAdmin ? "ACADEMICS" : "CLASSES", label: state.isMainAdmin ? "Academics" : "Classes", title: "HW, Results & Updates" },
        DOUBTS: { parent: state.isMainAdmin ? "ACADEMICS" : "TESTS_AI", label: state.isMainAdmin ? "Academics" : "Tests & AI", title: "Student Doubts Inbox" },
        PAPER_STUDIO: { parent: state.isMainAdmin ? "ACADEMICS" : "TESTS_AI", label: state.isMainAdmin ? "Academics" : "Tests & AI", title: "NCERT Paper Studio" },
        AI_CHECKER: { parent: state.isMainAdmin ? "ACADEMICS" : "TESTS_AI", label: state.isMainAdmin ? "Academics" : "Tests & AI", title: "AI Test Checker" }
      })[activeTab]
    : null;
  const teacherBackHtml = teacherBackMeta
    ? `<div class="hub-back-bar"><button type="button" class="hub-back-btn" data-nav="${esc(teacherBackMeta.parent)}">${svgIcon("arrowLeft", 15)} ${esc(teacherBackMeta.label)}</button><span class="hub-back-title">${esc(teacherBackMeta.title)}</span></div>`
    : "";
  const content = isParent
    ? renderParentView(state)
    : isTeacher
      ? teacherBackHtml + renderTeacherView(state)
      : renderStudentView(state);
  const roleLabel = state.isPrimaryAdmin ? "Owner Admin" : state.isMainAdmin ? "Co-Admin" : isParent ? "Parent" : isTeacher ? "Faculty" : "Student";
  const initial = (state.profile.displayName || "A").trim().charAt(0).toUpperCase();

  // Highlight parent hub tab when viewing deep sub-screens
  const highlightedTab = parentHighlightTab(isTeacher, state.isMainAdmin, activeTab, isParent);
  const dockItems = navItems.slice(0, 5);
  const dockHtml = dockItems.map((it) => {
    const active = highlightedTab === it.id;
    return `
      <button class="dock-btn ${active ? "active" : ""}" data-nav="${esc(it.id)}" aria-label="${esc(it.label)}" ${it.tag ? `data-testid="${esc(it.tag)}"` : ""}>
        <span style="font-size:16px">${it.icon}</span>
        ${active ? `<span>${esc(it.label.split(" ")[0])}</span>` : ""}
        ${active && it.badge > 0 ? `<span class="dock-badge-num">${it.badge}</span>` : ""}
        ${!active && it.badge > 0 ? `<span class="dock-badge-dot"></span>` : ""}
      </button>`;
  }).join("");
  const popupOverlayHtml = !isTeacher ? renderActivePopupOverlay(state) : "";

  appEl.innerHTML = `
    <div class="shell">
      <aside class="desktop-sidebar" aria-label="Sidebar Navigation">
        <div class="sb-brand">
          <img src="./icon-512.png" alt="Anadkat Academy" />
          <div style="min-width:0">
            <div class="sb-brand-title truncate">Anadkat Academy</div>
            <div class="sb-role-pill">${esc(roleLabel)}</div>
          </div>
        </div>
        <nav class="sb-nav">${renderSidebarNav(navItems, highlightedTab)}</nav>
        <div class="sb-footer">
          <div class="sb-user">
            <div class="sb-avatar">${esc(initial)}</div>
            <div style="min-width:0;flex:1">
              <div style="font-weight:700;font-size:13px" class="truncate">${esc(state.profile.displayName || "User")}</div>
              <div style="font-size:11px" class="subtle truncate">${esc(isTeacher ? branchesLabel(state.profile) : branchLabel(state.profile.branch))}</div>
            </div>
          </div>
          <div class="grid-2">
            <button class="btn btn-outline btn-sm" data-act="toggle-theme">${svgIcon(state.dark ? "sun" : "moon", 15)} ${state.dark ? "Light" : "Dark"}</button>
            <button class="btn btn-outline btn-sm" data-act="sign-out">Sign Out</button>
          </div>
        </div>
      </aside>

      <div class="main-col">
        <div class="scroll-progress-bar" aria-hidden="true"></div>
        <header class="desktop-topbar">
          <div class="topbar-title-wrap">
            <h2>${esc(pageHeading(isTeacher, activeTab, isParent))}</h2>
            <span class="subtle">${esc(isTeacher ? branchesLabel(state.profile, false) : branchLabel(state.profile.branch, false))} • Synced live with Android & iOS</span>
          </div>
          ${isTeacher && state.isMainAdmin ? `<input class="topbar-search" id="global-stu-search" placeholder="Quick search student…" value="${esc(state.dirSearch || "")}" />` : ""}
          <div class="row">
            <span class="pill pill-accent">Live Sync</span>
            <button class="icon-btn surface" data-act="open-notif-modal" title="Notifications" aria-label="Notifications">${svgIcon("bell", 18)}</button>
            <button class="icon-btn surface" data-act="open-about" title="About Branches" aria-label="About Branches">${svgIcon("info", 18)}</button>
          </div>
        </header>

        <main class="main-pane">
          <div class="content-max col-lg">${content}</div>
        </main>
      </div>

      <div class="floating-dock-wrap">
        <nav class="floating-dock" aria-label="Bottom Navigation">${dockHtml}</nav>
      </div>
    </div>${popupOverlayHtml}`;
  renderModalIfIdle();
}

function renderModal() {
  const m = state.modal;
  lastRenderedModal = m;
  if (!m) { modalRoot.innerHTML = ""; return; }
  const p = state.modalPayload;
  const driveConfigured = Boolean(state.driveBridge?.webAppUrl && state.driveBridge?.bridgeSecret);
  let html = "";
  if (m === "ABOUT") html = renderAboutModal();
  else if (m === "NOTIF") html = renderNotifModal(state);
  else if (m === "RAZORPAY_SETUP") html = renderRazorpaySettingsModal(state);
  else if (m === "DRIVE_SETUP") html = renderDriveBridgeSettingsModal(state);
  else if (m === "AI_SETUP") html = renderAiBridgeSettingsModal(state);
  else if (m === "VIDEO_PLAYER" && p) html = renderVideoPlayerModal(p, state.videoMode);
  else if (m === "EDIT_STUDENT") html = renderEditStudentProfileModal(state.profile);
  else if (m === "EDIT_STU_ADMIN" && p) html = renderEditStudentModal(p);
  else if (m === "EDIT_TEACHER") html = renderEditTeacherProfileModal(state.profile);
  else if (m === "BATCHES") html = renderBatchesModal(state);
  else if (m === "EXPORT") html = renderExportModal(state);
  else if (m === "CREATE_ADMIN") html = renderCreateAdminModal();
  else if (m === "UPLOAD_SUB") html = renderUploadSubmissionModal(p);
  else if (m === "CREATE_HW") html = renderCreateHomeworkModal(state);
  else if (m === "REVIEW_HW") html = renderReviewHomeworkModal(p, state.submissions.filter((s) => s.homeworkId === p.id));
  else if (m === "PUBLISH_RESULT") html = renderPublishResultModal(state);
  else if (m === "EDIT_RESULT" && p) html = renderEditResultModal(p);
  else if (m === "POST_UPDATE") html = renderPostUpdateModal();
  else if (m === "EDIT_UPDATE" && p) html = renderEditUpdateModal(p);
  else if (m === "REQUEST_TEST") html = renderRequestTestModal(state.profile);
  else if (m === "ADD_STUDENT") html = renderAddStudentModal(state);
  else if (m === "STUDENT_DETAIL") {
    const stu = state.students.find((s) => s.id === p?.id);
    if (stu) html = renderStudentDetailModal(stu, state.payments, state.feeInstallments, state.parentInviteCodes);
  }
  else if (m === "FOLLOW_UP") html = renderFollowUpModal(p);
  else if (m === "SOLVE_DOUBT") html = renderSolveDoubtModal(p, driveConfigured);
  else if (m === "ADD_QUESTION") html = renderAddQuestionModal(state);
  else if (m === "IMPORT_CSV") html = renderImportQuestionsCsvModal();
  else if (m === "PRINT_PAPER") html = renderPrintPaperModal(state);
  else if (m === "QUIZ_EDITOR") html = renderQuizEditorModal(state);
  else if (m === "QUIZ_RESULTS" && p?.quizId) html = renderQuizResultsModal(state, p.quizId);
  else if (m === "ABSENT_ALERTS_SUMMARY") html = renderAbsentAlertsSummaryModal(p);
  else if (m === "UPLOAD_PRACTICE_PDF" && p) html = renderUploadPracticePdfModal(p);
  else if (m === "MESSAGING_GATEWAY") html = renderMessagingGatewayModal();
  else if (m === "CREATE_ONLINE_TEST") html = renderCreateOnlineTestModal();
  else if (m === "GRADE_OT_SUBS" && p?.testId) {
    const t = state.onlineTests.find((x) => x.id === p.testId);
    html = renderGradeOnlineTestSubmissionsModal(t, state.onlineTestSubmissions);
  }
  else if (m === "PUBLISH_CHECKED_PAPER") html = renderPublishCheckedPaperModal(state);
  else if (m === "PRACTICE_RULE") html = renderPracticeRuleModal(state.practiceRule);
  else if (m === "TIMETABLE_SLOT") html = renderTimetableSlotModal(p?.slot || null);
  else if (m === "CREATE_POPUP") html = renderCreatePopupModal();
  else if (m === "INBOX_NOTE") html = renderInboxNoteModal();
  else if (m === "STAFF_LEAVE") html = renderApplyStaffLeaveModal();
  else if (m === "RECEPTION_QR") html = renderReceptionQrModal(state);
  modalRoot.innerHTML = html;
}

function safeSub(q, onData) {
  const u = onSnapshot(q, onData, (err) => console.warn("Firestore sub:", err?.message));
  unsubs.push(u);
}

function handleDoubtSnapshot(docs, isTeacher) {
  if (doubtsSeeded && state.profile?.alertsEnabled !== false) {
    docs.forEach((d) => {
      const prev = lastDoubtStates.get(d.id);
      if (isTeacher) {
        if (!prev && d.status === "PENDING") {
          browserNotify(`New ${d.subject} Doubt`, `${d.studentName}: ${d.message || d.attachmentName || "Sent an attachment"}`);
        } else if (prev && prev.followUpMessage !== d.followUpMessage && d.followUpMessage) {
          browserNotify(`Follow-Up: ${d.subject}`, `${d.studentName} asked a follow-up question.`);
        }
      } else if (prev && prev.status === "PENDING" && d.status === "SOLVED") {
        state.unreadSolutions += 1;
        browserNotify(`${d.subject} Doubt Solved`, `${d.solvedByName || "Teacher"} replied with a solution.`);
      }
    });
  }
  lastDoubtStates = new Map(docs.map((d) => [d.id, { status: d.status, followUpMessage: d.followUpMessage || "" }]));
  doubtsSeeded = true;
}

function subscribeParentChildData(child) {
  clearParentChildSubs();
  if (!child || !child.ownerUid) {
    state.attendance = [];
    state.payments = [];
    state.feeInstallments = [];
    state.results = [];
    state.submissions = [];
    state.checkedPapers = [];
    render();
    return;
  }
  const ownerUid = child.ownerUid;
  const subChild = (q, onData) => {
    const u = onSnapshot(q, onData, (err) => console.warn("Parent child sub:", err?.message));
    parentChildUnsubs.push(u);
  };
  subChild(query(collection(db, "attendance"), where("studentOwnerUid", "==", ownerUid)), (snap) => {
    state.attendance = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => String(b.date).localeCompare(String(a.date)));
    render();
  });
  subChild(query(collection(db, "feePayments"), where("studentOwnerUid", "==", ownerUid)), (snap) => {
    state.payments = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => tsMillis(b.paidAt) - tsMillis(a.paidAt));
    render();
  });
  subChild(query(collection(db, "feeInstallments"), where("studentOwnerUid", "==", ownerUid)), (snap) => {
    state.feeInstallments = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => String(a.dueDate || "").localeCompare(String(b.dueDate || "")));
    render();
  });
  subChild(query(collection(db, "homeworkSubmissions"), where("studentOwnerUid", "==", ownerUid)), (snap) => {
    state.submissions = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    render();
  });
  subChild(query(collection(db, "testResults"), where("studentOwnerUid", "==", ownerUid)), (snap) => {
    state.results = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => String(a.examDate || "").localeCompare(String(b.examDate || "")));
    render();
  });
  subChild(query(collection(db, "checkedPapers"), where("studentOwnerUid", "==", ownerUid)), (snap) => {
    state.checkedPapers = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
    render();
  });
}

function startDataListeners(user) {
  clearSubs();
  const profile = state.profile;
  if (!profile || !profile.profileComplete) return;
  const isParent = profile.role === "PARENT" && !state.isMainAdmin;
  const isTeacher = !isParent && (profile.role === "TEACHER" || state.isMainAdmin);
  if (isTeacher && !state.isMainAdmin && profile.roleStatus !== "APPROVED") return;

  // Shared public Razorpay bridge config (no secret)
  safeSub(doc(db, "academyConfig", "razorpayBridge"), (snap) => {
    state.razorpayPublic = snap.exists() ? snap.data() : null;
    render();
  });
  // Shared free Spark-plan Gemini AI bridge URL (API key stays inside Apps Script)
  safeSub(doc(db, "academyConfig", "aiBridge"), (snap) => {
    state.aiBridge = snap.exists() ? snap.data() : null;
    render();
  });

  safeSub(collection(db, "batches"), (snap) => {
    state.batches = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    render();
  });
  safeSub(collection(db, "facultyDirectory"), (snap) => {
    state.faculty = snap.docs.map((d) => ({ id: d.id, ...d.data() })).filter((f) => f.active !== false);
    render();
  });

  const cleanedExpiredUpdates = new Set();
  const getTodayIst = () => new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Kolkata", year: "numeric", month: "2-digit", day: "2-digit"
  }).format(new Date());
  safeSub(collection(db, "examUpdates"), (snap) => {
    const docs = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
    state.updates = docs;
    if (state.isMainAdmin) {
      const today = getTodayIst();
      docs.forEach((u) => {
        const dt = String(u.examDate || "").trim();
        if (u.category === "EXAM_SCHEDULE" && /^\d{4}-\d{2}-\d{2}$/.test(dt) && dt < today && !cleanedExpiredUpdates.has(u.id)) {
          cleanedExpiredUpdates.add(u.id);
          deleteDoc(doc(db, "examUpdates", u.id)).catch(() => {});
        }
      });
    }
    render();
  });
  safeSub(collection(db, "homework"), (snap) => {
    state.homework = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
    render();
  });
  safeSub(collection(db, "lectureQuizzes"), (snap) => {
    state.lectureQuizzes = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
      .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
    render();
  });

  if (isTeacher) {
    safeSub(doc(db, "academyConfig", "driveBridge"), (snap) => {
      state.driveBridge = snap.exists() ? snap.data() : null;
      render();
    });
    safeSub(collection(db, "questionBank"), (snap) => {
      state.questionBank = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => (Number(a.grade) - Number(b.grade)) || String(a.subject).localeCompare(String(b.subject)));
      render();
    });
    safeSub(collection(db, "students"), (snap) => {
      state.students = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(a.fullName).localeCompare(String(b.fullName)));
      render();
    });
    safeSub(collection(db, "attendance"), (snap) => {
      state.attendance = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(collection(db, "homeworkSubmissions"), (snap) => {
      state.submissions = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(collection(db, "testResults"), (snap) => {
      state.results = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(b.examDate || "").localeCompare(String(a.examDate || "")));
      render();
    });
    safeSub(collection(db, "teacherDoubts"), (snap) => {
      const docs = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      handleDoubtSnapshot(docs, true);
      state.doubts = docs.sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(collection(db, "quizAttempts"), (snap) => {
      state.quizAttempts = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(collection(db, "onlineTests"), (snap) => {
      state.onlineTests = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(collection(db, "onlineTestSubmissions"), (snap) => {
      state.onlineTestSubmissions = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(collection(db, "checkedPapers"), (snap) => {
      state.checkedPapers = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      autoFlagOverduePracticePapers();
      render();
    });
    safeSub(collection(db, "feeInstallments"), (snap) => {
      state.feeInstallments = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(a.dueDate || "").localeCompare(String(b.dueDate || "")));
      render();
    });
    safeSub(collection(db, "parentInviteCodes"), (snap) => {
      state.parentInviteCodes = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    if (!autoFlagTimer) {
      autoFlagTimer = setInterval(() => autoFlagOverduePracticePapers(), 60000);
    }
    safeSub(collection(db, "timetableSlots"), (snap) => {
      state.timetableSlots = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(collection(db, "academyPopups"), (snap) => {
      state.academyPopups = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(doc(db, "academyConfig", "practiceRule"), (snap) => {
      state.practiceRule = snap.exists() ? snap.data() : null;
      render();
    });
    if (state.isMainAdmin) {
      safeSub(doc(db, "academyConfig", "razorpayAdmin"), (snap) => {
        state.razorpayAdminSecret = snap.exists() ? (snap.data().adminSecret || "") : "";
        render();
      });
      safeSub(collection(db, "onlinePaymentLogs"), (snap) => {
        state.onlinePaymentLogs = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
        render();
      });
      safeSub(collection(db, "feePayments"), (snap) => {
        state.payments = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => tsMillis(b.paidAt) - tsMillis(a.paidAt));
        render();
      });
      safeSub(collection(db, "testRequests"), (snap) => {
        state.testRequests = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
        render();
      });
      safeSub(query(collection(db, "users"), where("role", "==", "TEACHER")), (snap) => {
        state.teacherRequests = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .filter((t) => !isHiddenDevAdminEmail(t.email));
        render();
      });
      safeSub(collection(db, "adminInbox"), (snap) => {
        state.adminInbox = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
        render();
      });
      safeSub(collection(db, "leaveRequests"), (snap) => {
        state.leaveRequests = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
        render();
      });
      safeSub(collection(db, "usageLogs"), (snap) => {
        state.usageLogs = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
        render();
      });
      safeSub(collection(db, "admissionEnquiries"), (snap) => {
        const docs = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
        if (enquiriesSeeded) {
          docs.forEach((enq) => {
            if (!seenEnquiryIds.has(enq.id) && enq.status === "NEW") {
              toast(`New QR Enquiry: ${enq.studentName} (Class ${enq.grade})`);
              browserNotify("New Walk-in Enquiry", `${enq.studentName} (${enq.parentPhone}) • ${branchLabel(enq.branch, true)}`);
            }
          });
        }
        seenEnquiryIds = new Set(docs.map((d) => d.id));
        enquiriesSeeded = true;
        state.admissionEnquiries = docs;
        render();
      });
    } else {
      safeSub(query(collection(db, "testRequests"), where("requesterUid", "==", user.uid)), (snap) => {
        state.testRequests = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        render();
      });
      safeSub(query(collection(db, "leaveRequests"), where("applicantUid", "==", user.uid)), (snap) => {
        state.leaveRequests = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
        render();
      });
    }
    if (state.isPrimaryAdmin) {
      safeSub(collection(db, "adminAccounts"), (snap) => {
        state.adminAccounts = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
          .filter((a) => !isHiddenDevAdminEmail(a.email));
        render();
      });
    }
  } else if (isParent) {
    safeSub(query(collection(db, "students"), where("parentOwnerUid", "==", user.uid)), (snap) => {
      const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(a.fullName).localeCompare(String(b.fullName)));
      state.linkedChildren = list;
      const prevId = state.selectedChildId;
      const activeChild = list.find((c) => c.id === prevId) || list[0] || null;
      state.selectedChildId = activeChild?.id || null;
      state.student = activeChild;
      if (activeChild?.id !== prevId || parentChildUnsubs.length === 0) {
        subscribeParentChildData(activeChild);
      }
      render();
    });
    safeSub(query(collection(db, "pushNotifications"), where("targetParentUid", "==", user.uid)), (snap) => {
      state.pushAlerts = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(collection(db, "timetableSlots"), (snap) => {
      state.timetableSlots = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(query(collection(db, "leaveRequests"), where("applicantUid", "==", user.uid)), (snap) => {
      state.leaveRequests = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(collection(db, "academyPopups"), (snap) => {
      state.academyPopups = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(doc(db, "academyConfig", "practiceRule"), (snap) => {
      state.practiceRule = snap.exists() ? snap.data() : null;
      render();
    });
  } else {
    safeSub(query(collection(db, "students"), where("ownerUid", "==", user.uid)), (snap) => {
      state.student = snap.docs[0] ? { id: snap.docs[0].id, ...snap.docs[0].data() } : null;
      render();
    });
    safeSub(query(collection(db, "onlinePaymentLogs"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.onlinePaymentLogs = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(query(collection(db, "attendance"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.attendance = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(b.date).localeCompare(String(a.date)));
      render();
    });
    safeSub(query(collection(db, "feePayments"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.payments = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.paidAt) - tsMillis(a.paidAt));
      render();
    });
    safeSub(query(collection(db, "homeworkSubmissions"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.submissions = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(query(collection(db, "testResults"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.results = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(a.examDate || "").localeCompare(String(b.examDate || "")));
      render();
    });
    safeSub(query(collection(db, "teacherDoubts"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      const docs = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      handleDoubtSnapshot(docs, false);
      state.doubts = docs.sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(query(collection(db, "pushNotifications"), where("targetStudentOwnerUid", "==", user.uid)), (snap) => {
      state.pushAlerts = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(query(collection(db, "quizAttempts"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.quizAttempts = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(query(collection(db, "feeInstallments"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.feeInstallments = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => String(a.dueDate || "").localeCompare(String(b.dueDate || "")));
      render();
    });
    safeSub(query(collection(db, "checkedPapers"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.checkedPapers = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      autoFlagOverduePracticePapers();
      render();
    });
    if (!autoFlagTimer) {
      autoFlagTimer = setInterval(() => autoFlagOverduePracticePapers(), 60000);
    }
    safeSub(collection(db, "onlineTests"), (snap) => {
      state.onlineTests = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(query(collection(db, "onlineTestSubmissions"), where("studentOwnerUid", "==", user.uid)), (snap) => {
      state.onlineTestSubmissions = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(collection(db, "timetableSlots"), (snap) => {
      state.timetableSlots = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(query(collection(db, "leaveRequests"), where("applicantUid", "==", user.uid)), (snap) => {
      state.leaveRequests = snap.docs.map((d) => ({ id: d.id, ...d.data() }))
        .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
      render();
    });
    safeSub(collection(db, "academyPopups"), (snap) => {
      state.academyPopups = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
      render();
    });
    safeSub(doc(db, "academyConfig", "practiceRule"), (snap) => {
      state.practiceRule = snap.exists() ? snap.data() : null;
      render();
    });
  }
}

async function resolveAdminFlags(user) {
  state.isPrimaryAdmin = isGoogleVerified(user) && isPrimaryAdminEmail(user.email);
  state.isCoAdmin = false;
  if (!state.isPrimaryAdmin && isEligibleCoAdminUser(user)) {
    try {
      const snap = await getDoc(doc(db, "adminAccounts", emailToAdminDocId(user.email)));
      if (snap.exists() && snap.data().active === true && snap.data().email === user.email.toLowerCase()) {
        state.isCoAdmin = true;
      }
    } catch (_) {}
  }
  state.isMainAdmin = state.isPrimaryAdmin || state.isCoAdmin;
}

async function loadChunksAndOpen(pathPrefix, fileName, mimeType) {
  const snap = await getDocs(query(collection(db, pathPrefix), orderBy("index")));
  const chunks = snap.docs.map((d) => d.data().data).filter(Boolean);
  if (!chunks.length) { toast("No file data found.", true); return; }
  openBase64Chunks(chunks, fileName, mimeType);
}

async function writeChunks(pathPrefix, chunks, ownerUid) {
  const batch = writeBatch(db);
  chunks.forEach((data, idx) => {
    batch.set(doc(db, `${pathPrefix}/chunk_${idx}`), { index: idx, data, ownerUid, createdAt: serverTimestamp() });
  });
  await batch.commit();
}

function buildReportCard(stu, resList) {
  const rows = resList.map((r) => {
    const pct = Number(r.maxMarks) > 0 ? Math.round((Number(r.marksObtained) / Number(r.maxMarks)) * 100) : 0;
    return [r.testTitle, r.subject, formatDisplayDate(r.examDate || r.testDate), `${r.marksObtained}/${r.maxMarks}`, `${pct}%`, r.gradeLabel || computeGradeLabel(pct)];
  });
  printReportHtml(
    `Report Card — ${stu?.fullName || state.profile.displayName}`,
    `${batchDisplayLabel(stu?.board || state.profile.board, stu?.grade || state.profile.grade, stu?.stream || state.profile.stream, stu?.branch || state.profile.branch)} • Attendance: ${attendancePercent(stu)}%`,
    ["Test", "Subject", "Date", "Score", "%", "Grade"],
    rows
  );
}

async function queuePush({
  type, title, message, targetScope = "STUDENT", student = null,
  branch = null, board = null, grade = null,
  targetParentUid = null, parentPhone = null, dispatchChannel = null, gatewayStatus = null
}) {
  const data = {
    type, title: title.slice(0, 120), message: message.slice(0, 1000), targetScope,
    senderUid: state.user.uid, senderName: (state.profile.displayName || "Faculty").slice(0, 100),
    status: "QUEUED", createdAt: serverTimestamp()
  };
  if (student) { data.targetStudentOwnerUid = student.ownerUid; data.targetStudentId = student.id; }
  if (targetParentUid) data.targetParentUid = String(targetParentUid).slice(0, 128);
  if (parentPhone) data.parentPhone = String(parentPhone).slice(0, 20);
  if (dispatchChannel) data.dispatchChannel = String(dispatchChannel).slice(0, 40);
  if (gatewayStatus) data.gatewayStatus = String(gatewayStatus).slice(0, 40);
  if (branch) data.targetBranch = branch;
  if (board) data.targetBoard = board;
  if (grade != null) data.targetGrade = Number(grade);
  await addDoc(collection(db, "pushNotifications"), data);
}

function addDaysIso(baseIso, days) {
  const parts = String(baseIso || todayIso()).split("-").map(Number);
  const dt = new Date(Date.UTC(parts[0] || 2026, (parts[1] || 1) - 1, parts[2] || 1));
  dt.setUTCDate(dt.getUTCDate() + Number(days || 0));
  return dt.toISOString().slice(0, 10);
}

async function autoFlagOverduePracticePapers() {
  if (!db || !state.user || !state.profile) return;
  const isParent = state.profile.role === "PARENT" && !state.isMainAdmin;
  if (isParent) return;
  const now = Date.now();
  const overdueList = (state.checkedPapers || []).filter((p) => {
    if (!p || !p.id || autoFlagAttemptedIds.has(p.id)) return false;
    if (p.deadlineAlertSent === true) return false;
    if (p.practiceStatus === "COMPLETED" || p.practiceStatus === "NONE") return false;
    const dueMs = tsMillis(p.practiceDeadlineAt);
    return dueMs > 0 && dueMs < now;
  });
  for (const p of overdueList) {
    autoFlagAttemptedIds.add(p.id);
    const alertId = sanitizeId(`practice_missed_${p.id}`);
    const alreadyInInbox = (state.adminInbox || []).some((x) => x.id === alertId);
    try {
      await updateDoc(doc(db, "checkedPapers", p.id), {
        practiceStatus: "OVERDUE",
        deadlineAlertSent: true,
        updatedAt: serverTimestamp()
      });
      if (!alreadyInInbox) {
        await setDoc(doc(db, "adminInbox", alertId), {
          type: "MISSED_PRACTICE_DEADLINE",
          severity: "CRITICAL",
          title: `Missed Practice: ${p.studentName || "Student"}`.slice(0, 120),
          message: `Auto-flagged overdue practice for ${p.testTitle || "Checked Paper"} (${p.subject || "General"}).`.slice(0, 1000),
          resolved: false,
          createdByUid: state.user.uid,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      }
    } catch (err) {
      // Avoid retrying endlessly on permission conflicts or pre-existing inbox docs
      console.warn("Auto-flag practice:", err?.message);
    }
  }
}

async function submitActiveOnlineTest(submitReason = "MANUAL") {
  const test = state.activeOnlineTest;
  if (!test) return;
  clearOnlineTestTimer();
  const qs = safeParseJsonArray(test.questionsJson);
  const ans = { ...(state.activeOnlineAnswers || {}) };
  let autoScore = 0;
  let maxMarks = 0;
  qs.forEach((q, idx) => {
    const qid = q.id || `q${idx + 1}`;
    const qMarks = Number(q.marks) || 1;
    maxMarks += qMarks;
    const isMcq = q.type === "MCQ" || (Array.isArray(q.options) && q.options.length > 0);
    if (isMcq && q.correctIndex !== undefined && String(ans[qid]) === String(q.correctIndex)) {
      autoScore += qMarks;
    }
  });
  const safeMax = maxMarks > 0 ? maxMarks : (Number(test.totalMarks) || 1);
  const pct = Math.round((autoScore / safeMax) * 100);
  const subId = sanitizeId(`${test.id}_${state.user.uid}`);
  try {
    await setDoc(doc(db, "onlineTestSubmissions", subId), {
      testId: test.id,
      testTitle: test.title || "Online Test",
      subject: test.subject || "General",
      studentId: state.student?.id || state.user.uid,
      studentOwnerUid: state.user.uid,
      studentName: state.profile.displayName || "Student",
      answersJson: JSON.stringify(ans),
      autoScore,
      totalScore: autoScore,
      maxMarks: safeMax,
      percentage: pct,
      status: "SUBMITTED",
      submitReason,
      submittedAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    state.activeOnlineTest = null;
    state.activeOnlineAnswers = {};
    state.activeOnlineRemainingSec = 0;
    toast(submitReason === "TIME_EXPIRED" ? "Time expired! Online test auto-submitted." : "Online test submitted!");
    render();
  } catch (err) {
    toast(err.message || "Could not submit online test.", true);
  }
}

async function startRazorpayCheckout(amountInr, installmentLabel) {
  const webAppUrl = state.razorpayPublic?.webAppUrl;
  if (!webAppUrl) { toast("Online payments are not enabled yet.", true); return; }
  const stu = state.student;
  const studentId = stu?.id || state.user.uid;
  state.rzpBusy = true; render();
  try {
    await loadRazorpayCheckoutScript();
    const order = await postToBridge(webAppUrl, {
      action: "createOrder",
      amountInr,
      studentId,
      studentOwnerUid: state.user.uid,
      studentName: stu?.fullName || state.profile.displayName || "Student",
      installmentLabel
    });
    const rzp = new window.Razorpay({
      key: order.keyId || state.razorpayPublic.keyId,
      amount: order.amountPaise,
      currency: order.currency || "INR",
      order_id: order.orderId,
      name: "MIT Sir's Anadkat Academy",
      description: installmentLabel,
      prefill: {
        name: stu?.fullName || state.profile.displayName || "",
        contact: stu?.studentPhone || stu?.parentPhone || state.profile.studentPhone || ""
      },
      theme: { color: "#0C3540" },
      modal: {
        ondismiss: () => { state.rzpBusy = false; render(); }
      },
      handler: async (resp) => {
        try {
          toast("Verifying payment securely…");
          const verified = await postToBridge(webAppUrl, {
            action: "verifyPayment",
            orderId: resp.razorpay_order_id,
            paymentId: resp.razorpay_payment_id,
            signature: resp.razorpay_signature,
            amountInr
          });
          await setDoc(doc(db, "onlinePaymentLogs", verified.paymentId), {
            paymentId: verified.paymentId,
            orderId: verified.orderId,
            studentId,
            studentOwnerUid: state.user.uid,
            studentName: (stu?.fullName || state.profile.displayName || "Student").slice(0, 100),
            amountInr: Math.round(Number(verified.amountInr) || amountInr),
            installmentLabel: installmentLabel.slice(0, 80),
            method: String(verified.method || "online").slice(0, 40),
            status: "PENDING_ADMIN_CONFIRM",
            createdAt: serverTimestamp()
          });
          toast("Payment verified! Official receipt will appear after admin confirms.");
        } catch (err) {
          toast(err.message || "Payment verification failed.", true);
        } finally {
          state.rzpBusy = false; render();
        }
      }
    });
    rzp.on("payment.failed", (resp) => {
      state.rzpBusy = false;
      toast(resp?.error?.description || "Payment was cancelled or failed.", true);
      render();
    });
    rzp.open();
  } catch (err) {
    state.rzpBusy = false;
    toast(err.message || "Could not start Razorpay Checkout.", true);
    render();
  }
}

async function confirmOnlinePayment(log) {
  const stu = state.students.find((s) => s.id === log.studentId) || state.students.find((s) => s.ownerUid === log.studentOwnerUid);
  if (!stu) { toast("Student record not found.", true); return; }
  const webAppUrl = state.razorpayPublic?.webAppUrl;
  const adminSecret = state.razorpayAdminSecret;
  if (!webAppUrl || !adminSecret) { toast("Configure Razorpay settings first.", true); return; }
  toast("Re-verifying with Razorpay server…");
  const ver = await postToBridge(webAppUrl, {
    action: "adminVerifyPayment",
    adminSecret,
    paymentId: log.paymentId,
    orderId: log.orderId,
    amountInr: Number(log.amountInr)
  });
  const receiptNo = `AA-RZP-${Date.now().toString().slice(-6)}`;
  const amt = Math.round(Number(ver.amountInr) || Number(log.amountInr));
  await runTransaction(db, async (tx) => {
    const logRef = doc(db, "onlinePaymentLogs", log.paymentId);
    const stuRef = doc(db, "students", stu.id);
    const logSnap = await tx.get(logRef);
    const stuSnap = await tx.get(stuRef);
    if (!logSnap.exists() || logSnap.data().status !== "PENDING_ADMIN_CONFIRM") {
      throw new Error("This payment was already processed.");
    }
    if (!stuSnap.exists()) throw new Error("Student record missing.");
    const sData = stuSnap.data();
    const newPaid = (Number(sData.paidFee) || 0) + amt;
    tx.update(logRef, {
      status: "CONFIRMED",
      receiptNumber: receiptNo,
      adminNote: "Verified via Razorpay API",
      verifiedByUid: state.user.uid,
      verifiedAt: serverTimestamp()
    });
    tx.update(stuRef, {
      paidFee: newPaid,
      feeStatus: computeFeeStatus(newPaid, sData.totalAnnualFee),
      updatedAt: serverTimestamp()
    });
    const payRef = doc(collection(db, "feePayments"));
    tx.set(payRef, {
      studentId: stu.id,
      studentOwnerUid: stu.ownerUid,
      studentName: stu.fullName,
      batchId: stu.batchId || "",
      amountInr: amt,
      paymentMode: "UPI",
      installmentLabel: log.installmentLabel || "Online Tuition Fee",
      receiptNumber: receiptNo,
      referenceNote: `Razorpay ${log.paymentId}`,
      recordedByUid: state.user.uid,
      paidAt: serverTimestamp()
    });
  });
  await queuePush({
    type: "FEE_REMINDER",
    title: "Payment Confirmed & Receipt Ready",
    message: `Your online payment of ${formatInr(amt)} (${log.paymentId}) is confirmed. Receipt: ${receiptNo}.`,
    student: stu
  });
  toast(`Confirmed! Official receipt ${receiptNo} issued.`);
}

// ---------- Delegated Click Events ----------
document.addEventListener("click", async (e) => {
  const backdrop = e.target.closest(".modal-backdrop");
  if (backdrop && e.target === backdrop && !backdrop.classList.contains("popup-overlay")) {
    state.modal = null; state.editingBatch = null; renderModal(); return;
  }

  const navBtn = e.target.closest("[data-nav]");
  if (navBtn) {
    const dest = navBtn.dataset.nav;
    const isParent = state.profile?.role === "PARENT" && !state.isMainAdmin;
    const isTeacher = !isParent && (state.profile?.role === "TEACHER" || state.isMainAdmin);
    if (isParent) {
      state.parentTab = dest;
      state.parentSubView = null;
    } else if (isTeacher) {
      state.teacherTab = dest;
      if (navBtn.dataset.sub) state.tasksSubTab = navBtn.dataset.sub;
    } else {
      state.studentTab = dest;
      state.showAskTeacher = false;
      state.showLectureQuizzes = false;
      if (dest === "ALERTS") state.unreadSolutions = 0;
    }
    render();
    window.scrollTo({ top: 0, behavior: "smooth" });
    return;
  }

  const el = e.target.closest("[data-act]");
  if (!el) return;
  const act = el.dataset.act;
  const val = el.dataset.val;
  const id = el.dataset.id;

  try {
    if (act === "close-modal") { state.modal = null; state.editingBatch = null; renderModal(); return; }
    if (act === "toggle-theme") { state.dark = !state.dark; localStorage.setItem("academy_theme", state.dark ? "dark" : "light"); applyTheme(); render(); return; }
    if (act === "auth-mode") { state.authMode = val; state.authError = ""; render(); return; }
    if (act === "onboard-role") { state.onboardRole = val; render(); return; }
    if (act === "open-about") { state.modal = "ABOUT"; renderModal(); return; }
    if (act === "open-notif-modal") { state.modal = "NOTIF"; renderModal(); return; }
    if (act === "sign-out") { clearSubs(); await signOut(auth); state.modal = null; return; }

    if (act === "google-signin") {
      state.authBusy = true; state.authError = ""; render();
      const provider = new GoogleAuthProvider();
      try { await signInWithPopup(auth, provider); }
      catch (err) {
        if (err.code === "auth/popup-blocked" || err.code === "auth/operation-not-supported-in-this-environment") {
          await signInWithRedirect(auth, provider);
        } else { state.authError = err.message || "Google sign-in failed."; }
      } finally { state.authBusy = false; render(); }
      return;
    }

    if (act === "req-notif") {
      if (typeof Notification === "undefined") { toast("Add to Home Screen on iOS 16.4+ to enable alerts.", true); return; }
      const perm = await Notification.requestPermission();
      toast(perm === "granted" ? "Browser alerts enabled!" : "Permission not granted.", perm !== "granted");
      render(); return;
    }
    if (act === "test-notif") {
      if (typeof Notification !== "undefined" && Notification.permission === "granted") {
        browserNotify("Anadkat Academy Alert", "Notifications are working on this device.");
        toast("Test alert sent!");
      } else toast("Enable browser notifications first.", true);
      return;
    }
    if (act === "toggle-alerts") {
      const next = state.profile.alertsEnabled === false;
      await updateDoc(doc(db, "users", state.user.uid), { alertsEnabled: next, updatedAt: serverTimestamp() });
      toast(next ? "Alerts turned ON" : "Alerts paused"); return;
    }

    // Razorpay config & checkout
    if (act === "rzp-preset") { state.rzpAmount = val; render(); return; }
    if (act === "open-razorpay-setup") { state.modal = "RAZORPAY_SETUP"; renderModal(); return; }
    if (act === "gen-rzp-secret") { const inp = document.getElementById("rzp-cfg-secret"); if (inp) inp.value = generateBridgeSecret(28); return; }
    if (act === "copy-rzp-secret") { const inp = document.getElementById("rzp-cfg-secret"); if (inp?.value) { await navigator.clipboard?.writeText(inp.value); toast("Secret copied!"); } return; }
    if (act === "test-rzp-bridge") {
      const url = document.getElementById("rzp-cfg-url")?.value?.trim();
      const res = await postToBridge(url, { action: "ping" });
      toast(res.message || "Connected to Razorpay bridge!"); return;
    }
    if (act === "verify-online-payment") {
      const log = state.onlinePaymentLogs.find((x) => x.id === id);
      if (log) await confirmOnlinePayment(log);
      return;
    }
    if (act === "fail-online-payment") {
      if (confirm("Mark this payment log as FAILED? No receipt will be issued.")) {
        await updateDoc(doc(db, "onlinePaymentLogs", id), {
          status: "FAILED", adminNote: "Marked failed by admin",
          verifiedByUid: state.user.uid, verifiedAt: serverTimestamp()
        });
        toast("Marked as failed.");
      }
      return;
    }
    if (act === "print-receipt") {
      const p = state.payments.find((x) => x.id === id);
      const stu = state.students.find((s) => s.id === p?.studentId) || state.student;
      if (p) printFeeReceiptHtml(p, stu);
      return;
    }

    // 5 TB Drive Bridge & Video Player
    if (act === "open-drive-setup") { state.modal = "DRIVE_SETUP"; renderModal(); return; }
    if (act === "gen-drv-secret") { const inp = document.getElementById("drv-cfg-secret"); if (inp) inp.value = generateBridgeSecret(28); return; }
    if (act === "copy-drv-secret") { const inp = document.getElementById("drv-cfg-secret"); if (inp?.value) { await navigator.clipboard?.writeText(inp.value); toast("Drive secret copied!"); } return; }
    if (act === "test-drv-bridge") {
      const url = document.getElementById("drv-cfg-url")?.value?.trim();
      const secret = document.getElementById("drv-cfg-secret")?.value?.trim();
      const res = await postToBridge(url, { action: "ping", secret });
      toast(res.message || "Connected to 5 TB Google Drive!"); return;
    }
    if (act === "open-ai-setup") { state.modal = "AI_SETUP"; renderModal(); return; }
    if (act === "open-reception-qr" && state.isMainAdmin) {
      state.qrBranch = state.enqBranchFilter && state.enqBranchFilter !== "ALL" ? state.enqBranchFilter : (state.profile?.branch || "GGC");
      state.modal = "RECEPTION_QR"; renderModal(); return;
    }
    if (act === "qr-branch" && state.isMainAdmin) {
      state.qrBranch = val || "GGC"; renderModal(); return;
    }
    if (act === "copy-qr-url") {
      const url = buildEnquiryUrl(state.qrBranch || "GGC");
      await navigator.clipboard?.writeText(url);
      toast("Enquiry link copied!"); return;
    }
    if (act === "download-qr-png") {
      const br = state.qrBranch || "GGC";
      const url = buildEnquiryUrl(br);
      const dataUrl = generateQrPngDataUrl(url, { sizePx: 1024, fg: "#0C3540", bg: "#FFFFFF", margin: 4 });
      const a = document.createElement("a");
      a.href = dataUrl;
      a.download = `Anadkat_Academy_Enquiry_QR_${br}.png`;
      a.click();
      toast("QR code PNG downloaded!"); return;
    }
    if (act === "print-qr-standee") {
      const ok = printReceptionQrStandee(state.qrBranch || "GGC");
      if (!ok) toast("Allow pop-ups to print the QR standee.", true);
      return;
    }
    if (act === "enq-status-filter") { state.enqStatusFilter = val || "ALL"; render(); return; }
    if (act === "enq-mark-calling" && state.isMainAdmin) {
      const enq = (state.admissionEnquiries || []).find((x) => x.id === id);
      if (enq && enq.status === "NEW") {
        updateDoc(doc(db, "admissionEnquiries", id), {
          status: "CALLED",
          calledAt: serverTimestamp(),
          handledByUid: state.user.uid,
          handledByName: (state.profile.displayName || "Admin").slice(0, 100),
          updatedAt: serverTimestamp()
        }).catch(() => {});
      }
      return; // allow tel: link to open dialer
    }
    if (act === "save-enq-note" && state.isMainAdmin) {
      const inp = document.getElementById(`enq-note-${id}`);
      const note = String(inp?.value || "").trim().slice(0, 600);
      await updateDoc(doc(db, "admissionEnquiries", id), {
        adminNote: note,
        handledByUid: state.user.uid,
        handledByName: (state.profile.displayName || "Admin").slice(0, 100),
        updatedAt: serverTimestamp()
      });
      toast("Call note saved!"); return;
    }
    if (act === "delete-enquiry" && state.isMainAdmin) {
      if (confirm("Delete this walk-in enquiry permanently?")) {
        await deleteDoc(doc(db, "admissionEnquiries", id));
        toast("Enquiry deleted.");
      }
      return;
    }
    if (act === "export-enquiries-csv" && state.isMainAdmin) {
      const rows = (state.admissionEnquiries || []).map((e) => [
        e.refCode || "", e.status || "NEW", e.branch || "", e.studentName || "",
        e.studentPhone || "", e.parentName || "", e.parentPhone || "",
        e.grade || "", e.board || "", e.stream || "", e.schoolName || "",
        e.subjectsInterested || "", e.preferredTiming || "", e.referralSource || "",
        e.notes || "", e.adminNote || ""
      ]);
      downloadCsv(
        `Anadkat_Enquiries_${todayIso()}.csv`,
        ["Ref Code", "Status", "Branch", "Student", "Student Phone", "Parent", "Parent Phone", "Class", "Board", "Stream", "School", "Subjects", "Timing", "Source", "Notes", "Call Note"],
        rows
      );
      toast("Enquiries CSV downloaded!"); return;
    }
    if (act === "test-ai-bridge") {
      const url = document.getElementById("ai-cfg-url")?.value?.trim();
      const res = await postToBridge(url, { action: "ping" });
      toast(res.message || "Gemini AI Bridge connected!"); return;
    }
    if (act === "video-mode") { state.videoMode = val; renderModal(); return; }
    if (act === "play-doubt-video") {
      const d = state.doubts.find((x) => x.id === id);
      if (!d) return;
      state.videoMode = "INSTANT";
      state.modal = "VIDEO_PLAYER";
      state.modalPayload = d;
      renderModal();
      // Stamp one-time 24h auto-delete timer when student views first time
      const isTeacher = state.profile?.role === "TEACHER" || state.isMainAdmin;
      if (!isTeacher && !d.videoFirstViewedAt && d.studentOwnerUid === state.user.uid) {
        const delAt = Timestamp.fromMillis(Date.now() + 24 * 3600 * 1000);
        updateDoc(doc(db, "teacherDoubts", d.id), {
          videoFirstViewedAt: serverTimestamp(), videoDeleteAfter: delAt, updatedAt: serverTimestamp()
        }).catch(() => {});
      }
      return;
    }
    if (act === "cleanup-expired-videos") {
      const bridge = state.driveBridge;
      if (!bridge?.webAppUrl) return;
      const expired = state.doubts.filter((d) => d.solutionVideoDriveFileId && d.solutionVideoUrl && !d.videoDeletedAt && d.videoDeleteAfter && tsMillis(d.videoDeleteAfter) <= Date.now());
      let done = 0;
      for (const d of expired) {
        try {
          await postToBridge(bridge.webAppUrl, { action: "delete", secret: bridge.bridgeSecret, fileId: d.solutionVideoDriveFileId });
          await updateDoc(doc(db, "teacherDoubts", d.id), { solutionVideoUrl: "", videoDeletedAt: serverTimestamp(), updatedAt: serverTimestamp() });
          done++;
        } catch (err) { console.warn("Cleanup:", err); }
      }
      toast(`Cleaned up ${done} expired video(s).`); return;
    }

    // Student actions
    if (act === "study-sub") { state.studySubTab = val; render(); return; }
    if (act === "alerts-sub") { state.alertsSubTab = val; render(); return; }
    if (act === "open-ask-teacher") { state.showAskTeacher = true; state.unreadSolutions = 0; render(); window.scrollTo(0, 0); return; }
    if (act === "close-ask-teacher") { state.showAskTeacher = false; render(); return; }
    if (act === "edit-student-profile") { state.modal = "EDIT_STUDENT"; renderModal(); return; }
    if (act === "print-report-card") { buildReportCard(state.student, state.results); return; }
    if (act === "open-hw-file") {
      const hw = state.homework.find((h) => h.id === id);
      if (hw) await loadChunksAndOpen(`homework/${hw.id}/chunks`, hw.attachmentName, hw.attachmentMimeType);
      return;
    }
    if (act === "open-upload-sub") { state.modal = "UPLOAD_SUB"; state.modalPayload = state.homework.find((h) => h.id === id); renderModal(); return; }
    if (act === "open-doubt-q") {
      const d = state.doubts.find((x) => x.id === id);
      if (d) await loadChunksAndOpen(`teacherDoubts/${d.id}/questionChunks`, d.attachmentName, d.attachmentMimeType);
      return;
    }
    if (act === "open-doubt-sol") {
      const d = state.doubts.find((x) => x.id === id);
      if (d) await loadChunksAndOpen(`teacherDoubts/${d.id}/solutionChunks`, d.solutionFileName || "solution.pdf", "application/pdf");
      return;
    }
    if (act === "open-followup") { state.modal = "FOLLOW_UP"; state.modalPayload = state.doubts.find((x) => x.id === id); renderModal(); return; }
    if (act === "withdraw-doubt") {
      if (confirm("Withdraw this pending doubt?")) { await deleteDoc(doc(db, "teacherDoubts", id)); toast("Doubt withdrawn."); }
      return;
    }

    // New iOS Student parity, Parent Portal & Messaging Gateway actions
    if (act === "open-messaging-gateway") { state.modal = "MESSAGING_GATEWAY"; renderModal(); return; }
    if (act === "tt-day") { state.ttDay = val || todayDayId(); render(); return; }
    if (act === "dismiss-popup") {
      if (id) {
        state.dismissedPopupIds.add(id);
        if (el.dataset.freq === "ONCE_PER_USER") {
          try { localStorage.setItem(`popup_seen_${state.user?.uid}_${id}`, "1"); } catch (_) {}
        }
        render();
      }
      return;
    }
    if (act === "open-practice-upload") {
      const paper = state.checkedPapers.find((p) => p.id === id);
      if (paper) { state.modal = "UPLOAD_PRACTICE_PDF"; state.modalPayload = paper; renderModal(); }
      return;
    }
    if (act === "ot-start") {
      const test = state.onlineTests.find((t) => t.id === id);
      if (!test) return;
      if (!confirm(`Start "${test.title}"? You will have ${Number(test.durationMinutes) || 30} minutes once started.`)) return;
      clearOnlineTestTimer();
      state.activeOnlineTest = test;
      state.activeOnlineAnswers = {};
      state.activeOnlineRemainingSec = Math.max(60, (Number(test.durationMinutes) || 30) * 60);
      onlineTestTimer = setInterval(() => {
        if (!state.activeOnlineTest) { clearOnlineTestTimer(); return; }
        state.activeOnlineRemainingSec -= 1;
        const badge = document.getElementById("online-test-timer");
        if (badge) {
          badge.innerHTML = `${svgIcon("timer", 14)} ${formatRemainingSeconds(state.activeOnlineRemainingSec)}`;
          badge.className = `timer-badge${state.activeOnlineRemainingSec < 120 ? " danger" : ""}`;
        }
        if (state.activeOnlineRemainingSec <= 0) {
          submitActiveOnlineTest("TIME_EXPIRED");
        }
      }, 1000);
      render();
      return;
    }
    if (act === "ot-pick" && state.activeOnlineTest) {
      state.activeOnlineAnswers[el.dataset.qid] = val;
      render();
      return;
    }
    if (act === "ot-cancel") {
      if (confirm("Exit this online test without submitting?")) {
        clearOnlineTestTimer();
        state.activeOnlineTest = null;
        state.activeOnlineAnswers = {};
        state.activeOnlineRemainingSec = 0;
        render();
      }
      return;
    }
    if (act === "ot-submit") {
      if (confirm("Submit your online test answers now?")) {
        await submitActiveOnlineTest("MANUAL");
      }
      return;
    }
    if (act === "parent-select-child") {
      const child = state.linkedChildren.find((c) => c.id === id);
      if (child) {
        state.selectedChildId = child.id;
        state.student = child;
        subscribeParentChildData(child);
        render();
      }
      return;
    }
    if (act === "parent-sub") { state.parentSubView = val || null; render(); window.scrollTo(0, 0); return; }
    if (act === "parent-go") {
      state.parentTab = el.dataset.tab || "HOME";
      state.parentSubView = el.dataset.sub || null;
      render();
      window.scrollTo(0, 0);
      return;
    }
    if (act === "copy-text") {
      if (val) {
        try { await navigator.clipboard?.writeText(val); toast("Copied!"); }
        catch (_) { toast("Copy manually from the box.", true); }
      }
      return;
    }
    if (act === "unlink-parent") {
      const stu = state.students.find((s) => s.id === id);
      if (!stu || !stu.parentOwnerUid) return;
      if (!confirm(`Unlink the Parent Portal account from ${stu.fullName}?`)) return;
      const oldUid = stu.parentOwnerUid;
      await updateDoc(doc(db, "students", stu.id), { parentOwnerUid: "", parentEmail: "", updatedAt: serverTimestamp() });
      try {
        await updateDoc(doc(db, "users", oldUid), {
          linkedStudentIds: arrayRemove(stu.id),
          linkedStudentOwnerUids: arrayRemove(stu.ownerUid),
          updatedAt: serverTimestamp()
        });
      } catch (_) {}
      toast("Parent account unlinked.");
      renderModal();
      return;
    }

    // One-Tap Parent Invite Codes & Fee Installments / Reminders
    if (act === "generate-parent-code") {
      const stu = state.students.find((s) => s.id === id);
      if (!stu) { toast("Student not found.", true); return; }
      const code = generateInviteCode6();
      const expiresAt = Timestamp.fromMillis(Date.now() + 7 * 24 * 3600000);
      await setDoc(doc(db, "parentInviteCodes", code), {
        code,
        studentId: stu.id,
        studentOwnerUid: stu.ownerUid,
        studentName: String(stu.fullName || "Student").slice(0, 100),
        branch: stu.branch || "GGC",
        used: false,
        createdByUid: state.user.uid,
        expiresAt,
        createdAt: serverTimestamp()
      });
      toast(`Invite code ${code} ready (valid 7 days).`);
      renderModal();
      return;
    }
    if (act === "share-invite-code") {
      const code = el.dataset.code || "";
      const name = el.dataset.name || "your child";
      const shareText = `MIT Sir's Anadkat Academy Parent Portal invite code for ${name}: ${code} (valid 7 days). Open the app, sign in as Parent, and enter this code to link immediately.`;
      if (navigator.share) {
        try { await navigator.share({ title: "Parent Portal Invite Code", text: shareText }); return; }
        catch (_) {}
      }
      try { await navigator.clipboard?.writeText(shareText); toast("Invite message copied!"); }
      catch (_) { toast(`Code: ${code}`); }
      return;
    }
    if (act === "remind-installment") {
      const inst = (state.feeInstallments || []).find((x) => x.id === id);
      if (!inst) return;
      const stu = state.students.find((s) => s.id === inst.studentId) || { id: inst.studentId, ownerUid: inst.studentOwnerUid, parentOwnerUid: "", parentPhone: "" };
      const isOverdue = String(inst.dueDate || "") < todayIso();
      await queuePush({
        type: "FEE_REMINDER",
        title: isOverdue ? "Overdue Installment Reminder" : "Upcoming Fee Installment",
        message: `${inst.title} (${formatInr(inst.amountInr)}) for ${inst.studentName} is ${isOverdue ? "overdue since" : "due on"} ${formatDisplayDate(inst.dueDate)}.`,
        student: stu,
        targetParentUid: stu.parentOwnerUid || null,
        parentPhone: stu.parentPhone || null
      });
      await updateDoc(doc(db, "feeInstallments", inst.id), {
        status: isOverdue ? "OVERDUE" : "PENDING",
        lastReminderSentAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      toast(`Reminder sent for ${inst.title}.`);
      renderModal();
      return;
    }
    if (act === "mark-installment-paid") {
      await updateDoc(doc(db, "feeInstallments", id), {
        status: "PAID",
        updatedAt: serverTimestamp()
      });
      toast("Installment marked PAID.");
      renderModal();
      return;
    }
    if (act === "delete-installment") {
      if (confirm("Delete this fee installment?")) {
        await deleteDoc(doc(db, "feeInstallments", id));
        toast("Installment deleted.");
        renderModal();
      }
      return;
    }
    if (act === "send-scheduled-reminders") {
      const dueList = (state.feeInstallments || []).filter((inst) => {
        const k = installmentStatusInfo(inst).key;
        return k === "OVERDUE" || k === "DUE_SOON";
      });
      if (!dueList.length) { toast("No overdue or due-soon installments right now."); return; }
      for (const inst of dueList) {
        const stu = state.students.find((s) => s.id === inst.studentId) || { id: inst.studentId, ownerUid: inst.studentOwnerUid, parentOwnerUid: "", parentPhone: "" };
        const isOverdue = String(inst.dueDate || "") < todayIso();
        await queuePush({
          type: "FEE_REMINDER",
          title: isOverdue ? "Overdue Installment Reminder" : "Upcoming Fee Installment",
          message: `${inst.title} (${formatInr(inst.amountInr)}) for ${inst.studentName} is ${isOverdue ? "overdue since" : "due on"} ${formatDisplayDate(inst.dueDate)}.`,
          student: stu,
          targetParentUid: stu.parentOwnerUid || null,
          parentPhone: stu.parentPhone || null
        });
        await updateDoc(doc(db, "feeInstallments", inst.id), {
          status: isOverdue ? "OVERDUE" : "PENDING",
          lastReminderSentAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      }
      toast(`Sent ${dueList.length} scheduled installment reminder(s)!`);
      return;
    }

    // Teacher / Admin actions
    if (act === "open-edit-profile") { state.modal = "EDIT_TEACHER"; renderModal(); return; }
    if (act === "open-edit-batches") { state.editingBatch = null; state.modal = "BATCHES"; renderModal(); return; }
    if (act === "pick-edit-batch") { state.editingBatch = state.batches.find((b) => b.id === id) || null; renderModal(); return; }
    if (act === "cancel-edit-batch") { state.editingBatch = null; renderModal(); return; }
    if (act === "delete-batch") { if (confirm("Delete this batch?")) { await deleteDoc(doc(db, "batches", id)); toast("Batch deleted."); } return; }
    if (act === "open-export") { state.modal = "EXPORT"; renderModal(); return; }
    if (act === "export-att-csv") {
      downloadCsv("attendance-summary.csv", ["Name", "Branch", "Board", "Class", "Stream", "Present", "Total", "%"],
        state.students.map((s) => [s.fullName, branchLabel(s.branch), s.board, s.grade, s.stream, s.attendancePresent, s.attendanceTotal, attendancePercent(s) + "%"]));
      toast("Attendance CSV downloaded."); return;
    }
    if (act === "export-att-pdf") {
      printReportHtml("Attendance Summary", `Generated ${formatDisplayDate(todayIso())}`,
        ["Name", "Branch", "Class", "Present/Total", "%"],
        state.students.map((s) => [s.fullName, branchLabel(s.branch), batchDisplayLabel(s.board, s.grade, s.stream), `${s.attendancePresent}/${s.attendanceTotal}`, `${attendancePercent(s)}%`]));
      return;
    }
    if (act === "export-fee-csv" && state.isMainAdmin) {
      downloadCsv("fee-summary.csv", ["Name", "Branch", "Class", "Annual Fee", "Paid", "Due", "Status"],
        state.students.map((s) => [s.fullName, branchLabel(s.branch), batchDisplayLabel(s.board, s.grade, s.stream), s.totalAnnualFee, s.paidFee, Math.max(0, s.totalAnnualFee - s.paidFee), s.feeStatus]));
      toast("Fee CSV downloaded."); return;
    }
    if (act === "export-fee-pdf" && state.isMainAdmin) {
      printReportHtml("Fee Collection Summary", `Generated ${formatDisplayDate(todayIso())}`,
        ["Name", "Branch", "Annual", "Paid", "Due", "Status"],
        state.students.map((s) => [s.fullName, branchLabel(s.branch), formatInr(s.totalAnnualFee), formatInr(s.paidFee), formatInr(Math.max(0, s.totalAnnualFee - s.paidFee)), s.feeStatus]));
      return;
    }

    if (act === "approve-teacher" || act === "reject-teacher") {
      const uid = el.dataset.uid;
      const status = act === "approve-teacher" ? "APPROVED" : "REJECTED";
      await updateDoc(doc(db, "users", uid), { roleStatus: status, updatedAt: serverTimestamp() });
      if (status === "APPROVED") {
        const t = state.teacherRequests.find((x) => x.uid === uid);
        if (t) {
          const tBranches = profileBranches(t);
          await setDoc(doc(db, "facultyDirectory", uid), {
            uid, displayName: t.displayName, subjects: t.subjects || "",
            branch: tBranches[0], branches: tBranches, active: true, updatedAt: serverTimestamp()
          });
        }
      }
      toast(`Faculty ${status.toLowerCase()}.`); return;
    }
    if (act === "open-create-admin") { state.modal = "CREATE_ADMIN"; renderModal(); return; }
    if (act === "toggle-admin") {
      const next = el.dataset.active !== "1";
      await updateDoc(doc(db, "adminAccounts", id), { active: next, updatedAt: serverTimestamp() });
      toast(next ? "Co-Admin activated." : "Co-Admin paused."); return;
    }
    if (act === "delete-admin") { if (confirm("Remove this Co-Admin account?")) { await deleteDoc(doc(db, "adminAccounts", id)); toast("Co-Admin removed."); } return; }

    // Lecture-Ending Quizzes (Teacher & Student + Anti-Cheat Leave-App Auto-Submit)
    if (act === "open-at-risk") { state.showAtRisk = true; state.showLectureQuizzes = false; render(); return; }
    if (act === "close-at-risk") { state.showAtRisk = false; render(); return; }
    if (act === "at-risk-filter") { state.atRiskFilter = val || "AT_RISK"; render(); return; }
    if (act === "open-lecture-quizzes") { state.showLectureQuizzes = true; state.showAtRisk = false; state.quizResultView = null; render(); return; }
    if (act === "close-lecture-quizzes") { state.showLectureQuizzes = false; state.quizResultView = null; render(); return; }
    if (act === "open-quiz-editor") {
      state.quizDraftQuestions = [{ id: "q1", text: "", marks: 1, options: ["", "", "", ""], correctIndex: 0 }];
      state.modal = "QUIZ_EDITOR"; renderModal(); return;
    }
    if (act === "quiz-draft-add-q") {
      const nextIdx = state.quizDraftQuestions.length + 1;
      state.quizDraftQuestions.push({ id: `q${Date.now() % 100000}_${nextIdx}`, text: "", marks: 1, options: ["", "", "", ""], correctIndex: 0 });
      renderModal(); return;
    }
    if (act === "quiz-draft-rm-q") {
      const qIdx = Number(el.dataset.qidx);
      if (state.quizDraftQuestions.length > 1 && !Number.isNaN(qIdx)) {
        state.quizDraftQuestions.splice(qIdx, 1);
        renderModal();
      }
      return;
    }
    if (act === "open-quiz-results") {
      state.modal = "QUIZ_RESULTS"; state.modalPayload = { quizId: id }; renderModal(); return;
    }
    if (act === "toggle-quiz-status") {
      const q = state.lectureQuizzes.find((x) => x.id === id);
      if (q) {
        const next = q.status === "ACTIVE" ? "CLOSED" : "ACTIVE";
        await updateDoc(doc(db, "lectureQuizzes", id), { status: next, updatedAt: serverTimestamp() });
        toast(next === "CLOSED" ? "Quiz closed." : "Quiz reopened.");
      }
      return;
    }
    if (act === "delete-quiz") {
      if (confirm("Delete this quiz and all student attempts?")) {
        const related = state.quizAttempts.filter((a) => a.quizId === id);
        for (const a of related) { try { await deleteDoc(doc(db, "quizAttempts", a.id)); } catch (_) {} }
        await deleteDoc(doc(db, "lectureQuizzes", id));
        toast("Quiz deleted.");
      }
      return;
    }
    if (act === "reset-quiz-attempt") {
      if (confirm("Reset this student's attempt so they can retake the quiz?")) {
        await deleteDoc(doc(db, "quizAttempts", id));
        toast("Attempt reset.");
        renderModal();
      }
      return;
    }
    if (act === "confirm-start-quiz") {
      const q = state.lectureQuizzes.find((x) => x.id === id);
      if (!q) return;
      const existing = state.quizAttempts.find((a) => a.quizId === q.id);
      if (existing && existing.status === "IN_PROGRESS") {
        state.activeQuiz = q;
        state.activeQuizAttempt = existing;
        state.activeQuizAnswers = JSON.parse(existing.answersJson || "{}");
        state.activeQuizIndex = 0;
        render(); return;
      }
      const ok = confirm(`Start "${q.title}"?\n• ${q.durationMinutes} minute timer\n• Anti-Cheat: Leaving this tab or app will IMMEDIATELY auto-submit your quiz!`);
      if (!ok) return;
      const attemptId = `${q.id}_${state.user.uid}`;
      const nowMs = Date.now();
      const qEnd = quizDeadlineMillis(q);
      const durEnd = nowMs + (Number(q.durationMinutes) || 15) * 60000;
      const effEnd = qEnd ? Math.min(durEnd, qEnd) : durEnd;
      if (effEnd <= nowMs + 1000) { toast("Availability deadline has passed.", true); return; }
      const payload = {
        quizId: q.id, quizTitle: q.title, subject: q.subject,
        board: state.profile.board, grade: Number(state.profile.grade),
        stream: state.profile.stream, branch: state.profile.branch,
        studentId: state.student?.id || state.user.uid,
        studentOwnerUid: state.user.uid,
        studentName: state.profile.displayName || "Student",
        status: "IN_PROGRESS", answersJson: "{}",
        score: 0, maxMarks: Number(q.totalMarks) || 1,
        percentage: 0, gradeLabel: "In Progress",
        submitReason: "IN_PROGRESS", leftAppDetected: false,
        startedAt: serverTimestamp(),
        deadlineAt: Timestamp.fromMillis(effEnd),
        updatedAt: serverTimestamp()
      };
      if (state.student?.batchId) payload.batchId = state.student.batchId;
      if (state.student?.rollNumber || state.profile.rollNumber) payload.rollNumber = state.student?.rollNumber || state.profile.rollNumber;
      await setDoc(doc(db, "quizAttempts", attemptId), payload);
      state.activeQuiz = q;
      state.activeQuizAttempt = { id: attemptId, ...payload, deadlineAt: Timestamp.fromMillis(effEnd) };
      state.activeQuizAnswers = {};
      state.activeQuizIndex = 0;
      render(); return;
    }
    if (act === "pick-quiz-option" && state.activeQuizAttempt) {
      const qid = el.dataset.qid;
      const opt = Number(el.dataset.opt);
      state.activeQuizAnswers[qid] = opt;
      render();
      try {
        await updateDoc(doc(db, "quizAttempts", state.activeQuizAttempt.id), {
          answersJson: JSON.stringify(state.activeQuizAnswers),
          updatedAt: serverTimestamp()
        });
      } catch (_) {}
      return;
    }
    if (act === "quiz-prev-q") { state.activeQuizIndex = Math.max(0, (state.activeQuizIndex || 0) - 1); render(); return; }
    if (act === "quiz-next-q") { state.activeQuizIndex = (state.activeQuizIndex || 0) + 1; render(); return; }
    if (act === "quiz-manual-submit") {
      if (confirm("Submit your quiz now? Once submitted, answers are locked.")) {
        await finalizeActiveQuiz("MANUAL");
      }
      return;
    }
    if (act === "view-quiz-result") {
      const q = state.lectureQuizzes.find((x) => x.id === id);
      const a = state.quizAttempts.find((x) => x.quizId === id);
      if (q && a) { state.quizResultView = { quiz: q, attempt: a }; render(); }
      return;
    }
    if (act === "close-quiz-result") { state.quizResultView = null; render(); return; }

    if (act === "att-branch") { state.attBranch = val; state.attBatchId = ""; state.attMarks = {}; render(); return; }
    if (act === "att-sort") { state.attSortMode = val || "NAME"; render(); return; }
    if (act === "att-toggle-sec") {
      const g = Number(el.dataset.grade);
      state.attExpanded = { ...(state.attExpanded || {}), [g]: (state.attExpanded?.[g] !== false) ? false : true };
      render(); return;
    }
    if (act === "att-sec-stream") {
      const g = Number(el.dataset.grade);
      state.attStreamFilters = { ...(state.attStreamFilters || {}), [g]: val || "ALL" };
      render(); return;
    }
    if (act === "att-sec-all") {
      const g = Number(el.dataset.grade);
      const selBranch = state.attBranch || state.profile.branch || "GGC";
      const selBoard = state.attBoard || "ALL";
      const selBatchId = state.attBatchId || "";
      const selectedBatch = selBatchId ? state.batches.find((b) => b.id === selBatchId) : null;
      const stFilter = state.attStreamFilters?.[g] || "ALL";
      const list = state.students.filter((s) => {
        if (s.branch !== selBranch || Number(s.grade) !== g) return false;
        if (selBoard !== "ALL" && s.board !== selBoard) return false;
        if (selectedBatch && s.batchId !== selBatchId && Number(selectedBatch.grade) !== Number(s.grade)) return false;
        if (g >= 11 && stFilter !== "ALL") {
          const norm = seniorStreamOrNull(g, s.stream);
          return stFilter === "UNASSIGNED" ? !norm : norm === stFilter;
        }
        return true;
      });
      list.forEach((s) => { state.attMarks[s.id] = val === "PRESENT" ? "PRESENT" : "ABSENT"; });
      render(); return;
    }
    if (act === "att-all") {
      const selBranch = state.attBranch || state.profile.branch || "GGC";
      const selBoard = state.attBoard || "ALL";
      const selectedBatch = state.attBatchId ? state.batches.find((b) => b.id === state.attBatchId) : null;
      const list = state.students.filter((s) =>
        s.branch === selBranch &&
        (selBoard === "ALL" || s.board === selBoard) &&
        (!selectedBatch || s.batchId === state.attBatchId || Number(selectedBatch.grade) === Number(s.grade))
      );
      list.forEach((s) => { state.attMarks[s.id] = val === "PRESENT" ? "PRESENT" : "ABSENT"; });
      render(); return;
    }
    if (act === "toggle-att-present") {
      const sid = el.dataset.sid;
      const selDate = state.attDate || todayIso();
      const existing = state.attendance.find((a) => a.studentId === sid && a.date === selDate)?.status;
      const currentlyPresent = Object.prototype.hasOwnProperty.call(state.attMarks, sid)
        ? state.attMarks[sid] === "PRESENT"
        : existing === "PRESENT";
      state.attMarks[sid] = currentlyPresent ? "ABSENT" : "PRESENT";
      render(); return;
    }
    if (act === "mark-att") { state.attMarks[el.dataset.sid] = val; render(); return; }
    if (act === "save-attendance") {
      const selBranch = state.attBranch || state.profile.branch || "GGC";
      const selBoard = state.attBoard || "ALL";
      const selDate = state.attDate || todayIso();
      const selBatchId = state.attBatchId || (state.batches.find((b) => b.branch === selBranch)?.id || "general");
      const selectedBatch = state.attBatchId ? state.batches.find((b) => b.id === state.attBatchId) : null;
      const subject = (document.getElementById("att-subject")?.value || state.attSubject || "Regular Class").trim();
      const list = state.students.filter((s) => {
        if (s.branch !== selBranch) return false;
        if (selBoard !== "ALL" && s.board !== selBoard) return false;
        if (selectedBatch && s.batchId !== state.attBatchId && Number(selectedBatch.grade) !== Number(s.grade)) return false;
        const g = Number(s.grade);
        const stFilter = state.attStreamFilters?.[g] || "ALL";
        if (g >= 11 && stFilter !== "ALL") {
          const norm = seniorStreamOrNull(g, s.stream);
          return stFilter === "UNASSIGNED" ? !norm : norm === stFilter;
        }
        return true;
      });
      if (!list.length) { toast("No students selected to save.", true); return; }
      const getStatus = (s) => {
        if (Object.prototype.hasOwnProperty.call(state.attMarks, s.id)) {
          return state.attMarks[s.id] === "PRESENT" ? "PRESENT" : "ABSENT";
        }
        const existing = state.attendance.find((a) => a.studentId === s.id && a.date === selDate)?.status;
        return existing === "PRESENT" ? "PRESENT" : "ABSENT";
      };
      const presentCnt = list.filter((s) => getStatus(s) === "PRESENT").length;
      const absentCnt = list.length - presentCnt;
      const summaryLines = [6, 7, 8, 9, 10, 11, 12].map((g) => {
        const grp = list.filter((s) => Number(s.grade) === g);
        if (!grp.length) return "";
        const gp = grp.filter((s) => getStatus(s) === "PRESENT").length;
        const stF = state.attStreamFilters?.[g] || "ALL";
        const gLbl = g >= 11 && stF !== "ALL" ? `Class ${g} – ${stF === "UNASSIGNED" ? "Unassigned" : streamLabel(stF)}` : `Class ${g}`;
        return `• ${gLbl}: ${gp} Present, ${grp.length - gp} Absent`;
      }).filter(Boolean).join("\n");
      if (!confirm(`Save attendance for ${formatDisplayDate(selDate)}?\n\n${summaryLines}\n\nTotal: ${presentCnt} Present, ${absentCnt} Absent.\nUnmarked students will be saved as Absent.`)) {
        return;
      }
      let absents = 0;
      const absentAlertItems = [];
      for (const s of list) {
        const recId = sanitizeId(`${selDate}_${selBatchId}_${s.id}`);
        const prev = state.attendance.find((a) => a.id === recId);
        const status = getStatus(s);
        await setDoc(doc(db, "attendance", recId), {
          batchId: selBatchId, studentId: s.id, studentOwnerUid: s.ownerUid, studentName: s.fullName,
          rollNumber: s.rollNumber || "", date: selDate, status, subject, markedByUid: state.user.uid, updatedAt: serverTimestamp()
        });
        let p = Number(s.attendancePresent) || 0, t = Number(s.attendanceTotal) || 0;
        if (!prev) { t += 1; if (status !== "ABSENT") p += 1; }
        else if (prev.status !== status) {
          if (prev.status === "ABSENT" && status !== "ABSENT") p += 1;
          if (prev.status !== "ABSENT" && status === "ABSENT") p = Math.max(0, p - 1);
        }
        await updateDoc(doc(db, "students", s.id), { attendancePresent: p, attendanceTotal: t, updatedAt: serverTimestamp() });
        if ((status === "ABSENT" || status === "LATE") && (!prev || prev.status !== status)) {
          absents += 1;
          const alertMsg = `${s.fullName} was marked ${status} on ${formatDisplayDate(selDate)} (${subject}).`;
          await queuePush({
            type: "ATTENDANCE_ALERT",
            title: status === "LATE" ? "Late Marked" : "Absent Marked",
            message: alertMsg,
            student: s,
            targetParentUid: s.parentOwnerUid || null,
            parentPhone: s.parentPhone || null,
            dispatchChannel: "IN_APP_AND_GATEWAY_READY",
            gatewayStatus: "GATEWAY_NOT_CONFIGURED"
          });
          absentAlertItems.push({
            studentId: s.id,
            studentName: s.fullName,
            status,
            message: alertMsg,
            parentPhone: s.parentPhone || "",
            parentLinked: Boolean(s.parentOwnerUid)
          });
        }
      }
      state.attMarks = {};
      toast(`Saved: ${presentCnt} Present, ${absentCnt} Absent.${absents ? ` ${absents} alert(s) queued.` : ""}`);
      if (absentAlertItems.length > 0) {
        state.modal = "ABSENT_ALERTS_SUMMARY";
        state.modalPayload = absentAlertItems;
        renderModal();
      }
      return;
    }

    if (act === "dir-view") { state.dirViewMode = val; render(); return; }
    if (act === "dir-f-branch") { state.dirFilterBranch = val; render(); return; }
    if (act === "dir-f-status") { state.dirFilterStatus = val; render(); return; }
    if (act === "dir-back") {
      if (state.dirStream) state.dirStream = null;
      else if (state.dirGrade) state.dirGrade = null;
      else state.dirBranch = null;
      render(); return;
    }
    if (act === "dir-branch") { state.dirBranch = val; render(); return; }
    if (act === "dir-grade") { state.dirGrade = Number(val); render(); return; }
    if (act === "dir-stream") { state.dirStream = val; render(); return; }
    if (act === "open-add-student") { state.modal = "ADD_STUDENT"; renderModal(); return; }
    if (act === "open-student-detail") { state.modal = "STUDENT_DETAIL"; state.modalPayload = { id }; renderModal(); return; }
    if (act === "open-edit-student") {
      const s = state.students.find((x) => x.id === id);
      if (s) { state.modal = "EDIT_STU_ADMIN"; state.modalPayload = s; renderModal(); }
      return;
    }
    if (act === "single-fee-remind") {
      const s = state.students.find((x) => x.id === id);
      if (s) {
        const due = Math.max(0, s.totalAnnualFee - s.paidFee);
        await queuePush({ type: "FEE_REMINDER", title: "Fee Balance Reminder", message: `Pending tuition fee balance for ${s.fullName} is ${formatInr(due)}.`, student: s });
        toast("Fee reminder queued.");
      }
      return;
    }
    if (act === "bulk-fee-remind" || act === "bulk-fee-remind-filtered") {
      const list = act === "bulk-fee-remind"
        ? state.students.filter((s) => s.branch === state.dirBranch && Number(s.grade) === Number(state.dirGrade) && (s.stream || "FOUNDATION") === state.dirStream && (s.totalAnnualFee - s.paidFee) > 0)
        : state.students.filter((s) => (state.dirFilterBranch === "ALL" || s.branch === state.dirFilterBranch) && (s.totalAnnualFee - s.paidFee) > 0);
      for (const s of list) {
        await queuePush({ type: "FEE_REMINDER", title: "Fee Balance Reminder", message: `Pending tuition fee balance for ${s.fullName} is ${formatInr(s.totalAnnualFee - s.paidFee)}.`, student: s });
      }
      toast(`Sent ${list.length} fee reminder(s).`); return;
    }
    if (act === "print-student-report") {
      const s = state.students.find((x) => x.id === id);
      if (s) buildReportCard(s, state.results.filter((r) => r.studentId === s.id));
      return;
    }
    if (act === "delete-student") {
      if (confirm("Delete this student permanently?")) {
        await deleteDoc(doc(db, "students", id));
        state.modal = null; renderModal(); toast("Student deleted.");
      }
      return;
    }

    if (act === "tasks-sub") { state.tasksSubTab = val; render(); return; }
    if (act === "open-create-hw") { state.modal = "CREATE_HW"; renderModal(); return; }
    if (act === "review-hw") { state.modal = "REVIEW_HW"; state.modalPayload = state.homework.find((h) => h.id === id); renderModal(); return; }
    if (act === "open-sub-file") {
      const s = state.submissions.find((x) => x.id === id);
      if (s) await loadChunksAndOpen(`homeworkSubmissions/${s.id}/chunks`, s.fileName || "submission.pdf", "application/pdf");
      return;
    }
    if (act === "delete-hw") { if (confirm("Delete this homework post?")) { await deleteDoc(doc(db, "homework", id)); toast("Homework deleted."); } return; }
    if (act === "open-publish-result") { state.modal = "PUBLISH_RESULT"; renderModal(); return; }
    if (act === "open-edit-result") {
      const r = state.results.find((x) => x.id === id);
      if (r) { state.modal = "EDIT_RESULT"; state.modalPayload = r; renderModal(); }
      return;
    }
    if (act === "delete-result") { if (confirm("Delete this test result?")) { await deleteDoc(doc(db, "testResults", id)); toast("Result deleted."); } return; }
    if (act === "open-post-update") { state.modal = "POST_UPDATE"; renderModal(); return; }
    if (act === "open-edit-update") {
      const u = state.updates.find((x) => x.id === id);
      if (u) { state.modal = "EDIT_UPDATE"; state.modalPayload = u; renderModal(); }
      return;
    }
    if (act === "delete-update") { if (confirm("Delete this notice?")) { await deleteDoc(doc(db, "examUpdates", id)); toast("Notice deleted."); } return; }
    if (act === "open-request-test") { state.modal = "REQUEST_TEST"; renderModal(); return; }
    if (act === "approve-test-req" || act === "reject-test-req") {
      const req = state.testRequests.find((r) => r.id === id);
      const approve = act === "approve-test-req";
      await updateDoc(doc(db, "testRequests", id), { status: approve ? "APPROVED" : "REJECTED", updatedAt: serverTimestamp() });
      if (approve && req) {
        await addDoc(collection(db, "examUpdates"), {
          title: `${req.testTitle} (${req.subject})`, message: req.message || `Scheduled for ${formatDisplayDate(req.proposedDate)}.`,
          category: "EXAM_SCHEDULE", targetBoard: req.board, targetGrade: Number(req.grade), targetStream: req.stream,
          examDate: req.proposedDate, authorUid: state.user.uid, authorName: state.profile.displayName, important: true, createdAt: serverTimestamp()
        });
      }
      toast(approve ? "Approved & broadcast!" : "Request rejected."); return;
    }
    if (act === "doubt-filter") { state.doubtFilter = val; render(); return; }
    if (act === "open-solve-doubt") { state.modal = "SOLVE_DOUBT"; state.modalPayload = state.doubts.find((d) => d.id === id); renderModal(); return; }

    // NCERT Paper Studio
    if (act === "open-add-question") { state.modal = "ADD_QUESTION"; renderModal(); return; }
    if (act === "open-import-csv") { state.modal = "IMPORT_CSV"; renderModal(); return; }
    if (act === "open-print-paper") { state.modal = "PRINT_PAPER"; renderModal(); return; }
    if (act === "toggle-cart-q") {
      const idx = state.paperCartIds.indexOf(id);
      if (idx >= 0) state.paperCartIds.splice(idx, 1);
      else state.paperCartIds.push(id);
      render(); return;
    }
    if (act === "qb-clear-cart") { state.paperCartIds = []; render(); return; }
    if (act === "qb-auto-pick") {
      const pool = state.questionBank.filter((q) =>
        (state.qbGrade === "ALL" || Number(q.grade) === Number(state.qbGrade)) &&
        (state.qbSubject === "ALL" || String(q.subject).toLowerCase() === state.qbSubject.toLowerCase())
      );
      const picked = [...pool].sort(() => Math.random() - 0.5).slice(0, 10).map((q) => q.id);
      state.paperCartIds = picked;
      toast(`Auto-picked ${picked.length} question(s).`); render(); return;
    }
    if (act === "delete-question") {
      if (confirm("Delete this question from the bank?")) {
        await deleteDoc(doc(db, "questionBank", id));
        state.paperCartIds = state.paperCartIds.filter((x) => x !== id);
        toast("Question deleted.");
      }
      return;
    }

    // ---- Android-parity Admin & Teacher feature actions ----
    if (act === "inbox-type") { state.inboxTypeFilter = val || "ALL"; render(); return; }
    if (act === "inbox-toggle-resolved") { state.inboxShowResolved = !state.inboxShowResolved; render(); return; }
    if (act === "open-inbox-note") { state.modal = "INBOX_NOTE"; renderModal(); return; }
    if (act === "inbox-toggle-item") {
      const resolved = el.dataset.resolved === "1";
      await updateDoc(doc(db, "adminInbox", id), {
        resolved: !resolved,
        resolvedByName: !resolved ? (state.profile.displayName || "Admin") : "",
        updatedAt: serverTimestamp()
      });
      toast(!resolved ? "Alert marked resolved." : "Alert reopened.");
      return;
    }
    if (act === "inbox-delete-item" && state.isMainAdmin) {
      if (confirm("Delete this inbox alert?")) {
        await deleteDoc(doc(db, "adminInbox", id));
        toast("Alert deleted.");
      }
      return;
    }
    if (act === "sync-at-risk-inbox" && state.isMainAdmin) {
      const flagged = evaluateAtRiskStudents(state).filter((x) => x.isAtRisk);
      const openExisting = new Set(
        (state.adminInbox || [])
          .filter((i) => !i.resolved && i.type === "AT_RISK_STUDENT")
          .map((i) => String(i.title || "").toLowerCase())
      );
      let added = 0;
      for (const item of flagged) {
        const title = `At-Risk Student: ${item.student.fullName}`.slice(0, 120);
        if (openExisting.has(title.toLowerCase())) continue;
        await addDoc(collection(db, "adminInbox"), {
          type: "AT_RISK_STUDENT",
          severity: item.severity === "HIGH" ? "CRITICAL" : "WARNING",
          title,
          message: `${item.reasons.join(" • ")} (${batchDisplayLabel(item.student.board, item.student.grade, item.student.stream, item.student.branch)})`.slice(0, 1000),
          resolved: false,
          createdByUid: state.user.uid,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        added++;
      }
      toast(added ? `Synced ${added} new at-risk alert(s) to Inbox.` : "Inbox is already synced with current at-risk students.");
      return;
    }

    if (act === "open-create-online-test") { state.modal = "CREATE_ONLINE_TEST"; renderModal(); return; }
    if (act === "open-ot-subs") { state.modal = "GRADE_OT_SUBS"; state.modalPayload = { testId: id }; renderModal(); return; }
    if (act === "toggle-ot-status") {
      const t = state.onlineTests.find((x) => x.id === id);
      if (t) {
        const next = t.status === "ACTIVE" ? "CLOSED" : "ACTIVE";
        await updateDoc(doc(db, "onlineTests", id), { status: next, updatedAt: serverTimestamp() });
        toast(next === "CLOSED" ? "Online test closed." : "Online test reopened.");
      }
      return;
    }
    if (act === "delete-ot") {
      if (confirm("Delete this online test?")) {
        await deleteDoc(doc(db, "onlineTests", id));
        toast("Online test deleted.");
      }
      return;
    }

    if (act === "open-publish-paper") { state.modal = "PUBLISH_CHECKED_PAPER"; renderModal(); return; }
    if (act === "open-practice-rule") { state.modal = "PRACTICE_RULE"; renderModal(); return; }
    if (act === "cp-filter") { state.cpFilter = val || "ALL"; render(); return; }
    if (act === "open-practice-pdf") {
      const p = state.checkedPapers.find((x) => x.id === id);
      if (p) await loadChunksAndOpen(`checkedPapers/${p.id}/practiceChunks`, p.practicePdfName || "practice.pdf", "application/pdf");
      return;
    }
    if (act === "set-practice-status") {
      await updateDoc(doc(db, "checkedPapers", id), {
        practiceStatus: val || "COMPLETED",
        updatedAt: serverTimestamp()
      });
      toast(`Practice status set to ${val || "COMPLETED"}.`);
      return;
    }
    if (act === "flag-paper-overdue") {
      const p = state.checkedPapers.find((x) => x.id === id);
      await updateDoc(doc(db, "checkedPapers", id), { practiceStatus: "OVERDUE", updatedAt: serverTimestamp() });
      if (p) {
        await addDoc(collection(db, "adminInbox"), {
          type: "MISSED_PRACTICE_DEADLINE",
          severity: "WARNING",
          title: `Missed Practice: ${p.studentName || "Student"}`.slice(0, 120),
          message: `Practice deadline missed for ${p.testTitle || "Checked Paper"} (${p.subject || ""}).`.slice(0, 1000),
          resolved: false,
          createdByUid: state.user.uid,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      }
      toast("Flagged overdue & alerted Admin Inbox.");
      return;
    }

    if (act === "open-tt-slot") { state.modal = "TIMETABLE_SLOT"; state.modalPayload = { slot: null }; renderModal(); return; }
    if (act === "edit-tt-slot") {
      const slot = state.timetableSlots.find((s) => s.id === id) || null;
      state.modal = "TIMETABLE_SLOT"; state.modalPayload = { slot }; renderModal(); return;
    }
    if (act === "delete-tt-slot" && state.isMainAdmin) {
      if (confirm("Delete this timetable slot?")) {
        await deleteDoc(doc(db, "timetableSlots", id));
        toast("Timetable slot deleted.");
      }
      return;
    }
    if (act === "tt-branch") { state.ttBranchFilter = val || "ALL"; render(); return; }

    if (act === "open-staff-leave") { state.modal = "STAFF_LEAVE"; renderModal(); return; }
    if (act === "leave-filter") { state.leaveFilter = val || "ALL"; render(); return; }
    if (act === "review-leave" && state.isMainAdmin) {
      const status = val === "APPROVED" ? "APPROVED" : "REJECTED";
      const note = prompt(`Optional note for ${status.toLowerCase()} leave:`, "") || "";
      await updateDoc(doc(db, "leaveRequests", id), {
        status,
        reviewerNote: note.slice(0, 300),
        reviewedByUid: state.user.uid,
        reviewedByName: (state.profile.displayName || "Admin").slice(0, 100),
        updatedAt: serverTimestamp()
      });
      toast(`Leave request ${status.toLowerCase()}.`);
      return;
    }

    if (act === "open-create-popup" && state.isMainAdmin) { state.modal = "CREATE_POPUP"; renderModal(); return; }
    if (act === "toggle-popup-active" && state.isMainAdmin) {
      const next = el.dataset.active !== "1";
      await updateDoc(doc(db, "academyPopups", id), { active: next, updatedAt: serverTimestamp() });
      toast(next ? "Popup activated." : "Popup paused.");
      return;
    }
    if (act === "delete-popup" && state.isMainAdmin) {
      if (confirm("Delete this popup permanently?")) {
        await deleteDoc(doc(db, "academyPopups", id));
        toast("Popup deleted.");
      }
      return;
    }
    if (act === "ai-print-report") {
      if (!state.aiCheckerReport) { toast("No checked report yet.", true); return; }
      printAiCheckedReportHtml(state.aiCheckerReport, state.aiCheckerMeta || {}, state.aiAnnotatedUrls || []);
      return;
    }
    if (act === "ai-reset-checker") {
      state.aiCheckerReport = null;
      state.aiCheckerMeta = null;
      state.aiAnnotatedUrls = [];
      state.aiCheckerError = "";
      render();
      return;
    }
    if (act === "ai-clear-doubt") {
      state.aiDoubtMessages = [];
      state.aiDoubtError = "";
      render();
      return;
    }
    if (act === "ai-adjust-mark") {
      const isTeacher = state.profile?.role === "TEACHER" || state.isMainAdmin;
      if (!isTeacher || state.aiCheckerMeta?.isStudent) { toast("Students cannot adjust marks.", true); return; }
      const r = state.aiCheckerReport;
      const idx = Number(el.dataset.idx);
      const delta = Number(el.dataset.delta);
      if (!r || !Array.isArray(r.questions) || !r.questions[idx]) return;
      const q = r.questions[idx];
      const maxM = Math.max(0.5, Number(q.maxMarks) || 0.5);
      const newMarks = Math.max(0, Math.min(maxM, Math.round(((Number(q.marksAwarded) || 0) + delta) * 2) / 2));
      q.marksAwarded = newMarks;
      q.marksCut = Math.max(0, Math.round((maxM - newMarks) * 2) / 2);
      q.status = newMarks >= maxM ? "CORRECT" : newMarks > 0 ? "PARTIAL" : q.status === "BLANK" ? "BLANK" : "WRONG";
      const sumGot = Math.round(r.questions.reduce((acc, it) => acc + (Number(it.marksAwarded) || 0), 0) * 2) / 2;
      const sumMax = Math.max(Number(r.totalMax) || 0, r.questions.reduce((acc, it) => acc + (Number(it.maxMarks) || 0), 0), sumGot);
      r.totalObtained = sumGot;
      r.totalMax = sumMax;
      const pct = sumMax > 0 ? Math.round((sumGot / sumMax) * 100) : 0;
      r.overallGrade = computeGradeLabel(pct);
      render();
      return;
    }
    if (act === "ai-save-result") {
      const isTeacher = state.profile?.role === "TEACHER" || state.isMainAdmin;
      if (!isTeacher || state.aiCheckerMeta?.isStudent) { toast("Only teachers can save official marks.", true); return; }
      const r = state.aiCheckerReport;
      const meta = state.aiCheckerMeta || {};
      const stu = state.students.find((s) => s.id === meta.studentId);
      if (!r || !stu) { state.aiCheckerError = "Select a student first using 'Link / Change Student'."; render(); return; }
      const pct = r.totalMax > 0 ? Math.round((r.totalObtained / r.totalMax) * 100) : 0;
      state.aiCheckerBusy = true; state.aiCheckerError = ""; render();
      try {
        await addDoc(collection(db, "testResults"), {
          testTitle: String(meta.testTitle || "AI Checked Test").slice(0, 120),
          subject: String(meta.subject || "General").slice(0, 60),
          board: stu.board || "CBSE",
          grade: Number(stu.grade) || 10,
          stream: stu.stream || "FOUNDATION",
          studentId: stu.id,
          studentOwnerUid: stu.ownerUid,
          studentName: stu.fullName || "Student",
          marksObtained: Number(r.totalObtained) || 0,
          maxMarks: Math.max(1, Number(r.totalMax) || 1),
          percentage: pct,
          gradeLabel: computeGradeLabel(pct),
          examDate: todayIso(),
          remarks: `${AI_CHECKER_HEADER} (${r.overallGrade}): ${r.overallSummary || ""}`.slice(0, 300),
          publishedByUid: state.user.uid,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        toast(`Saved ${r.totalObtained}/${r.totalMax} to ${stu.fullName}'s results!`);
      } finally {
        state.aiCheckerBusy = false; render();
      }
      return;
    }
    if (act === "ai-publish-practice") {
      const isTeacher = state.profile?.role === "TEACHER" || state.isMainAdmin;
      if (!isTeacher || state.aiCheckerMeta?.isStudent) { toast("Only teachers can publish checked papers.", true); return; }
      const r = state.aiCheckerReport;
      const meta = state.aiCheckerMeta || {};
      const stu = state.students.find((s) => s.id === meta.studentId);
      if (!r || !stu) { state.aiCheckerError = "Select a student first using 'Link / Change Student'."; render(); return; }
      const wrongQs = (r.questions || []).filter((q) => q.status !== "CORRECT");
      const practiceLines = wrongQs.flatMap((q) =>
        (q.practiceQuestions || []).map((pq) => `${q.section ? `${q.section} ` : ""}${q.qNo}${q.subPart ? ` ${q.subPart}` : ""}: ${pq.question}${pq.finalAnswer ? ` [Ans: ${pq.finalAnswer}]` : ""}`)
      );
      const rule = state.practiceRule;
      let deadlineTs = Timestamp.fromMillis(Date.now() + 48 * 3600000);
      if (rule?.mode === "FIXED_DATE" && rule.fixedDeadlineAt) deadlineTs = rule.fixedDeadlineAt;
      else if (rule?.deadlineHours) deadlineTs = Timestamp.fromMillis(Date.now() + Math.max(1, Number(rule.deadlineHours)) * 3600000);
      state.aiCheckerBusy = true; state.aiCheckerError = ""; render();
      try {
        await addDoc(collection(db, "checkedPapers"), {
          publishedByUid: state.user.uid,
          testTitle: String(meta.testTitle || "AI Checked Test").slice(0, 120),
          subject: String(meta.subject || "General").slice(0, 60),
          board: stu.board || "CBSE",
          grade: Number(stu.grade) || 10,
          stream: stu.stream || "FOUNDATION",
          branch: stu.branch || "GGC",
          studentId: stu.id,
          studentOwnerUid: stu.ownerUid,
          studentName: stu.fullName || "Student",
          marksObtained: Number(r.totalObtained) || 0,
          maxMarks: Math.max(1, Number(r.totalMax) || 1),
          teacherFeedback: `${AI_CHECKER_HEADER}: ${r.overallSummary || ""}`.slice(0, 1000),
          questionsJson: JSON.stringify(wrongQs.map((q) => ({
            qNo: `${q.section ? `${q.section} • ` : ""}${q.qNo}${q.subPart ? ` ${q.subPart}` : ""}`,
            question: q.questionSnippet || "",
            isCorrect: false,
            marksAwarded: Number(q.marksAwarded) || 0,
            maxMarks: Number(q.maxMarks) || 1,
            feedback: q.deductionReason || q.feedback || ""
          }))),
          practiceQuestionsJson: JSON.stringify(practiceLines),
          practiceDeadlineAt: practiceLines.length ? deadlineTs : null,
          practiceStatus: practiceLines.length ? "PENDING" : "NONE",
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
        toast(`Published checked paper & ${practiceLines.length} practice Q(s) to ${stu.fullName}!`);
      } finally {
        state.aiCheckerBusy = false; render();
      }
      return;
    }
  } catch (err) {
    toast(err.message || "Action failed.", true);
  }
});

// ---------- Delegated Input / Change Events ----------
document.addEventListener("change", (e) => {
  if (e.target.id === "doubt-subject-select") { state.doubtSubject = e.target.value; render(); }
  else if (e.target.dataset?.act === "ai-pick-student") {
    if (state.aiCheckerMeta) state.aiCheckerMeta.studentId = e.target.value;
    state.aiCheckerStudentId = e.target.value;
    render();
  }
  else if (e.target.id === "att-date") { state.attDate = e.target.value; state.attMarks = {}; render(); }
  else if (e.target.id === "att-board") { state.attBoard = e.target.value; state.attMarks = {}; render(); }
  else if (e.target.id === "att-batch") { state.attBatchId = e.target.value; state.attMarks = {}; render(); }
  else if (e.target.id === "onboard-grade") { state.onboardGrade = Number(e.target.value); render(); }
  else if (e.target.id === "qb-grade") { state.qbGrade = e.target.value; render(); }
  else if (e.target.id === "qb-subject") { state.qbSubject = e.target.value; render(); }
  else if (e.target.id === "qb-section") { state.qbSection = e.target.value; render(); }
  else if (e.target.id === "quiz-grade") {
    const box = document.getElementById("quiz-stream-box");
    const g = Number(e.target.value) || 0;
    if (box) box.style.display = (g === 11 || g === 12) ? "flex" : "none";
  } else if (e.target.dataset?.streamToggle) {
    const wrap = document.getElementById(`${e.target.dataset.streamToggle}-stream-wrap`);
    const g = Number(e.target.value) || 0;
    if (wrap) wrap.style.display = (g === 11 || g === 12) ? "" : "none";
  } else if (e.target.name === "targetStreams" && e.target.type === "checkbox") {
    const container = e.target.closest(".stream-check-grid");
    if (container) {
      const boxes = [...container.querySelectorAll('input[name="targetStreams"]')];
      const allBox = boxes.find((b) => b.value === "ALL");
      const specifics = boxes.filter((b) => b.value !== "ALL");
      if (e.target.value === "ALL" && e.target.checked) {
        specifics.forEach((b) => { b.checked = false; });
      } else if (e.target.value !== "ALL" && e.target.checked && allBox) {
        allBox.checked = false;
      } else if (!boxes.some((b) => b.checked) && allBox) {
        allBox.checked = true;
      }
      if (specifics.length && specifics.every((b) => b.checked) && allBox) {
        specifics.forEach((b) => { b.checked = false; });
        allBox.checked = true;
      }
    }
  } else if (e.target.name === "teacherBranches" && e.target.type === "checkbox") {
    const container = e.target.closest(".stream-check-grid");
    if (container && !e.target.checked) {
      const boxes = [...container.querySelectorAll('input[name="teacherBranches"]')];
      if (!boxes.some((b) => b.checked)) {
        e.target.checked = true;
        toast("At least one branch must remain selected.");
      }
    }
  }
});
document.addEventListener("input", (e) => {
  if (e.target.id === "att-subject") state.attSubject = e.target.value;
  else if (e.target.id === "rzp-amount") state.rzpAmount = e.target.value;
  else if (e.target.id === "rzp-note") state.rzpNote = e.target.value;
  else if (e.target.id === "dir-search") { state.dirSearch = e.target.value; render(); }
  else if (e.target.id === "qb-search") { state.qbSearch = e.target.value; render(); }
  else if (e.target.id === "global-stu-search") {
    state.dirSearch = e.target.value;
    state.teacherTab = "FEES";
    state.dirViewMode = "TABLE";
    render();
    const inp = document.getElementById("global-stu-search");
    if (inp) { inp.focus(); inp.setSelectionRange(inp.value.length, inp.value.length); }
  }
});

// ---------- Delegated Form Submits ----------
document.addEventListener("submit", async (e) => {
  const form = e.target;
  if (!(form instanceof HTMLFormElement)) return;
  e.preventDefault();
  const fd = new FormData(form);
  const g = (k) => String(fd.get(k) || "").trim();
  const resolveSingleStream = (gradeVal) => {
    const gn = Number(gradeVal) || 0;
    if (gn !== 11 && gn !== 12) return "FOUNDATION";
    const s = g("stream").toUpperCase();
    return ["SCIENCE", "COMMERCE", "HUMANITIES"].includes(s) ? s : "SCIENCE";
  };
  const resolveMultiStreamTargets = (gradeVal) => {
    const gn = Number(gradeVal) || 0;
    if (gn !== 11 && gn !== 12) {
      return { stream: "FOUNDATION", targetStreams: ["FOUNDATION"] };
    }
    const picked = fd.getAll("targetStreams").map((v) => String(v).toUpperCase()).filter(Boolean);
    const specifics = picked.filter((v) => ["SCIENCE", "COMMERCE", "HUMANITIES"].includes(v));
    if (picked.includes("ALL") || specifics.length === 0 || specifics.length === 3) {
      return { stream: "ALL", targetStreams: ["ALL"] };
    }
    return { stream: specifics.length === 1 ? specifics[0] : "ALL", targetStreams: specifics };
  };

  try {
    if (form.id === "form-auth") {
      const username = normalizeUsername(g("username"));
      if (!isValidUsername(username)) { state.authError = "Use 3–24 letters, numbers, dots, underscores, or hyphens."; render(); return; }
      const email = usernameToAuthEmail(username);
      const pw = String(fd.get("password") || "");
      state.authBusy = true; state.authError = ""; render();
      try {
        if (state.authMode === "SIGN_IN") await signInWithEmailAndPassword(auth, email, pw);
        else {
          const cred = await createUserWithEmailAndPassword(auth, email, pw);
          await updateProfile(cred.user, { displayName: g("displayName") });
        }
      } catch (err) { state.authError = err.message || "Authentication failed."; }
      finally { state.authBusy = false; render(); }
      return;
    }

    if (form.id === "form-onboarding") {
      const isTeacher = state.onboardRole === "TEACHER";
      const isParent = state.onboardRole === "PARENT";
      const name = g("displayName"), branch = g("branch") || "GGC";
      if (isTeacher) {
        const selectedBranches = [...form.querySelectorAll('input[name="teacherBranches"]:checked')]
          .map((el) => el.value)
          .filter((b) => b in BRANCHES);
        if (selectedBranches.length === 0) { toast("Please select at least one branch."); return; }
        const primaryBranch = selectedBranches[0];
        const roleStatus = state.isMainAdmin ? "APPROVED" : "PENDING";
        await setDoc(doc(db, "users", state.user.uid), {
          uid: state.user.uid, role: "TEACHER", roleStatus, displayName: name,
          email: state.user.email || "", branch: primaryBranch, branches: selectedBranches,
          subjects: g("subjects"),
          profileComplete: true, alertsEnabled: true, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
        });
        if (roleStatus === "APPROVED") {
          await setDoc(doc(db, "facultyDirectory", state.user.uid), {
            uid: state.user.uid, displayName: name, subjects: g("subjects"),
            branch: primaryBranch, branches: selectedBranches, active: true, updatedAt: serverTimestamp()
          });
        }
        toast(roleStatus === "APPROVED" ? "Faculty portal ready!" : "Request submitted for Admin approval.");
      } else if (isParent) {
        await setDoc(doc(db, "users", state.user.uid), {
          uid: state.user.uid, role: "PARENT", roleStatus: "APPROVED", displayName: name,
          email: state.user.email || "", branch, parentPhone: g("parentPhone"), childHint: g("childHint") || "",
          linkedStudentIds: [], linkedStudentOwnerUids: [],
          profileComplete: true, alertsEnabled: true, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
        });
        toast("Parent account ready! Awaiting admin link.");
      } else {
        const board = g("board"), grade = Number(g("grade")) || 10, stream = resolveSingleStream(grade);
        const studentPhone = g("studentPhone"), parentPhone = g("parentPhone"), address = g("address"), rollNumber = g("rollNumber");
        const batch = writeBatch(db);
        batch.set(doc(db, "users", state.user.uid), {
          uid: state.user.uid, role: "STUDENT", roleStatus: "APPROVED", displayName: name,
          email: state.user.email || "", branch, board, grade, stream, studentPhone, parentPhone, address, rollNumber,
          profileComplete: true, alertsEnabled: true, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
        });
        batch.set(doc(db, "students", state.user.uid), {
          ownerUid: state.user.uid, fullName: name, rollNumber, board, grade, stream, branch,
          studentPhone, parentPhone, address, totalAnnualFee: 0, paidFee: 0, feeStatus: "PENDING",
          attendancePresent: 0, attendanceTotal: 0, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
        });
        await batch.commit();
        toast("Welcome to Anadkat Academy!");
      }
      return;
    }

    if (form.id === "form-rzp-pay") {
      const amt = Math.round(Number(g("amountInr")) || 0);
      if (amt < 1 || amt > 500000) { toast("Enter an amount between ₹1 and ₹5,00,000.", true); return; }
      await startRazorpayCheckout(amt, g("installmentLabel") || "Tuition Fee Installment");
      return;
    }

    if (form.id === "form-razorpay-config") {
      const webAppUrl = g("webAppUrl"), adminSecret = g("adminSecret");
      if (!isValidAppsScriptUrl(webAppUrl)) { toast("Enter a valid Apps Script /exec URL.", true); return; }
      const ping = await postToBridge(webAppUrl, { action: "ping" });
      const batch = writeBatch(db);
      batch.set(doc(db, "academyConfig", "razorpayBridge"), {
        webAppUrl, keyId: String(ping.keyId || ""), mode: ping.mode === "live" ? "live" : "test",
        updatedAt: serverTimestamp(), updatedByUid: state.user.uid
      });
      batch.set(doc(db, "academyConfig", "razorpayAdmin"), {
        adminSecret, updatedAt: serverTimestamp(), updatedByUid: state.user.uid
      });
      await batch.commit();
      state.modal = null; renderModal();
      toast(`Razorpay connected (${String(ping.mode || "test").toUpperCase()} mode)!`);
      return;
    }

    if (form.id === "form-drive-config") {
      const webAppUrl = g("webAppUrl"), bridgeSecret = g("bridgeSecret"), ownerEmail = g("ownerEmail");
      if (!isValidAppsScriptUrl(webAppUrl)) { toast("Enter a valid Apps Script /exec URL.", true); return; }
      await postToBridge(webAppUrl, { action: "ping", secret: bridgeSecret });
      await setDoc(doc(db, "academyConfig", "driveBridge"), {
        webAppUrl, bridgeSecret, ownerEmail, updatedAt: serverTimestamp(), updatedByUid: state.user.uid
      });
      state.modal = null; renderModal();
      toast("Shared 5 TB Google Drive connected!");
      return;
    }

    if (form.id === "form-ai-config") {
      const webAppUrl = g("webAppUrl");
      const enabled = Boolean(form.querySelector('input[name="enabled"]')?.checked);
      if (!isValidAppsScriptUrl(webAppUrl)) { toast("Enter a valid Apps Script /exec URL.", true); return; }
      const ping = await postToBridge(webAppUrl, { action: "ping" });
      await setDoc(doc(db, "academyConfig", "aiBridge"), {
        webAppUrl, enabled, updatedAt: serverTimestamp(), updatedByUid: state.user.uid
      });
      state.modal = null; renderModal();
      toast(ping.message || "Gemini AI Bridge saved!");
      return;
    }

    if (form.id === "form-new-doubt") {
      const subject = g("subject");
      const [teacherUid, teacherName] = g("teacherUid").split("|");
      const message = g("message");
      const file = form.querySelector('input[name="attachment"]')?.files?.[0];
      if (!message && !file) { toast("Write a message or attach a photo/PDF.", true); return; }
      toast("Uploading doubt…");
      const encoded = file ? await encodeFileToChunks(file) : null;
      const ref = await addDoc(collection(db, "teacherDoubts"), {
        studentOwnerUid: state.user.uid, studentName: state.profile.displayName,
        board: state.profile.board, grade: Number(state.profile.grade), stream: state.profile.stream, branch: state.profile.branch || "GGC",
        subject, teacherUid, teacherName, message,
        attachmentName: encoded?.fileName || "", attachmentMimeType: encoded?.mimeType || "",
        attachmentSizeBytes: encoded?.sizeBytes || 0, attachmentChunkCount: encoded?.chunks.length || 0,
        status: "PENDING", solutionNote: "", solutionFileName: "", solutionMimeType: "",
        solutionSizeBytes: 0, solutionChunkCount: 0, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      if (encoded?.chunks.length) await writeChunks(`teacherDoubts/${ref.id}/questionChunks`, encoded.chunks, state.user.uid);
      form.reset(); toast("Doubt sent to teacher!"); return;
    }

    if (form.id === "form-followup-doubt") {
      await updateDoc(doc(db, "teacherDoubts", g("doubtId")), {
        followUpMessage: g("followUpMessage"), followUpAt: serverTimestamp(), status: "PENDING", updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Follow-up sent!"); return;
    }

    if (form.id === "form-solve-doubt") {
      const doubt = state.doubts.find((d) => d.id === g("doubtId"));
      const note = g("solutionNote");
      const pdfFile = form.querySelector('input[name="solutionPdf"]')?.files?.[0];
      const videoFile = form.querySelector('input[name="solutionVideo"]')?.files?.[0];
      const pastedLink = g("videoDriveLink");
      const autoPdf = fd.get("autoPdf") === "1";
      const btn = document.getElementById("solve-submit-btn");
      const statusEl = document.getElementById("video-upload-status");
      if (btn) btn.disabled = true;

      let encoded = null;
      if (pdfFile) encoded = await encodeFileToChunks(pdfFile);
      else if (autoPdf && note) encoded = buildTextSolutionPdf(`${doubt.subject} Solution`, `Solved by ${state.profile.displayName} • Student: ${doubt.studentName}`, note);

      let videoUpdate = {};
      if (videoFile) {
        const up = await uploadVideoToDriveBridge(state.driveBridge, videoFile, (pct, msg) => {
          if (statusEl) statusEl.textContent = `${msg} (${pct}%)`;
        });
        videoUpdate = {
          solutionVideoDriveFileId: up.fileId, solutionVideoUrl: up.viewUrl,
          solutionVideoName: up.fileName, solutionVideoMimeType: up.mimeType, solutionVideoSizeBytes: up.sizeBytes,
          videoFirstViewedAt: null, videoDeleteAfter: null, videoDeletedAt: null
        };
      } else if (pastedLink) {
        const fid = extractDriveFileId(pastedLink);
        if (fid) {
          videoUpdate = {
            solutionVideoDriveFileId: fid,
            solutionVideoUrl: `https://drive.google.com/file/d/${fid}/view`,
            solutionVideoName: doubt.solutionVideoName || "video_explanation.mp4",
            solutionVideoMimeType: "video/mp4",
            videoDeletedAt: null
          };
        }
      }

      if (!note && !encoded && !videoUpdate.solutionVideoDriveFileId) {
        if (btn) btn.disabled = false;
        toast("Add written steps, a PDF, or a video explanation.", true); return;
      }

      await updateDoc(doc(db, "teacherDoubts", doubt.id), {
        status: "SOLVED", solutionNote: note,
        ...(encoded ? {
          solutionFileName: encoded.fileName, solutionMimeType: "application/pdf",
          solutionSizeBytes: encoded.sizeBytes, solutionChunkCount: encoded.chunks.length
        } : {}),
        ...videoUpdate,
        solvedByUid: state.user.uid, solvedByName: state.profile.displayName,
        solvedAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      if (encoded?.chunks.length) await writeChunks(`teacherDoubts/${doubt.id}/solutionChunks`, encoded.chunks, state.user.uid);
      await queuePush({
        type: "DOUBT_ALERT", title: `${doubt.subject} Doubt Solved`,
        message: `${state.profile.displayName} sent your solution${videoUpdate.solutionVideoDriveFileId ? " video" : encoded ? " PDF" : ""}.`,
        student: { ownerUid: doubt.studentOwnerUid, id: doubt.studentOwnerUid }
      });
      state.modal = null; renderModal(); toast("Solution sent & student alerted!"); return;
    }

    if (form.id === "form-edit-student-profile") {
      const gradeVal = Number(g("grade"));
      const data = {
        displayName: g("displayName"), branch: g("branch"), board: g("board"),
        grade: gradeVal, stream: resolveSingleStream(gradeVal), studentPhone: g("studentPhone"),
        parentPhone: g("parentPhone"), rollNumber: g("rollNumber"), address: g("address"), updatedAt: serverTimestamp()
      };
      await updateDoc(doc(db, "users", state.user.uid), data);
      if (state.student) {
        await updateDoc(doc(db, "students", state.student.id), {
          fullName: data.displayName, branch: data.branch, board: data.board, grade: data.grade,
          stream: data.stream, studentPhone: data.studentPhone, parentPhone: data.parentPhone,
          rollNumber: data.rollNumber, address: data.address, updatedAt: serverTimestamp()
        });
      }
      state.modal = null; renderModal(); toast("Profile updated."); return;
    }

    if (form.id === "form-edit-student") {
      const gradeVal = Number(g("grade"));
      await updateDoc(doc(db, "students", g("studentId")), {
        fullName: g("fullName"), branch: g("branch"), board: g("board"),
        grade: gradeVal, stream: resolveSingleStream(gradeVal), studentPhone: g("studentPhone"),
        parentPhone: g("parentPhone"), rollNumber: g("rollNumber"), address: g("address"), updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Student details updated."); return;
    }

    if (form.id === "form-edit-teacher-profile") {
      const displayName = g("displayName"), subjects = g("subjects");
      const selectedBranches = [...form.querySelectorAll('input[name="teacherBranches"]:checked')]
        .map((el) => el.value)
        .filter((b) => b in BRANCHES);
      if (selectedBranches.length === 0) { toast("Please select at least one branch."); return; }
      const primaryBranch = selectedBranches[0];
      await updateDoc(doc(db, "users", state.user.uid), {
        displayName, branch: primaryBranch, branches: selectedBranches, subjects, updatedAt: serverTimestamp()
      });
      await setDoc(doc(db, "facultyDirectory", state.user.uid), {
        uid: state.user.uid, displayName, branch: primaryBranch, branches: selectedBranches, subjects, active: true, updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Profile & faculty directory updated."); return;
    }

    if (form.id === "form-save-batch") {
      const batchId = g("batchId");
      const gradeVal = Number(g("grade"));
      const data = {
        name: g("name"), branch: g("branch"), board: g("board"), grade: gradeVal,
        stream: resolveSingleStream(gradeVal), schedule: g("schedule"), subjects: g("subjects"), updatedAt: serverTimestamp()
      };
      if (batchId) await updateDoc(doc(db, "batches", batchId), data);
      else await addDoc(collection(db, "batches"), { ...data, teacherUid: state.user.uid, createdAt: serverTimestamp() });
      state.editingBatch = null; renderModal(); toast(batchId ? "Batch updated." : "Batch created."); return;
    }

    if (form.id === "form-create-admin") {
      const raw = g("email").trim().toLowerCase();
      let email = raw;
      if (!raw.includes("@")) {
        const cleanUser = normalizeUsername(raw.replace(/^@+/, ""));
        if (!isValidUsername(cleanUser)) {
          toast("Enter a valid Google email or academy username (3–24 chars).", true);
          return;
        }
        email = usernameToAuthEmail(cleanUser);
      } else if (!/^[a-z0-9._%+\-]+@[a-z0-9.\-]+\.[a-z]{2,}$/.test(raw)) {
        toast("Enter a valid Google email or academy username.", true);
        return;
      }
      if (isPrimaryAdminEmail(email)) { toast("That is already a Primary Owner Admin email.", true); return; }
      await setDoc(doc(db, "adminAccounts", emailToAdminDocId(email)), {
        email, displayName: g("displayName"), branch: g("branch"), note: g("note"),
        active: true, addedByUid: state.user.uid, addedByName: state.profile.displayName,
        createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Co-Admin added!"); return;
    }

    if (form.id === "form-upload-submission") {
      const file = form.querySelector('input[name="file"]')?.files?.[0];
      if (!file) { toast("Select a PDF file.", true); return; }
      const encoded = await encodeFileToChunks(file);
      const hwId = g("homeworkId");
      const subId = sanitizeId(`${hwId}_${state.user.uid}`);
      await setDoc(doc(db, "homeworkSubmissions", subId), {
        homeworkId: hwId, batchId: g("batchId"), studentId: state.student?.id || state.user.uid,
        studentOwnerUid: state.user.uid, studentName: state.profile.displayName, rollNumber: state.profile.rollNumber || "",
        fileName: encoded.fileName, mimeType: "application/pdf", fileSizeBytes: encoded.sizeBytes,
        chunkCount: encoded.chunks.length, studentNote: g("studentNote"), status: "SUBMITTED",
        submittedAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      await writeChunks(`homeworkSubmissions/${subId}/chunks`, encoded.chunks, state.user.uid);
      state.modal = null; renderModal(); toast("Homework PDF submitted!"); return;
    }

    if (form.id === "form-create-hw") {
      const file = form.querySelector('input[name="attachment"]')?.files?.[0];
      const encoded = file ? await encodeFileToChunks(file) : null;
      const gradeVal = Number(g("grade"));
      const tgt = resolveMultiStreamTargets(gradeVal);
      const ref = await addDoc(collection(db, "homework"), {
        title: g("title"), subject: g("subject"), dueDate: g("dueDate"), board: g("board"),
        grade: gradeVal, stream: tgt.stream, targetStreams: tgt.targetStreams, submissionType: g("submissionType"),
        batchId: g("batchId"), instructions: g("instructions"),
        attachmentName: encoded?.fileName || "", attachmentMimeType: encoded?.mimeType || "",
        attachmentSizeBytes: encoded?.sizeBytes || 0, attachmentChunkCount: encoded?.chunks.length || 0,
        authorUid: state.user.uid, authorName: state.profile.displayName,
        createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      if (encoded?.chunks.length) await writeChunks(`homework/${ref.id}/chunks`, encoded.chunks, state.user.uid);
      state.modal = null; renderModal(); toast("Homework posted!"); return;
    }

    if (form.classList.contains("form-review-sub")) {
      await updateDoc(doc(db, "homeworkSubmissions", form.dataset.id), {
        status: g("status"), teacherFeedback: g("teacherFeedback"), reviewedAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      toast("Review saved."); return;
    }

    if (form.id === "form-publish-result" || form.id === "form-publish-result-inline") {
      const stu = state.students.find((s) => s.id === g("studentId"));
      const marks = Number(g("marksObtained")), maxMarks = Number(g("maxMarks"));
      if (!stu || maxMarks <= 0 || marks > maxMarks) { toast("Check marks and student selection.", true); return; }
      const pct = Math.round((marks / maxMarks) * 100);
      await addDoc(collection(db, "testResults"), {
        testTitle: g("testTitle"), subject: g("subject"), board: stu.board, grade: Number(stu.grade), stream: stu.stream,
        studentId: stu.id, studentOwnerUid: stu.ownerUid, studentName: stu.fullName,
        marksObtained: marks, maxMarks, percentage: pct, gradeLabel: computeGradeLabel(pct),
        examDate: g("examDate"), remarks: g("remarks"), publishedByUid: state.user.uid,
        createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      if (form.id === "form-publish-result") { state.modal = null; renderModal(); }
      else form.reset();
      toast("Result published!"); return;
    }

    if (form.id === "form-ai-check-paper") {
      const aiBridgeUrl = state.aiBridge?.enabled !== false ? state.aiBridge?.webAppUrl : "";
      if (!aiBridgeUrl && !functions) {
        state.aiCheckerError = "AI is not configured yet. Ask Admin to connect Gemini AI Bridge under More → Gemini AI Bridge (Free).";
        render(); return;
      }
      const isTeacher = state.profile?.role === "TEACHER" || state.isMainAdmin;
      const isStudentSelfCheck = !isTeacher;
      const qInput = form.querySelector('input[name="questionFiles"]');
      const aInput = form.querySelector('input[name="answerFiles"]');
      const qFiles = qInput?.files ? [...qInput.files] : [];
      const aFiles = aInput?.files ? [...aInput.files] : [];
      if (aFiles.length === 0) {
        state.aiCheckerError = "Please attach at least 1 answer sheet PDF or photo.";
        render(); return;
      }
      const testTitle = g("testTitle") || (isStudentSelfCheck ? "Practice Self-Check" : "Class Test");
      const subject = g("subject") || "General";
      const board = g("board") || state.profile?.board || "CBSE";
      const maxMarks = Number(g("maxMarks")) || 25;
      const strictness = g("strictness") || "STANDARD";
      const answerKeyNotes = g("answerKeyNotes");
      const studentId = isStudentSelfCheck ? "" : g("studentId");

      state.aiCheckerTestTitle = testTitle;
      state.aiCheckerSubject = subject;
      state.aiCheckerBoard = board;
      state.aiCheckerMaxMarks = String(maxMarks);
      state.aiCheckerStrictness = strictness;
      state.aiCheckerNotes = answerKeyNotes;
      state.aiCheckerStudentId = studentId;
      state.aiCheckerBusy = true;
      state.aiCheckerError = "";
      render();

      try {
        const filesPayload = await readFilesAsAiPayload(qFiles, aFiles);
        const stu = studentId ? state.students.find((s) => s.id === studentId) : null;
        const resolvedBoard = stu ? `${stu.board || board}` : board;
        const reqPayload = {
          files: filesPayload.map((f) => ({
            fileName: f.fileName,
            mimeType: f.mimeType,
            dataBase64: f.dataBase64,
            role: f.role
          })),
          board: resolvedBoard,
          grade: String(stu?.grade || state.profile?.grade || ""),
          subject,
          testTitle,
          maxMarks,
          strictness,
          answerKeyNotes,
          isStudentSelfCheck
        };
        let report;
        if (aiBridgeUrl) {
          const idToken = state.user ? await state.user.getIdToken() : "";
          const bridgeRes = await postToBridge(aiBridgeUrl, {
            action: "aiCheckPaper",
            idToken,
            ...reqPayload
          }, { timeoutMs: 110000 });
          report = bridgeRes.report;
        } else {
          const fn = httpsCallable(functions, "aiCheckPaper", { timeout: 120000 });
          const res = await fn(reqPayload);
          report = res.data;
        }
        const meta = {
          testTitle,
          subject,
          board: resolvedBoard,
          studentId,
          studentName: isStudentSelfCheck ? (state.profile?.displayName || "Student") : (stu?.fullName || ""),
          isStudent: isStudentSelfCheck
        };
        const answerPreviews = filesPayload.filter((f) => f.role === "ANSWER_SHEET");
        const annotated = await generateRedInkAnnotatedSheets(report, answerPreviews, meta);
        state.aiCheckerReport = report;
        state.aiCheckerMeta = meta;
        state.aiAnnotatedUrls = annotated;
        toast("AI paper checking complete!");
      } catch (err) {
        const msg = err?.message || "AI checking failed.";
        state.aiCheckerError = !aiBridgeUrl && (msg.includes("internal") || msg.includes("not-found") || msg.includes("CORS"))
          ? `${msg} (Connect the free Apps Script bridge under Admin → More → Gemini AI Bridge (Free), or deploy Cloud Functions on Blaze.)`
          : msg;
        toast("AI checking failed.", true);
      } finally {
        state.aiCheckerBusy = false;
        render();
      }
      return;
    }

    if (form.id === "form-ai-ask-doubt") {
      const aiBridgeUrl = state.aiBridge?.enabled !== false ? state.aiBridge?.webAppUrl : "";
      if (!aiBridgeUrl && !functions) {
        state.aiDoubtError = "AI is not configured yet. Ask Admin to connect Gemini AI Bridge under More → Gemini AI Bridge (Free).";
        render(); return;
      }
      const subject = g("subject") || "General";
      const questionText = g("questionText");
      const fileInput = form.querySelector('input[name="attachment"]');
      const file = fileInput?.files?.[0] || null;
      if (!questionText && !file) {
        state.aiDoubtError = "Type a question or attach a photo/PDF first.";
        render(); return;
      }
      state.aiDoubtSubject = subject;
      state.aiDoubtBusy = true;
      state.aiDoubtError = "";
      const userTurn = {
        role: "user",
        text: questionText || "Please solve the attached problem step by step.",
        attachmentName: file ? file.name : ""
      };
      const historyForCall = (state.aiDoubtMessages || []).slice(-10).map((m) => ({ role: m.role, text: m.text }));
      state.aiDoubtMessages = [...(state.aiDoubtMessages || []), userTurn];
      render();
      try {
        const attachment = file ? await readSingleFileForAi(file, "ANSWER_SHEET") : null;
        const reqPayload = {
          subject,
          board: state.profile?.board || "CBSE",
          grade: String(state.profile?.grade || ""),
          questionText,
          history: historyForCall,
          attachment: attachment ? { mimeType: attachment.mimeType, dataBase64: attachment.dataBase64 } : null
        };
        let reply;
        if (aiBridgeUrl) {
          const idToken = state.user ? await state.user.getIdToken() : "";
          const bridgeRes = await postToBridge(aiBridgeUrl, {
            action: "aiAskDoubt",
            idToken,
            ...reqPayload
          }, { timeoutMs: 50000 });
          reply = bridgeRes.reply || "No response received.";
        } else {
          const fn = httpsCallable(functions, "aiAskDoubt", { timeout: 90000 });
          const res = await fn(reqPayload);
          reply = res.data?.reply || "No response received.";
        }
        state.aiDoubtMessages = [...state.aiDoubtMessages, { role: "model", text: reply }];
        form.reset();
      } catch (err) {
        const msg = err?.message || "Failed to reach AI MIT Sir.";
        state.aiDoubtError = !aiBridgeUrl && (msg.includes("internal") || msg.includes("not-found") || msg.includes("CORS"))
          ? `${msg} (Connect the free Apps Script bridge under Admin → More → Gemini AI Bridge (Free), or deploy Cloud Functions on Blaze.)`
          : msg;
        toast("AI request failed.", true);
      } finally {
        state.aiDoubtBusy = false;
        render();
      }
      return;
    }

    if (form.id === "form-edit-result") {
      const marks = Number(g("marksObtained")), maxMarks = Number(g("maxMarks"));
      if (maxMarks <= 0 || marks > maxMarks) { toast("Check marks.", true); return; }
      const pct = Math.round((marks / maxMarks) * 100);
      await updateDoc(doc(db, "testResults", g("resultId")), {
        testTitle: g("testTitle"), subject: g("subject"), marksObtained: marks, maxMarks,
        percentage: pct, gradeLabel: computeGradeLabel(pct), examDate: g("examDate"),
        remarks: g("remarks"), updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Result updated."); return;
    }

    if (form.id === "form-post-update") {
      const gradeVal = Number(g("targetGrade"));
      const tgt = gradeVal === 0 ? { stream: "ALL", targetStreams: ["ALL"] } : resolveMultiStreamTargets(gradeVal);
      await addDoc(collection(db, "examUpdates"), {
        title: g("title"), category: g("category"), examDate: g("examDate"),
        targetBoard: g("targetBoard"), targetGrade: gradeVal, targetStream: tgt.stream, targetStreams: tgt.targetStreams,
        message: g("message"), important: fd.get("important") === "1",
        authorUid: state.user.uid, authorName: state.profile.displayName, createdAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Notice broadcast!"); return;
    }

    if (form.id === "form-edit-update") {
      await updateDoc(doc(db, "examUpdates", g("updateId")), {
        title: g("title"), category: g("category"), examDate: g("examDate"),
        message: g("message"), important: fd.get("important") === "1", updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Notice updated."); return;
    }

    if (form.id === "form-request-test") {
      const gradeVal = Number(g("grade"));
      await addDoc(collection(db, "testRequests"), {
        requesterUid: state.user.uid, requesterName: state.profile.displayName,
        testTitle: g("testTitle"), subject: g("subject"), proposedDate: g("proposedDate"),
        branch: g("branch"), board: g("board"), grade: gradeVal, stream: resolveSingleStream(gradeVal),
        message: g("message"), status: "PENDING", createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Request sent to Admin!"); return;
    }

    if (form.id === "form-add-student") {
      const ref = doc(collection(db, "students"));
      const fee = Math.max(0, Math.round(Number(g("totalAnnualFee")) || 0));
      const gradeVal = Number(g("grade"));
      await setDoc(ref, {
        ownerUid: `manual_${ref.id}`, fullName: g("fullName"), branch: g("branch"), board: g("board"),
        grade: gradeVal, stream: resolveSingleStream(gradeVal), studentPhone: g("studentPhone"), parentPhone: g("parentPhone"),
        address: g("address"), totalAnnualFee: fee, paidFee: 0, feeStatus: "PENDING",
        attendancePresent: 0, attendanceTotal: 0, createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Student enrolled!"); return;
    }

    if (form.id === "form-record-fee") {
      const stu = state.students.find((s) => s.id === g("studentId"));
      const amt = Math.round(Number(g("amountInr")) || 0);
      if (!stu || amt <= 0) { toast("Enter a valid amount.", true); return; }
      const newPaid = (Number(stu.paidFee) || 0) + amt;
      const receipt = `AA-${Date.now().toString().slice(-6)}`;
      await addDoc(collection(db, "feePayments"), {
        studentId: stu.id, studentOwnerUid: stu.ownerUid, studentName: stu.fullName,
        batchId: stu.batchId || "", amountInr: amt, paymentMode: g("paymentMode"),
        installmentLabel: g("installmentLabel"), receiptNumber: receipt,
        recordedByUid: state.user.uid, paidAt: serverTimestamp()
      });
      await updateDoc(doc(db, "students", stu.id), {
        paidFee: newPaid, feeStatus: computeFeeStatus(newPaid, stu.totalAnnualFee), updatedAt: serverTimestamp()
      });
      toast(`Receipt ${receipt} recorded!`); return;
    }

    if (form.id === "form-update-annual-fee") {
      const stu = state.students.find((s) => s.id === g("studentId"));
      const total = Math.max(0, Math.round(Number(g("totalAnnualFee")) || 0));
      if (!stu) return;
      await updateDoc(doc(db, "students", stu.id), {
        totalAnnualFee: total, feeStatus: computeFeeStatus(stu.paidFee, total), updatedAt: serverTimestamp()
      });
      toast("Annual fee updated."); return;
    }

    if (form.id === "form-add-question") {
      const sec = g("sectionType") || "SA";
      const opts = sec === "MCQ" ? [g("opt0"), g("opt1"), g("opt2"), g("opt3")] : [];
      if (sec === "MCQ" && opts.some((o) => !o)) { toast("Fill all 4 options for MCQ.", true); return; }
      await addDoc(collection(db, "questionBank"), {
        board: g("board"), grade: Number(g("grade")) || 10, subject: g("subject"), chapter: g("chapter"),
        sectionType: sec, source: g("source") || "MANUAL", sourceRef: g("sourceRef"),
        marks: Math.max(1, Math.min(10, Number(g("marks")) || 2)), questionText: g("questionText"),
        options: opts, correctOptionIndex: sec === "MCQ" ? (Number(g("correctOptionIndex")) || 0) : 0,
        answerKey: g("answerKey"), solutionSteps: g("solutionSteps"), language: "ENGLISH",
        createdByUid: state.user.uid, createdByName: (state.profile.displayName || "Teacher").slice(0, 100),
        createdAt: serverTimestamp(), updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Question saved to bank!"); return;
    }

    if (form.id === "form-import-csv") {
      const file = form.querySelector('input[name="csvFile"]')?.files?.[0];
      if (!file) return;
      const lines = (await file.text()).split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
      let imported = 0;
      for (let i = 0; i < lines.length; i++) {
        const cols = parseCsvLine(lines[i]);
        if (i === 0 && cols[0]?.toLowerCase() === "board") continue;
        if (cols.length < 9 || !cols[8]) continue;
        const sec = String(cols[4] || "SA").toUpperCase();
        const opts = sec === "MCQ" ? [cols[9] || "", cols[10] || "", cols[11] || "", cols[12] || ""] : [];
        if (sec === "MCQ" && opts.some((o) => !o)) continue;
        await addDoc(collection(db, "questionBank"), {
          board: cols[0] || "CBSE", grade: Math.max(6, Math.min(12, Number(cols[1]) || 10)),
          subject: cols[2] || "Mathematics", chapter: cols[3] || "General",
          sectionType: sec, source: String(cols[5] || "MANUAL").toUpperCase(), sourceRef: cols[6] || "",
          marks: Math.max(1, Math.min(10, Number(cols[7]) || 2)), questionText: cols[8],
          options: opts, correctOptionIndex: sec === "MCQ" ? Math.max(0, Math.min(3, Number(cols[13]) || 0)) : 0,
          answerKey: cols[14] || "", solutionSteps: "", language: "ENGLISH",
          createdByUid: state.user.uid, createdByName: (state.profile.displayName || "Teacher").slice(0, 100),
          createdAt: serverTimestamp(), updatedAt: serverTimestamp()
        });
        imported++;
      }
      state.modal = null; renderModal(); toast(`Imported ${imported} question(s)!`); return;
    }

    if (form.id === "form-print-paper") {
      const setLabel = g("setLabel") || "SET A";
      let items = state.questionBank.filter((q) => state.paperCartIds.includes(q.id));
      if (setLabel !== "SET A") items = [...items].sort(() => Math.random() - 0.5);
      printQuestionPaperHtml({
        title: g("title"), subtitle: g("subtitle"), duration: g("duration"),
        instructions: g("instructions"), questions: items,
        includeAnswers: fd.get("includeAnswers") === "1",
        includeOmr: fd.get("includeOmr") === "1", setLabel
      });
      state.modal = null; renderModal(); return;
    }

    if (form.id === "form-create-lecture-quiz") {
      const title = g("title");
      const subject = g("subject");
      const durationMinutes = Math.min(180, Math.max(1, Number(g("durationMinutes")) || 15));
      const deadlineRaw = g("availableUntil");
      const deadlineMs = deadlineRaw ? new Date(deadlineRaw).getTime() : 0;
      if (!deadlineMs || deadlineMs <= Date.now() + 60000) {
        toast("Availability deadline must be in the future.", true); return;
      }
      const cleanQuestions = (state.quizDraftQuestions || []).map((q, i) => ({
        id: q.id || `q${i + 1}`,
        text: String(q.text || "").trim(),
        marks: Math.min(100, Math.max(0.5, Number(q.marks) || 1)),
        options: (q.options || ["", "", "", ""]).slice(0, 4).map((o) => String(o || "").trim()),
        correctIndex: Math.min(3, Math.max(0, Number(q.correctIndex) || 0))
      }));
      if (!cleanQuestions.length || cleanQuestions.some((q) => !q.text || q.options.filter(Boolean).length < 2)) {
        toast("Fill in every question prompt and at least 2 options.", true); return;
      }
      const totalMarks = cleanQuestions.reduce((s, q) => s + q.marks, 0);
      const gradeVal = Number(g("grade")) || 10;
      const tgt = resolveMultiStreamTargets(gradeVal);
      await addDoc(collection(db, "lectureQuizzes"), {
        title: title.slice(0, 120),
        subject: subject.slice(0, 60),
        instructions: g("instructions").slice(0, 1000),
        board: g("board") || "CBSE",
        grade: gradeVal,
        stream: tgt.stream,
        targetStreams: tgt.targetStreams,
        branch: g("branch") || "ALL",
        durationMinutes,
        availableUntil: Timestamp.fromMillis(deadlineMs),
        totalMarks,
        questionsJson: JSON.stringify(cleanQuestions),
        questionCount: cleanQuestions.length,
        status: "ACTIVE",
        authorUid: state.user.uid,
        authorName: (state.profile.displayName || "Faculty").slice(0, 100),
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Lecture quiz published!"); return;
    }

    if (form.id === "form-student-leave") {
      const startDate = g("startDate"), endDate = g("endDate"), reason = g("reason");
      if (!/^\d{4}-\d{2}-\d{2}$/.test(startDate) || !/^\d{4}-\d{2}-\d{2}$/.test(endDate)) {
        toast("Choose valid start and end dates.", true); return;
      }
      if (endDate < startDate) { toast("End date cannot be before start date.", true); return; }
      const isParent = state.profile.role === "PARENT" && !state.isMainAdmin;
      const stu = isParent ? state.student : state.student;
      const label = isParent && stu ? `${stu.fullName} (via Parent)` : (state.profile.displayName || "Student");
      await addDoc(collection(db, "leaveRequests"), {
        applicantUid: state.user.uid,
        applicantName: label.slice(0, 100),
        applicantRole: state.profile.role || "STUDENT",
        category: "STUDENT_ADVANCE",
        branch: stu?.branch || state.profile.branch || "GGC",
        startDate,
        endDate,
        reason: reason.slice(0, 1000),
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await addDoc(collection(db, "adminInbox"), {
        type: "LEAVE_REQUEST",
        severity: "INFO",
        title: `Leave Request: ${label}`.slice(0, 120),
        message: `${label} requested advance leave (${startDate} to ${endDate}): ${reason}`.slice(0, 1000),
        resolved: false,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      form.reset();
      toast("Leave request sent to Admin!"); return;
    }

    if (form.id === "form-parent-link-request") {
      const childHint = g("childHint");
      await updateDoc(doc(db, "users", state.user.uid), {
        childHint: childHint.slice(0, 200), updatedAt: serverTimestamp()
      });
      await addDoc(collection(db, "adminInbox"), {
        type: "PARENT_LINK_REQUEST",
        severity: "INFO",
        title: `Parent Link Request: ${state.profile.displayName || "Parent"}`.slice(0, 120),
        message: `Parent ${state.profile.displayName || ""} (${state.profile.email || state.user.uid}) requested linking to: ${childHint}`.slice(0, 1000),
        resolved: false,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      toast("Link request sent to Admin Inbox!"); return;
    }

    if (form.id === "form-upload-practice") {
      const paperId = g("paperId");
      const scanFiles = form.querySelector('input[name="scanPhotos"]')?.files;
      const pdfFile = form.querySelector('input[name="practicePdf"]')?.files?.[0];
      if (!paperId) { toast("Paper not found.", true); return; }
      if ((!scanFiles || scanFiles.length === 0) && !pdfFile) {
        toast("Scan notebook pages or select a PDF file.", true); return;
      }
      let encoded;
      if (scanFiles && scanFiles.length > 0) {
        toast(`Compiling ${Math.min(scanFiles.length, 8)} scanned page(s) into PDF…`);
        encoded = await buildPdfChunksFromImages(scanFiles);
      } else {
        encoded = await encodeFileToChunks(pdfFile);
      }
      await writeChunks(`checkedPapers/${paperId}/practiceChunks`, encoded.chunks, state.user.uid);
      await updateDoc(doc(db, "checkedPapers", paperId), {
        practicePdfName: encoded.fileName,
        practicePdfSizeBytes: encoded.sizeBytes,
        practicePdfChunkCount: encoded.chunks.length,
        practiceStatus: "VERIFYING",
        updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal();
      toast(scanFiles && scanFiles.length > 0
        ? "Scanned pages compiled & uploaded! AI verification runs on Android."
        : "Practice PDF saved! Automatic AI checking runs on the Android app.");
      return;
    }

    if (form.id === "form-redeem-invite") {
      const code = g("inviteCode").toUpperCase().replace(/[^A-Z0-9]/g, "");
      if (code.length < 6 || code.length > 10) { toast("Enter a valid 6–10 character invite code.", true); return; }
      const codeRef = doc(db, "parentInviteCodes", code);
      const codeSnap = await getDoc(codeRef);
      if (!codeSnap.exists()) { toast("Invite code not found. Check the letters and try again.", true); return; }
      const c = codeSnap.data();
      if (c.used === true) { toast("This invite code has already been used.", true); return; }
      const expMs = tsMillis(c.expiresAt);
      if (expMs > 0 && expMs < Date.now()) { toast("This invite code has expired. Ask the academy for a new code.", true); return; }
      const batch = writeBatch(db);
      batch.update(codeRef, {
        used: true,
        usedByUid: state.user.uid,
        usedByEmail: String(state.profile?.email || state.user?.email || "").slice(0, 150),
        usedAt: serverTimestamp()
      });
      batch.update(doc(db, "students", c.studentId), {
        parentOwnerUid: state.user.uid,
        parentEmail: String(state.profile?.email || state.user?.email || "").slice(0, 150),
        lastInviteCodeUsed: code,
        updatedAt: serverTimestamp()
      });
      batch.update(doc(db, "users", state.user.uid), {
        linkedStudentIds: arrayUnion(c.studentId),
        linkedStudentOwnerUids: arrayUnion(c.studentOwnerUid),
        pendingInviteCode: code,
        updatedAt: serverTimestamp()
      });
      await batch.commit();
      form.reset();
      toast(`Linked to ${c.studentName || "your child"}!`);
      return;
    }

    if (form.id === "form-create-installment-plan") {
      const stu = state.students.find((s) => s.id === g("studentId"));
      if (!stu) { toast("Student not found.", true); return; }
      const due = Math.max(0, Math.round((Number(stu.totalAnnualFee) || 0) - (Number(stu.paidFee) || 0)));
      if (due <= 0) { toast("No pending fee balance to split.", true); return; }
      const count = Math.max(2, Math.min(6, Number(g("count")) || 3));
      const intervalDays = Math.max(7, Math.min(180, Number(g("intervalDays")) || 30));
      const firstDueDate = /^\d{4}-\d{2}-\d{2}$/.test(g("firstDueDate")) ? g("firstDueDate") : todayIso();
      const reminderDaysBefore = Math.max(0, Math.min(30, Number(g("reminderDaysBefore")) || 3));
      const baseAmt = Math.floor(due / count);
      const remainder = due - baseAmt * count;
      const batch = writeBatch(db);
      for (let i = 0; i < count; i++) {
        const amt = i === count - 1 ? baseAmt + remainder : baseAmt;
        if (amt <= 0) continue;
        const dueDate = addDaysIso(firstDueDate, i * intervalDays);
        const ref = doc(collection(db, "feeInstallments"));
        batch.set(ref, {
          studentId: stu.id,
          studentOwnerUid: stu.ownerUid,
          studentName: String(stu.fullName || "Student").slice(0, 100),
          branch: stu.branch || "GGC",
          title: `Installment ${i + 1} of ${count}`,
          amountInr: amt,
          dueDate,
          status: dueDate < todayIso() ? "OVERDUE" : "PENDING",
          reminderDaysBefore,
          createdByUid: state.user.uid,
          createdAt: serverTimestamp(),
          updatedAt: serverTimestamp()
        });
      }
      await batch.commit();
      toast(`Created ${count}-part installment plan for ${stu.fullName}!`);
      renderModal();
      return;
    }

    if (form.id === "form-link-parent") {
      const studentId = g("studentId");
      const rawKey = g("parentKey").trim();
      const stu = state.students.find((s) => s.id === studentId);
      if (!stu || !rawKey) { toast("Enter parent email or UID.", true); return; }
      let parentDoc = null;
      if (rawKey.includes("@")) {
        const snap = await getDocs(query(collection(db, "users"), where("email", "==", rawKey.toLowerCase()), where("role", "==", "PARENT")));
        if (!snap.empty) parentDoc = { id: snap.docs[0].id, ...snap.docs[0].data() };
        if (!parentDoc) {
          const snap2 = await getDocs(query(collection(db, "users"), where("email", "==", rawKey), where("role", "==", "PARENT")));
          if (!snap2.empty) parentDoc = { id: snap2.docs[0].id, ...snap2.docs[0].data() };
        }
      } else {
        const dSnap = await getDoc(doc(db, "users", rawKey));
        if (dSnap.exists() && dSnap.data().role === "PARENT") {
          parentDoc = { id: dSnap.id, ...dSnap.data() };
        }
      }
      if (!parentDoc) { toast("No registered Parent account found for that email or UID.", true); return; }
      if (stu.parentOwnerUid && stu.parentOwnerUid !== parentDoc.id) {
        try {
          await updateDoc(doc(db, "users", stu.parentOwnerUid), {
            linkedStudentIds: arrayRemove(stu.id),
            linkedStudentOwnerUids: arrayRemove(stu.ownerUid),
            updatedAt: serverTimestamp()
          });
        } catch (_) {}
      }
      await updateDoc(doc(db, "students", stu.id), {
        parentOwnerUid: parentDoc.id,
        parentEmail: parentDoc.email || "",
        updatedAt: serverTimestamp()
      });
      await updateDoc(doc(db, "users", parentDoc.id), {
        linkedStudentIds: arrayUnion(stu.id),
        linkedStudentOwnerUids: arrayUnion(stu.ownerUid),
        updatedAt: serverTimestamp()
      });
      toast(`Linked ${parentDoc.displayName || parentDoc.email} to ${stu.fullName}!`);
      renderModal(); return;
    }

    // ---- Android-parity Admin & Teacher form submits ----
    if (form.id === "form-inbox-note") {
      await addDoc(collection(db, "adminInbox"), {
        type: "SYSTEM",
        severity: g("severity") || "INFO",
        title: g("title").slice(0, 120),
        message: g("message").slice(0, 1000),
        resolved: false,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Posted to Admin Inbox!"); return;
    }

    if (form.id === "form-create-online-test") {
      const dueRaw = g("dueAt");
      const dueMs = dueRaw ? new Date(dueRaw).getTime() : 0;
      if (!dueMs || dueMs <= Date.now()) { toast("Pick a future due date and time.", true); return; }
      const rawLines = g("questionsLines").split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
      const questions = rawLines.map((line, i) => {
        const parts = line.split("|").map((p) => p.trim());
        const prompt = parts[0] || `Question ${i + 1}`;
        const marks = Math.max(0.5, Number(parts[1]) || 1);
        const opts = parts[2] ? parts[2].split(";").map((o) => o.trim()).filter(Boolean) : [];
        const correctIndex = parts[3] !== undefined && parts[3] !== "" ? Number(parts[3]) : 0;
        return {
          id: `q${i + 1}`,
          text: prompt,
          marks,
          type: opts.length >= 2 ? "MCQ" : "SHORT",
          options: opts.length >= 2 ? opts : [],
          correctIndex: opts.length >= 2 ? Math.max(0, Math.min(opts.length - 1, correctIndex)) : 0
        };
      });
      if (!questions.length) { toast("Add at least one question line.", true); return; }
      const totalMarks = questions.reduce((s, q) => s + q.marks, 0);
      const gradeVal = Number(g("grade")) || 10;
      const st = g("stream") || "ALL";
      const streamField = gradeVal >= 11 ? st : "FOUNDATION";
      await addDoc(collection(db, "onlineTests"), {
        authorUid: state.user.uid,
        authorName: (state.profile.displayName || "Faculty").slice(0, 100),
        title: g("title").slice(0, 120),
        subject: g("subject").slice(0, 60),
        board: g("board") || "CBSE",
        grade: gradeVal,
        stream: streamField,
        targetStreams: streamField === "ALL" ? ["ALL"] : [streamField],
        branch: g("branch") || "ALL",
        durationMinutes: Math.min(240, Math.max(5, Number(g("durationMinutes")) || 30)),
        dueAt: Timestamp.fromMillis(dueMs),
        instructions: g("instructions").slice(0, 1000),
        questionsJson: JSON.stringify(questions),
        totalMarks,
        status: "ACTIVE",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Online home test published!"); return;
    }

    if (form.classList.contains("form-grade-ot-sub")) {
      const subId = form.dataset.id;
      const sub = state.onlineTestSubmissions.find((s) => s.id === subId);
      const totalScore = Math.max(0, Number(g("totalScore")) || 0);
      const maxM = Math.max(1, Number(sub?.maxMarks) || 1);
      await updateDoc(doc(db, "onlineTestSubmissions", subId), {
        status: "GRADED",
        totalScore,
        percentage: Math.round((totalScore / maxM) * 100),
        teacherFeedback: g("teacherFeedback").slice(0, 500),
        updatedAt: serverTimestamp()
      });
      toast("Submission grade saved!"); return;
    }

    if (form.id === "form-publish-checked-paper") {
      const stu = state.students.find((s) => s.id === g("studentId"));
      if (!stu) { toast("Select a student.", true); return; }
      const marks = Math.max(0, Number(g("marksObtained")) || 0);
      const maxM = Math.max(1, Number(g("maxMarks")) || 50);
      const wrongLines = g("wrongQuestionsText").split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
      const practiceLines = g("practiceQuestionsText").split(/\r?\n/).map((l) => l.trim()).filter(Boolean);
      const questions = wrongLines.map((q) => ({ question: q, isCorrect: false, marksAwarded: 0, maxMarks: 1 }));
      const rule = state.practiceRule;
      let deadlineTs = Timestamp.fromMillis(Date.now() + 48 * 3600000);
      if (rule?.mode === "FIXED_DATE" && rule.fixedDeadlineAt) deadlineTs = rule.fixedDeadlineAt;
      else if (rule?.deadlineHours) deadlineTs = Timestamp.fromMillis(Date.now() + Math.max(1, Number(rule.deadlineHours)) * 3600000);

      await addDoc(collection(db, "checkedPapers"), {
        publishedByUid: state.user.uid,
        testTitle: g("testTitle").slice(0, 120),
        subject: g("subject").slice(0, 60),
        board: stu.board || "CBSE",
        grade: Number(stu.grade) || 10,
        stream: stu.stream || "FOUNDATION",
        branch: stu.branch || "GGC",
        studentId: stu.id,
        studentOwnerUid: stu.ownerUid,
        studentName: stu.fullName || "Student",
        marksObtained: marks,
        maxMarks: maxM,
        teacherFeedback: g("teacherFeedback").slice(0, 1000),
        questionsJson: JSON.stringify(questions),
        practiceQuestionsJson: JSON.stringify(practiceLines),
        practiceDeadlineAt: practiceLines.length ? deadlineTs : null,
        practiceStatus: practiceLines.length ? "PENDING" : "NONE",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Checked paper published!"); return;
    }

    if (form.id === "form-practice-rule") {
      const mode = g("mode") === "FIXED_DATE" ? "FIXED_DATE" : "RELATIVE_HOURS";
      const deadlineHours = Math.min(720, Math.max(1, Number(g("deadlineHours")) || 48));
      const fixedRaw = g("fixedDeadlineAt");
      const payload = {
        mode,
        deadlineHours,
        note: g("note").slice(0, 240),
        updatedByUid: state.user.uid,
        updatedByName: (state.profile.displayName || "Admin").slice(0, 100),
        updatedAt: serverTimestamp()
      };
      if (mode === "FIXED_DATE" && fixedRaw) {
        payload.fixedDeadlineAt = Timestamp.fromMillis(new Date(fixedRaw).getTime());
      }
      await setDoc(doc(db, "academyConfig", "practiceRule"), payload);
      state.modal = null; renderModal(); toast("Uniform practice deadline rule saved!"); return;
    }

    if (form.id === "form-save-tt-slot") {
      const slotId = g("slotId");
      const gradeVal = Number(g("grade")) || 10;
      const st = g("stream") || "ALL";
      const streamField = gradeVal >= 11 ? st : "FOUNDATION";
      const data = {
        day: g("day") || "MON",
        subject: g("subject").slice(0, 60),
        board: g("board") || "CBSE",
        grade: gradeVal,
        stream: streamField,
        targetStreams: streamField === "ALL" ? ["ALL"] : [streamField],
        branch: g("branch") || "GGC",
        startTime: g("startTime").slice(0, 20),
        endTime: g("endTime").slice(0, 20),
        teacherName: g("teacherName").slice(0, 100),
        room: g("room").slice(0, 40),
        updatedAt: serverTimestamp()
      };
      if (slotId) await updateDoc(doc(db, "timetableSlots", slotId), data);
      else await addDoc(collection(db, "timetableSlots"), { ...data, createdAt: serverTimestamp() });
      state.modal = null; renderModal(); toast(slotId ? "Timetable slot updated!" : "Timetable slot added!"); return;
    }

    if (form.id === "form-staff-leave") {
      const startDate = g("startDate"), endDate = g("endDate"), reason = g("reason");
      if (!startDate || !endDate || endDate < startDate) { toast("Choose valid start and end dates.", true); return; }
      const cat = g("category") === "APPROVED" ? "APPROVED" : "CASUAL";
      await addDoc(collection(db, "leaveRequests"), {
        applicantUid: state.user.uid,
        applicantName: (state.profile.displayName || "Faculty").slice(0, 100),
        applicantRole: state.isMainAdmin ? "ADMIN" : "TEACHER",
        category: cat,
        branch: state.profile.branch || "GGC",
        startDate,
        endDate,
        reason: reason.slice(0, 1000),
        status: "PENDING",
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      await addDoc(collection(db, "adminInbox"), {
        type: "LEAVE_REQUEST",
        severity: "INFO",
        title: `Staff Leave: ${state.profile.displayName || "Faculty"}`.slice(0, 120),
        message: `${state.profile.displayName || "Faculty"} requested ${cat} leave (${startDate} to ${endDate}): ${reason}`.slice(0, 1000),
        resolved: false,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Leave request submitted!"); return;
    }

    if (form.id === "form-create-popup") {
      await addDoc(collection(db, "academyPopups"), {
        kind: g("kind") || "ANNOUNCEMENT",
        audience: g("audience") || "ALL",
        frequency: g("frequency") || "ONCE_PER_USER",
        title: g("title").slice(0, 120),
        message: g("message").slice(0, 1500),
        active: true,
        createdByUid: state.user.uid,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp()
      });
      state.modal = null; renderModal(); toast("Popup published!"); return;
    }
  } catch (err) {
    toast(err.message || "Could not save changes.", true);
    const btn = document.getElementById("solve-submit-btn");
    if (btn) btn.disabled = false;
  }
});

// Sync draft question inputs dynamically for Quiz Builder modal & At-Risk filters
document.addEventListener("input", (e) => {
  const el = e.target;
  if (el.id === "at-risk-search-input") {
    state.atRiskSearch = el.value;
    render();
    const refocus = document.getElementById("at-risk-search-input");
    if (refocus) { refocus.focus(); try { refocus.setSelectionRange(el.value.length, el.value.length); } catch (_) {} }
    return;
  }
  if (el.id === "enq-search-input") {
    state.enqSearch = el.value;
    render();
    const refocus = document.getElementById("enq-search-input");
    if (refocus) { refocus.focus(); try { refocus.setSelectionRange(el.value.length, el.value.length); } catch (_) {} }
    return;
  }
  if (el.dataset?.otText && state.activeOnlineTest) {
    state.activeOnlineAnswers[el.dataset.otText] = el.value;
    return;
  }
  const field = el.dataset?.qfield;
  if (!field) return;
  const qIdx = Number(el.dataset.qidx);
  const q = state.quizDraftQuestions?.[qIdx];
  if (!q) return;
  if (field === "text") q.text = el.value;
  else if (field === "marks") q.marks = Number(el.value) || 1;
  else if (field === "opt") q.options[Number(el.dataset.oidx)] = el.value;
});
document.addEventListener("change", (e) => {
  const el = e.target;
  if (el.id === "at-risk-branch-sel") { state.atRiskBranch = el.value; render(); return; }
  if (el.id === "at-risk-perf-sel") { state.atRiskPerfThreshold = Number(el.value) || 60; render(); return; }
  if (el.id === "at-risk-att-sel") { state.atRiskAttThreshold = Number(el.value) || 75; render(); return; }
  if (el.id === "enq-branch-sel") { state.enqBranchFilter = el.value; render(); return; }
  if (el.dataset?.enqStatusId && state.isMainAdmin) {
    const enqId = el.dataset.enqStatusId;
    const newStatus = el.value;
    const patch = {
      status: newStatus,
      handledByUid: state.user.uid,
      handledByName: (state.profile.displayName || "Admin").slice(0, 100),
      updatedAt: serverTimestamp()
    };
    const existing = (state.admissionEnquiries || []).find((x) => x.id === enqId);
    if (newStatus === "CALLED" && !existing?.calledAt) patch.calledAt = serverTimestamp();
    updateDoc(doc(db, "admissionEnquiries", enqId), patch)
      .then(() => toast(`Enquiry marked ${newStatus.replace("_", " ").toLowerCase()}.`))
      .catch((err) => toast(err?.message || "Could not update status.", true));
    return;
  }
  if (el.dataset?.qfield === "correct") {
    const qIdx = Number(el.dataset.qidx);
    const q = state.quizDraftQuestions?.[qIdx];
    if (q) q.correctIndex = Number(el.dataset.oidx) || 0;
  }
});

let quizSubmittingLock = false;
async function finalizeActiveQuiz(reason) {
  if (!state.activeQuiz || !state.activeQuizAttempt || quizSubmittingLock) return;
  quizSubmittingLock = true;
  const quiz = state.activeQuiz;
  const att = state.activeQuizAttempt;
  const ans = { ...(state.activeQuizAnswers || {}) };
  const graded = gradeQuizQuestions(decodeQuizQuestions(quiz.questionsJson), ans);
  const safeReason = reason === "IN_PROGRESS" ? "MANUAL" : reason;
  const leftApp = safeReason === "LEFT_APP";
  try {
    await updateDoc(doc(db, "quizAttempts", att.id), {
      answersJson: JSON.stringify(ans),
      score: graded.score,
      percentage: graded.percentage,
      gradeLabel: graded.gradeLabel,
      status: "SUBMITTED",
      submitReason: safeReason,
      leftAppDetected: leftApp,
      submittedAt: serverTimestamp(),
      updatedAt: serverTimestamp()
    });
    const finalAtt = {
      ...att,
      answersJson: JSON.stringify(ans),
      score: graded.score,
      maxMarks: graded.maxMarks,
      percentage: graded.percentage,
      gradeLabel: graded.gradeLabel,
      status: "SUBMITTED",
      submitReason: safeReason,
      leftAppDetected: leftApp
    };
    state.activeQuiz = null;
    state.activeQuizAttempt = null;
    state.activeQuizAnswers = {};
    state.quizResultView = { quiz, attempt: finalAtt };
    toast(
      safeReason === "LEFT_APP" ? "Quiz auto-submitted because you left the tab/app." :
      safeReason === "TIME_EXPIRED" ? "Time is up! Quiz auto-submitted." :
      safeReason === "DEADLINE_PASSED" ? "Deadline passed! Quiz auto-submitted." :
      "Quiz submitted!",
      safeReason === "LEFT_APP"
    );
    render();
  } catch (err) {
    toast(err.message || "Could not submit quiz.", true);
  } finally {
    quizSubmittingLock = false;
  }
}

// Anti-cheat: auto-submit immediately on tab switch / app background / page close
document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "hidden" && state.activeQuiz && state.activeQuizAttempt) {
    finalizeActiveQuiz("LEFT_APP");
  }
});
window.addEventListener("pagehide", () => {
  if (state.activeQuiz && state.activeQuizAttempt) {
    finalizeActiveQuiz("LEFT_APP");
  }
});

// Live countdown ticker for active quiz runner
setInterval(() => {
  if (!state.activeQuiz || !state.activeQuizAttempt) return;
  const qEnd = quizDeadlineMillis(state.activeQuiz);
  const aEnd = tsMillis(state.activeQuizAttempt.deadlineAt);
  const effectiveEnd = qEnd && aEnd ? Math.min(qEnd, aEnd) : (aEnd || qEnd || 0);
  if (!effectiveEnd) return;
  const rem = Math.floor((effectiveEnd - Date.now()) / 1000);
  const timerEl = document.getElementById("quiz-live-timer");
  if (timerEl) {
    timerEl.innerHTML = `${svgIcon("timer", 14)} ${formatQuizCountdown(rem)}`;
    timerEl.className = `badge ${rem <= 60 ? "badge-danger" : "badge-warning"}`;
  }
  if (rem <= 0) {
    finalizeActiveQuiz(qEnd && Date.now() >= qEnd ? "DEADLINE_PASSED" : "TIME_EXPIRED");
  }
}, 1000);

// ---------- Boot ----------
if (!isFirebaseConfigured()) {
  renderSetupScreen();
} else {
  const app = initializeApp(FIREBASE_CONFIG);
  auth = getAuth(app);
  db = getFirestore(app, FIRESTORE_DATABASE_ID);
  functions = getFunctions(app, "asia-south1");

  getRedirectResult(auth).catch((err) => { state.authError = err.message || "Redirect sign-in failed."; });

  onAuthStateChanged(auth, async (user) => {
    clearSubs();
    if (profileUnsub) { try { profileUnsub(); } catch (_) {} profileUnsub = null; }
    state.user = user;
    state.profile = null;
    if (!user) { render(); return; }
    state.loadingProfile = true;
    render();
    await resolveAdminFlags(user);
    profileUnsub = onSnapshot(doc(db, "users", user.uid), (snap) => {
      state.loadingProfile = false;
      const prevApproved = state.profile?.roleStatus === "APPROVED" && Boolean(state.profile?.profileComplete);
      state.profile = snap.exists() ? snap.data() : null;
      const nowReady = Boolean(state.profile?.profileComplete) &&
        (state.profile.role !== "TEACHER" || state.isMainAdmin || state.profile.roleStatus === "APPROVED");
      if (nowReady && (!prevApproved || unsubs.length === 0)) {
        startDataListeners(user);
      }
      render();
      dismissBootOverlay();
    }, (err) => { console.warn("Profile sub:", err?.message); dismissBootOverlay(); });
  });
}

// ---------- Scroll-Linked Motion (Lite-Motion Passive rAF Listener) ----------
(() => {
  if (typeof window === "undefined") return;
  let scrollRaf = 0;
  const rootStyle = document.documentElement.style;
  const syncScrollVars = () => {
    scrollRaf = 0;
    const scrollTop = Math.max(0, window.scrollY || document.documentElement.scrollTop || 0);
    const maxScroll = Math.max(1, document.documentElement.scrollHeight - window.innerHeight);
    const clampedHero = Math.min(220, scrollTop);
    rootStyle.setProperty("--scroll-y", String(Math.round(clampedHero)));
    rootStyle.setProperty("--scroll-ratio", (clampedHero / 220).toFixed(3));
    rootStyle.setProperty("--scroll-progress", Math.min(1, scrollTop / maxScroll).toFixed(3));
  };
  const onScroll = () => {
    if (scrollRaf) return;
    scrollRaf = window.requestAnimationFrame(syncScrollVars);
  };
  window.addEventListener("scroll", onScroll, { passive: true });
  window.addEventListener("resize", onScroll, { passive: true });
  syncScrollVars();
})();
