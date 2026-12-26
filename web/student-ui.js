import {
  BRANCHES, BOARDS, SUBJECT_SUGGESTIONS,
  esc, safeHttpUrl, branchLabel, streamLabel, batchDisplayLabel,
  formatInr, formatDisplayDate, formatTimestamp, formatFileSize,
  formatCountdown, computeGradeLabel, attendancePercent,
  renderDonutSvg, renderLineChartSvg, tsMillis
} from "./data.js";
import { renderStudentQuizzesScreen, quizMatchesStudent, isQuizOpen } from "./quiz-module.js";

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
    const branchSuffix = `_${String(profile.branch || "GGC").toLowerCase()}`;
    const branchOk = !hw.batchId || (student?.batchId && hw.batchId === student.batchId) || hw.batchId.endsWith(branchSuffix);
    return matchBG && branchOk;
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

  let body = "";
  if (tab === "HOME") {
    const latest = updates[0];
    const recentHw = myHomework.slice(0, 3);
    const recentRes = results.slice(0, 3);
    const branchInfo = BRANCHES[profile.branch] || BRANCHES.GGC;
    body = `
      <div class="hero-card">
        <div class="hero-top-row">
          <span class="hero-eyebrow"><span class="hero-dot"></span>${esc(batchDisplayLabel(profile.board, profile.grade, profile.stream, profile.branch))}</span>
          <div class="hero-actions mobile-only" style="display:flex">
            <button class="icon-btn" data-act="toggle-theme" title="Toggle theme">${state.dark ? "☀️" : "🌙"}</button>
            <button class="icon-btn" data-act="sign-out" title="Sign out">↪</button>
          </div>
        </div>
        <div class="hero-body">
          <div class="flex-1">
            <div class="hero-title">Hello, ${esc((profile.displayName || "Student").split(" ")[0])}</div>
            <div class="hero-subtitle">${profile.rollNumber ? `Roll #${esc(profile.rollNumber)} • ` : ""}${esc(branchLabel(profile.branch, false))}</div>
          </div>
          ${renderDonutSvg(attPct, 72)}
        </div>
      </div>

      ${notifOff ? `
        <div class="card row-between wrap">
          <div class="flex-1">
            <div class="mono-label" style="color:var(--accent)">ALERTS PAUSED</div>
            <div class="subtle">Enable notifications for doubt replies, exam dates & fee confirmations.</div>
          </div>
          <button class="btn btn-sm" data-act="req-notif">Enable Alerts</button>
        </div>` : ""}

      <h3 class="section-heading">Quick Actions</h3>
      <div class="grid-2">
        <button class="tool-tile primary" data-act="open-ask-teacher">
          <span class="tool-tile-icon">💬</span>
          <div>
            <div class="tool-tile-title">Ask a Teacher</div>
            <div class="tool-tile-sub">${unread > 0 ? `${unread} new reply` : pendingDoubts > 0 ? `${pendingDoubts} pending` : "Photo, PDF or video"}</div>
          </div>
        </button>
        <button class="tool-tile" data-nav="STUDY">
          <span class="tool-tile-icon">📄</span>
          <div>
            <div class="tool-tile-title">Homework PDFs</div>
            <div class="tool-tile-sub">${pendingPdfCount > 0 ? `${pendingPdfCount} due now` : `${myHomework.length} assigned`}</div>
          </div>
        </button>
        <button class="tool-tile" data-nav="FEES">
          <span class="tool-tile-icon">💳</span>
          <div>
            <div class="tool-tile-title">Pay Fees</div>
            <div class="tool-tile-sub">${pendingFee > 0 ? `Due ${esc(formatInr(pendingFee))}` : "All dues clear"}</div>
          </div>
        </button>
        <button class="tool-tile" data-nav="STUDY" data-sub="RESULTS">
          <span class="tool-tile-icon">📈</span>
          <div>
            <div class="tool-tile-title">My Results</div>
            <div class="tool-tile-sub">${results.length > 0 ? `Avg ${avgScore}%` : "View report card"}</div>
          </div>
        </button>
      </div>
      <button class="card row-between wrap" style="margin-top:10px;width:100%;text-align:left;cursor:pointer;border-color:${openQuizCount > 0 ? "var(--accent)" : "var(--border)"}" data-act="open-lecture-quizzes">
        <div class="row" style="gap:12px">
          <span class="tool-tile-icon">⏱️</span>
          <div>
            <div style="font-weight:700">Lecture Quizzes</div>
            <div class="subtle">${openQuizCount > 0 ? `${openQuizCount} timed quiz${openQuizCount === 1 ? "" : "zes"} waiting • Leave-app lock` : "Timed end-of-lecture exit checks"}</div>
          </div>
        </div>
        <span class="badge ${openQuizCount > 0 ? "badge-success" : "badge-info"}">${openQuizCount > 0 ? `${openQuizCount} LIVE` : "OPEN"}</span>
      </button>

      <h3 class="section-heading">Your Snapshot</h3>
      <div class="kpi-grid-4">
        <div class="card clickable" data-nav="ATTENDANCE">
          <div class="kpi-label"><span class="kpi-dot" style="background:var(--success)"></span>Attendance</div>
          <div class="kpi-value">${attPct}%</div>
          <div class="subtle">${Number(student?.attendancePresent) || 0} / ${Number(student?.attendanceTotal) || 0} classes</div>
        </div>
        <div class="card clickable" data-nav="STUDY" data-sub="RESULTS">
          <div class="kpi-label"><span class="kpi-dot" style="background:var(--info)"></span>Avg Score</div>
          <div class="kpi-value">${results.length ? `${avgScore}%` : "—"}</div>
          <div class="subtle">${results.length} test(s) graded</div>
        </div>
        <div class="card clickable" data-nav="FEES">
          <div class="kpi-label"><span class="kpi-dot" style="background:${pendingFee > 0 ? "var(--danger)" : "var(--success)"}"></span>Fee Balance</div>
          <div class="kpi-value">${esc(formatInr(pendingFee))}</div>
          <div class="subtle">${pendingFee > 0 ? (razorpayPublic?.webAppUrl ? "Pay online now" : "Balance due") : "All cleared"}</div>
        </div>
        <div class="card clickable" data-act="open-ask-teacher">
          <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent)"></span>Doubts</div>
          <div class="kpi-value">${solvedDoubts + pendingDoubts}</div>
          <div class="subtle">${pendingDoubts} pending • ${solvedDoubts} solved</div>
        </div>
      </div>

      <div class="desktop-split">
        <div class="card clickable col" data-nav="STUDY">
          <div class="row-between">
            <strong style="font-family:var(--font-display);font-size:15px">Recent Homework</strong>
            <span class="subtle" style="color:var(--accent);font-weight:700">View all</span>
          </div>
          ${recentHw.length === 0 ? `<div class="subtle">No homework posted for your batch yet. New worksheets will appear here.</div>` :
            recentHw.map((hw) => {
              const mySub = submissions.find((s) => s.homeworkId === hw.id);
              return `
                <div class="list-row">
                  <div class="flex-1" style="min-width:0">
                    <div class="truncate" style="font-weight:600">${esc(hw.title)}</div>
                    <div class="subtle truncate">${esc(hw.subject)}${hw.dueDate ? ` • Due ${esc(formatDisplayDate(hw.dueDate))}` : ""}</div>
                  </div>
                  <span class="pill ${mySub ? "pill-success" : "pill-info"}">${mySub ? "Submitted" : hw.submissionType === "HOME_PDF_REQUIRED" ? "PDF Due" : "Active"}</span>
                </div>`;
            }).join("")}
        </div>

        <div class="card clickable col" data-nav="STUDY" data-sub="RESULTS">
          <div class="row-between">
            <strong style="font-family:var(--font-display);font-size:15px">Test Progress</strong>
            <span class="subtle" style="color:var(--accent);font-weight:700">Report Card</span>
          </div>
          ${recentRes.length === 0 ? `<div class="subtle">Graded test marks and your progress chart will appear here once published.</div>` : `
            ${results.length >= 2 ? renderLineChartSvg(results.slice(-6).map((r) => ({
              label: r.subject || r.testTitle,
              score: Number(r.maxMarks) > 0 ? (Number(r.marksObtained) / Number(r.maxMarks)) * 100 : 0
            }))) : ""}
            ${recentRes.map((r) => {
              const pct = Number(r.maxMarks) > 0 ? Math.round((Number(r.marksObtained) / Number(r.maxMarks)) * 100) : 0;
              return `
                <div class="list-row">
                  <div class="flex-1" style="min-width:0">
                    <div class="truncate" style="font-weight:600">${esc(r.testTitle || r.subject)}</div>
                    <div class="subtle truncate">${esc(r.subject)} • ${esc(formatDisplayDate(r.examDate || r.testDate))}</div>
                  </div>
                  <span class="pill ${pct >= 75 ? "pill-success" : "pill-info"}">${pct}%</span>
                </div>`;
            }).join("")}`}
        </div>
      </div>

      <div class="desktop-split">
        ${latest ? `
          <div class="card clickable" data-nav="ALERTS">
            <div class="row-between">
              <span class="pill pill-accent">${esc(latest.category || "NOTICE")}</span>
              <span class="subtle">${esc(formatTimestamp(latest.createdAt))}</span>
            </div>
            <div style="font-family:var(--font-display);font-weight:700;margin-top:6px">${esc(latest.title)}</div>
            <div class="muted" style="margin-top:2px;font-size:13px">${esc(latest.message)}</div>
          </div>` : `
          <div class="card clickable row-between" data-nav="ALERTS">
            <div class="col">
              <span class="mono-label muted">NOTICEBOARD</span>
              <span class="subtle">You're all caught up on exam announcements.</span>
            </div>
            <span class="subtle" style="color:var(--accent);font-weight:700">Alerts →</span>
          </div>`}

        <div class="card clickable row" data-nav="ALERTS">
          <div class="tool-tile-icon" style="flex-shrink:0">📞</div>
          <div class="flex-1">
            <strong>${esc(branchLabel(profile.branch, false))} Helpdesk</strong>
            <div class="subtle">${esc(branchInfo?.phone || "+91 94289 88464")} • Tap for profile & timings</div>
          </div>
        </div>
      </div>
    `;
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
      ${attendance.length === 0 ? `<div class="card empty-state"><div class="empty-icon">📅</div><strong>No attendance marked yet</strong><div class="subtle">Your daily class attendance will appear here.</div></div>` : `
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
        <div class="card empty-state"><div class="empty-icon">📚</div><strong>No homework posted yet</strong><div class="subtle">Worksheets & PDFs for your batch will appear here.</div></div>` :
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
                ${hw.attachmentChunkCount > 0 ? `<button class="btn btn-outline btn-sm" data-act="open-hw-file" data-id="${esc(hw.id)}">📄 Open ${esc(hw.attachmentName || "Worksheet")}</button>` : ""}
                ${safeExtUrl ? `<a class="btn btn-outline btn-sm" style="text-decoration:none" href="${esc(safeExtUrl)}" target="_blank" rel="noopener noreferrer">🔗 Resource Link</a>` : ""}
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
        ${results.length === 0 ? `<div class="card empty-state"><div class="empty-icon">📈</div><strong>No results yet</strong></div>` :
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

      <div class="mono-label muted">OFFICIAL FEE RECEIPTS (${payments.length})</div>
      ${payments.length === 0 ? `<div class="card empty-state"><div class="empty-icon">🧾</div><strong>No receipts recorded yet</strong><div class="subtle">Confirmed online and office payments appear here instantly.</div></div>` :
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
        ${updates.length === 0 && pushAlerts.length === 0 ? `<div class="card empty-state"><div class="empty-icon">🔔</div><strong>All caught up</strong><div class="subtle">Exam updates and reminders appear here.</div></div>` :
          updates.map((u) => `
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

  return body;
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
      <button class="btn btn-outline btn-sm" data-act="close-ask-teacher">← Back</button>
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
            ${matchedTeachers.map((t) => `<option value="${esc(t.uid)}|${esc(t.displayName)}">${esc(t.displayName)} • ${esc(branchLabel(t.branch))}</option>`).join("")}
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
    ${doubts.length === 0 ? `<div class="card empty-state"><div class="empty-icon">💬</div><strong>No doubts asked yet</strong></div>` :
      doubts.map((d) => {
        const hasVidRecord = Boolean(d.solutionVideoDriveFileId);
        const vidDeleted = Boolean(d.videoDeletedAt) || (hasVidRecord && !d.solutionVideoUrl);
        const vidExpired = d.videoDeleteAfter && tsMillis(d.videoDeleteAfter) <= Date.now();
        const hasActiveVid = hasVidRecord && Boolean(d.solutionVideoUrl) && !vidDeleted && !vidExpired;
        return `
          <div class="card col-lg">
            <div class="row-between wrap">
              <span class="pill pill-info">${esc(d.subject)} → ${esc(d.teacherName)}</span>
              <span class="pill ${d.status === "SOLVED" ? "pill-success" : "pill-warning"}">${d.status === "SOLVED" ? "SOLVED" : d.followUpMessage ? "FOLLOW-UP" : "PENDING"}</span>
            </div>
            ${d.message ? `<p style="font-size:13.5px">${esc(d.message)}</p>` : ""}
            ${d.attachmentChunkCount > 0 ? `<button class="btn btn-outline btn-sm" data-act="open-doubt-q" data-id="${esc(d.id)}">📎 ${esc(d.attachmentName)} (${formatFileSize(d.attachmentSizeBytes)})</button>` : ""}
            ${d.solutionNote || d.solutionChunkCount > 0 || hasVidRecord ? `
              <div style="background:var(--success-bg);border:1px solid color-mix(in srgb,var(--success) 26%,transparent);border-radius:14px;padding:12px" class="col">
                <div class="mono-label" style="color:var(--success)">SOLUTION BY ${esc(d.solvedByName || "TEACHER")}</div>
                ${d.solutionNote ? `<p style="font-size:13px">${esc(d.solutionNote)}</p>` : ""}
                <div class="row wrap">
                  ${d.solutionChunkCount > 0 ? `<button class="btn btn-sm" data-act="open-doubt-sol" data-id="${esc(d.id)}">📄 Open Solution PDF</button>` : ""}
                  ${hasActiveVid ? `<button class="btn btn-volt btn-sm" data-act="play-doubt-video" data-id="${esc(d.id)}">▶ Watch Video Solution</button>` : ""}
                </div>
                ${hasActiveVid ? `<span class="subtle">⏱ ${esc(formatCountdown(d.videoDeleteAfter))}</span>` : ""}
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
    { id: "HOME", label: "Home", icon: "🏠", badge: 0, section: "MAIN" },
    { id: "ATTENDANCE", label: "Attend", icon: "📅", badge: 0, section: "ACADEMICS" },
    { id: "STUDY", label: "Study", icon: "📚", badge: 0, section: "ACADEMICS" },
    { id: "FEES", label: "Fees", icon: "💳", badge: 0, section: "FINANCE" },
    { id: "ALERTS", label: "Alerts", icon: "🔔", badge: unreadCount, section: "UPDATES" }
  ];
}
