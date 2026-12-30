import {
  esc, branchLabel, batchDisplayLabel, formatInr, formatDisplayDate,
  formatTimestamp, attendancePercent, renderDonutSvg, tsMillis,
  installmentStatusInfo
} from "./data.js";
import {
  renderTimetableScreen, renderPerformanceScreen, renderCheckedPapersScreen,
  renderStudentLeaveScreen, todayDayId, slotSortMinutes, recordMatchesStudent
} from "./student-features.js";
import { svgIcon } from "./icons.js";

export function parentDockItems(alertCount = 0) {
  return [
    { id: "HOME", label: "Home", icon: svgIcon("home", 20), badge: alertCount > 0 ? Math.min(alertCount, 9) : 0, tag: "nav_tab_home" },
    { id: "ACADEMICS", label: "Academics", icon: svgIcon("graduation", 20), badge: 0, tag: "nav_tab_academics" },
    { id: "FINANCE", label: "Finance", icon: svgIcon("creditCard", 20), badge: 0, tag: "nav_tab_finance" },
    { id: "MORE", label: "More", icon: svgIcon("grid", 20), badge: 0, tag: "nav_tab_more" }
  ];
}

export function renderParentAwaitingLink(state) {
  const p = state.profile || {};
  return `
    <div class="col-lg" style="max-width:560px;margin:0 auto;padding:18px 0">
      <div class="hero-card">
        <div class="hero-top-row">
          <span class="hero-eyebrow"><span class="hero-dot"></span>Parent / Guardian Portal</span>
          <div class="hero-actions" style="display:flex">
            <button class="icon-btn" data-act="toggle-theme" title="Toggle theme" aria-label="Toggle theme">${svgIcon(state.dark ? "sun" : "moon", 18)}</button>
            <button class="icon-btn" data-act="sign-out" title="Sign out" aria-label="Sign out">${svgIcon("logout", 18)}</button>
          </div>
        </div>
        <div class="hero-title">Awaiting Admin Link</div>
        <div class="hero-subtitle">Your Parent account is approved. An academy admin will link your child's student profile shortly.</div>
      </div>

      <form class="card col" id="form-redeem-invite">
        <div class="row" style="gap:8px;align-items:center">${svgIcon("key", 18)}<strong style="font-size:15px">Instant Link with Invite Code</strong></div>
        <span class="subtle">Have a 6-character code from the academy? Enter it below to link your child immediately.</span>
        <input class="input" name="inviteCode" required minlength="6" maxlength="10" placeholder="e.g. AK7X9M" style="text-transform:uppercase;letter-spacing:2px;font-family:var(--font-mono)" />
        <button type="submit" class="btn btn-volt">${svgIcon("key", 15)} Link Child Instantly</button>
      </form>

      <div class="card col">
        <strong style="font-size:15px">Share With Academy Office</strong>
        ${p.email ? `
          <div class="row-between copy-row">
            <div class="col" style="min-width:0"><span class="mono-label">Parent Email</span><code class="truncate">${esc(p.email)}</code></div>
            <button type="button" class="btn btn-outline btn-xs" data-act="copy-text" data-val="${esc(p.email)}">Copy</button>
          </div>` : ""}
        <div class="row-between copy-row">
          <div class="col" style="min-width:0"><span class="mono-label">Parent Account ID</span><code class="truncate">${esc(state.user?.uid || "")}</code></div>
          <button type="button" class="btn btn-outline btn-xs" data-act="copy-text" data-val="${esc(state.user?.uid || "")}">Copy</button>
        </div>
      </div>

      <form class="card col" id="form-parent-link-request">
        <strong style="font-size:15px">Send Link Request to Admin</strong>
        <span class="subtle">Enter your child's full name, roll number, or registered student email so the Admin Inbox can verify and link you.</span>
        <input class="input" name="childHint" required minlength="2" maxlength="200" placeholder="Child name / roll number / email" value="${esc(p.childHint || "")}" />
        <button type="submit" class="btn btn-volt">Send Link Request to Admin</button>
      </form>
    </div>`;
}

