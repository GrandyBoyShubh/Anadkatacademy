import {
  BRANCHES, BOARDS, STREAMS, SENIOR_STREAMS, SUBJECT_SUGGESTIONS, QUESTION_SECTIONS, QUESTION_SOURCES,
  MAIN_ADMIN_EMAIL, isHiddenDevAdminEmail,
  esc, branchLabel, branchesLabel, boardLabel, streamLabel, displayStreamFor, seniorStreamOrNull, batchDisplayLabel,
  sectionMeta, sourceMeta, formatInr, formatDisplayDate, formatTimestamp,
  formatFileSize, formatCountdown, attendancePercent,
  matchesTeacherBranchAndSubject, todayIso, renderBarChartSvg, tsMillis,
  installmentStatusInfo, formatAccountLabel
} from "./data.js?v=28";
import { renderTeacherQuizzesScreen, isQuizOpen } from "./quiz-module.js";
import { renderAtRiskScreen, evaluateAtRiskStudents } from "./at-risk-module.js";
import { svgIcon } from "./icons.js";
import {
  renderAdminInboxScreen,
  renderTeacherOnlineTestsScreen,
  renderTeacherCheckedPapersScreen,
  renderTeacherTimetableScreen,
  renderTeacherLeaveScreen,
  renderAcademyPopupsAdminScreen,
  renderUsageMonitoringScreen
} from "./admin-features.js";
import { renderAiCheckerView } from "./ai-module.js?v=16";
import { renderAdminEnquiriesScreen } from "./enquiry-admin.js?v=27";

