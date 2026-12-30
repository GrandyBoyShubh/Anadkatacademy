import {
  BRANCHES, BOARDS, SUBJECT_SUGGESTIONS,
  esc, safeHttpUrl, branchLabel, branchesLabel, streamLabel, batchDisplayLabel,
  formatInr, formatDisplayDate, formatTimestamp, formatFileSize,
  formatCountdown, computeGradeLabel, attendancePercent,
  renderDonutSvg, renderLineChartSvg, tsMillis, matchesStreamTarget,
  installmentStatusInfo
} from "./data.js";
import { renderStudentQuizzesScreen, quizMatchesStudent, isQuizOpen } from "./quiz-module.js";
import {
  renderTimetableScreen, renderPerformanceScreen, renderOnlineTestsScreen,
  renderCheckedPapersScreen, renderStudentLeaveScreen,
  recordMatchesStudent
} from "./student-features.js";
import { renderAiCheckerView, renderAskAiView } from "./ai-module.js?v=16";
import { svgIcon } from "./icons.js";

export function renderStudentView(state) {
  const {
    profile, student, attendance, payments, onlinePaymentLogs,
    razorpayPublic, homework, submissions, results, updates, pushAlerts, faculty, doubts
  } = state;
  const tab = state.studentTab || "HOME";
  const unread = state.unreadSolutions || 0;
  const attPct = attendancePercent(student);
  const avgScore = results.length
    ? Math.round(results.reduce((a, r) => a + (Number(r.maxMarks) > 0 ? (Number(r.marksObtained) / Number(r.maxMarks)) * 100 : 0), 0) / results.length)
    : 0;

  const myHomework = homework.filter((hw) => {
    const matchBG = hw.board === profile.board && Number(hw.grade) === Number(profile.grade);
    const streamOk = matchesStreamTarget(profile.grade, profile.stream || student?.stream, hw.stream, hw.targetStreams);
    const branchSuffix = `_${String(profile.branch || "GGC").toLowerCase()}`;
    const branchOk = !hw.batchId || (student?.batchId && hw.batchId === student.batchId) || hw.batchId.endsWith(branchSuffix);
    return matchBG && streamOk && branchOk;
  });
  const myUpdates = updates.filter((u) => {
    const boardOk = !u.targetBoard || u.targetBoard === "ALL" || u.targetBoard === profile.board;
    const gradeOk = !u.targetGrade || Number(u.targetGrade) === 0 || Number(u.targetGrade) === Number(profile.grade);
    const streamOk = !u.targetGrade || Number(u.targetGrade) === 0 || matchesStreamTarget(profile.grade, profile.stream || student?.stream, u.targetStream, u.targetStreams);
    return boardOk && gradeOk && streamOk;
  });
  const pendingPdfCount = myHomework.filter((hw) =>
    hw.submissionType === "HOME_PDF_REQUIRED" && !submissions.some((s) => s.homeworkId === hw.id)
  ).length;
  const pendingDoubts = doubts.filter((d) => d.status === "PENDING").length;
  const solvedDoubts = doubts.filter((d) => d.status === "SOLVED").length;
  const pendingFee = Math.max(0, (Number(student?.totalAnnualFee) || 0) - (Number(student?.paidFee) || 0));

  const notifOff = typeof Notification !== "undefined" && Notification.permission !== "granted" && profile.alertsEnabled !== false;

  if (state.showAskTeacher) {
    return renderAskTeacherScreen(state);
  }
  if (state.showLectureQuizzes) {
    return renderStudentQuizzesScreen(state);
  }
  const submittedQuizIds = new Set((state.quizAttempts || []).filter((a) => a.status === "SUBMITTED").map((a) => a.quizId));
  const openQuizCount = (state.lectureQuizzes || []).filter((q) => quizMatchesStudent(q, profile, student) && isQuizOpen(q) && !submittedQuizIds.has(q.id)).length;

  const sHubHeader = (title, sub = "", eyebrow = "", accentColor = "") => `
    <div class="hub-section-header">
      ${eyebrow ? `<div class="hub-eyebrow" ${accentColor ? `style="--eyebrow-color:${accentColor}"` : ""}>${esc(eyebrow)}</div>` : ""}
      <div class="hub-section-title">${esc(title)}</div>
      ${sub ? `<div class="hub-section-sub">${esc(sub)}</div>` : ""}
    </div>`;
  const sHubRow = ({ icon, title, sub, badge = 0, highlight = false, attrs = "" }) => `
    <button type="button" class="hub-row ${highlight ? "highlight" : ""}" ${attrs}>
      <span class="hub-row-icon">${icon}</span>
      <span class="hub-row-body">
        <span class="hub-row-title">${esc(title)}</span>
        <span class="hub-row-sub">${esc(sub)}</span>
      </span>
      ${badge > 0 ? `<span class="hub-row-badge">${badge}</span>` : ""}
      <span class="hub-row-chevron">${svgIcon("chevronRight", 16)}</span>
    </button>`;
  const sBackBar = (parentTab, parentLabel, title) => `
    <div class="hub-back-bar">
      <button type="button" class="hub-back-btn" data-nav="${esc(parentTab)}">${svgIcon("arrowLeft", 15)} ${esc(parentLabel)}</button>
      <span class="hub-back-title">${esc(title)}</span>
    </div>`;

  let body = "";
  let sBackPrefix = "";
  if (tab === "ATTENDANCE") sBackPrefix = sBackBar("LEARN", "Learn", "Attendance History");
  else if (tab === "STUDY") sBackPrefix = sBackBar("LEARN", "Learn", "Homework & Results");
  else if (tab === "ONLINE_TESTS") sBackPrefix = sBackBar("LEARN", "Learn", "Online Home Tests");
  else if (tab === "CHECKED_PAPERS") sBackPrefix = sBackBar("LEARN", "Learn", "Checked Papers & Practice");
  else if (tab === "TIMETABLE") sBackPrefix = sBackBar("LEARN", "Learn", "Class Timetable");
  else if (tab === "PERFORMANCE") sBackPrefix = sBackBar("LEARN", "Learn", "Performance Graphs");
  else if (tab === "LEAVE") sBackPrefix = sBackBar("MORE", "More", "Leave Requests");
  else if (tab === "FEES") sBackPrefix = sBackBar("MORE", "More", "Fees & Payments");
  else if (tab === "ALERTS") sBackPrefix = sBackBar("MORE", "More", "Updates & Profile");

  const openOnlineTestCount = (state.onlineTests || []).filter((t) =>
    t.status === "ACTIVE" && recordMatchesStudent(t, profile, student) &&
    !(state.onlineTestSubmissions || []).some((s) => s.testId === t.id) &&
    (!t.dueAt || tsMillis(t.dueAt) > Date.now())
  ).length;
  const pendingPracticeCount = (state.checkedPapers || []).filter((p) =>
    ["PENDING", "NEEDS_RETRY", "OVERDUE"].includes(p.practiceStatus)
  ).length;

  if (tab === "HOME") {
    const latestTwo = myUpdates.slice(0, 2);
    body = `
      <div class="grid-12">
        <div class="col-12">
          <div class="hero-card">
            <div class="hero-top-row">
              <span class="hero-eyebrow"><span class="hero-dot"></span>${esc(batchDisplayLabel(profile.board, profile.grade, profile.stream, profile.branch))}</span>
              <div class="hero-actions mobile-only" style="display:flex">
                <button class="icon-btn" data-act="toggle-theme" title="Toggle theme" aria-label="Toggle theme">${svgIcon(state.dark ? "sun" : "moon", 18)}</button>
                <button class="icon-btn" data-act="sign-out" title="Sign out" aria-label="Sign out">${svgIcon("logout", 18)}</button>
              </div>
            </div>
            <div class="hero-body">
              <div class="flex-1">
                <div class="hero-title">Hello, ${esc((profile.displayName || "Student").split(" ")[0])}</div>
                <div class="hero-subtitle">${profile.rollNumber ? `Roll #${esc(profile.rollNumber)} • ` : ""}${esc(branchLabel(profile.branch, false))}</div>
              </div>
              ${renderDonutSvg(attPct, 64)}
            </div>
          </div>

          <div class="stat-strip stagger-reveal" style="--stagger-i:1">
            <button type="button" class="stat-cell clickable" data-nav="ATTENDANCE">
              <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-1)"></span>Attendance</div>
              <div class="kpi-value">${(Number(student?.attendanceTotal) || 0) === 0 ? "—" : `${attPct}%`}</div>
              <div class="subtle">${Number(student?.attendancePresent) || 0}/${Number(student?.attendanceTotal) || 0}</div>
            </button>
            <button type="button" class="stat-cell clickable" data-nav="STUDY" data-sub="RESULTS">
              <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-2)"></span>Avg Score</div>
              <div class="kpi-value">${results.length ? `${avgScore}%` : "—"}</div>
              <div class="subtle">${results.length} test(s)</div>
            </button>
            <button type="button" class="stat-cell clickable" data-nav="FEES">
              <div class="kpi-label"><span class="kpi-dot" style="background:${pendingFee > 0 ? "var(--accent-3)" : "var(--accent-1)"}"></span>Fee Due</div>
              <div class="kpi-value">${esc(formatInr(pendingFee))}</div>
              <div class="subtle">${pendingFee > 0 ? "Pending" : "Clear"}</div>
            </button>
          </div>
        </div>

        ${notifOff ? `
          <div class="col-12 card row-between wrap stagger-reveal" style="--stagger-i:2">
            <div class="flex-1">
              <div class="mono-label" style="color:var(--accent-1-ink)">ALERTS PAUSED</div>
              <div class="subtle">Enable notifications for doubt replies, exam dates & fee confirmations.</div>
            </div>
            <button class="btn btn-sm" data-act="req-notif">Enable Alerts</button>
          </div>` : ""}

        <div class="col-7 grid-12-stack stagger-reveal" style="--stagger-i:2">
          ${sHubHeader("Upcoming Deadlines", "Homework PDFs & timed lecture quizzes", "Action Queue", "var(--accent-3)")}
          <div class="hub-list">
            ${pendingPdfCount === 0 && openQuizCount === 0
              ? `<div class="hub-row" style="cursor:default"><span class="hub-row-body"><span class="hub-row-title">You're all caught up</span><span class="hub-row-sub">No pending homework or quizzes right now.</span></span><span class="pill pill-success">Clear</span></div>`
              : `
                ${pendingPdfCount > 0 ? sHubRow({ icon: svgIcon("fileText", 18), title: "Homework PDFs Due", sub: `${pendingPdfCount} assignment(s) awaiting upload`, badge: pendingPdfCount, highlight: true, attrs: `data-nav="STUDY"` }) : ""}
                ${openQuizCount > 0 ? sHubRow({ icon: svgIcon("timer", 18), title: "Lecture Quizzes Open", sub: `${openQuizCount} timed quiz(zes) ready to attempt`, badge: openQuizCount, highlight: true, attrs: `data-act="open-lecture-quizzes"` }) : ""}
              `}
          </div>
        </div>

        <div class="col-5 grid-12-stack stagger-reveal" style="--stagger-i:3">
          ${sHubHeader("Latest Alerts", "Recent announcements from the academy", "Updates", "var(--accent-1)")}
          <div class="hub-list">
            ${latestTwo.length === 0
              ? sHubRow({ icon: svgIcon("megaphone", 18), title: "No recent announcements", sub: "Tap to view alerts archive", attrs: `data-nav="ALERTS"` })
              : latestTwo.map((u) => sHubRow({ icon: svgIcon("megaphone", 18), title: u.title || "Academy Update", sub: u.message || "", attrs: `data-nav="ALERTS"` })).join("")}
          </div>
        </div>
      </div>
    `;
  } else if (tab === "LEARN") {
    body = `
      <div class="page-header">
        <div class="page-header-title">Learn</div>
        <div class="page-header-sub">Homework, online tests, checked papers, timetable & quizzes</div>
      </div>
      ${sHubHeader("Daily Work", "Assignments, schedule & attendance")}
      <div class="hub-list">
        ${sHubRow({ icon: svgIcon("fileText", 18), title: "Homework & PDFs", sub: pendingPdfCount > 0 ? `${pendingPdfCount} PDF upload(s) pending` : "View worksheets & submit PDFs", badge: pendingPdfCount, highlight: pendingPdfCount > 0, attrs: `data-nav="STUDY"` })}
        ${sHubRow({ icon: svgIcon("calendar", 18), title: "Class Timetable", sub: "Weekly Mon–Sun schedule (read-only)", attrs: `data-nav="TIMETABLE"` })}
        ${sHubRow({ icon: svgIcon("calendarCheck", 18), title: "Attendance History", sub: `Current attendance: ${attPct}%`, attrs: `data-nav="ATTENDANCE"` })}
      </div>
      <button type="button" class="featured-tile" data-nav="AI_SELF_CHECK">
        <span class="featured-tile-icon">${svgIcon("sparkles", 22)}</span>
        <span class="featured-tile-body">
          <span class="featured-tile-eyebrow">MIT Sir's AI Checker <span class="featured-tile-badge">Self-Check</span></span>
          <span class="featured-tile-title">AI Paper Self-Check</span>
          <span class="featured-tile-sub">Get red-ink style feedback & 3 practice Qs • Does NOT change marks</span>
        </span>
        <span style="opacity:0.75">${svgIcon("chevronRight", 20)}</span>
      </button>
      ${sHubHeader("Assessments & Progress", "Online tests, checked papers & graphs")}
      <div class="hub-list">
        ${sHubRow({ icon: svgIcon("laptop", 18), title: "Online Home Tests", sub: openOnlineTestCount > 0 ? `${openOnlineTestCount} test(s) open to take` : "Remote timed tests from home", badge: openOnlineTestCount, highlight: openOnlineTestCount > 0, attrs: `data-nav="ONLINE_TESTS"` })}
        ${sHubRow({ icon: svgIcon("fileCheck", 18), title: "Checked Papers & Practice", sub: pendingPracticeCount > 0 ? `${pendingPracticeCount} practice set(s) pending` : "Marks, wrong Qs & practice PDFs", badge: pendingPracticeCount, highlight: pendingPracticeCount > 0, attrs: `data-nav="CHECKED_PAPERS"` })}
        ${sHubRow({ icon: svgIcon("timer", 18), title: "Lecture Quizzes", sub: openQuizCount > 0 ? `${openQuizCount} timed quiz(zes) open` : "Timed exit checks", badge: openQuizCount, highlight: openQuizCount > 0, attrs: `data-act="open-lecture-quizzes"` })}
        ${sHubRow({ icon: svgIcon("trendingUp", 18), title: "Test Results", sub: results.length ? `Avg score ${avgScore}% across ${results.length} test(s)` : "View marks & feedback", attrs: `data-nav="STUDY" data-sub="RESULTS"` })}
        ${sHubRow({ icon: svgIcon("barChart", 18), title: "Performance Graphs", sub: "Score trend, subject bars & HW misses", attrs: `data-nav="PERFORMANCE"` })}
      </div>
    `;
  } else if (tab === "DOUBTS") {
    body = `
      <div class="page-header">
        <div class="page-header-title">Doubts</div>
        <div class="page-header-sub">Instant step-by-step AI help or direct faculty threads</div>
      </div>
      <button type="button" class="featured-tile" data-nav="ASK_AI">
        <span class="featured-tile-icon">${svgIcon("sparkles", 22)}</span>
        <span class="featured-tile-body">
          <span class="featured-tile-eyebrow">24/7 Tutor <span class="featured-tile-badge">Instant</span></span>
          <span class="featured-tile-title">Ask AI MIT Sir</span>
          <span class="featured-tile-sub">Upload a photo, PDF, or type your question for step-by-step solutions</span>
        </span>
        <span style="opacity:0.75">${svgIcon("chevronRight", 20)}</span>
      </button>
      <div class="hub-list">
        ${sHubRow({ icon: svgIcon("message", 18), title: "Ask a Teacher", sub: unread > 0 ? `${unread} new solution(s) ready` : `${pendingDoubts} pending • ${solvedDoubts} solved`, badge: unread, highlight: unread > 0, attrs: `data-act="open-ask-teacher"` })}
      </div>
      <div class="subtle" style="padding:2px 8px">Privacy protected — doubts are shared only with your assigned teachers. Video explanations expire automatically after 24 hours.</div>
    `;
  } else if (tab === "MORE") {
    body = `
      <div class="page-header">
        <div class="page-header-title">More</div>
        <div class="page-header-sub">${esc(profile.displayName || "Student")} • ${esc(batchDisplayLabel(profile.board, profile.grade, profile.stream, profile.branch))}</div>
      </div>
      ${sHubHeader("Student Services", "Leave, fees & notices")}
      <div class="hub-list">
        ${sHubRow({ icon: svgIcon("calendarX", 18), title: "Leave Requests", sub: `${(state.leaveRequests || []).length} request(s) • Apply advance leave`, attrs: `data-nav="LEAVE"` })}
        ${sHubRow({ icon: svgIcon("creditCard", 18), title: "Fees & Online Payment", sub: pendingFee > 0 ? `Due ${formatInr(pendingFee)}` : "All tuition dues cleared", highlight: pendingFee > 0, attrs: `data-nav="FEES"` })}
        ${sHubRow({ icon: svgIcon("bell", 18), title: "Exam Updates & Alerts", sub: "Official circulars & reminders", attrs: `data-nav="ALERTS"` })}
      </div>
      ${sHubHeader("Account & Appearance")}
      <div class="hub-list">
        ${sHubRow({ icon: svgIcon("user", 18), title: "My Profile & Alert Preferences", sub: "Edit student details & notifications", attrs: `data-nav="ALERTS"` })}
        ${sHubRow({ icon: svgIcon(state.dark ? "sun" : "moon", 18), title: state.dark ? "Switch to Light Mode" : "Switch to Dark Mode", sub: state.dark ? "Dark theme active" : "Light theme active", attrs: `data-act="toggle-theme"` })}
        ${sHubRow({ icon: svgIcon("info", 18), title: "About Academy", sub: "Branches, contact info & version", attrs: `data-act="open-about"` })}
        ${sHubRow({ icon: svgIcon("logout", 18), title: "Sign Out", sub: "Exit this portal session", attrs: `data-act="sign-out"` })}
      </div>
    `;
  } else if (tab === "ONLINE_TESTS") {
    body = renderOnlineTestsScreen(state);
  } else if (tab === "CHECKED_PAPERS") {
    body = renderCheckedPapersScreen(state, false);
  } else if (tab === "AI_SELF_CHECK") {
    body = renderAiCheckerView(state, { isStudent: true });
  } else if (tab === "ASK_AI") {
    body = renderAskAiView(state);
  } else if (tab === "TIMETABLE") {
    body = renderTimetableScreen(state, profile, student, "Class Timetable");
  } else if (tab === "PERFORMANCE") {
    body = renderPerformanceScreen(state, profile, student);
  } else if (tab === "LEAVE") {
    body = renderStudentLeaveScreen(state, profile.displayName || "Student");
  } else if (tab === "ATTENDANCE") {
    const present = Number(student?.attendancePresent) || 0;
    const total = Number(student?.attendanceTotal) || 0;
    body = `
      <div class="hero-card">
        <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>Attendance Tracker</span></div>
        <div class="hero-body">
          <div class="flex-1">
            <div class="hero-title">${present} / ${total} Classes</div>
            <div class="hero-subtitle">Target ≥ 75% for board exam readiness</div>
          </div>
          ${renderDonutSvg(attPct, 72)}
        </div>
      </div>
      ${attendance.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("calendarCheck", 28)}</div><strong>No attendance marked yet</strong><div class="subtle">Your daily class attendance will appear here.</div></div>` : `
        <div class="table-wrap desktop-only">
          <table class="data-table">
            <thead><tr><th>Date</th><th>Subject</th><th>Status</th></tr></thead>
            <tbody>
              ${attendance.slice(0, 90).map((a) => `
                <tr>
                  <td><strong>${esc(formatDisplayDate(a.date))}</strong></td>
                  <td>${esc(a.subject || "Regular Class")}</td>
                  <td><span class="pill ${a.status === "PRESENT" ? "pill-success" : a.status === "LATE" ? "pill-warning" : "pill-danger"}">${esc(a.status)}</span></td>
                </tr>`).join("")}
            </tbody>
          </table>
        </div>
        <div class="col mobile-only">
          ${attendance.slice(0, 60).map((a) => `
            <div class="card row-between">
              <div class="col">
                <strong>${esc(formatDisplayDate(a.date))}</strong>
                <span class="subtle">${esc(a.subject || "Regular Class")}</span>
              </div>
              <span class="pill ${a.status === "PRESENT" ? "pill-success" : a.status === "LATE" ? "pill-warning" : "pill-danger"}">${esc(a.status)}</span>
            </div>`).join("")}
        </div>`}
    `;
  } else if (tab === "STUDY") {
    const sub = state.studySubTab || "HW";
    body = `
      <div class="seg-bar">
        <button class="${sub === "HW" ? "active" : ""}" data-act="study-sub" data-val="HW">Homework (${myHomework.length})</button>
        <button class="${sub === "RESULTS" ? "active" : ""}" data-act="study-sub" data-val="RESULTS">Results (${results.length})</button>
      </div>
      ${sub === "HW" ? (myHomework.length === 0 ? `
        <div class="card empty-state"><div class="empty-icon">${svgIcon("book", 28)}</div><strong>No homework posted yet</strong><div class="subtle">Worksheets & PDFs for your batch will appear here.</div></div>` :
        `<div class="col-lg">${myHomework.map((hw) => {
          const mySub = submissions.find((s) => s.homeworkId === hw.id);
          const safeExtUrl = safeHttpUrl(hw.externalLinkUrl);
          return `
            <div class="card col-lg">
              <div class="row-between wrap">
                <span class="pill pill-info">${esc(hw.subject)}</span>
                <span class="pill ${mySub ? (mySub.status === "REVIEWED" ? "pill-success" : mySub.status === "NEEDS_REVISION" ? "pill-danger" : "pill-warning") : "pill-warning"}">
                  ${mySub ? esc(mySub.status) : `Due ${esc(formatDisplayDate(hw.dueDate))}`}
                </span>
              </div>
              <div>
                <strong style="font-family:var(--font-display);font-size:15.5px">${esc(hw.title)}</strong>
                <p class="muted" style="font-size:13px;margin-top:4px">${esc(hw.instructions)}</p>
              </div>
              ${mySub?.teacherFeedback ? `<div class="notice">Feedback: ${esc(mySub.teacherFeedback)}</div>` : ""}
              <div class="row wrap">
                ${hw.attachmentChunkCount > 0 ? `<button class="btn btn-outline btn-sm" data-act="open-hw-file" data-id="${esc(hw.id)}">${svgIcon("fileText", 15)} Open ${esc(hw.attachmentName || "Worksheet")}</button>` : ""}
                ${safeExtUrl ? `<a class="btn btn-outline btn-sm" style="text-decoration:none" href="${esc(safeExtUrl)}" target="_blank" rel="noopener noreferrer">${svgIcon("link", 15)} Resource Link</a>` : ""}
                ${hw.submissionType !== "NOTEBOOK_ONLY" ? `<button class="btn btn-sm" data-act="open-upload-sub" data-id="${esc(hw.id)}">${mySub ? "Re-upload PDF" : "Upload PDF"}</button>` : ""}
              </div>
            </div>`;
        }).join("")}</div>`) : `
        <div class="card col">
          <div class="row-between wrap">
            <span class="mono-label muted">SCORE TREND</span>
            <button class="btn btn-outline btn-sm" data-act="print-report-card">Print Report Card PDF</button>
          </div>
          ${renderLineChartSvg(results.slice(-10).map((r) => ({
            label: r.subject || r.testTitle,
            score: Number(r.maxMarks) > 0 ? (Number(r.marksObtained) / Number(r.maxMarks)) * 100 : 0
          })))}
        </div>
        ${results.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("trendingUp", 28)}</div><strong>No results yet</strong></div>` :
          results.map((r) => {
            const pct = Number(r.maxMarks) > 0 ? Math.round((Number(r.marksObtained) / Number(r.maxMarks)) * 100) : 0;
            return `
              <div class="card row-between wrap">
                <div class="col">
                  <strong>${esc(r.testTitle)}</strong>
                  <span class="subtle">${esc(r.subject)} • ${esc(formatDisplayDate(r.examDate || r.testDate))}${r.remarks ? ` • ${esc(r.remarks)}` : ""}</span>
                </div>
                <div style="text-align:right">
                  <div style="font-family:var(--font-display);font-weight:700;font-size:17px">${esc(r.marksObtained)}/${esc(r.maxMarks)}</div>
                  <span class="pill ${pct >= 75 ? "pill-success" : pct >= 50 ? "pill-warning" : "pill-danger"}">${pct}% • ${computeGradeLabel(pct)}</span>
                </div>
              </div>`;
          }).join("")}
      `}
    `;
  } else if (tab === "FEES") {
    const total = Number(student?.totalAnnualFee) || 0;
    const paid = Number(student?.paidFee) || 0;
    const ratio = total > 0 ? Math.min(100, Math.round((paid / total) * 100)) : 0;
    const rzpReady = Boolean(razorpayPublic?.webAppUrl);
    const defaultAmt = state.rzpAmount || (pendingFee > 0 ? String(pendingFee) : "5000");
    const defaultNote = state.rzpNote || "Tuition Fee Installment";
    const pendingLogs = (onlinePaymentLogs || []).filter((l) => l.status === "PENDING_ADMIN_CONFIRM");

    body = `
      <div class="hero-card">
        <div class="hero-top-row">
          <span class="hero-eyebrow"><span class="hero-dot"></span>Tuition Fees</span>
          <span class="pill ${pendingFee <= 0 && total > 0 ? "pill-success" : paid > 0 ? "pill-warning" : "pill-danger"}">${esc(student?.feeStatus || "PENDING")}</span>
        </div>
        <div class="hero-title">${esc(formatInr(paid))} <span style="font-size:15px;opacity:.65">/ ${esc(formatInr(total))}</span></div>
        <div class="progress-track"><div class="progress-fill" style="width:${ratio}%"></div></div>
        <div class="hero-subtitle">Remaining balance: ${esc(formatInr(pendingFee))}</div>
      </div>

      ${rzpReady ? `
        <div class="rzp-card">
          <div class="row-between wrap">
            <div>
              <span class="mono-label" style="color:var(--accent)">FULL IN-APP CHECKOUT • RAZORPAY</span>
              <h3 style="font-size:18px;margin-top:2px">Pay Tuition Fees Online</h3>
            </div>
            <span class="pill pill-accent">${esc(String(razorpayPublic.mode || "test").toUpperCase())}</span>
          </div>
          <div class="chip-row">
            ${pendingFee > 0 ? `<button type="button" class="chip ${defaultAmt === String(pendingFee) ? "active" : ""}" data-act="rzp-preset" data-val="${pendingFee}">Full Due (${esc(formatInr(pendingFee))})</button>` : ""}
            ${[1000, 2500, 5000, 10000].map((v) => `<button type="button" class="chip ${defaultAmt === String(v) ? "active" : ""}" data-act="rzp-preset" data-val="${v}">${esc(formatInr(v))}</button>`).join("")}
          </div>
          <form class="col" id="form-rzp-pay">
            <div class="grid-2">
              <input class="input" type="number" name="amountInr" id="rzp-amount" min="1" max="500000" required value="${esc(defaultAmt)}" placeholder="Amount (INR)" />
              <input class="input" name="installmentLabel" id="rzp-note" maxlength="80" required value="${esc(defaultNote)}" placeholder="Term / Note (e.g. Term 1)" />
            </div>
            <button class="btn btn-volt btn-full" type="submit" ${state.rzpBusy ? "disabled" : ""}>
              ${state.rzpBusy ? "Opening Checkout…" : `Pay ${formatInr(Number(defaultAmt) || 0)} via Razorpay`}
            </button>
          </form>
          <span class="subtle" style="font-size:11.5px">Supports UPI, Cards, Netbanking & Wallets. Receipts are verified and issued automatically after confirmation.</span>
        </div>` : `
        <div class="card row-between wrap">
          <div class="flex-1">
            <div class="mono-label muted">ONLINE PAYMENTS</div>
            <div class="subtle">Online Razorpay checkout will appear here once the academy admin enables it.</div>
          </div>
        </div>`}

      ${pendingLogs.length > 0 ? `
        <div class="card col">
          <span class="mono-label" style="color:var(--warning)">AWAITING RECEIPT CONFIRMATION (${pendingLogs.length})</span>
          ${pendingLogs.map((l) => `
            <div class="row-between wrap" style="padding:6px 0;border-bottom:1px solid var(--border)">
              <div class="col">
                <strong>${esc(l.installmentLabel || "Online Tuition Fee")}</strong>
                <span class="subtle">${esc(l.paymentId)} • ${esc(l.method || "online")} • ${esc(formatTimestamp(l.createdAt))}</span>
              </div>
              <div style="text-align:right">
                <strong>${esc(formatInr(l.amountInr))}</strong><br/>
                <span class="pill pill-warning">Verifying</span>
              </div>
            </div>`).join("")}
        </div>` : ""}

      ${(state.feeInstallments || []).length > 0 ? `
        <div class="mono-label muted">INSTALLMENT SCHEDULE (${state.feeInstallments.length})</div>
        <div class="col">${[...state.feeInstallments].sort((a, b) => String(a.dueDate).localeCompare(String(b.dueDate))).map((inst) => {
          const info = installmentStatusInfo(inst);
          return `
            <div class="card row-between wrap">
              <div class="col">
                <strong>${esc(inst.title)}</strong>
                <span class="subtle">Due ${esc(formatDisplayDate(inst.dueDate))}</span>
              </div>
              <div class="row">
                <strong>${esc(formatInr(inst.amountInr))}</strong>
                <span class="pill ${info.cls}">${esc(info.label)}</span>
              </div>
            </div>`;
        }).join("")}</div>` : ""}

      <div class="mono-label muted">OFFICIAL FEE RECEIPTS (${payments.length})</div>
      ${payments.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("receipt", 28)}</div><strong>No receipts recorded yet</strong><div class="subtle">Confirmed online and office payments appear here instantly.</div></div>` :
        payments.map((p) => `
          <div class="card row-between wrap">
            <div class="col flex-1">
              <strong>${esc(p.installmentLabel || "Fee Installment")}</strong>
              <span class="subtle">${esc(p.receiptNumber)} • ${esc(p.paymentMode)} • ${esc(formatTimestamp(p.paidAt))}</span>
            </div>
            <div class="row">
              <strong style="font-family:var(--font-display);font-size:16px;color:var(--success)">${esc(formatInr(p.amountInr))}</strong>
              <button class="btn btn-outline btn-xs" data-act="print-receipt" data-id="${esc(p.id)}">Receipt PDF</button>
            </div>
          </div>`).join("")}
    `;
  } else {
    const sub = state.alertsSubTab || "UPDATES";
    body = `
      <div class="seg-bar">
        <button class="${sub === "UPDATES" ? "active" : ""}" data-act="alerts-sub" data-val="UPDATES">Notices</button>
        <button class="${sub === "PROFILE" ? "active" : ""}" data-act="alerts-sub" data-val="PROFILE">Profile</button>
      </div>
      ${sub === "UPDATES" ? `
        ${pushAlerts.map((a) => `
          <div class="card col">
            <div class="row-between"><span class="pill ${a.type === "FEE_REMINDER" ? "pill-danger" : "pill-warning"}">${esc(a.type)}</span><span class="subtle">${esc(formatTimestamp(a.createdAt))}</span></div>
            <strong>${esc(a.title)}</strong>
            <span class="muted" style="font-size:13px">${esc(a.message)}</span>
          </div>`).join("")}
        ${myUpdates.length === 0 && pushAlerts.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("bell", 28)}</div><strong>All caught up</strong><div class="subtle">Exam updates and reminders appear here.</div></div>` :
          myUpdates.map((u) => `
            <div class="card col">
              <div class="row-between"><span class="pill ${u.important ? "pill-danger" : "pill-info"}">${esc(u.category || "NOTICE")}</span><span class="subtle">${esc(formatTimestamp(u.createdAt))}</span></div>
              <strong>${esc(u.title)}</strong>
              <span class="muted" style="font-size:13px">${esc(u.message)}</span>
              ${u.examDate ? `<span class="mono-label" style="color:var(--accent)">Exam Date: ${esc(formatDisplayDate(u.examDate))}</span>` : ""}
            </div>`).join("")}
      ` : `
        <div class="card col-lg">
          <div class="row-between wrap">
            <strong>Notifications</strong>
            <button class="btn btn-outline btn-sm" data-act="test-notif">Send Test Alert</button>
          </div>
          <div class="row-between">
            <span class="subtle">Live alerts on this device</span>
            <button class="chip ${profile.alertsEnabled !== false ? "active" : ""}" data-act="toggle-alerts">${profile.alertsEnabled !== false ? "ON" : "OFF"}</button>
          </div>
          <div class="divider"></div>
          <div class="row-between">
            <strong>Appearance</strong>
            <button class="chip" data-act="toggle-theme">${state.dark ? "Switch to Light" : "Switch to Dark"}</button>
          </div>
          <div class="divider"></div>
          <div class="col">
            <div class="mono-label muted">STUDENT PROFILE</div>
            <div><strong>${esc(profile.displayName)}</strong></div>
            <div class="subtle">${esc(batchDisplayLabel(profile.board, profile.grade, profile.stream, profile.branch))}</div>
            <div class="subtle">Phone: ${esc(profile.studentPhone)} • Parent: ${esc(profile.parentPhone)}</div>
          </div>
          <div class="row wrap">
            <button class="btn btn-outline flex-1" data-act="edit-student-profile">Edit Profile</button>
            <button class="btn btn-outline flex-1" data-act="open-about">About Branches</button>
            <button class="btn btn-danger flex-1" data-act="sign-out">Sign Out</button>
          </div>
        </div>
      `}
    `;
  }

  return sBackPrefix + body;
}

function renderAskTeacherScreen(state) {
  const { faculty, doubts, profile } = state;
  const subjects = [...new Set([
    ...SUBJECT_SUGGESTIONS,
    ...faculty.flatMap((f) => String(f.subjects || "").split(/[,/;\n]/).map((s) => s.trim()).filter(Boolean))
  ])];
  const chosenSubj = state.doubtSubject || subjects[0] || "Mathematics";
  const matchedTeachers = faculty.filter((f) => {
    const s = String(f.subjects || "").toLowerCase();
    return s.includes(chosenSubj.toLowerCase()) || !s;
  });

  return `
    <div class="row-between">
      <button class="btn btn-outline btn-sm" data-act="close-ask-teacher">${svgIcon("arrowLeft", 15)} Back</button>
      <span class="mono-label muted">ASK A TEACHER</span>
    </div>

    <form class="card col-lg" id="form-new-doubt">
      <strong style="font-family:var(--font-display);font-size:16px">Send a Doubt (Photo / PDF + Message)</strong>
      <div class="grid-2">
        <div>
          <label class="field-label">Subject</label>
          <select class="select" name="subject" id="doubt-subject-select">
            ${subjects.map((s) => `<option value="${esc(s)}" ${s === chosenSubj ? "selected" : ""}>${esc(s)}</option>`).join("")}
          </select>
        </div>
        <div>
          <label class="field-label">Send To Teacher</label>
          <select class="select" name="teacherUid">
            <option value="ANY|Any Available Teacher">Any Available Teacher (${esc(branchLabel(profile.branch))})</option>
            ${matchedTeachers.map((t) => `<option value="${esc(t.uid)}|${esc(t.displayName)}">${esc(t.displayName)} • ${esc(branchesLabel(t))}</option>`).join("")}
          </select>
        </div>
      </div>
      <div>
        <label class="field-label">Question / Message</label>
        <textarea class="textarea" name="message" placeholder="Describe the step or question you are stuck on..."></textarea>
      </div>
      <div>
        <label class="field-label">Attach Photo or PDF (Optional, max 2.8 MB)</label>
        <input class="input" type="file" name="attachment" accept="image/*,application/pdf" />
      </div>
      <button class="btn btn-full" type="submit">Send Doubt to Teacher</button>
    </form>

    <div class="mono-label muted" style="margin-top:4px">YOUR DOUBT HISTORY (${doubts.length})</div>
    ${doubts.length === 0 ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("message", 28)}</div><strong>No doubts asked yet</strong></div>` :
      doubts.map((d) => {
        const hasVidRecord = Boolean(d.solutionVideoDriveFileId);
        const vidDeleted = Boolean(d.videoDeletedAt) || (hasVidRecord && !d.solutionVideoUrl);
        const vidExpired = d.videoDeleteAfter && tsMillis(d.videoDeleteAfter) <= Date.now();
        const hasActiveVid = hasVidRecord && Boolean(d.solutionVideoUrl) && !vidDeleted && !vidExpired;
        return `
          <div class="card col-lg">
            <div class="row-between wrap">
              <span class="pill pill-info">${esc(d.subject)} ${svgIcon("arrowRight", 12)} ${esc(d.teacherName)}</span>
              <span class="pill ${d.status === "SOLVED" ? "pill-success" : "pill-warning"}">${d.status === "SOLVED" ? "SOLVED" : d.followUpMessage ? "FOLLOW-UP" : "PENDING"}</span>
            </div>
            ${d.message ? `<p style="font-size:13.5px">${esc(d.message)}</p>` : ""}
            ${d.attachmentChunkCount > 0 ? `<button class="btn btn-outline btn-sm" data-act="open-doubt-q" data-id="${esc(d.id)}">${svgIcon("paperclip", 15)} ${esc(d.attachmentName)} (${formatFileSize(d.attachmentSizeBytes)})</button>` : ""}
            ${d.solutionNote || d.solutionChunkCount > 0 || hasVidRecord ? `
              <div style="background:var(--success-bg);border:1px solid color-mix(in srgb,var(--success) 26%,transparent);border-radius:14px;padding:12px" class="col">
                <div class="mono-label" style="color:var(--success)">SOLUTION BY ${esc(d.solvedByName || "TEACHER")}</div>
                ${d.solutionNote ? `<p style="font-size:13px">${esc(d.solutionNote)}</p>` : ""}
                <div class="row wrap">
                  ${d.solutionChunkCount > 0 ? `<button class="btn btn-sm" data-act="open-doubt-sol" data-id="${esc(d.id)}">${svgIcon("fileText", 15)} Open Solution PDF</button>` : ""}
                  ${hasActiveVid ? `<button class="btn btn-volt btn-sm" data-act="play-doubt-video" data-id="${esc(d.id)}">${svgIcon("play", 15)} Watch Video Solution</button>` : ""}
                </div>
                ${hasActiveVid ? `<span class="subtle row" style="gap:4px">${svgIcon("timer", 14)} ${esc(formatCountdown(d.videoDeleteAfter))}</span>` : ""}
                ${hasVidRecord && (vidDeleted || vidExpired) ? `<span class="subtle">Video explanation expired and was removed after 24 hours.</span>` : ""}
              </div>` : ""}
            ${d.followUpMessage ? `<div class="notice"><strong>Your follow-up:</strong> ${esc(d.followUpMessage)}</div>` : ""}
            <div class="row wrap">
              ${d.status === "SOLVED" ? `<button class="btn btn-outline btn-sm" data-act="open-followup" data-id="${esc(d.id)}">Still Unclear? Ask Follow-Up</button>` : `<button class="btn btn-outline btn-sm" data-act="withdraw-doubt" data-id="${esc(d.id)}">Withdraw</button>`}
            </div>
          </div>`;
      }).join("")}
  `;
}

export function studentDockItems(unreadCount) {
  return [
    { id: "HOME", label: "Home", icon: svgIcon("home", 20), badge: 0, section: "MAIN", tag: "nav_tab_home" },
    { id: "LEARN", label: "Learn", icon: svgIcon("book", 20), badge: 0, section: "MAIN", tag: "nav_tab_learn" },
    { id: "DOUBTS", label: "Doubts", icon: svgIcon("message", 20), badge: unreadCount, section: "MAIN", tag: "nav_tab_doubts" },
    { id: "MORE", label: "More", icon: svgIcon("menu", 20), badge: 0, section: "SETTINGS", tag: "nav_tab_more" }
  ];
}
