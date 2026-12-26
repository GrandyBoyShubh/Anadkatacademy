import {
  BRANCHES, BOARDS, STREAMS, SUBJECT_SUGGESTIONS, QUESTION_SECTIONS, QUESTION_SOURCES,
  esc, branchLabel, boardLabel, streamLabel, batchDisplayLabel,
  sectionMeta, sourceMeta, formatInr, formatDisplayDate, formatTimestamp,
  formatFileSize, formatCountdown, attendancePercent,
  matchesTeacherBranchAndSubject, todayIso, renderBarChartSvg, tsMillis
} from "./data.js";
import { renderTeacherQuizzesScreen, isQuizOpen } from "./quiz-module.js";
import { renderAtRiskScreen, evaluateAtRiskStudents } from "./at-risk-module.js";

export function renderTeacherView(state) {
  const {
    profile, isMainAdmin, isPrimaryAdmin, batches, students, attendance,
    homework, submissions, results, updates, testRequests, teacherRequests,
    adminAccounts, doubts, questionBank, onlinePaymentLogs, razorpayPublic,
    razorpayAdminSecret, driveBridge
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

  const notifOff = typeof Notification !== "undefined" && Notification.permission !== "granted" && profile.alertsEnabled !== false;
  if (state.showLectureQuizzes) {
    return renderTeacherQuizzesScreen(state);
  }
  if (state.showAtRisk) {
    return renderAtRiskScreen(state);
  }
  const openQuizCount = (state.lectureQuizzes || []).filter(isQuizOpen).length;
  const atRiskCount = evaluateAtRiskStudents(state).filter((x) => x.isAtRisk).length;

  if (tab === "HOME") {
    const eyebrow = isPrimaryAdmin ? "Owner Admin • Computer Control Panel" : isMainAdmin ? "Co-Admin • Control Panel" : "Faculty Portal • Teaching Hub";
    const totalFee = students.reduce((a, s) => a + (Number(s.totalAnnualFee) || 0), 0);
    const collected = students.reduce((a, s) => a + (Number(s.paidFee) || 0), 0);
    const feePct = totalFee > 0 ? Math.min(100, Math.round((collected / totalFee) * 100)) : 0;
    const avgAtt = students.length ? Math.round(students.reduce((a, s) => a + attendancePercent(s), 0) / students.length) : 0;
    const branchStats = Object.keys(BRANCHES).map((code) => {
      const list = students.filter((s) => s.branch === code);
      const avg = list.length ? list.reduce((a, s) => a + attendancePercent(s), 0) / list.length : 0;
      return { label: branchLabel(code), value: avg, color: code === "GGC" ? "#0C3540" : code === "GOTA" ? "#98B22D" : "#527437" };
    });
    const pendingTeachers = teacherRequests.filter((t) => t.uid !== profile.uid && t.roleStatus === "PENDING");
    const openAdminDrawer = pendingTeachers.length > 0 || pendingOnlinePayments.length > 0;

    return `
      <div class="hero-card">
        <div class="hero-top-row">
          <span class="hero-eyebrow"><span class="hero-dot"></span>${esc(eyebrow)}</span>
          <div class="hero-actions mobile-only" style="display:flex">
            <button class="icon-btn" data-act="open-notif-modal" title="Notifications">🔔</button>
            <button class="icon-btn" data-act="open-about" title="About academy">ℹ</button>
            <button class="icon-btn" data-act="toggle-theme" title="Toggle theme">${state.dark ? "☀️" : "🌙"}</button>
            <button class="icon-btn" data-act="sign-out" title="Sign out">↪</button>
          </div>
        </div>
        <div class="row-between wrap">
          <div>
            <div class="hero-title">Welcome, ${esc((profile.displayName || "Faculty").split(" ")[0])}</div>
            <div class="hero-subtitle">${batches.length} batches • ${students.length} students • Grades 6–12</div>
          </div>
          <div class="row wrap">
            <button class="btn btn-volt btn-sm" data-act="open-edit-batches">Batches</button>
            <button class="btn btn-outline btn-sm" data-act="open-export">Export</button>
            <button class="btn btn-outline btn-sm" data-act="open-edit-profile">Profile</button>
          </div>
        </div>
      </div>

      ${notifOff ? `
        <div class="card row-between wrap">
          <div class="flex-1">
            <div class="mono-label" style="color:var(--accent)">ALERTS OFF</div>
            <div class="subtle">Turn on alerts for new doubts, follow-ups, and fee confirmations.</div>
          </div>
          <button class="btn btn-sm" data-act="req-notif">Enable</button>
        </div>` : ""}

      <div class="card col-lg">
        <div class="row-between">
          <span class="mono-label muted">TODAY'S DESK</span>
          <span class="mono-label" style="color:var(--accent)">${isMainAdmin ? "Admin Live" : "Faculty Live"}</span>
        </div>
        <div class="grid-3">
          <button class="desk-tile ${pendingDoubts > 0 ? "tone-warning" : "tone-success"}" data-nav="DOUBTS">
            <span>💬</span><span class="count">${pendingDoubts}</span><span class="lbl">Doubts</span>
          </button>
          <button class="desk-tile ${pendingReviews > 0 ? "tone-info" : "tone-success"}" data-nav="TASKS" data-sub="HW">
            <span>📋</span><span class="count">${pendingReviews}</span><span class="lbl">HW Review</span>
          </button>
          <button class="desk-tile ${pendingReqs > 0 ? "tone-danger" : "tone-success"}" data-nav="TASKS" data-sub="UPDATES">
            <span>✅</span><span class="count">${pendingReqs}</span><span class="lbl">${isMainAdmin ? "Approvals" : "Requests"}</span>
          </button>
        </div>
      </div>

      <h3 class="section-heading">Overview</h3>
      <div class="kpi-grid-4">
        <div class="card clickable" data-nav="${isMainAdmin ? "FEES" : "ATTENDANCE"}">
          <div class="kpi-label"><span class="kpi-dot" style="background:var(--info)"></span>Students</div>
          <div class="kpi-value">${students.length}</div>
          <div class="subtle">${avgAtt}% avg attendance</div>
        </div>
        <div class="card clickable" data-nav="DOUBTS">
          <div class="kpi-label"><span class="kpi-dot" style="background:${pendingDoubts > 0 ? "var(--warning)" : "var(--success)"}"></span>Pending Doubts</div>
          <div class="kpi-value">${pendingDoubts}</div>
          <div class="subtle">${driveConfigured ? "5 TB Drive linked" : "Drive ready to link"}</div>
        </div>
        ${isMainAdmin ? `
          <div class="card clickable" data-nav="FEES">
            <div class="kpi-label"><span class="kpi-dot" style="background:var(--success)"></span>Fee Collected</div>
            <div class="kpi-value">${esc(formatInr(collected))}</div>
            <div class="subtle">${feePct}% of ${esc(formatInr(totalFee))}</div>
          </div>
          <div class="card clickable" data-nav="FEES">
            <div class="kpi-label"><span class="kpi-dot" style="background:${pendingOnlinePayments.length > 0 ? "var(--danger)" : "var(--success)"}"></span>Online Payments</div>
            <div class="kpi-value">${pendingOnlinePayments.length}</div>
            <div class="subtle">${rzpConfigured ? `Razorpay (${String(razorpayPublic.mode || "test").toUpperCase()})` : "Tap to connect"}</div>
          </div>
        ` : `
          <div class="card clickable" data-nav="TASKS" data-sub="HW">
            <div class="kpi-label"><span class="kpi-dot" style="background:var(--info)"></span>HW Review</div>
            <div class="kpi-value">${pendingReviews}</div>
            <div class="subtle">${homework.length} assigned</div>
          </div>
          <div class="card clickable" data-nav="PAPER_STUDIO">
            <div class="kpi-label"><span class="kpi-dot" style="background:var(--success)"></span>Question Bank</div>
            <div class="kpi-value">${questionBank.length}</div>
            <div class="subtle">NCERT Studio ready</div>
          </div>
        `}
      </div>

      ${isMainAdmin ? `
        <div class="card col">
          <div class="row-between">
            <strong style="font-size:13.5px">Annual Fee Collection</strong>
            <span class="pill pill-accent">${feePct}%</span>
          </div>
          <div class="progress-track"><div class="progress-fill" style="width:${feePct}%"></div></div>
        </div>` : ""}

      <h3 class="section-heading">Tools & Studios</h3>
      <div class="desktop-split">
        <div class="grid-2">
          <button class="tool-tile primary" data-nav="PAPER_STUDIO">
            <span class="tool-tile-icon">📄</span>
            <div>
              <div class="tool-tile-title">Paper Studio</div>
              <div class="tool-tile-sub">NCERT sets A–E & OMR</div>
            </div>
          </button>
          <button class="tool-tile" data-nav="AI_CHECKER">
            <span class="tool-tile-icon">✨</span>
            <div>
              <div class="tool-tile-title">AI Checker</div>
              <div class="tool-tile-sub">Grade handwritten tests</div>
            </div>
          </button>
          <button class="tool-tile" data-act="open-edit-batches">
            <span class="tool-tile-icon">🗓️</span>
            <div>
              <div class="tool-tile-title">Batches</div>
              <div class="tool-tile-sub">${batches.length} schedules</div>
            </div>
          </button>
          <button class="tool-tile" data-act="open-export">
            <span class="tool-tile-icon">⬇️</span>
            <div>
              <div class="tool-tile-title">Export Reports</div>
              <div class="tool-tile-sub">PDF & CSV summaries</div>
            </div>
          </button>
        </div>
        <div class="grid-2" style="margin-top:10px">
          <button class="card row-between wrap" style="width:100%;text-align:left;cursor:pointer" data-act="open-lecture-quizzes">
            <div class="row" style="gap:10px">
              <span class="tool-tile-icon">⏱️</span>
              <div>
                <div style="font-weight:700">Lecture Quizzes</div>
                <div class="subtle">${openQuizCount > 0 ? `${openQuizCount} live` : "Timed exit checks"}</div>
              </div>
            </div>
            <span class="badge ${openQuizCount > 0 ? "badge-success" : "badge-info"}">${openQuizCount > 0 ? `${openQuizCount} LIVE` : "OPEN"}</span>
          </button>
          <button class="card row-between wrap" style="width:100%;text-align:left;cursor:pointer;border-color:${atRiskCount > 0 ? "var(--danger)" : "var(--border)"}" data-act="open-at-risk">
            <div class="row" style="gap:10px">
              <span class="tool-tile-icon">⚠️</span>
              <div>
                <div style="font-weight:700">At-Risk Monitor</div>
                <div class="subtle">${atRiskCount > 0 ? `${atRiskCount} flagged` : "All on track"}</div>
              </div>
            </div>
            <span class="badge ${atRiskCount > 0 ? "badge-danger" : "badge-success"}">${atRiskCount > 0 ? `${atRiskCount} RISK` : "OK"}</span>
          </button>
        </div>

        ${isMainAdmin ? `
          <div class="card col">
            <span class="mono-label muted">ATTENDANCE BY BRANCH</span>
            ${renderBarChartSvg(branchStats)}
          </div>` : ""}
      </div>

      ${isMainAdmin ? `
        <details class="card" ${openAdminDrawer ? "open" : ""}>
          <summary class="disclosure-summary">
            <div>
              <strong style="font-family:var(--font-display);font-size:15px">Access, Approvals & Integrations</strong>
              <div class="subtle">${pendingTeachers.length} teacher req • ${adminAccounts.length} co-admins • Razorpay & Drive bridges</div>
            </div>
            <span class="pill ${openAdminDrawer ? "pill-accent" : "pill-info"}">${openAdminDrawer ? "Action needed" : "Manage"}</span>
          </summary>
          <div class="col-lg" style="margin-top:14px">
            <div class="row-between wrap">
              <div>
                <strong>Razorpay Tuition Fees</strong>
                <div class="subtle">${rzpConfigured ? `Connected (${String(razorpayPublic.mode || "test").toUpperCase()} mode)` : "Not configured yet"}</div>
              </div>
              <button class="btn btn-sm ${rzpConfigured ? "btn-outline" : ""}" data-act="open-razorpay-setup">${rzpConfigured ? "Manage" : "Connect"}</button>
            </div>
            <div class="divider"></div>
            <div class="row-between wrap">
              <div>
                <strong>Shared 5 TB Google Drive</strong>
                <div class="subtle">${driveConfigured ? "Connected for video solutions" : "Not configured yet"}</div>
              </div>
              <button class="btn btn-sm ${driveConfigured ? "btn-outline" : ""}" data-act="open-drive-setup">${driveConfigured ? "Manage" : "Connect"}</button>
            </div>

            ${pendingTeachers.length > 0 ? `
              <div class="divider"></div>
              <span class="mono-label" style="color:var(--accent)">PENDING TEACHER APPROVALS (${pendingTeachers.length})</span>
              ${pendingTeachers.map((t) => `
                <div class="row-between wrap list-row">
                  <div><strong>${esc(t.displayName)}</strong><div class="subtle">${esc(t.email)} • ${esc(branchLabel(t.branch))}</div></div>
                  <div class="row">
                    <button class="btn btn-sm" data-act="approve-teacher" data-uid="${esc(t.uid)}">Approve</button>
                    <button class="btn btn-outline btn-sm" data-act="reject-teacher" data-uid="${esc(t.uid)}">Reject</button>
                  </div>
                </div>`).join("")}` : ""}

            ${isPrimaryAdmin ? `
              <div class="divider"></div>
              <div class="row-between">
                <span class="mono-label muted">CO-ADMIN ACCOUNTS (${adminAccounts.length})</span>
                <button class="btn btn-sm" data-act="open-create-admin">+ New Admin</button>
              </div>
              ${adminAccounts.length === 0 ? `<div class="subtle">Add trusted staff Google emails to share Admin access.</div>` :
                adminAccounts.map((acc) => `
                  <div class="row-between wrap list-row">
                    <div><strong>${esc(acc.displayName)}</strong><div class="subtle">${esc(acc.email)} • ${esc(acc.branch || "ALL")}</div></div>
                    <div class="row">
                      <button class="chip ${acc.active ? "active" : ""}" data-act="toggle-admin" data-id="${esc(acc.id)}" data-active="${acc.active ? "1" : "0"}">${acc.active ? "Active" : "Paused"}</button>
                      <button class="btn btn-outline btn-xs" data-act="delete-admin" data-id="${esc(acc.id)}">Remove</button>
                    </div>
                  </div>`).join("")}` : ""}
          </div>
        </details>` : ""}
    `;
  }

  if (tab === "ATTENDANCE") {
    const selBranch = state.attBranch || profile.branch || "GGC";
    const selDate = state.attDate || todayIso();
    const selBatchId = state.attBatchId || "";
    const batchStudents = students.filter((s) =>
      s.branch === selBranch && (!selBatchId || s.batchId === selBatchId || batches.find((b) => b.id === selBatchId)?.grade === s.grade)
    );
    const marks = state.attMarks || {};
    return `
      <div class="card col-lg">
        <div class="row-between wrap">
          <div>
            <strong style="font-family:var(--font-display);font-size:18px">Mark Daily Attendance</strong>
            <div class="subtle">${batchStudents.length} students selected</div>
          </div>
          <div class="row wrap">
            <button class="btn btn-outline btn-xs" data-act="att-all" data-val="PRESENT">All Present</button>
            <button class="btn btn-outline btn-xs" data-act="att-all" data-val="ABSENT">All Absent</button>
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
            <label class="field-label">Batch</label>
            <select class="select" id="att-batch">
              <option value="">All in ${branchLabel(selBranch)}</option>
              ${batches.filter((b) => b.branch === selBranch).map((b) => `<option value="${esc(b.id)}" ${selBatchId === b.id ? "selected" : ""}>${esc(b.name)}</option>`).join("")}
            </select>
          </div>
          <div>
            <label class="field-label">Subject</label>
            <input class="input" id="att-subject" placeholder="e.g., Mathematics" value="${esc(state.attSubject || "")}" />
          </div>
        </div>
      </div>
      ${batchStudents.length === 0 ? `<div class="card empty-state"><div class="empty-icon">👥</div><strong>No students in this selection</strong></div>` : `
        <div class="col">
          ${batchStudents.map((s) => {
            const existing = attendance.find((a) => a.studentId === s.id && a.date === selDate)?.status;
            const st = marks[s.id] || existing || "PRESENT";
            return `
              <div class="card row-between">
                <div class="col flex-1">
                  <strong>${esc(s.fullName)}</strong>
                  <span class="subtle">${esc(batchDisplayLabel(s.board, s.grade, s.stream))} • Overall ${attendancePercent(s)}%</span>
                </div>
                <div class="att-toggle">
                  <button class="${st === "PRESENT" ? "P" : ""}" data-act="mark-att" data-sid="${esc(s.id)}" data-val="PRESENT">P</button>
                  <button class="${st === "ABSENT" ? "A" : ""}" data-act="mark-att" data-sid="${esc(s.id)}" data-val="ABSENT">A</button>
                  <button class="${st === "LATE" ? "L" : ""}" data-act="mark-att" data-sid="${esc(s.id)}" data-val="LATE">L</button>
                </div>
              </div>`;
          }).join("")}
        </div>
        <button class="btn btn-full" data-act="save-attendance">Save Attendance & Queue Absent Alerts</button>`}
    `;
  }

  if (tab === "FEES" && isMainAdmin) {
    const viewMode = state.dirViewMode || "TABLE";
    const fBranch = state.dirFilterBranch || "ALL";
    const fStatus = state.dirFilterStatus || "ALL";
    const q = String(state.dirSearch || "").trim().toLowerCase();

    const rzpBar = `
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
    let crumb = `<div class="row wrap">${dirBranch ? `<button class="btn btn-outline btn-sm" data-act="dir-back">← Back</button>` : ""}<span class="mono-label muted">DIRECTORY${dirBranch ? ` / ${branchLabel(dirBranch)}` : ""}${dirGrade ? ` / ${dirGrade}TH` : ""}${dirStream ? ` / ${dirStream}` : ""}</span></div>`;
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
        ${homework.length === 0 ? `<div class="card empty-state"><div class="empty-icon">📝</div><strong>No homework posted yet</strong></div>` :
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
      <div class="hero-card">
        <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>AI Test Paper Checker</span></div>
        <div class="hero-title">Grade Answer Sheets Fast</div>
        <div class="hero-subtitle">Multimodal Gemini paper checking runs natively inside the Android app via Firebase AI Logic & App Check (zero API keys exposed on the web).</div>
      </div>
      <div class="desktop-split">
        <div class="card col-lg">
          <strong style="font-family:var(--font-display);font-size:17px">Using AI Paper Checking</strong>
          <div class="notice info">For security, automated AI answer-sheet scanning runs exclusively in the Anadkat Academy Android app using Firebase AI Logic + App Check — so no Gemini API key is ever shipped inside browser code.</div>
          <div class="col subtle">
            <div>1. Open the Android app → <strong>AI TEST CHECKER</strong> card.</div>
            <div>2. Scan or pick up to 6 answer sheet photos or a PDF + optional question key.</div>
            <div>3. Review question-by-question marks, adjust by ±0.5, and save directly to the student's Firestore <strong>Test Results</strong> — synced instantly to this web panel and iOS!</div>
          </div>
        </div>
        <form class="card col-lg" id="form-publish-result-inline">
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
    ${filtered.length === 0 ? `<div class="card empty-state"><div class="empty-icon">🎉</div><strong>No doubts in this filter</strong></div>` :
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
            ${hasVid ? `<span class="subtle">🎬 Video attached • ${esc(formatCountdown(d.videoDeleteAfter))}</span>` : ""}
            <div class="row wrap">
              ${d.attachmentChunkCount > 0 ? `<button class="btn btn-outline btn-sm" data-act="open-doubt-q" data-id="${esc(d.id)}">📎 ${esc(d.attachmentName)} (${formatFileSize(d.attachmentSizeBytes)})</button>` : ""}
              ${d.solutionChunkCount > 0 ? `<button class="btn btn-outline btn-sm" data-act="open-doubt-sol" data-id="${esc(d.id)}">📄 Solution PDF</button>` : ""}
              ${hasVid ? `<button class="btn btn-outline btn-sm" data-act="play-doubt-video" data-id="${esc(d.id)}">▶ Preview Video</button>` : ""}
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

    ${filtered.length === 0 ? `<div class="card empty-state"><div class="empty-icon">📄</div><strong>No questions match</strong><div class="subtle">Add questions manually or bulk import a CSV file to build printable papers & OMR sheets.</div></div>` :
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
                <button class="btn btn-xs ${inCart ? "" : "btn-outline"}" data-act="toggle-cart-q" data-id="${esc(q.id)}">${inCart ? "✓ In Paper" : "+ Add to Paper"}</button>
                <button class="btn btn-outline btn-xs" style="color:var(--danger)" data-act="delete-question" data-id="${esc(q.id)}">Del</button>
              </div>
            </div>
            ${q.chapter ? `<span class="subtle"><strong>${esc(q.chapter)}</strong>${q.sourceRef ? ` • ${esc(q.sourceRef)}` : ""}</span>` : ""}
            <p style="font-size:13.5px">${esc(q.questionText)}</p>
            ${Array.isArray(q.options) && q.options.length === 4 ? `
              <div class="grid-2 subtle">${q.options.map((o, i) => `<div><strong>(${String.fromCharCode(65 + i)})</strong> ${esc(o)} ${Number(q.correctOptionIndex) === i ? "✓" : ""}</div>`).join("")}</div>` : ""}
          </div>`;
      }).join("")}
  `;
}

function renderStudentTableAndCards(list) {
  if (list.length === 0) {
    return `<div class="card empty-state"><div class="empty-icon">👥</div><strong>No students found</strong></div>`;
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

export function teacherDockItems(isMainAdmin, pendingDoubts, pendingOnlinePayments = 0) {
  const items = [
    { id: "HOME", label: "Dashboard", icon: "🏠", badge: 0, section: "MAIN" },
    { id: "ATTENDANCE", label: "Attend", icon: "📅", badge: 0, section: "ACADEMICS" }
  ];
  if (isMainAdmin) items.push({ id: "FEES", label: "Fees & Dir", icon: "👥", badge: pendingOnlinePayments, section: "FINANCE" });
  items.push({ id: "TASKS", label: "Tasks", icon: "📝", badge: 0, section: "ACADEMICS" });
  items.push({ id: "DOUBTS", label: "Doubts", icon: "💬", badge: pendingDoubts, section: "ACADEMICS" });
  items.push({ id: "PAPER_STUDIO", label: "Papers", icon: "📄", badge: 0, section: "TOOLS" });
  items.push({ id: "AI_CHECKER", label: "AI Check", icon: "✨", badge: 0, section: "TOOLS" });
  return items;
}