export function renderParentView(state) {
  const children = state.linkedChildren || [];
  if (!children.length) {
    return renderParentAwaitingLink(state);
  }
  const child = children.find((c) => c.id === state.selectedChildId) || children[0];
  const tab = state.parentTab || "HOME";
  const sub = state.parentSubView || null;
  const attPct = attendancePercent(child);
  const results = state.results || [];
  const avgScore = results.length
    ? Math.round(results.reduce((a, r) => a + (Number(r.maxMarks) > 0 ? (Number(r.marksObtained) / Number(r.maxMarks)) * 100 : Number(r.percentage) || 0), 0) / results.length)
    : 0;
  const pendingFee = Math.max(0, (Number(child.totalAnnualFee) || 0) - (Number(child.paidFee) || 0));
  const absentAlerts = (state.pushAlerts || [])
    .filter((a) => a.type === "ATTENDANCE_ALERT")
    .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const childUpdates = (state.updates || [])
    .filter((u) => {
      const bOk = !u.targetBoard || u.targetBoard === "ALL" || u.targetBoard === child.board;
      const gOk = !u.targetGrade || Number(u.targetGrade) === 0 || Number(u.targetGrade) === Number(child.grade);
      return bOk && gOk;
    });
  const childHw = (state.homework || []).filter((h) => recordMatchesStudent(h, child, child, { ignoreBranch: true }));
  const switcherHtml = children.length > 1
    ? `<div class="scroll-row">${children.map((c) => `
        <button type="button" class="chip ${c.id === child.id ? "active" : ""}" data-act="parent-select-child" data-id="${esc(c.id)}">
          ${esc(c.fullName)} (Std ${c.grade})
        </button>`).join("")}</div>`
    : "";

  const pHubHeader = (t, s = "", eyebrow = "", accentColor = "") => `
    <div class="hub-section-header">
      ${eyebrow ? `<div class="hub-eyebrow" ${accentColor ? `style="--eyebrow-color:${accentColor}"` : ""}>${esc(eyebrow)}</div>` : ""}
      <div class="hub-section-title">${esc(t)}</div>
      ${s ? `<div class="hub-section-sub">${esc(s)}</div>` : ""}
    </div>`;
  const pHubRow = ({ icon, title, subText, badge = 0, highlight = false, attrs = "" }) => `
    <button type="button" class="hub-row ${highlight ? "highlight" : ""}" ${attrs}>
      <span class="hub-row-icon">${icon}</span>
      <span class="hub-row-body">
        <span class="hub-row-title">${esc(title)}</span>
        <span class="hub-row-sub">${esc(subText)}</span>
      </span>
      ${badge > 0 ? `<span class="hub-row-badge">${badge}</span>` : ""}
      <span class="hub-row-chevron">${svgIcon("chevronRight", 16)}</span>
    </button>`;
  const pBack = (title, parentLabel) => `
    <div class="hub-back-bar">
      <button type="button" class="hub-back-btn" data-act="parent-sub" data-val="">${svgIcon("arrowLeft", 15)} ${esc(parentLabel)}</button>
      <span class="hub-back-title">${esc(title)}</span>
    </div>`;

  if (tab === "HOME") {
    const todayId = todayDayId();
    const todaySlots = (state.timetableSlots || [])
      .filter((s) => s.day === todayId && recordMatchesStudent(s, child, child))
      .sort((a, b) => slotSortMinutes(a) - slotSortMinutes(b))
      .slice(0, 3);
    return `
      <div class="grid-12">
        <div class="col-12">
          <div class="hero-card">
            <div class="hero-top-row">
              <span class="hero-eyebrow"><span class="hero-dot"></span>Parent View (Read-Only) • ${esc(batchDisplayLabel(child.board, child.grade, child.stream, child.branch))}</span>
              <div class="hero-actions mobile-only" style="display:flex">
                <button class="icon-btn" data-act="toggle-theme" title="Toggle theme" aria-label="Toggle theme">${svgIcon(state.dark ? "sun" : "moon", 18)}</button>
                <button class="icon-btn" data-act="sign-out" title="Sign out" aria-label="Sign out">${svgIcon("logout", 18)}</button>
              </div>
            </div>
            <div class="hero-body">
              <div class="flex-1">
                <div class="hero-title">Namaste, ${esc((state.profile.displayName || "Parent").split(" ")[0])}</div>
                <div class="hero-subtitle">Tracking ${esc(child.fullName)}${child.rollNumber ? ` • Roll #${esc(child.rollNumber)}` : ""}</div>
              </div>
              ${renderDonutSvg(attPct, 64)}
            </div>
          </div>

          ${switcherHtml}

          <div class="stat-strip stagger-reveal" style="--stagger-i:1">
            <button type="button" class="stat-cell clickable" data-act="parent-go" data-tab="ACADEMICS" data-sub="ATTENDANCE">
              <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-1)"></span>Attendance</div>
              <div class="kpi-value">${(Number(child.attendanceTotal) || 0) === 0 ? "—" : `${attPct}%`}</div>
              <div class="subtle">${Number(child.attendancePresent) || 0}/${Number(child.attendanceTotal) || 0}</div>
            </button>
            <button type="button" class="stat-cell clickable" data-act="parent-go" data-tab="ACADEMICS" data-sub="RESULTS">
              <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-2)"></span>Avg Score</div>
              <div class="kpi-value">${results.length ? `${avgScore}%` : "—"}</div>
              <div class="subtle">${results.length} test(s)</div>
            </button>
            <button type="button" class="stat-cell clickable" data-nav="FINANCE">
              <div class="kpi-label"><span class="kpi-dot" style="background:${pendingFee > 0 ? "var(--accent-3)" : "var(--accent-1)"}"></span>Fee Due</div>
              <div class="kpi-value">${esc(formatInr(pendingFee))}</div>
              <div class="subtle">${pendingFee > 0 ? "Pending" : "Clear"}</div>
            </button>
          </div>
        </div>

        <div class="col-7 grid-12-stack stagger-reveal" style="--stagger-i:2">
          ${pHubHeader("Instant Absent Alerts", "Live notifications when attendance is saved", "Attendance", "var(--accent-3)")}
          <div class="hub-list">
            ${absentAlerts.length === 0
              ? pHubRow({ icon: svgIcon("checkCircle", 18), title: "No recent absent alerts", subText: "Alerts appear here immediately if absent or late.", attrs: `data-act="parent-go" data-tab="ACADEMICS" data-sub="ATTENDANCE"` })
              : absentAlerts.slice(0, 3).map((a) => pHubRow({ icon: svgIcon("alertTriangle", 18), title: a.title || "Attendance Alert", subText: a.message || "", highlight: true, attrs: `data-act="parent-go" data-tab="MORE" data-sub="ALERTS"` })).join("")}
          </div>

          ${pHubHeader("Today's Classes", "Swipe or tap for weekly timetable", "Schedule", "var(--accent-2)")}
          ${todaySlots.length === 0
            ? `<div class="hub-list">${pHubRow({ icon: svgIcon("calendar", 18), title: "No classes scheduled today", subText: "Tap to view full weekly timetable", attrs: `data-act="parent-go" data-tab="ACADEMICS" data-sub="TIMETABLE"` })}</div>`
            : `<div class="schedule-strip">${todaySlots.map((s) => `
                <button type="button" class="schedule-card" data-act="parent-go" data-tab="ACADEMICS" data-sub="TIMETABLE">
                  <span class="schedule-time">${esc(s.startTime)} – ${esc(s.endTime)}</span>
                  <span class="schedule-subject">${esc(s.subject)}</span>
                  <span class="schedule-meta">${esc(s.teacherName || "Scheduled lecture")}</span>
                </button>`).join("")}</div>`}
        </div>

        <div class="col-5 grid-12-stack stagger-reveal" style="--stagger-i:3">
          ${pHubHeader("Latest Announcements", "Notices & fee updates", "Notices", "var(--accent-1)")}
          <div class="hub-list">
            ${childUpdates.slice(0, 2).length === 0
              ? pHubRow({ icon: svgIcon("megaphone", 18), title: "No announcements yet", subText: "Academy circulars appear here.", attrs: `data-act="parent-go" data-tab="MORE" data-sub="ALERTS"` })
              : childUpdates.slice(0, 2).map((u) => pHubRow({ icon: svgIcon("megaphone", 18), title: u.title, subText: u.message || "", attrs: `data-act="parent-go" data-tab="MORE" data-sub="ALERTS"` })).join("")}
          </div>
        </div>
      </div>
    `;
  }

  if (tab === "ACADEMICS") {
    if (sub === "ATTENDANCE") {
      const sortedAtt = [...(state.attendance || [])].sort((a, b) => String(b.date).localeCompare(String(a.date)));
      return pBack("Attendance & Absent Alerts", "Academics") + `
        <div class="card row-between wrap">
          <div class="col">
            <strong>Overall Attendance</strong>
            <span class="subtle">${Number(child.attendancePresent) || 0}/${Number(child.attendanceTotal) || 0} sessions</span>
          </div>
          ${renderDonutSvg(attPct, 58)}
        </div>
        ${absentAlerts.length ? `${pHubHeader("Absent / Late Alerts")}<div class="col">${absentAlerts.slice(0, 10).map((a) => `
          <div class="card col"><strong class="row" style="gap:6px">${svgIcon("alertTriangle", 16)} ${esc(a.title)}</strong><span class="subtle">${esc(a.message)}</span></div>`).join("")}</div>` : ""}
        ${pHubHeader("Session History")}
        ${sortedAtt.length === 0 ? `<div class="card subtle">No attendance history yet.</div>` : `<div class="col">
          ${sortedAtt.slice(0, 90).map((r) => `
            <div class="card row-between">
              <div class="col"><strong>${esc(formatDisplayDate(r.date))}</strong><span class="subtle">${esc(r.subject || "Regular Class")}</span></div>
              <span class="pill ${r.status === "PRESENT" ? "pill-success" : r.status === "LATE" ? "pill-warning" : "pill-danger"}">${esc(r.status)}</span>
            </div>`).join("")}
        </div>`}`;
    }
    if (sub === "RESULTS") {
      return pBack("Results & Performance Graphs", "Academics") + renderPerformanceScreen(state, child, child) + `
        ${pHubHeader("Evaluated Tests")}
        ${results.length === 0 ? `<div class="card subtle">No test results published yet.</div>` : `<div class="col">
          ${[...results].sort((a, b) => String(b.examDate || "").localeCompare(String(a.examDate || ""))).map((r) => `
            <div class="card row-between wrap">
              <div class="col">
                <strong>${esc(r.testTitle)}</strong>
                <span class="subtle">${esc(r.subject)} • ${esc(formatDisplayDate(r.examDate))}</span>
                ${r.remarks ? `<span class="subtle">${esc(r.remarks)}</span>` : ""}
              </div>
              <div class="col" style="align-items:flex-end">
                <strong>${Number(r.marksObtained) || 0}/${Number(r.maxMarks) || 0}</strong>
                <span class="mono-label">${Math.round(Number(r.percentage) || 0)}% (${esc(r.gradeLabel || "")})</span>
              </div>
            </div>`).join("")}
        </div>`}`;
    }
    if (sub === "PAPERS") {
      return pBack("Checked Papers (Read-Only)", "Academics") + renderCheckedPapersScreen(state, true);
    }
    if (sub === "HOMEWORK") {
      const subs = state.submissions || [];
      return pBack("Homework Status", "Academics") + (childHw.length === 0
        ? `<div class="card subtle">No homework assigned yet.</div>`
        : `<div class="col">${childHw.map((hw) => {
            const s = subs.find((x) => x.homeworkId === hw.id);
            return `<div class="card row-between wrap">
              <div class="col"><strong>${esc(hw.title)}</strong><span class="subtle">${esc(hw.subject)} • Due ${esc(formatDisplayDate(hw.dueDate))}</span></div>
              <span class="pill ${s ? "pill-success" : "pill-warning"}">${s ? esc(s.status) : "Pending"}</span>
            </div>`;
          }).join("")}</div>`);
    }
    if (sub === "TIMETABLE") {
      return pBack("Class Timetable", "Academics") + renderTimetableScreen(state, child, child, "Child's Timetable");
    }

    return `
      <div class="page-header">
        <div class="page-header-title">Academics</div>
        <div class="page-header-sub">${esc(child.fullName)} • ${esc(branchLabel(child.branch, false))}</div>
      </div>
      ${switcherHtml}
      ${pHubHeader("Daily Tracking")}
      <div class="hub-list">
        ${pHubRow({ icon: svgIcon("calendarCheck", 18), title: "Attendance & Absent Alerts", subText: `${attPct}% (${Number(child.attendancePresent) || 0}/${Number(child.attendanceTotal) || 0})`, badge: absentAlerts.length, attrs: `data-act="parent-sub" data-val="ATTENDANCE"` })}
        ${pHubRow({ icon: svgIcon("clock", 18), title: "Class Timetable", subText: `Weekly schedule for Std ${child.grade}`, attrs: `data-act="parent-sub" data-val="TIMETABLE"` })}
        ${pHubRow({ icon: svgIcon("fileText", 18), title: "Homework Status", subText: `${(state.submissions || []).length} submitted of ${childHw.length}`, attrs: `data-act="parent-sub" data-val="HOMEWORK"` })}
      </div>
      ${pHubHeader("Tests & Performance")}
      <div class="hub-list">
        ${pHubRow({ icon: svgIcon("trendingUp", 18), title: "Results & Performance Graphs", subText: `${results.length} test(s) evaluated`, attrs: `data-act="parent-sub" data-val="RESULTS"` })}
        ${pHubRow({ icon: svgIcon("fileCheck", 18), title: "Checked Papers", subText: `${(state.checkedPapers || []).length} checked paper(s)`, attrs: `data-act="parent-sub" data-val="PAPERS"` })}
      </div>`;
  }

  if (tab === "FINANCE") {
    const payments = [...(state.payments || [])].sort((a, b) => tsMillis(b.paidAt) - tsMillis(a.paidAt));
    return `
      <div class="page-header">
        <div class="page-header-title">Fees & Receipts</div>
        <div class="page-header-sub">${esc(child.fullName)} • ${esc(child.feeStatus || "PENDING")}</div>
      </div>
      ${switcherHtml}
      <div class="stat-strip">
        <div class="stat-cell"><div class="kpi-label">Total Fee</div><div class="kpi-value">${esc(formatInr(child.totalAnnualFee || 0))}</div></div>
        <div class="stat-cell"><div class="kpi-label">Paid</div><div class="kpi-value" style="color:var(--success)">${esc(formatInr(child.paidFee || 0))}</div></div>
        <div class="stat-cell"><div class="kpi-label">Balance</div><div class="kpi-value" style="color:${pendingFee > 0 ? "var(--warning)" : "var(--success)"}">${esc(formatInr(pendingFee))}</div></div>
      </div>
      ${(state.feeInstallments || []).length > 0 ? `
        ${pHubHeader(`Installment Schedule (${state.feeInstallments.length})`)}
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
      ${pHubHeader("Paid Installments & Receipts")}
      ${payments.length === 0
        ? `<div class="card subtle">No fee receipts recorded yet.</div>`
        : `<div class="col">${payments.map((p) => `
            <div class="card row-between wrap">
              <div class="col">
                <strong>${esc(p.installmentLabel || "Fee Installment")}</strong>
                <span class="subtle">${esc(p.receiptNumber)} • ${esc(p.paymentMode)} • ${esc(formatTimestamp(p.paidAt))}</span>
              </div>
              <div class="row">
                <strong style="color:var(--success)">${esc(formatInr(p.amountInr))}</strong>
                <button type="button" class="btn btn-outline btn-xs" data-act="print-receipt" data-id="${esc(p.id)}">PDF</button>
              </div>
            </div>`).join("")}</div>`}`;
  }

  // MORE tab
  if (sub === "LEAVE") {
    return pBack("Child Leave Requests", "More") + renderStudentLeaveScreen(state, child.fullName);
  }
  if (sub === "ALERTS") {
    return pBack("Alerts & Announcements", "More") + `
      ${pHubHeader("Personal Alerts")}
      ${(state.pushAlerts || []).length === 0 ? `<div class="card subtle">No personal alerts yet.</div>` : `<div class="col">
        ${state.pushAlerts.map((a) => `<div class="card col"><strong>${esc(a.title)}</strong><span class="subtle">${esc(a.message)}</span></div>`).join("")}
      </div>`}
      ${pHubHeader("Announcements")}
      ${childUpdates.length === 0 ? `<div class="card subtle">No announcements yet.</div>` : `<div class="col">
        ${childUpdates.map((u) => `<div class="card col"><strong>${esc(u.title)}</strong><span class="subtle">${esc(u.message)}</span></div>`).join("")}
      </div>`}`;
  }

  return `
    <div class="page-header">
      <div class="page-header-title">${esc(state.profile.displayName || "Parent")}</div>
      <div class="page-header-sub">Parent / Guardian (Read-Only) • Linked to ${children.length} child${children.length === 1 ? "" : "ren"}</div>
    </div>
    ${pHubHeader("Requests & Notices")}
    <div class="hub-list">
      ${pHubRow({ icon: svgIcon("calendarX", 18), title: "Child Leave Requests", subText: `${(state.leaveRequests || []).length} request(s)`, attrs: `data-act="parent-sub" data-val="LEAVE"` })}
      ${pHubRow({ icon: svgIcon("bell", 18), title: "Alerts & Announcements", subText: `${absentAlerts.length} absent alert(s) • ${childUpdates.length} notice(s)`, attrs: `data-act="parent-sub" data-val="ALERTS"` })}
    </div>
    ${pHubHeader("Link Another Child")}
    <form class="card row wrap" id="form-redeem-invite" style="gap:8px">
      <input class="input flex-1" name="inviteCode" required minlength="6" maxlength="10" placeholder="6-char invite code" style="text-transform:uppercase;letter-spacing:1.5px;font-family:var(--font-mono)" />
      <button type="submit" class="btn btn-volt btn-sm">${svgIcon("key", 14)} Link</button>
    </form>
    ${pHubHeader("Preferences & Account")}
    <div class="hub-list">
      ${pHubRow({ icon: svgIcon(state.dark ? "sun" : "moon", 18), title: state.dark ? "Switch to Light Mode" : "Switch to Dark Mode", subText: state.dark ? "Dark Glass theme active" : "Light Glass theme active", attrs: `data-act="toggle-theme"` })}
      ${pHubRow({ icon: svgIcon("info", 18), title: "About Academy", subText: "Branches, timings & contact info", attrs: `data-act="open-about"` })}
      ${pHubRow({ icon: svgIcon("logout", 18), title: "Sign Out", subText: state.profile.email || "Parent session", attrs: `data-act="sign-out"` })}
    </div>`;
}