export function renderTeacherView(state) {
  const {
    profile, isMainAdmin, isPrimaryAdmin, batches, students, attendance,
    homework, submissions, results, updates, testRequests, teacherRequests,
    adminAccounts, doubts, questionBank, onlinePaymentLogs, razorpayPublic,
    razorpayAdminSecret, driveBridge, aiBridge
  } = state;
  const tab = state.teacherTab || "HOME";
  const pendingDoubts = doubts.filter((d) => d.status === "PENDING").length;
  const pendingReviews = submissions.filter((s) => s.status === "SUBMITTED").length;
  const pendingOnlinePayments = (onlinePaymentLogs || []).filter((l) => l.status === "PENDING_ADMIN_CONFIRM");
  const pendingReqs = isMainAdmin
    ? testRequests.filter((t) => t.status === "PENDING").length + teacherRequests.filter((t) => t.uid !== profile.uid && t.roleStatus === "PENDING").length
    : testRequests.filter((t) => t.status === "PENDING").length;
  const rzpConfigured = Boolean(razorpayPublic?.webAppUrl && razorpayAdminSecret);
  const driveConfigured = Boolean(driveBridge?.webAppUrl && driveBridge?.bridgeSecret);
  const aiConfigured = Boolean(aiBridge?.webAppUrl && aiBridge?.enabled !== false);

  const notifOff = typeof Notification !== "undefined" && Notification.permission !== "granted" && profile.alertsEnabled !== false;
  if (state.showLectureQuizzes) {
    return renderTeacherQuizzesScreen(state);
  }
  if (state.showAtRisk) {
    return renderAtRiskScreen(state);
  }
  const openQuizCount = (state.lectureQuizzes || []).filter(isQuizOpen).length;
  const atRiskCount = evaluateAtRiskStudents(state).filter((x) => x.isAtRisk).length;
  const openInboxCount = (state.adminInbox || []).filter((i) => !i.resolved).length;
  const openOnlineTestsCount = (state.onlineTests || []).filter((t) => t.status === "ACTIVE").length;
  const pendingPracticeCount = (state.checkedPapers || []).filter((p) => ["PENDING", "NEEDS_RETRY", "OVERDUE"].includes(p.practiceStatus)).length;
  const pendingLeaveCount = (state.leaveRequests || []).filter((r) => r.status === "PENDING").length;
  const activePopupCount = (state.academyPopups || []).filter((p) => p.active).length;
  const newEnquiryCount = (state.admissionEnquiries || []).filter((e) => e.status === "NEW").length;

  const pendingTeachers = teacherRequests.filter((t) => t.uid !== profile.uid && t.roleStatus === "PENDING");
  const pendingTestReqs = testRequests.filter((t) => t.status === "PENDING");

  const hubHeader = (title, sub = "", eyebrow = "", accentColor = "") => `
    <div class="hub-section-header">
      ${eyebrow ? `<div class="hub-eyebrow" ${accentColor ? `style="--eyebrow-color:${accentColor}"` : ""}>${esc(eyebrow)}</div>` : ""}
      <div class="hub-section-title">${esc(title)}</div>
      ${sub ? `<div class="hub-section-sub">${esc(sub)}</div>` : ""}
    </div>`;
  const hubRow = ({ icon, title, sub, badge = 0, highlight = false, attrs = "" }) => `
    <button type="button" class="hub-row ${highlight ? "highlight" : ""}" ${attrs}>
      <span class="hub-row-icon">${icon}</span>
      <span class="hub-row-body">
        <span class="hub-row-title">${esc(title)}</span>
        <span class="hub-row-sub">${esc(sub)}</span>
      </span>
      ${badge > 0 ? `<span class="hub-row-badge">${badge}</span>` : ""}
      <span class="hub-row-chevron">${svgIcon("chevronRight", 16)}</span>
    </button>`;

  if (tab === "HOME") {
    const eyebrow = isPrimaryAdmin ? "Owner Admin • Command Center" : isMainAdmin ? "Co-Admin • Command Center" : "Faculty Portal • Teaching Hub";
    const totalFee = students.reduce((a, s) => a + (Number(s.totalAnnualFee) || 0), 0);
    const collected = students.reduce((a, s) => a + (Number(s.paidFee) || 0), 0);
    const pendingFees = Math.max(0, totalFee - collected);
    const avgAtt = students.length ? Math.round(students.reduce((a, s) => a + attendancePercent(s), 0) / students.length) : 0;

    return `
      <div class="grid-12">
        <div class="col-12">
          <div class="hero-card">
            <div class="hero-top-row">
              <span class="hero-eyebrow"><span class="hero-dot"></span>${esc(eyebrow)}</span>
              <div class="hero-actions mobile-only" style="display:flex">
                <button class="icon-btn" data-act="open-notif-modal" title="Notifications" aria-label="Notifications">${svgIcon("bell", 18)}</button>
                <button class="icon-btn" data-act="toggle-theme" title="Toggle theme" aria-label="Toggle theme">${svgIcon(state.dark ? "sun" : "moon", 18)}</button>
                <button class="icon-btn" data-act="sign-out" title="Sign out" aria-label="Sign out">${svgIcon("logout", 18)}</button>
              </div>
            </div>
            <div class="row-between wrap">
              <div>
                <div class="hero-title">Welcome, ${esc((profile.displayName || "Faculty").split(" ")[0])}</div>
                <div class="hero-subtitle">${students.length} students • ${batches.length} batches • Grades 6–12</div>
              </div>
            </div>
          </div>

          ${isMainAdmin ? `
            <div class="hub-quick-row stagger-reveal" style="--stagger-i:1">
              <button type="button" class="hub-quick-btn primary" data-nav="ATTENDANCE">${svgIcon("calendarCheck", 18)}<span>Attendance</span></button>
              <button type="button" class="hub-quick-btn" data-nav="TASKS" data-sub="UPDATES">${svgIcon("megaphone", 18)}<span>Post Update</span></button>
              <button type="button" class="hub-quick-btn" data-nav="FEES">${svgIcon("creditCard", 18)}<span>Collect Fee</span></button>
            </div>
          ` : `
            <div class="hub-quick-row stagger-reveal" style="--stagger-i:1">
              <button type="button" class="hub-quick-btn primary" data-nav="ATTENDANCE">${svgIcon("calendarCheck", 18)}<span>Attendance</span></button>
              <button type="button" class="hub-quick-btn" data-nav="TASKS" data-sub="HW">${svgIcon("fileText", 18)}<span>Homework</span></button>
              <button type="button" class="hub-quick-btn" data-act="open-lecture-quizzes">${svgIcon("timer", 18)}<span>Quiz</span></button>
            </div>
          `}
        </div>

        ${notifOff ? `
          <div class="col-12 card row-between wrap stagger-reveal" style="--stagger-i:2">
            <div class="flex-1">
              <div class="mono-label" style="color:var(--accent-1-ink)">ALERTS OFF</div>
              <div class="subtle">Turn on alerts for new doubts, follow-ups, and fee confirmations.</div>
            </div>
            <button class="btn btn-sm" data-act="req-notif">Enable</button>
          </div>` : ""}

        ${isMainAdmin ? `
          <div class="col-7 grid-12-stack stagger-reveal" style="--stagger-i:2">
            <div class="stat-grid-4">
              <button type="button" class="stat-cell clickable" data-nav="FEES">
                <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-2)"></span>Students</div>
                <div class="kpi-value">${students.length}</div>
                <div class="subtle">${batches.length} active batches</div>
              </button>
              <button type="button" class="stat-cell clickable" data-nav="ATTENDANCE">
                <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-1)"></span>Attendance</div>
                <div class="kpi-value">${students.length ? `${avgAtt}%` : "—"}</div>
                <div class="subtle">Academy avg</div>
              </button>
              <button type="button" class="stat-cell clickable" data-nav="FEES">
                <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-3)"></span>Pending Fees</div>
                <div class="kpi-value">${esc(formatInr(pendingFees))}</div>
                <div class="subtle">${pendingOnlinePayments.length > 0 ? `${pendingOnlinePayments.length} Razorpay pending` : "All batches"}</div>
              </button>
              <button type="button" class="stat-cell clickable" data-act="open-at-risk">
                <div class="kpi-label"><span class="kpi-dot" style="background:${atRiskCount > 0 ? "var(--danger)" : "var(--accent-1)"}"></span>At-Risk</div>
                <div class="kpi-value">${atRiskCount}</div>
                <div class="subtle">${atRiskCount === 0 ? "All on track" : "Needs follow-up"}</div>
              </button>
            </div>
          </div>

          <div class="col-5 grid-12-stack stagger-reveal" style="--stagger-i:3">
            ${hubHeader("Needs Attention", "Prioritized alerts and approvals", "Action Queue", "var(--accent-3)")}
            <div class="hub-list">
              ${hubRow({ icon: svgIcon("inbox", 18), title: "Admin Inbox", sub: `${openInboxCount} open alert(s) • ${pendingTeachers.length} teacher • ${pendingOnlinePayments.length} payment(s)`, badge: openInboxCount + pendingTeachers.length + pendingOnlinePayments.length, highlight: (openInboxCount + pendingTeachers.length + pendingOnlinePayments.length) > 0, attrs: `data-nav="INBOX"` })}
              ${newEnquiryCount > 0 ? hubRow({ icon: svgIcon("qrCode", 18), title: "Walk-in Enquiries (QR)", sub: `${newEnquiryCount} new enquiry(ies) waiting for call`, badge: newEnquiryCount, highlight: true, attrs: `data-nav="ENQUIRIES"` }) : ""}
              ${atRiskCount > 0 ? hubRow({ icon: svgIcon("alertTriangle", 18), title: "At-Risk Students", sub: `${atRiskCount} flagged for attendance, score or fees`, badge: atRiskCount, highlight: true, attrs: `data-act="open-at-risk"` }) : ""}
              ${pendingLeaveCount > 0 ? hubRow({ icon: svgIcon("calendarX", 18), title: "Pending Leave Requests", sub: `${pendingLeaveCount} request(s) awaiting review`, badge: pendingLeaveCount, highlight: true, attrs: `data-nav="LEAVE"` }) : ""}
              ${pendingDoubts > 0 ? hubRow({ icon: svgIcon("message", 18), title: "Student Doubts", sub: `${pendingDoubts} doubt(s) awaiting reply`, badge: pendingDoubts, attrs: `data-nav="DOUBTS"` }) : ""}
            </div>
          </div>
        ` : `
          <div class="col-7 grid-12-stack stagger-reveal" style="--stagger-i:2">
            <div class="stat-strip">
              <button type="button" class="stat-cell clickable" data-nav="ATTENDANCE">
                <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-2)"></span>Students</div>
                <div class="kpi-value">${students.length}</div>
                <div class="subtle">Assigned</div>
              </button>
              <button type="button" class="stat-cell clickable" data-nav="DOUBTS">
                <div class="kpi-label"><span class="kpi-dot" style="background:${pendingDoubts > 0 ? "var(--accent-3)" : "var(--accent-1)"}"></span>Doubts</div>
                <div class="kpi-value">${pendingDoubts}</div>
                <div class="subtle">Pending</div>
              </button>
              <button type="button" class="stat-cell clickable" data-nav="TASKS" data-sub="HW">
                <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-1)"></span>Reviews</div>
                <div class="kpi-value">${pendingReviews}</div>
                <div class="subtle">HW PDFs</div>
              </button>
            </div>
          </div>

          <div class="col-5 grid-12-stack stagger-reveal" style="--stagger-i:3">
            ${hubHeader("Needs Attention", "Pending doubts, reviews & requests", "Action Queue", "var(--accent-3)")}
            <div class="hub-list">
              ${hubRow({ icon: svgIcon("message", 18), title: "Ask a Doubt Inbox", sub: pendingDoubts > 0 ? `${pendingDoubts} pending student doubt(s)` : "All doubts answered", badge: pendingDoubts, highlight: pendingDoubts > 0, attrs: `data-nav="DOUBTS"` })}
              ${pendingReviews > 0 ? hubRow({ icon: svgIcon("clipboard", 18), title: "Homework Submissions", sub: `${pendingReviews} PDF(s) ready to review`, badge: pendingReviews, highlight: true, attrs: `data-nav="TASKS" data-sub="HW"` }) : ""}
              ${pendingTestReqs.length > 0 ? hubRow({ icon: svgIcon("calendar", 18), title: "Test Requests", sub: `${pendingTestReqs.length} request(s) awaiting status`, badge: pendingTestReqs.length, attrs: `data-nav="TASKS" data-sub="UPDATES"` }) : ""}
            </div>
          </div>
        `}
      </div>
    `;
  }

  if (tab === "ACADEMICS") {
    return `
      <div class="page-header">
        <div class="page-header-title">Academics</div>
        <div class="page-header-sub">Operations, timetable, online tests, checked papers & doubts</div>
      </div>
      <button type="button" class="featured-tile" data-nav="ATTENDANCE">
        <span class="featured-tile-icon">${svgIcon("calendarCheck", 22)}</span>
        <span class="featured-tile-body">
          <span class="featured-tile-eyebrow">Daily Roll Call</span>
          <span class="featured-tile-title">Attendance Roster</span>
          <span class="featured-tile-sub">Standard-wise Present-Only roster & stream filters</span>
        </span>
        <span style="opacity:0.75">${svgIcon("chevronRight", 20)}</span>
      </button>
      ${hubHeader("Operations", "Daily classroom & batch workflows")}
      <div class="hub-list">
        ${hubRow({ icon: svgIcon("calendar", 18), title: "Class Timetable", sub: "Weekly Mon–Sun lecture schedule manager", attrs: `data-nav="TIMETABLE"` })}
        ${hubRow({ icon: svgIcon("layers", 18), title: "Batches & Timetables", sub: `${batches.length} configured class schedule(s)`, attrs: `data-act="open-edit-batches"` })}
        ${hubRow({ icon: svgIcon("users", 18), title: "Student Directory & Batches", sub: `${students.length} students across Classes 6–12 & Streams`, attrs: `data-nav="FEES"` })}
        ${hubRow({ icon: svgIcon("fileText", 18), title: "Homework & PDFs", sub: `${homework.length} assigned • ${pendingReviews} awaiting review`, badge: pendingReviews, attrs: `data-nav="TASKS" data-sub="HW"` })}
      </div>
      ${hubHeader("Exams & Learning", "Testing, paper checking & doubt resolution")}
      <div class="hub-list">
        ${hubRow({ icon: svgIcon("laptop", 18), title: "Online Home Tests", sub: openOnlineTestsCount > 0 ? `${openOnlineTestsCount} active test(s) open` : "Assign remote timed tests & grade", badge: openOnlineTestsCount, attrs: `data-nav="ONLINE_TESTS"` })}
        ${hubRow({ icon: svgIcon("fileCheck", 18), title: "Checked Papers & Practice", sub: pendingPracticeCount > 0 ? `${pendingPracticeCount} practice PDF(s) pending` : "Publish checked papers & deadline rule", badge: pendingPracticeCount, attrs: `data-nav="CHECKED_PAPERS"` })}
        ${hubRow({ icon: svgIcon("send", 18), title: "Test Requests", sub: "Review & approve faculty test requests", badge: pendingTestReqs.length, attrs: `data-nav="TASKS" data-sub="UPDATES"` })}
        ${hubRow({ icon: svgIcon("megaphone", 18), title: "Exam Updates & Notices", sub: "Broadcast targeted circulars & dates", attrs: `data-nav="TASKS" data-sub="UPDATES"` })}
        ${hubRow({ icon: svgIcon("clipboard", 18), title: "NCERT Paper Studio", sub: "Question bank, Sets A–E & OMR generator", attrs: `data-nav="PAPER_STUDIO"` })}
        ${hubRow({ icon: svgIcon("timer", 18), title: "Lecture Quizzes", sub: openQuizCount > 0 ? `${openQuizCount} live quiz(zes)` : "Timed end-of-lecture exit checks", badge: openQuizCount, attrs: `data-act="open-lecture-quizzes"` })}
        ${hubRow({ icon: svgIcon("sparkles", 18), title: "AI Test Checker", sub: "Scan & grade handwritten test papers", attrs: `data-nav="AI_CHECKER"` })}
        ${hubRow({ icon: svgIcon("message", 18), title: "Student Doubts Inbox", sub: pendingDoubts > 0 ? `${pendingDoubts} pending student doubt(s)` : "All doubts answered", badge: pendingDoubts, highlight: pendingDoubts > 0, attrs: `data-nav="DOUBTS"` })}
      </div>
    `;
  }

  if (tab === "CLASSES") {
    return `
      <div class="page-header">
        <div class="page-header-title">Classes</div>
        <div class="page-header-sub">Daily teaching workflows, timetable & student tracking</div>
      </div>
      ${hubHeader("Daily", "Attendance, schedule & assignments")}
      <div class="hub-list">
        ${hubRow({ icon: svgIcon("calendarCheck", 18), title: "Attendance", sub: "Standard-wise Present-Only roster", attrs: `data-nav="ATTENDANCE"` })}
        ${hubRow({ icon: svgIcon("calendar", 18), title: "Class Timetable", sub: "Weekly Mon–Sun lecture schedule", attrs: `data-nav="TIMETABLE"` })}
        ${hubRow({ icon: svgIcon("layers", 18), title: "Batches & Timetables", sub: `${batches.length} scheduled batch(es)`, attrs: `data-act="open-edit-batches"` })}
        ${hubRow({ icon: svgIcon("fileText", 18), title: "Homework & PDFs", sub: pendingReviews > 0 ? `${pendingReviews} submission(s) waiting` : `${homework.length} assigned`, badge: pendingReviews, attrs: `data-nav="TASKS" data-sub="HW"` })}
      </div>
      ${hubHeader("Tracking", "Performance & test coordination")}
      <div class="hub-list">
        ${hubRow({ icon: svgIcon("alertTriangle", 18), title: "At-Risk Monitor", sub: atRiskCount > 0 ? `${atRiskCount} student(s) flagged` : "All students on track", badge: atRiskCount, highlight: atRiskCount > 0, attrs: `data-act="open-at-risk"` })}
        ${hubRow({ icon: svgIcon("barChart", 18), title: "Test Results & Requests", sub: "Publish marks & request scheduled tests", badge: pendingTestReqs.length, attrs: `data-nav="TASKS" data-sub="RESULTS"` })}
      </div>
    `;
  }

  if (tab === "TESTS_AI") {
    return `
      <div class="page-header">
        <div class="page-header-title">Tests & AI</div>
        <div class="page-header-sub">Online tests, checked papers, paper studio, quizzes & doubts</div>
      </div>
      <button type="button" class="featured-tile" data-nav="AI_CHECKER">
        <span class="featured-tile-icon">${svgIcon("sparkles", 22)}</span>
        <span class="featured-tile-body">
          <span class="featured-tile-eyebrow">AI Grading Suite</span>
          <span class="featured-tile-title">AI Test Checker</span>
          <span class="featured-tile-sub">Scan answer sheets, mark mistakes in red ink & generate feedback</span>
        </span>
        <span style="opacity:0.75">${svgIcon("chevronRight", 20)}</span>
      </button>
      ${hubHeader("Assessments", "Create, conduct & evaluate tests")}
      <div class="hub-list">
        ${hubRow({ icon: svgIcon("laptop", 18), title: "Online Home Tests", sub: openOnlineTestsCount > 0 ? `${openOnlineTestsCount} active test(s)` : "Assign remote timed tests & grade", badge: openOnlineTestsCount, attrs: `data-nav="ONLINE_TESTS"` })}
        ${hubRow({ icon: svgIcon("fileCheck", 18), title: "Checked Papers & Practice", sub: pendingPracticeCount > 0 ? `${pendingPracticeCount} practice PDF(s) pending` : "Publish checked papers & verify PDFs", badge: pendingPracticeCount, attrs: `data-nav="CHECKED_PAPERS"` })}
        ${hubRow({ icon: svgIcon("clipboard", 18), title: "NCERT Paper Studio", sub: "Build Sets A–E & OMR sheets", attrs: `data-nav="PAPER_STUDIO"` })}
        ${hubRow({ icon: svgIcon("timer", 18), title: "Lecture Quizzes", sub: openQuizCount > 0 ? `${openQuizCount} live quiz(zes)` : "Timed end-of-lecture quizzes", badge: openQuizCount, attrs: `data-act="open-lecture-quizzes"` })}
      </div>
      ${hubHeader("Doubts", "Direct student Q&A")}
      <div class="hub-list">
        ${hubRow({ icon: svgIcon("message", 18), title: "Ask a Doubt Inbox", sub: pendingDoubts > 0 ? `${pendingDoubts} doubt(s) waiting for reply` : "All student doubts answered", badge: pendingDoubts, highlight: pendingDoubts > 0, attrs: `data-nav="DOUBTS"` })}
      </div>
    `;
  }

  if (tab === "INBOX") {
    return renderAdminInboxScreen(state);
  }
  if (tab === "ONLINE_TESTS") {
    return renderTeacherOnlineTestsScreen(state);
  }
  if (tab === "CHECKED_PAPERS") {
    return renderTeacherCheckedPapersScreen(state);
  }
  if (tab === "TIMETABLE") {
    return renderTeacherTimetableScreen(state);
  }
  if (tab === "LEAVE") {
    return renderTeacherLeaveScreen(state);
  }
  if (tab === "POPUPS" && isMainAdmin) {
    return renderAcademyPopupsAdminScreen(state);
  }
  if (tab === "USAGE" && isMainAdmin) {
    return renderUsageMonitoringScreen(state);
  }
  if (tab === "ENQUIRIES" && isMainAdmin) {
    return renderAdminEnquiriesScreen(state);
  }

  if (tab === "MORE") {
    return `
      <div class="page-header">
        <div class="page-header-title">${esc(profile.displayName || "Account & Settings")}</div>
        <div class="page-header-sub">${isPrimaryAdmin ? "Owner Admin" : isMainAdmin ? "Co-Admin" : "Faculty"} • ${esc(branchesLabel(profile, false))}</div>
      </div>

      ${isMainAdmin ? `
        ${hubHeader("People & Operations", "Staff access, leave, popups & monitoring")}
        <div class="hub-list">
          ${hubRow({ icon: svgIcon("qrCode", 18), title: "Walk-in Enquiries & QR", sub: newEnquiryCount > 0 ? `${newEnquiryCount} new callback(s) pending • Reception QR` : `${(state.admissionEnquiries || []).length} total enquiries • Print Reception QR`, badge: newEnquiryCount, highlight: newEnquiryCount > 0, attrs: `data-nav="ENQUIRIES"` })}
          ${hubRow({ icon: svgIcon("alertTriangle", 18), title: "At-Risk Monitor", sub: atRiskCount > 0 ? `${atRiskCount} student(s) flagged` : "All on track", badge: atRiskCount, highlight: atRiskCount > 0, attrs: `data-act="open-at-risk"` })}
          ${hubRow({ icon: svgIcon("inbox", 18), title: "Approvals & Inbox", sub: `${openInboxCount} open alert(s) • ${pendingTeachers.length} teacher req`, badge: openInboxCount + pendingTeachers.length, attrs: `data-nav="INBOX"` })}
          ${hubRow({ icon: svgIcon("calendarX", 18), title: "Leave Management", sub: pendingLeaveCount > 0 ? `${pendingLeaveCount} request(s) awaiting review` : "Student, parent & staff leaves", badge: pendingLeaveCount, highlight: pendingLeaveCount > 0, attrs: `data-nav="LEAVE"` })}
          ${hubRow({ icon: svgIcon("megaphone", 18), title: "Announcement Popups", sub: `${activePopupCount} active popup(s) for students/parents`, attrs: `data-nav="POPUPS"` })}
          ${hubRow({ icon: svgIcon("activity", 18), title: "Usage Monitoring", sub: "Active users & academy activity chart", attrs: `data-nav="USAGE"` })}
        </div>

        ${isPrimaryAdmin ? (() => {
          const visibleAdmins = adminAccounts.filter((acc) => !isHiddenDevAdminEmail(acc.email));
          return `
          <div class="card col">
            <div class="row-between">
              <span class="mono-label muted">CO-ADMIN ACCOUNTS (${visibleAdmins.length})</span>
              <button class="btn btn-sm" data-act="open-create-admin">+ New Admin</button>
            </div>
            <div class="row-between wrap list-row">
              <div><strong>Primary Owner Admin</strong><div class="subtle">${esc(MAIN_ADMIN_EMAIL)}</div></div>
              <span class="pill pill-accent">Owner</span>
            </div>
            ${visibleAdmins.length === 0 ? `<div class="subtle">Add trusted staff Google emails or usernames to share Admin access.</div>` :
              visibleAdmins.map((acc) => `
                <div class="row-between wrap list-row">
                  <div><strong>${esc(acc.displayName)}</strong><div class="subtle">${esc(formatAccountLabel(acc.email))} • ${esc(acc.branch || "ALL")}</div></div>
                  <div class="row">
                    <button class="chip ${acc.active ? "active" : ""}" data-act="toggle-admin" data-id="${esc(acc.id)}" data-active="${acc.active ? "1" : "0"}">${acc.active ? "Active" : "Paused"}</button>
                    <button class="btn btn-outline btn-xs" data-act="delete-admin" data-id="${esc(acc.id)}">Remove</button>
                  </div>
                </div>`).join("")}
          </div>`;
        })() : ""}

        ${hubHeader("Integrations & System", "Payments, cloud storage & exports")}
        <div class="hub-list">
          ${hubRow({ icon: svgIcon("creditCard", 18), title: "Razorpay Settings", sub: rzpConfigured ? `Connected (${String(razorpayPublic.mode || "test").toUpperCase()})` : "Not configured yet", attrs: `data-act="open-razorpay-setup"` })}
          ${hubRow({ icon: svgIcon("smartphone", 18), title: "Messaging Gateway Settings", sub: "WhatsApp/SMS absent alert setup (Not configured yet)", attrs: `data-act="open-messaging-gateway"` })}
          ${hubRow({ icon: svgIcon("cloud", 18), title: "Google Drive Bridge", sub: driveConfigured ? "Connected for video solutions" : "Not configured yet", attrs: `data-act="open-drive-setup"` })}
          ${hubRow({ icon: svgIcon("sparkles", 18), title: "Gemini AI Bridge (Free)", sub: aiConfigured ? "Connected for Paper Checker & Ask AI" : "Setup for free Spark plan (no Blaze)", attrs: `data-act="open-ai-setup"` })}
          ${hubRow({ icon: svgIcon("bell", 18), title: "Notification Settings", sub: "Browser alert preferences", attrs: `data-act="open-notif-modal"` })}
          ${hubRow({ icon: svgIcon("download", 18), title: "Export Reports", sub: "Download PDF & CSV summaries", attrs: `data-act="open-export"` })}
        </div>
      ` : `
        ${hubHeader("Requests & Updates", "Leave, notices & alerts")}
        <div class="hub-list">
          ${hubRow({ icon: svgIcon("calendarX", 18), title: "My Leave Requests", sub: "Apply Casual/Approved leave & track status", attrs: `data-nav="LEAVE"` })}
          ${hubRow({ icon: svgIcon("megaphone", 18), title: "Announcements & Updates", sub: "View circulars & test reminders", attrs: `data-nav="TASKS" data-sub="UPDATES"` })}
          ${hubRow({ icon: svgIcon("bell", 18), title: "Notification Settings", sub: "Browser alert preferences", attrs: `data-act="open-notif-modal"` })}
        </div>
      `}

      ${hubHeader("Account & Appearance", "Profile, theme & session")}
      <div class="hub-list">
        ${hubRow({ icon: svgIcon(state.dark ? "sun" : "moon", 18), title: state.dark ? "Switch to Light Mode" : "Switch to Dark Mode", sub: state.dark ? "Dark Glass theme active" : "Light Glass theme active", attrs: `data-act="toggle-theme"` })}
        ${hubRow({ icon: svgIcon("edit", 18), title: "Edit Profile", sub: "Update name & branch details", attrs: `data-act="open-edit-profile"` })}
        ${hubRow({ icon: svgIcon("info", 18), title: "About Academy", sub: "Branches, contact info & version", attrs: `data-act="open-about"` })}
        ${hubRow({ icon: svgIcon("logout", 18), title: "Sign Out", sub: "Exit this portal session", attrs: `data-act="sign-out"` })}
      </div>
    `;
  }

  if (tab === "ATTENDANCE") {
    const selBranch = state.attBranch || profile.branch || "GGC";
    const selDate = state.attDate || todayIso();
    const selBatchId = state.attBatchId || "";
    const selBoard = state.attBoard || "ALL";
    const sortMode = state.attSortMode || "NAME";
    const streamFilters = state.attStreamFilters || {}; // grade -> "ALL" | "SCIENCE" | "COMMERCE" | "HUMANITIES" | "UNASSIGNED"
    const expandedMap = state.attExpanded || {}; // grade -> boolean (default true)
    const selectedBatch = selBatchId ? batches.find((b) => b.id === selBatchId) : null;

    const baseStudents = students.filter((s) => {
      if (s.branch !== selBranch) return false;
      if (selBoard !== "ALL" && s.board !== selBoard) return false;
      if (selectedBatch) {
        if (s.batchId === selBatchId) return true;
        return Number(selectedBatch.grade) === Number(s.grade);
      }
      return true;
    });

    const marks = state.attMarks || {};
    const isPresentChecked = (s) => {
      if (Object.prototype.hasOwnProperty.call(marks, s.id)) {
        return marks[s.id] === "PRESENT";
      }
      const existing = attendance.find((a) => a.studentId === s.id && a.date === selDate)?.status;
      return existing === "PRESENT";
    };

    const sortStudents = (list) => {
      return [...list].sort((a, b) => {
        if (sortMode === "ROLL") {
          const ra = String(a.rollNumber || "").trim();
          const rb = String(b.rollNumber || "").trim();
          if (ra && rb && ra !== rb) return ra.localeCompare(rb, undefined, { numeric: true });
          if (ra && !rb) return -1;
          if (!ra && rb) return 1;
        }
        return String(a.fullName || "").localeCompare(String(b.fullName || ""));
      });
    };

    const standards = [6, 7, 8, 9, 10, 11, 12];
    const groups = standards.map((g) => {
      const inGrade = baseStudents.filter((s) => Number(s.grade) === g);
      const stFilter = streamFilters[g] || "ALL";
      const visible = g >= 11 && stFilter !== "ALL"
        ? inGrade.filter((s) => {
            const norm = seniorStreamOrNull(g, s.stream);
            return stFilter === "UNASSIGNED" ? !norm : norm === stFilter;
          })
        : inGrade;
      const sorted = sortStudents(visible);
      const presentCount = sorted.filter(isPresentChecked).length;
      const streamCounts = g >= 11 ? {
        SCIENCE: inGrade.filter((s) => seniorStreamOrNull(g, s.stream) === "SCIENCE").length,
        COMMERCE: inGrade.filter((s) => seniorStreamOrNull(g, s.stream) === "COMMERCE").length,
        HUMANITIES: inGrade.filter((s) => seniorStreamOrNull(g, s.stream) === "HUMANITIES").length,
        UNASSIGNED: inGrade.filter((s) => !seniorStreamOrNull(g, s.stream)).length
      } : null;
      return { grade: g, all: inGrade, visible: sorted, presentCount, stFilter, streamCounts };
    }).filter((grp) => grp.all.length > 0);

    const totalVisible = groups.reduce((a, g) => a + g.visible.length, 0);
    const totalPresent = groups.reduce((a, g) => a + g.presentCount, 0);
    const totalAbsent = Math.max(0, totalVisible - totalPresent);

    return `
      <div class="card col-lg">
        <div class="row-between wrap">
          <div>
            <strong style="font-family:var(--font-display);font-size:18px">Present-Only Attendance</strong>
            <div class="subtle">Tap students who are <strong>Present</strong> — unmarked students automatically save as <strong>Absent</strong>.</div>
          </div>
          <div class="row wrap">
            <span class="pill pill-accent">${totalPresent} Present</span>
            <span class="pill pill-danger">${totalAbsent} Absent</span>
          </div>
        </div>
        <div class="chip-row">
          ${Object.keys(BRANCHES).map((b) => `<button class="chip ${selBranch === b ? "active" : ""}" data-act="att-branch" data-val="${b}">${branchLabel(b)}</button>`).join("")}
        </div>
        <div class="grid-3">
          <div>
            <label class="field-label">Date</label>
            <input class="input" type="date" id="att-date" value="${esc(selDate)}" />
          </div>
          <div>
            <label class="field-label">Board</label>
            <select class="select" id="att-board">
              <option value="ALL" ${selBoard === "ALL" ? "selected" : ""}>All Boards</option>
              ${BOARDS.map((b) => `<option value="${esc(b.id)}" ${selBoard === b.id ? "selected" : ""}>${esc(b.label)}</option>`).join("")}
            </select>
          </div>
          <div>
            <label class="field-label">Batch</label>
            <select class="select" id="att-batch">
              <option value="">All in ${branchLabel(selBranch)}</option>
              ${batches.filter((b) => b.branch === selBranch).map((b) => `<option value="${esc(b.id)}" ${selBatchId === b.id ? "selected" : ""}>${esc(b.name)}</option>`).join("")}
            </select>
          </div>
        </div>
        <div class="row-between wrap">
          <div class="flex-1" style="min-width:180px">
            <label class="field-label">Subject / Lecture</label>
            <input class="input" id="att-subject" placeholder="e.g., Mathematics" value="${esc(state.attSubject || "")}" />
          </div>
          <div class="row wrap" style="padding-top:18px">
            <button class="btn btn-outline btn-xs" data-act="att-sort" data-val="${sortMode === "NAME" ? "ROLL" : "NAME"}">Sort: ${sortMode === "ROLL" ? "Roll No" : "Name A–Z"}</button>
            <button class="btn btn-outline btn-xs" data-act="att-all" data-val="PRESENT">All Present</button>
            <button class="btn btn-outline btn-xs" data-act="att-all" data-val="ABSENT">Clear All</button>
          </div>
        </div>
      </div>

      ${groups.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("users", 28)}</div><strong>No students in this selection</strong><div class="subtle">Try switching branch, board, or batch filters above.</div></div>` : `
        <div class="col-lg">
          ${groups.map((grp) => {
            const open = expandedMap[grp.grade] !== false;
            const label = grp.grade >= 11 && grp.stFilter !== "ALL"
              ? `Class ${grp.grade} – ${grp.stFilter === "UNASSIGNED" ? "Unassigned / All" : streamLabel(grp.stFilter)}`
              : `Class ${grp.grade}`;
            return `
              <section class="att-section ${open ? "is-open" : ""}" data-standard="${grp.grade}">
                <button type="button" class="att-section-header" data-act="att-toggle-sec" data-grade="${grp.grade}" aria-expanded="${open}">
                  <div class="col" style="gap:2px">
                    <strong style="font-size:16px">${esc(label)}</strong>
                    <span class="subtle">${grp.presentCount}/${grp.visible.length} Present${grp.grade >= 11 ? " • Filter by stream below" : ""}</span>
                  </div>
                  <div class="row" style="gap:8px">
                    <span class="pill ${grp.presentCount > 0 ? "pill-accent" : "pill-info"}">${grp.presentCount}/${grp.visible.length}</span>
                    <span class="att-chevron">${svgIcon("chevronDown", 16)}</span>
                  </div>
                </button>
                ${open ? `
                  <div class="att-section-body">
                    ${grp.grade >= 11 ? `
                      <div class="chip-row">
                        <button type="button" class="chip ${grp.stFilter === "ALL" ? "active" : ""}" data-act="att-sec-stream" data-grade="${grp.grade}" data-val="ALL">All Streams (${grp.all.length})</button>
                        ${SENIOR_STREAMS.map((st) => `<button type="button" class="chip ${grp.stFilter === st.id ? "active" : ""}" data-act="att-sec-stream" data-grade="${grp.grade}" data-val="${st.id}">${st.label} (${grp.streamCounts[st.id] || 0})</button>`).join("")}
                        ${(grp.streamCounts.UNASSIGNED || 0) > 0 ? `<button type="button" class="chip ${grp.stFilter === "UNASSIGNED" ? "active" : ""}" data-act="att-sec-stream" data-grade="${grp.grade}" data-val="UNASSIGNED">Unassigned (${grp.streamCounts.UNASSIGNED})</button>` : ""}
                      </div>` : ""}
                    <div class="row wrap" style="justify-content:space-between">
                      <span class="subtle">${grp.visible.length} student(s)</span>
                      <div class="row wrap" style="gap:6px">
                        <button type="button" class="btn btn-volt btn-xs" data-act="att-sec-all" data-grade="${grp.grade}" data-val="PRESENT">All Present</button>
                        <button type="button" class="btn btn-outline btn-xs" data-act="att-sec-all" data-grade="${grp.grade}" data-val="ABSENT">Clear All</button>
                      </div>
                    </div>
                    ${grp.visible.length === 0 ? `<div class="subtle" style="padding:10px 4px">No students in this stream filter.</div>` : `
                      <div class="att-grid">
                        ${grp.visible.map((s) => {
                          const checked = isPresentChecked(s);
                          const stBadge = grp.grade >= 11 ? ` • ${displayStreamFor(s.grade, s.stream)}` : "";
                          return `
                            <button type="button" class="att-present-row ${checked ? "is-present" : ""}" data-act="toggle-att-present" data-sid="${esc(s.id)}" aria-pressed="${checked}">
                              <div class="row" style="gap:10px;min-width:0;flex:1">
                                <span class="att-checkbox" aria-hidden="true">${checked ? svgIcon("check", 14) : ""}</span>
                                <div class="col" style="gap:2px;min-width:0">
                                  <strong class="truncate">${esc(s.fullName)}</strong>
                                  <span class="subtle truncate">${s.rollNumber ? `Roll #${esc(s.rollNumber)} • ` : ""}${esc(boardLabel(s.board))}${esc(stBadge)} • ${attendancePercent(s)}%</span>
                                </div>
                              </div>
                              <span class="att-row-badge">${checked ? "Present" : "Absent"}</span>
                            </button>`;
                        }).join("")}
                      </div>`}
                  </div>` : ""}
              </section>`;
          }).join("")}
        </div>
        <button class="btn btn-volt btn-full" data-act="save-attendance">Save Attendance (${totalPresent} Present • ${totalAbsent} Absent)</button>`}
    `;
  }

  if (tab === "FEES" && isMainAdmin) {
    const viewMode = state.dirViewMode || "TABLE";
    const fBranch = state.dirFilterBranch || "ALL";
    const fStatus = state.dirFilterStatus || "ALL";
    const q = String(state.dirSearch || "").trim().toLowerCase();

    const dueInsts = (state.feeInstallments || []).filter((i) => {
      const k = installmentStatusInfo(i).key;
      return k === "OVERDUE" || k === "DUE_SOON";
    });
    const overdueInstCnt = dueInsts.filter((i) => installmentStatusInfo(i).key === "OVERDUE").length;
    const dueSoonInstCnt = dueInsts.length - overdueInstCnt;

    const rzpBar = `
      ${dueInsts.length > 0 ? `
        <div class="card row-between wrap" style="border-color:color-mix(in srgb,var(--warning) 45%,var(--border))">
          <div class="col">
            <span class="mono-label" style="color:var(--warning)">SCHEDULED INSTALLMENT REMINDERS</span>
            <strong>${dueInsts.length} alert(s) ready • ${overdueInstCnt} overdue • ${dueSoonInstCnt} due soon</strong>
          </div>
          <button class="btn btn-volt btn-sm" data-act="send-scheduled-reminders">${svgIcon("bell", 14)} Send All Reminders</button>
        </div>` : ""}
      <div class="card row-between wrap">
        <div class="col">
          <span class="mono-label muted">RAZORPAY ONLINE TUITION FEES</span>
          <strong>${rzpConfigured ? `Connected • ${String(razorpayPublic.mode || "test").toUpperCase()} Mode` : "Connect Razorpay for full in-app checkout"}</strong>
        </div>
        <div class="row wrap">
          <button class="btn btn-outline btn-sm" data-act="open-razorpay-setup">${rzpConfigured ? "Manage Razorpay" : "Connect Razorpay"}</button>
          <button class="btn btn-sm" data-act="open-add-student">+ Enroll Student</button>
        </div>
      </div>
      ${pendingOnlinePayments.length > 0 ? `
        <div class="card col-lg" style="border-color:color-mix(in srgb,var(--warning) 45%,var(--border))">
          <span class="mono-label" style="color:var(--warning)">ONLINE PAYMENTS TO VERIFY (${pendingOnlinePayments.length})</span>
          ${pendingOnlinePayments.map((l) => `
            <div class="row-between wrap" style="padding:8px 0;border-bottom:1px solid var(--border)">
              <div class="col flex-1">
                <strong>${esc(l.studentName)} — ${esc(formatInr(l.amountInr))}</strong>
                <span class="subtle">${esc(l.installmentLabel)} • ${esc(l.paymentId)} • ${esc(l.method || "online")}</span>
              </div>
              <div class="row wrap">
                <button class="btn btn-sm" data-act="verify-online-payment" data-id="${esc(l.id)}">Verify & Issue Receipt</button>
                <button class="btn btn-outline btn-sm" style="color:var(--danger)" data-act="fail-online-payment" data-id="${esc(l.id)}">Fail</button>
              </div>
            </div>`).join("")}
        </div>` : ""}
    `;

    const modeSwitch = `
      <div class="row-between wrap">
        <div class="seg-bar" style="min-width:220px">
          <button class="${viewMode === "TABLE" ? "active" : ""}" data-act="dir-view" data-val="TABLE">Table View</button>
          <button class="${viewMode === "DRILL" ? "active" : ""}" data-act="dir-view" data-val="DRILL">By Branch</button>
        </div>
        <div class="row wrap flex-1" style="justify-content:flex-end">
          <input class="input" style="max-width:280px;min-height:40px" id="dir-search" placeholder="Search name, phone, roll…" value="${esc(state.dirSearch || "")}" />
        </div>
      </div>
    `;

    if (viewMode === "TABLE") {
      const filtered = students.filter((s) => {
        if (fBranch !== "ALL" && s.branch !== fBranch) return false;
        const due = Math.max(0, (Number(s.totalAnnualFee) || 0) - (Number(s.paidFee) || 0));
        if (fStatus === "DUE" && due <= 0) return false;
        if (fStatus === "PAID" && !(s.totalAnnualFee > 0 && due <= 0)) return false;
        if (q && !`${s.fullName} ${s.studentPhone} ${s.parentPhone} ${s.rollNumber || ""}`.toLowerCase().includes(q)) return false;
        return true;
      });
      return rzpBar + modeSwitch + `
        <div class="row-between wrap">
          <div class="chip-row">
            <button class="chip ${fBranch === "ALL" ? "active" : ""}" data-act="dir-f-branch" data-val="ALL">All Branches</button>
            ${Object.keys(BRANCHES).map((k) => `<button class="chip ${fBranch === k ? "active" : ""}" data-act="dir-f-branch" data-val="${k}">${branchLabel(k)}</button>`).join("")}
            <button class="chip ${fStatus === "DUE" ? "active" : ""}" data-act="dir-f-status" data-val="${fStatus === "DUE" ? "ALL" : "DUE"}">Pending Due Only</button>
            <button class="chip ${fStatus === "PAID" ? "active" : ""}" data-act="dir-f-status" data-val="${fStatus === "PAID" ? "ALL" : "PAID"}">Paid Only</button>
          </div>
          ${filtered.some((s) => (Number(s.totalAnnualFee) || 0) > (Number(s.paidFee) || 0)) ? `<button class="btn btn-outline btn-xs" data-act="bulk-fee-remind-filtered">Remind Pending (${filtered.filter((s) => (Number(s.totalAnnualFee) || 0) > (Number(s.paidFee) || 0)).length})</button>` : ""}
        </div>
        ${renderStudentTableAndCards(filtered)}
      `;
    }

    // Drill-down view (Branch → Class → Stream)
    const dirBranch = state.dirBranch || null;
    const dirGrade = state.dirGrade || null;
    const dirStream = state.dirStream || null;
    let crumb = `<div class="row wrap">${dirBranch ? `<button class="btn btn-outline btn-sm" data-act="dir-back">${svgIcon("arrowLeft", 15)} Back</button>` : ""}<span class="mono-label muted">DIRECTORY${dirBranch ? ` / ${branchLabel(dirBranch)}` : ""}${dirGrade ? ` / ${dirGrade}TH` : ""}${dirStream ? ` / ${dirStream}` : ""}</span></div>`;
    if (q) {
      const hits = students.filter((s) => `${s.fullName} ${s.studentPhone} ${s.parentPhone}`.toLowerCase().includes(q));
      return rzpBar + modeSwitch + crumb + renderStudentTableAndCards(hits);
    }
    if (!dirBranch) {
      return rzpBar + modeSwitch + crumb + `<div class="grid-3">${Object.keys(BRANCHES).map((code) => {
        const list = students.filter((s) => s.branch === code);
        const pending = list.reduce((a, s) => a + Math.max(0, (Number(s.totalAnnualFee) || 0) - (Number(s.paidFee) || 0)), 0);
        return `<div class="card clickable col" data-act="dir-branch" data-val="${code}"><span class="mono-label" style="color:var(--accent)">BRANCH</span><strong style="font-family:var(--font-display);font-size:18px">${branchLabel(code)}</strong><span class="subtle">${list.length} students • ${formatInr(pending)} due</span></div>`;
      }).join("")}</div>`;
    }
    if (!dirGrade) {
      const bList = students.filter((s) => s.branch === dirBranch);
      return rzpBar + modeSwitch + crumb + `<div class="grid-3">${[6, 7, 8, 9, 10, 11, 12].map((g) => {
        const cnt = bList.filter((s) => Number(s.grade) === g).length;
        return `<button class="desk-tile" data-act="dir-grade" data-val="${g}"><span class="count">${cnt}</span><span class="lbl">Class ${g}</span></button>`;
      }).join("")}</div>`;
    }
    if (!dirStream) {
      const gList = students.filter((s) => s.branch === dirBranch && Number(s.grade) === Number(dirGrade));
      const streamOpts = Number(dirGrade) <= 10 ? ["FOUNDATION"] : ["SCIENCE", "COMMERCE", "HUMANITIES"];
      return rzpBar + modeSwitch + crumb + `<div class="grid-2">${streamOpts.map((st) => {
        const cnt = gList.filter((s) => (s.stream || "FOUNDATION") === st).length;
        return `<div class="card clickable col" data-act="dir-stream" data-val="${st}"><strong>${streamLabel(st)}</strong><span class="subtle">${cnt} student(s)</span></div>`;
      }).join("")}</div>`;
    }
    const list = students.filter((s) => s.branch === dirBranch && Number(s.grade) === Number(dirGrade) && (s.stream || "FOUNDATION") === dirStream);
    return rzpBar + modeSwitch + crumb + (list.some((s) => (Number(s.totalAnnualFee) || 0) > (Number(s.paidFee) || 0))
      ? `<button class="btn btn-outline btn-full" data-act="bulk-fee-remind">Send Fee Reminders to Pending Students</button>` : "") + renderStudentTableAndCards(list);
  }

  if (tab === "TASKS") {
    const sub = state.tasksSubTab || "HW";
    return `
      <div class="seg-bar">
        <button class="${sub === "HW" ? "active" : ""}" data-act="tasks-sub" data-val="HW">Homework (${homework.length})</button>
        <button class="${sub === "RESULTS" ? "active" : ""}" data-act="tasks-sub" data-val="RESULTS">Results (${results.length})</button>
        <button class="${sub === "UPDATES" ? "active" : ""}" data-act="tasks-sub" data-val="UPDATES">${isMainAdmin ? `Notices (${updates.length})` : "Test Req"}</button>
      </div>
      ${sub === "HW" ? `
        <button class="btn btn-full" data-act="open-create-hw">+ Post Homework / PDF Worksheet</button>
        ${homework.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("fileText", 28)}</div><strong>No homework posted yet</strong></div>` :
          homework.map((hw) => {
            const subs = submissions.filter((s) => s.homeworkId === hw.id);
            return `
              <div class="card col">
                <div class="row-between wrap">
                  <span class="pill pill-info">${esc(hw.subject)} • ${esc(batchDisplayLabel(hw.board, hw.grade, hw.stream))}</span>
                  <span class="subtle">Due ${esc(formatDisplayDate(hw.dueDate))}</span>
                </div>
                <strong>${esc(hw.title)}</strong>
                <div class="row wrap">
                  <button class="btn btn-outline btn-sm" data-act="review-hw" data-id="${esc(hw.id)}">Review (${subs.length})</button>
                  <button class="btn btn-outline btn-sm" style="color:var(--danger)" data-act="delete-hw" data-id="${esc(hw.id)}">Delete</button>
                </div>
              </div>`;
          }).join("")}` :
      sub === "RESULTS" ? `
        <button class="btn btn-full" data-act="open-publish-result">+ Publish Test Result</button>
        ${results.slice(0, 60).map((r) => `
          <div class="card row-between wrap">
            <div class="col flex-1">
              <strong>${esc(r.studentName)} • ${esc(r.testTitle)}</strong>
              <span class="subtle">${esc(r.subject)} • ${esc(formatDisplayDate(r.examDate || r.testDate))}${r.remarks ? ` • ${esc(r.remarks)}` : ""}</span>
            </div>
            <div class="row">
              <strong style="font-family:var(--font-display);font-size:16px">${esc(r.marksObtained)}/${esc(r.maxMarks)}</strong>
              <button class="btn btn-outline btn-xs" data-act="open-edit-result" data-id="${esc(r.id)}">Edit</button>
              <button class="btn btn-outline btn-xs" style="color:var(--danger)" data-act="delete-result" data-id="${esc(r.id)}">Del</button>
            </div>
          </div>`).join("")}` : `
        <button class="btn btn-full" data-act="${isMainAdmin ? "open-post-update" : "open-request-test"}">${isMainAdmin ? "+ Broadcast Exam Notice" : "+ Request Test Announcement"}</button>
        ${testRequests.length > 0 ? `<div class="mono-label muted">TEST ANNOUNCEMENT REQUESTS</div>` +
          testRequests.map((req) => `
            <div class="card col">
              <div class="row-between wrap">
                <span class="pill ${req.status === "APPROVED" ? "pill-success" : req.status === "REJECTED" ? "pill-danger" : "pill-warning"}">${esc(req.status)}</span>
                <span class="subtle">${esc(formatDisplayDate(req.proposedDate))}</span>
              </div>
              <strong>${esc(req.testTitle)} (${esc(req.subject)})</strong>
              <span class="subtle">By ${esc(req.requesterName)} • ${esc(batchDisplayLabel(req.board, req.grade, req.stream, req.branch))}</span>
              ${isMainAdmin && req.status === "PENDING" ? `
                <div class="row wrap">
                  <button class="btn btn-sm" data-act="approve-test-req" data-id="${esc(req.id)}">Approve & Broadcast</button>
                  <button class="btn btn-outline btn-sm" data-act="reject-test-req" data-id="${esc(req.id)}">Reject</button>
                </div>` : ""}
            </div>`).join("") : ""}
        ${updates.map((u) => `
          <div class="card col">
            <div class="row-between wrap">
              <span class="pill pill-info">${esc(u.category)}</span>
              <div class="row">
                <span class="subtle">${esc(formatTimestamp(u.createdAt))}</span>
                ${isMainAdmin ? `<button class="btn btn-outline btn-xs" data-act="open-edit-update" data-id="${esc(u.id)}">Edit</button><button class="btn btn-outline btn-xs" style="color:var(--danger)" data-act="delete-update" data-id="${esc(u.id)}">Del</button>` : ""}
              </div>
            </div>
            <strong>${esc(u.title)}</strong>
            <span class="muted" style="font-size:13px">${esc(u.message)}</span>
            ${u.examDate ? `<span class="mono-label" style="color:var(--accent)">Exam Date: ${esc(formatDisplayDate(u.examDate))}</span>` : ""}
          </div>`).join("")}
      `}
    `;
  }

  if (tab === "PAPER_STUDIO") {
    return renderPaperStudioTab(state);
  }

  if (tab === "AI_CHECKER") {
    return `
      ${renderAiCheckerView(state, { isStudent: false })}
      <div class="card col-lg" style="margin-top:8px">
        <form class="col-lg" id="form-publish-result-inline">
          <strong style="font-family:var(--font-display);font-size:17px">Manual Grade Entry (Desktop)</strong>
          <select class="select" name="studentId" required>
            <option value="">Select student…</option>
            ${students.map((s) => `<option value="${esc(s.id)}">${esc(s.fullName)} • ${esc(batchDisplayLabel(s.board, s.grade, s.stream, s.branch))}</option>`).join("")}
          </select>
          <div class="grid-2">
            <input class="input" name="testTitle" required minlength="2" maxlength="120" placeholder="Test Title" />
            <input class="input" name="subject" required maxlength="60" placeholder="Subject" />
          </div>
          <div class="grid-3">
            <input class="input" type="number" step="0.5" min="0" name="marksObtained" required placeholder="Marks" />
            <input class="input" type="number" step="0.5" min="1" name="maxMarks" required placeholder="Out of" value="50" />
            <input class="input" type="date" name="examDate" required value="${esc(todayIso())}" />
          </div>
          <input class="input" name="remarks" maxlength="300" placeholder="Evaluation feedback / remarks" />
          <button class="btn btn-full" type="submit">Publish Result to Student</button>
        </form>
      </div>
    `;
  }

  // DOUBTS tab — default priority: MY BRANCH & SUBJECT when matching pending doubts exist
  const hasMatches = doubts.some((d) => d.status === "PENDING" && matchesTeacherBranchAndSubject(d, profile));
  const filter = state.doubtFilter || (hasMatches ? "MY_MATCH" : "PENDING");
  const expiredVids = doubts.filter((d) => d.solutionVideoDriveFileId && d.solutionVideoUrl && !d.videoDeletedAt && d.videoDeleteAfter && tsMillis(d.videoDeleteAfter) <= Date.now());
  const filtered = doubts
    .filter((d) => {
      if (filter === "MY_MATCH") return d.status === "PENDING" && matchesTeacherBranchAndSubject(d, profile);
      if (filter === "PENDING") return d.status === "PENDING";
      if (filter === "SOLVED") return d.status === "SOLVED";
      return true;
    })
    .sort((a, b) => {
      const aFollow = a.status === "PENDING" && a.followUpMessage ? 0 : 1;
      const bFollow = b.status === "PENDING" && b.followUpMessage ? 0 : 1;
      if (aFollow !== bFollow) return aFollow - bFollow;
      return (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0);
    });

  return `
    ${isMainAdmin || expiredVids.length > 0 ? `
      <div class="card row-between wrap">
        <div class="col">
          <span class="mono-label muted">5 TB SHARED GOOGLE DRIVE VIDEOS</span>
          <strong>${driveConfigured ? "Connected — Teachers can upload video explanations" : "Connect your single 5 TB Drive once for all teachers"}</strong>
        </div>
        <div class="row wrap">
          ${expiredVids.length > 0 && driveConfigured ? `<button class="btn btn-outline btn-sm" data-act="cleanup-expired-videos">Delete Expired (${expiredVids.length})</button>` : ""}
          ${isMainAdmin ? `<button class="btn btn-sm ${driveConfigured ? "btn-outline" : ""}" data-act="open-drive-setup">${driveConfigured ? "Drive Settings" : "Connect 5 TB Drive"}</button>` : ""}
        </div>
      </div>` : ""}
    <div class="chip-row">
      <button class="chip ${filter === "MY_MATCH" ? "active" : ""}" data-act="doubt-filter" data-val="MY_MATCH">My Branch & Subj</button>
      <button class="chip ${filter === "PENDING" ? "active" : ""}" data-act="doubt-filter" data-val="PENDING">All Pending (${pendingDoubts})</button>
      <button class="chip ${filter === "SOLVED" ? "active" : ""}" data-act="doubt-filter" data-val="SOLVED">Solved</button>
      <button class="chip ${filter === "ALL" ? "active" : ""}" data-act="doubt-filter" data-val="ALL">All</button>
    </div>
    ${filtered.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("checkCircle", 28)}</div><strong>No doubts in this filter</strong></div>` :
      filtered.map((d) => {
        const hasVid = Boolean(d.solutionVideoDriveFileId && d.solutionVideoUrl && !d.videoDeletedAt);
        return `
          <div class="card col-lg">
            <div class="row-between wrap">
              <span class="pill pill-info">${esc(d.subject)} • ${esc(branchLabel(d.branch))}</span>
              <span class="pill ${d.status === "SOLVED" ? "pill-success" : d.followUpMessage ? "pill-danger" : "pill-warning"}">
                ${d.status === "SOLVED" ? "SOLVED" : d.followUpMessage ? "FOLLOW-UP" : "PENDING"}
              </span>
            </div>
            <div>
              <strong>${esc(d.studentName)}</strong>
              <span class="subtle"> • ${esc(batchDisplayLabel(d.board, d.grade, d.stream))}</span>
            </div>
            ${d.message ? `<p style="font-size:13.5px">${esc(d.message)}</p>` : ""}
            ${d.followUpMessage ? `<div class="notice error"><strong>Follow-Up:</strong> ${esc(d.followUpMessage)}</div>` : ""}
            ${hasVid ? `<span class="subtle row" style="gap:5px">${svgIcon("video", 14)} Video attached • ${esc(formatCountdown(d.videoDeleteAfter))}</span>` : ""}
            <div class="row wrap">
              ${d.attachmentChunkCount > 0 ? `<button class="btn btn-outline btn-sm" data-act="open-doubt-q" data-id="${esc(d.id)}">${svgIcon("paperclip", 15)} ${esc(d.attachmentName)} (${formatFileSize(d.attachmentSizeBytes)})</button>` : ""}
              ${d.solutionChunkCount > 0 ? `<button class="btn btn-outline btn-sm" data-act="open-doubt-sol" data-id="${esc(d.id)}">${svgIcon("fileText", 15)} Solution PDF</button>` : ""}
              ${hasVid ? `<button class="btn btn-outline btn-sm" data-act="play-doubt-video" data-id="${esc(d.id)}">${svgIcon("play", 15)} Preview Video</button>` : ""}
              <button class="btn btn-sm" data-act="open-solve-doubt" data-id="${esc(d.id)}">${d.status === "SOLVED" ? "Update Reply" : "Solve (Text / PDF / Video)"}</button>
            </div>
          </div>`;
      }).join("")}
  `;
}

function renderPaperStudioTab(state) {
  const qb = state.questionBank || [];
  const fGrade = state.qbGrade || "ALL";
  const fSubj = state.qbSubject || "ALL";
  const fSec = state.qbSection || "ALL";
  const qText = String(state.qbSearch || "").trim().toLowerCase();
  const cartIds = new Set(state.paperCartIds || []);
  const cartItems = qb.filter((q) => cartIds.has(q.id));
  const cartMarks = cartItems.reduce((s, q) => s + (Number(q.marks) || 0), 0);

  const subjects = [...new Set([...SUBJECT_SUGGESTIONS, ...qb.map((q) => q.subject).filter(Boolean)])];
  const filtered = qb.filter((q) => {
    if (fGrade !== "ALL" && Number(q.grade) !== Number(fGrade)) return false;
    if (fSubj !== "ALL" && String(q.subject || "").toLowerCase() !== fSubj.toLowerCase()) return false;
    if (fSec !== "ALL" && q.sectionType !== fSec) return false;
    if (qText && !`${q.questionText} ${q.chapter} ${q.sourceRef || ""}`.toLowerCase().includes(qText)) return false;
    return true;
  });

  return `
    <div class="card row-between wrap">
      <div>
        <span class="mono-label muted">QUANTUM-STYLE NCERT PAPER STUDIO</span>
        <strong style="font-size:18px;display:block">Question Bank (${qb.length}) • Paper Cart (${cartItems.length} Qs / ${cartMarks} Marks)</strong>
      </div>
      <div class="row wrap">
        <button class="btn btn-outline btn-sm" data-act="open-import-csv">Import CSV</button>
        <button class="btn btn-outline btn-sm" data-act="open-add-question">+ Add Question</button>
        <button class="btn btn-volt btn-sm" data-act="open-print-paper" ${cartItems.length === 0 ? "disabled" : ""}>Print Paper (${cartMarks}m)</button>
      </div>
    </div>

    <div class="card col">
      <div class="grid-3">
        <select class="select" id="qb-grade">
          <option value="ALL">All Classes (6–12)</option>
          ${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${String(fGrade) === String(g) ? "selected" : ""}>Class ${g}</option>`).join("")}
        </select>
        <select class="select" id="qb-subject">
          <option value="ALL">All Subjects</option>
          ${subjects.map((s) => `<option value="${esc(s)}" ${fSubj === s ? "selected" : ""}>${esc(s)}</option>`).join("")}
        </select>
        <select class="select" id="qb-section">
          <option value="ALL">All Types</option>
          ${QUESTION_SECTIONS.map((sec) => `<option value="${sec.id}" ${fSec === sec.id ? "selected" : ""}>${esc(sec.label)}</option>`).join("")}
        </select>
      </div>
      <div class="row wrap">
        <input class="input flex-1" id="qb-search" placeholder="Search chapter, question text, or source ref…" value="${esc(state.qbSearch || "")}" />
        <button class="btn btn-outline btn-sm" data-act="qb-auto-pick">Auto-Pick 10 Qs</button>
        ${cartItems.length > 0 ? `<button class="btn btn-outline btn-sm" data-act="qb-clear-cart">Clear Cart</button>` : ""}
      </div>
    </div>

    ${filtered.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("fileText", 28)}</div><strong>No questions match</strong><div class="subtle">Add questions manually or bulk import a CSV file to build printable papers & OMR sheets.</div></div>` :
      filtered.slice(0, 80).map((q) => {
        const inCart = cartIds.has(q.id);
        return `
          <div class="card col" style="${inCart ? "border-color:var(--accent);border-width:1.5px" : ""}">
            <div class="row-between wrap">
              <div class="row wrap">
                <span class="pill pill-info">Class ${esc(q.grade)} • ${esc(q.subject)}</span>
                <span class="pill pill-accent">${esc(sectionMeta(q.sectionType).shortLabel)} • ${esc(q.marks)}m</span>
                <span class="pill pill-warning">${esc(sourceMeta(q.source).badge)}</span>
              </div>
              <div class="row">
                <button class="btn btn-xs ${inCart ? "" : "btn-outline"}" data-act="toggle-cart-q" data-id="${esc(q.id)}">${inCart ? `${svgIcon("check", 13)} In Paper` : "+ Add to Paper"}</button>
                <button class="btn btn-outline btn-xs" style="color:var(--danger)" data-act="delete-question" data-id="${esc(q.id)}">Del</button>
              </div>
            </div>
            ${q.chapter ? `<span class="subtle"><strong>${esc(q.chapter)}</strong>${q.sourceRef ? ` • ${esc(q.sourceRef)}` : ""}</span>` : ""}
            <p style="font-size:13.5px">${esc(q.questionText)}</p>
            ${Array.isArray(q.options) && q.options.length === 4 ? `
              <div class="grid-2 subtle">${q.options.map((o, i) => `<div><strong>(${String.fromCharCode(65 + i)})</strong> ${esc(o)} ${Number(q.correctOptionIndex) === i ? svgIcon("check", 13) : ""}</div>`).join("")}</div>` : ""}
          </div>`;
      }).join("")}
  `;
}

function renderStudentTableAndCards(list) {
  if (list.length === 0) {
    return `<div class="card empty-state"><div class="empty-icon">${svgIcon("users", 28)}</div><strong>No students found</strong></div>`;
  }
  const tableHtml = `
    <div class="table-wrap desktop-only">
      <table class="data-table">
        <thead>
          <tr><th>Student</th><th>Batch</th><th>Attendance</th><th>Paid / Annual</th><th>Balance Due</th><th>Status</th><th>Action</th></tr>
        </thead>
        <tbody>
          ${list.map((s) => {
            const due = Math.max(0, (Number(s.totalAnnualFee) || 0) - (Number(s.paidFee) || 0));
            return `
              <tr>
                <td><strong>${esc(s.fullName)}</strong><div class="subtle">${esc(s.studentPhone || "—")}</div></td>
                <td>${esc(batchDisplayLabel(s.board, s.grade, s.stream, s.branch))}</td>
                <td>${attendancePercent(s)}% <span class="subtle">(${s.attendancePresent}/${s.attendanceTotal})</span></td>
                <td>${esc(formatInr(s.paidFee))} / ${esc(formatInr(s.totalAnnualFee))}</td>
                <td><strong>${esc(formatInr(due))}</strong></td>
                <td><span class="pill ${due <= 0 && s.totalAnnualFee > 0 ? "pill-success" : s.paidFee > 0 ? "pill-warning" : "pill-danger"}">${esc(s.feeStatus || "PENDING")}</span></td>
                <td>
                  <div class="row">
                    <button class="btn btn-xs" data-act="open-student-detail" data-id="${esc(s.id)}">Manage</button>
                    ${due > 0 ? `<button class="btn btn-outline btn-xs" data-act="single-fee-remind" data-id="${esc(s.id)}">Remind</button>` : ""}
                  </div>
                </td>
              </tr>`;
          }).join("")}
        </tbody>
      </table>
    </div>
  `;
  const cardsHtml = `
    <div class="col mobile-only">
      ${list.map((s) => {
        const due = Math.max(0, (Number(s.totalAnnualFee) || 0) - (Number(s.paidFee) || 0));
        return `
          <div class="card clickable row-between" data-act="open-student-detail" data-id="${esc(s.id)}">
            <div class="col flex-1">
              <strong>${esc(s.fullName)}</strong>
              <span class="subtle">${esc(batchDisplayLabel(s.board, s.grade, s.stream, s.branch))} • ${attendancePercent(s)}% att</span>
            </div>
            <div style="text-align:right">
              <div style="font-family:var(--font-display);font-weight:700">${esc(formatInr(due))}</div>
              <span class="pill ${due <= 0 && s.totalAnnualFee > 0 ? "pill-success" : s.paidFee > 0 ? "pill-warning" : "pill-danger"}">${esc(s.feeStatus || "PENDING")}</span>
            </div>
          </div>`;
      }).join("")}
    </div>
  `;
  return tableHtml + cardsHtml;
}

export function teacherDockItems(isMainAdmin, pendingDoubts, pendingOnlinePayments = 0, openInboxCount = 0) {
  if (isMainAdmin) {
    return [
      { id: "HOME", label: "Home", icon: svgIcon("home", 20), badge: 0, section: "MAIN", tag: "nav_tab_home" },
      { id: "ACADEMICS", label: "Academics", icon: svgIcon("graduation", 20), badge: pendingDoubts, section: "MAIN", tag: "nav_tab_academics" },
      { id: "FEES", label: "Finance", icon: svgIcon("creditCard", 20), badge: pendingOnlinePayments, section: "MAIN", tag: "nav_tab_finance" },
      { id: "INBOX", label: "Inbox", icon: svgIcon("inbox", 20), badge: openInboxCount, section: "MAIN", tag: "nav_tab_inbox" },
      { id: "MORE", label: "More", icon: svgIcon("menu", 20), badge: 0, section: "SETTINGS", tag: "nav_tab_more" }
    ];
  }
  return [
    { id: "HOME", label: "Home", icon: svgIcon("home", 20), badge: 0, section: "MAIN", tag: "nav_tab_home" },
    { id: "CLASSES", label: "Classes", icon: svgIcon("users", 20), badge: 0, section: "MAIN", tag: "nav_tab_classes" },
    { id: "TESTS_AI", label: "Tests & AI", icon: svgIcon("sparkles", 20), badge: pendingDoubts, section: "MAIN", tag: "nav_tab_tests_ai" },
    { id: "MORE", label: "More", icon: svgIcon("menu", 20), badge: 0, section: "SETTINGS", tag: "nav_tab_more" }
  ];
}
