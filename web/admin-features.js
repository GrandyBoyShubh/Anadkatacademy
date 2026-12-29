// Full Android-parity Admin & Teacher feature modules for MIT Sir's Anadkat Academy Web PWA
// Pure SVG iconography via icons.js — zero emojis.
import {
  BRANCHES, BOARDS, SENIOR_STREAMS, esc, branchLabel, branchesLabel, streamLabel,
  batchDisplayLabel, formatDisplayDate, formatTimestamp, formatFileSize,
  tsMillis, renderBarChartSvg
} from "./data.js";
import { svgIcon } from "./icons.js";
import { safeParseJsonArray, slotSortMinutes } from "./student-features.js";

const DAYS = [
  { id: "MON", short: "Mon", full: "Monday" },
  { id: "TUE", short: "Tue", full: "Tuesday" },
  { id: "WED", short: "Wed", full: "Wednesday" },
  { id: "THU", short: "Thu", full: "Thursday" },
  { id: "FRI", short: "Fri", full: "Friday" },
  { id: "SAT", short: "Sat", full: "Saturday" },
  { id: "SUN", short: "Sun", full: "Sunday" }
];

const INBOX_TYPES = [
  { id: "ALL", label: "All Types" },
  { id: "PARENT_LINK_REQUEST", label: "Parent Links" },
  { id: "LEAVE_REQUEST", label: "Leave" },
  { id: "AT_RISK_STUDENT", label: "At-Risk" },
  { id: "MISSED_PRACTICE_DEADLINE", label: "Missed Practice" },
  { id: "PRACTICE_COMPLETED", label: "Practice Done" },
  { id: "STUDENT_UPDATE", label: "Student Updates" },
  { id: "SYSTEM", label: "System" }
];

function backBar(targetTab, parentLabel, title, extraRight = "") {
  return `
    <div class="row-between wrap" style="margin-bottom:8px">
      <div class="hub-back-bar" style="margin:0">
        <button type="button" class="hub-back-btn" data-nav="${esc(targetTab)}">${svgIcon("arrowLeft", 16)} <span>${esc(parentLabel)}</span></button>
        <span class="hub-back-title">${esc(title)}</span>
      </div>
      ${extraRight}
    </div>`;
}

// ---------- 1. Centralized Admin Inbox ----------
export function renderAdminInboxScreen(state) {
  const items = [...(state.adminInbox || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const pendingTeachers = (state.teacherRequests || []).filter((t) => t.uid !== state.profile.uid && t.roleStatus === "PENDING");
  const pendingOnline = (state.onlinePaymentLogs || []).filter((l) => l.status === "PENDING_ADMIN_CONFIRM");
  const pendingTestReqs = (state.testRequests || []).filter((r) => r.status === "PENDING");
  const pendingDoubts = (state.doubts || []).filter((d) => d.status === "PENDING").length;

  const typeFilter = state.inboxTypeFilter || "ALL";
  const showResolved = Boolean(state.inboxShowResolved);

  const openItems = items.filter((i) => !i.resolved);
  const criticalCnt = openItems.filter((i) => i.severity === "CRITICAL").length;
  const atRiskAlertCnt = openItems.filter((i) => i.type === "AT_RISK_STUDENT").length;
  const missedCnt = openItems.filter((i) => i.type === "MISSED_PRACTICE_DEADLINE").length;

  const filtered = items.filter((i) => {
    if (!showResolved && i.resolved) return false;
    if (typeFilter !== "ALL" && i.type !== typeFilter) return false;
    return true;
  });

  return `
    <div class="hero-card">
      <div class="hero-top-row">
        <span class="hero-eyebrow"><span class="hero-dot"></span>Central Admin Inbox</span>
        <div class="row wrap" style="gap:6px">
          <button type="button" class="btn btn-outline btn-xs" data-act="sync-at-risk-inbox">${svgIcon("sync", 14)} Sync At-Risk</button>
          <button type="button" class="btn btn-volt btn-xs" data-act="open-inbox-note">${svgIcon("plus", 14)} Post Note</button>
        </div>
      </div>
      <div class="hero-title">${openItems.length} Open Alert${openItems.length === 1 ? "" : "s"}</div>
      <div class="hero-subtitle">Parent link requests, leave notices, missed practice deadlines, approvals & at-risk flags</div>
    </div>

    <div class="kpi-grid-4">
      <div class="card">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--info)"></span>Open</div>
        <div class="kpi-value">${openItems.length}</div>
        <div class="subtle">${items.length} total logged</div>
      </div>
      <div class="card">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--danger)"></span>Critical</div>
        <div class="kpi-value">${criticalCnt}</div>
        <div class="subtle">Urgent action</div>
      </div>
      <div class="card clickable" data-act="open-at-risk">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--warning)"></span>At-Risk</div>
        <div class="kpi-value">${atRiskAlertCnt}</div>
        <div class="subtle">Monitor flags</div>
      </div>
      <div class="card">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent)"></span>Missed Practice</div>
        <div class="kpi-value">${missedCnt}</div>
        <div class="subtle">Overdue loops</div>
      </div>
    </div>

    <div class="hub-list">
      <button type="button" class="hub-row ${pendingOnline.length ? "highlight" : ""}" data-nav="FEES">
        <span class="hub-row-icon">${svgIcon("creditCard", 19)}</span>
        <span class="hub-row-body"><span class="hub-row-title">Pending Online Payments</span><span class="hub-row-sub">${pendingOnline.length} Razorpay verification(s)</span></span>
        ${pendingOnline.length ? `<span class="hub-row-badge">${pendingOnline.length}</span>` : ""}
        <span class="hub-row-chevron">${svgIcon("chevronRight", 16)}</span>
      </button>
      <button type="button" class="hub-row ${pendingTestReqs.length ? "highlight" : ""}" data-nav="TASKS" data-sub="UPDATES">
        <span class="hub-row-icon">${svgIcon("send", 19)}</span>
        <span class="hub-row-body"><span class="hub-row-title">Test Requests</span><span class="hub-row-sub">${pendingTestReqs.length} awaiting admin decision</span></span>
        ${pendingTestReqs.length ? `<span class="hub-row-badge">${pendingTestReqs.length}</span>` : ""}
        <span class="hub-row-chevron">${svgIcon("chevronRight", 16)}</span>
      </button>
      <button type="button" class="hub-row ${pendingDoubts ? "highlight" : ""}" data-nav="DOUBTS">
        <span class="hub-row-icon">${svgIcon("message", 19)}</span>
        <span class="hub-row-body"><span class="hub-row-title">Unanswered Doubts</span><span class="hub-row-sub">${pendingDoubts} open student doubt(s)</span></span>
        ${pendingDoubts ? `<span class="hub-row-badge">${pendingDoubts}</span>` : ""}
        <span class="hub-row-chevron">${svgIcon("chevronRight", 16)}</span>
      </button>
    </div>

    ${pendingTeachers.length > 0 ? `
      <div class="hub-section-header">
        <div class="hub-section-title">Pending Teacher Approvals</div>
        <div class="hub-section-sub">${pendingTeachers.length} signup(s) waiting for review</div>
      </div>
      <div class="card col">
        ${pendingTeachers.map((t) => `
          <div class="row-between wrap list-row">
            <div><strong>${esc(t.displayName)}</strong><div class="subtle">${esc(t.email)} • ${esc(branchesLabel(t))}</div></div>
            <div class="row">
              <button class="btn btn-sm" data-act="approve-teacher" data-uid="${esc(t.uid)}">Approve</button>
              <button class="btn btn-outline btn-sm" data-act="reject-teacher" data-uid="${esc(t.uid)}">Reject</button>
            </div>
          </div>`).join("")}
      </div>` : ""}

    <div class="hub-section-header">
      <div class="hub-section-title">Inbox Alerts Feed</div>
      <div class="hub-section-sub">Filter & resolve system, student, leave and parent alerts</div>
    </div>

    <div class="row-between wrap" style="gap:8px">
      <div class="scroll-row flex-1">
        ${INBOX_TYPES.map((t) => `
          <button type="button" class="chip ${typeFilter === t.id ? "active" : ""}" data-act="inbox-type" data-val="${t.id}">${esc(t.label)}</button>
        `).join("")}
      </div>
      <button type="button" class="chip ${showResolved ? "active" : ""}" data-act="inbox-toggle-resolved">${showResolved ? "Showing Resolved" : "Hide Resolved"}</button>
    </div>

    ${filtered.length === 0
      ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("inbox", 28)}</div><strong>No inbox alerts match</strong><div class="subtle">New parent link requests, student leaves, and practice alerts appear here live.</div></div>`
      : `<div class="col">
          ${filtered.map((item) => {
            const sevCls = item.severity === "CRITICAL" ? "pill-danger" : item.severity === "WARNING" ? "pill-warning" : "pill-info";
            return `
              <div class="card col">
                <div class="row-between wrap">
                  <div class="row wrap" style="gap:6px">
                    <span class="pill ${sevCls}">${esc(item.severity || "INFO")}</span>
                    <span class="pill pill-accent">${esc(String(item.type || "SYSTEM").replace(/_/g, " "))}</span>
                    ${item.resolved ? `<span class="pill pill-success">Resolved</span>` : ""}
                  </div>
                  <span class="subtle">${esc(formatTimestamp(item.createdAt))}</span>
                </div>
                <strong style="font-size:15px">${esc(item.title)}</strong>
                <div class="subtle" style="white-space:pre-line">${esc(item.message)}</div>
                <div class="row-between wrap">
                  <span class="subtle">${item.resolvedByName ? `Resolved by ${esc(item.resolvedByName)}` : ""}</span>
                  <div class="row wrap" style="gap:6px">
                    <button type="button" class="btn ${item.resolved ? "btn-outline" : ""} btn-xs" data-act="inbox-toggle-item" data-id="${esc(item.id)}" data-resolved="${item.resolved ? "1" : "0"}">
                      ${item.resolved ? "Reopen" : `${svgIcon("check", 14)} Resolve`}
                    </button>
                    ${state.isMainAdmin ? `<button type="button" class="btn btn-outline btn-xs" style="color:var(--danger)" data-act="inbox-delete-item" data-id="${esc(item.id)}">${svgIcon("trash", 14)}</button>` : ""}
                  </div>
                </div>
              </div>`;
          }).join("")}
        </div>`}
  `;
}

// ---------- 2. Teacher / Admin Online Home Tests ----------
export function renderTeacherOnlineTestsScreen(state) {
  const tests = [...(state.onlineTests || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const subs = state.onlineTestSubmissions || [];
  const backTarget = state.isMainAdmin ? "ACADEMICS" : "TESTS_AI";
  const backLabel = state.isMainAdmin ? "Academics" : "Tests & AI";

  return backBar(backTarget, backLabel, "Online Home Tests",
    `<button type="button" class="btn btn-volt btn-sm" data-act="open-create-online-test">${svgIcon("plus", 15)} New Test</button>`
  ) + `
    <div class="hero-card">
      <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>Remote Assessment Manager</span></div>
      <div class="hero-title">Online Home Tests</div>
      <div class="hero-subtitle">${tests.length} test(s) • ${subs.length} submission(s) • Students take tests from home on Android & iOS Web</div>
    </div>

    ${tests.length === 0
      ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("laptop", 28)}</div><strong>No online tests created yet</strong><div class="subtle">Create a remote timed test with MCQ and short-answer questions.</div></div>`
      : `<div class="col">
          ${tests.map((t) => {
            const tSubs = subs.filter((s) => s.testId === t.id);
            const dueMs = tsMillis(t.dueAt);
            const open = t.status === "ACTIVE" && (!dueMs || dueMs > Date.now());
            return `
              <div class="card col">
                <div class="row-between wrap">
                  <div class="col">
                    <strong style="font-size:15.5px">${esc(t.title)}</strong>
                    <span class="subtle">${esc(t.subject)} • ${esc(batchDisplayLabel(t.board, t.grade, t.stream, t.branch))} • ${Number(t.durationMinutes) || 30} min</span>
                  </div>
                  <span class="pill ${open ? "pill-success" : "pill-warning"}">${open ? "Active" : t.status === "CLOSED" ? "Closed" : "Expired"}</span>
                </div>
                <span class="subtle">Due: ${dueMs ? esc(formatTimestamp(t.dueAt)) : "Not set"} • ${tSubs.length} submission(s)</span>
                <div class="row wrap">
                  <button type="button" class="btn btn-sm" data-act="open-ot-subs" data-id="${esc(t.id)}">${svgIcon("clipboard", 14)} Submissions (${tSubs.length})</button>
                  <button type="button" class="btn btn-outline btn-sm" data-act="toggle-ot-status" data-id="${esc(t.id)}">${t.status === "ACTIVE" ? "Close" : "Reopen"}</button>
                  <button type="button" class="btn btn-outline btn-sm" style="color:var(--danger)" data-act="delete-ot" data-id="${esc(t.id)}">Delete</button>
                </div>
              </div>`;
          }).join("")}
        </div>`}
  `;
}

// ---------- 3. Teacher / Admin Checked Papers & Uniform Practice Deadline ----------
export function renderTeacherCheckedPapersScreen(state) {
  const papers = [...(state.checkedPapers || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const rule = state.practiceRule;
  const fStatus = state.cpFilter || "ALL";
  const filtered = papers.filter((p) => fStatus === "ALL" || (p.practiceStatus || "NONE") === fStatus);
  const backTarget = state.isMainAdmin ? "ACADEMICS" : "TESTS_AI";
  const backLabel = state.isMainAdmin ? "Academics" : "Tests & AI";

  return backBar(backTarget, backLabel, "Checked Papers & Practice",
    `<div class="row wrap" style="gap:6px">
      ${state.isMainAdmin ? `<button type="button" class="btn btn-outline btn-sm" data-act="open-practice-rule">${svgIcon("settings", 14)} Deadline Rule</button>` : ""}
      <button type="button" class="btn btn-volt btn-sm" data-act="open-publish-paper">${svgIcon("plus", 15)} Publish Paper</button>
    </div>`
  ) + `
    <div class="card row-between wrap">
      <div class="col">
        <span class="mono-label" style="color:var(--accent)">UNIFORM PRACTICE DEADLINE RULE</span>
        <span class="subtle">${rule
          ? (rule.mode === "FIXED_DATE" && rule.fixedDeadlineAt
              ? `Fixed deadline: ${esc(formatTimestamp(rule.fixedDeadlineAt))}`
              : `${Number(rule.deadlineHours) || 48} hours from paper publish`)
          : "Default: 48 hours from paper publish"}${rule?.note ? ` • ${esc(rule.note)}` : ""}</span>
      </div>
      <span class="pill pill-info">${papers.length} paper(s)</span>
    </div>

    <div class="scroll-row">
      ${["ALL", "PENDING", "VERIFYING", "NEEDS_RETRY", "COMPLETED", "OVERDUE", "NONE"].map((st) => `
        <button type="button" class="chip ${fStatus === st ? "active" : ""}" data-act="cp-filter" data-val="${st}">${st === "ALL" ? "All" : st.replace("_", " ")}</button>
      `).join("")}
    </div>

    ${filtered.length === 0
      ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("fileCheck", 28)}</div><strong>No checked papers in this filter</strong><div class="subtle">Publish evaluated test papers with wrong questions and 3 practice questions each.</div></div>`
      : `<div class="col">
          ${filtered.map((p) => {
            const pStatus = p.practiceStatus || "NONE";
            const pillCls = pStatus === "COMPLETED" ? "pill-success" : pStatus === "OVERDUE" ? "pill-danger" : pStatus === "VERIFYING" ? "pill-info" : "pill-warning";
            const pQs = safeParseJsonArray(p.practiceQuestionsJson);
            return `
              <div class="card col">
                <div class="row-between wrap">
                  <div class="col">
                    <strong style="font-size:15.5px">${esc(p.studentName)} — ${esc(p.testTitle)}</strong>
                    <span class="subtle">${esc(p.subject)} • ${esc(batchDisplayLabel(p.board, p.grade, p.stream, p.branch))}</span>
                  </div>
                  <div class="row">
                    <span class="pill pill-info">${Number(p.marksObtained) || 0}/${Number(p.maxMarks) || 0}</span>
                    <span class="pill ${pillCls}">${esc(pStatus.replace("_", " "))}</span>
                  </div>
                </div>
                ${p.teacherFeedback ? `<div class="subtle">Feedback: ${esc(p.teacherFeedback)}</div>` : ""}
                ${pQs.length ? `<span class="subtle">${pQs.length} practice question(s)${p.practiceDeadlineAt ? ` • Due ${esc(formatTimestamp(p.practiceDeadlineAt))}` : ""}</span>` : ""}
                ${p.practicePdfName ? `<div class="subtle">Uploaded PDF: ${esc(p.practicePdfName)} (${formatFileSize(p.practicePdfSizeBytes || 0)})</div>` : ""}
                <div class="row wrap">
                  ${p.practicePdfChunkCount > 0 ? `<button type="button" class="btn btn-outline btn-xs" data-act="open-practice-pdf" data-id="${esc(p.id)}">${svgIcon("fileText", 14)} View Practice PDF</button>` : ""}
                  <button type="button" class="btn btn-xs" data-act="set-practice-status" data-id="${esc(p.id)}" data-val="COMPLETED">${svgIcon("check", 14)} Mark Done</button>
                  <button type="button" class="btn btn-outline btn-xs" data-act="set-practice-status" data-id="${esc(p.id)}" data-val="NEEDS_RETRY">Needs Retry</button>
                  <button type="button" class="btn btn-outline btn-xs" style="color:var(--danger)" data-act="flag-paper-overdue" data-id="${esc(p.id)}">Flag Overdue</button>
                </div>
              </div>`;
          }).join("")}
        </div>`}
  `;
}

// ---------- 4. Admin / Teacher Weekly Timetable ----------
export function renderTeacherTimetableScreen(state) {
  const canEdit = Boolean(state.isMainAdmin);
  const day = state.ttDay || "MON";
  const branchF = state.ttBranchFilter || "ALL";
  const slots = (state.timetableSlots || [])
    .filter((s) => s.day === day && (branchF === "ALL" || s.branch === branchF))
    .sort((a, b) => slotSortMinutes(a) - slotSortMinutes(b));
  const backTarget = canEdit ? "ACADEMICS" : "CLASSES";
  const backLabel = canEdit ? "Academics" : "Classes";

  return backBar(backTarget, backLabel, "Class Timetable",
    canEdit ? `<button type="button" class="btn btn-volt btn-sm" data-act="open-tt-slot">${svgIcon("plus", 15)} Add Slot</button>` : ""
  ) + `
    <div class="hero-card">
      <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>${canEdit ? "Admin Editable Schedule" : "Read-Only Faculty Schedule"}</span></div>
      <div class="hero-title">Class Timetable</div>
      <div class="hero-subtitle">Weekly schedule across GGC, Gota & New Ranip branches</div>
    </div>

    <div class="scroll-row">
      ${DAYS.map((d) => `<button type="button" class="chip ${day === d.id ? "active" : ""}" data-act="tt-day" data-val="${d.id}">${d.short}</button>`).join("")}
    </div>
    <div class="scroll-row">
      <button type="button" class="chip ${branchF === "ALL" ? "active" : ""}" data-act="tt-branch" data-val="ALL">All Branches</button>
      ${Object.keys(BRANCHES).map((b) => `<button type="button" class="chip ${branchF === b ? "active" : ""}" data-act="tt-branch" data-val="${b}">${esc(branchLabel(b))}</button>`).join("")}
    </div>

    ${slots.length === 0
      ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("calendar", 28)}</div><strong>No lectures on ${esc(DAYS.find((d) => d.id === day)?.full || day)}</strong><div class="subtle">${canEdit ? "Tap Add Slot to schedule a class." : "Switch day or branch filter to view lectures."}</div></div>`
      : `<div class="col">
          ${slots.map((s) => `
            <div class="card row-between wrap">
              <div class="col">
                <strong style="font-size:15px">${esc(s.subject)} • ${esc(s.startTime)} – ${esc(s.endTime)}</strong>
                <span class="subtle">${esc(batchDisplayLabel(s.board, s.grade, s.stream, s.branch))}${s.teacherName ? ` • ${esc(s.teacherName)}` : ""}${s.room ? ` • Room ${esc(s.room)}` : ""}</span>
              </div>
              ${canEdit ? `
                <div class="row" style="gap:6px">
                  <button type="button" class="btn btn-outline btn-xs" data-act="edit-tt-slot" data-id="${esc(s.id)}">${svgIcon("edit", 14)} Edit</button>
                  <button type="button" class="btn btn-outline btn-xs" style="color:var(--danger)" data-act="delete-tt-slot" data-id="${esc(s.id)}">${svgIcon("trash", 14)}</button>
                </div>` : `<span class="pill pill-info">Scheduled</span>`}
            </div>`).join("")}
        </div>`}
  `;
}

// ---------- 5. Leave Management (Admin Review + Teacher Apply) ----------
export function renderTeacherLeaveScreen(state) {
  const isMainAdmin = Boolean(state.isMainAdmin);
  const all = [...(state.leaveRequests || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const fStat = state.leaveFilter || "ALL";
  const list = all.filter((r) => fStat === "ALL" || r.status === fStat);
  const pendingCnt = all.filter((r) => r.status === "PENDING").length;

  return backBar("MORE", "More", "Leave Management",
    `<button type="button" class="btn btn-volt btn-sm" data-act="open-staff-leave">${svgIcon("plus", 15)} Apply Leave</button>`
  ) + `
    <div class="hero-card">
      <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>${isMainAdmin ? "Admin Leave Approvals" : "My Leave Requests"}</span></div>
      <div class="hero-title">${pendingCnt} Pending Request${pendingCnt === 1 ? "" : "s"}</div>
      <div class="hero-subtitle">Student advance leave, parent-submitted notices, and faculty casual/approved leave</div>
    </div>

    <div class="scroll-row">
      ${["ALL", "PENDING", "APPROVED", "REJECTED"].map((st) => `
        <button type="button" class="chip ${fStat === st ? "active" : ""}" data-act="leave-filter" data-val="${st}">${st === "ALL" ? "All" : st}</button>
      `).join("")}
    </div>

    ${list.length === 0
      ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("calendarX", 28)}</div><strong>No leave requests</strong></div>`
      : `<div class="col">
          ${list.map((r) => `
            <div class="card col">
              <div class="row-between wrap">
                <div class="col">
                  <strong>${esc(r.applicantName || "Applicant")}</strong>
                  <span class="subtle row" style="gap:4px">${esc(formatDisplayDate(r.startDate))} ${svgIcon("arrowRight", 13)} ${esc(formatDisplayDate(r.endDate))} • ${esc(String(r.category || "CASUAL").replace(/_/g, " "))}</span>
                </div>
                <span class="pill ${r.status === "APPROVED" ? "pill-success" : r.status === "REJECTED" ? "pill-danger" : "pill-warning"}">${esc(r.status)}</span>
              </div>
              <div class="subtle">${esc(r.reason)}</div>
              ${r.reviewerNote ? `<div class="notice">Note: ${esc(r.reviewerNote)}</div>` : ""}
              ${isMainAdmin && r.status === "PENDING" ? `
                <div class="row wrap">
                  <button type="button" class="btn btn-sm" data-act="review-leave" data-id="${esc(r.id)}" data-val="APPROVED">${svgIcon("check", 14)} Approve</button>
                  <button type="button" class="btn btn-outline btn-sm" style="color:var(--danger)" data-act="review-leave" data-id="${esc(r.id)}" data-val="REJECTED">Reject</button>
                </div>` : ""}
            </div>`).join("")}
        </div>`}
  `;
}

// ---------- 6. Academy Popups Manager (Admin Only) ----------
export function renderAcademyPopupsAdminScreen(state) {
  const list = [...(state.academyPopups || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  return backBar("MORE", "More", "Announcement Popups",
    `<button type="button" class="btn btn-volt btn-sm" data-act="open-create-popup">${svgIcon("plus", 15)} New Popup</button>`
  ) + `
    <div class="hero-card">
      <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>App Popups & Banners</span></div>
      <div class="hero-title">${list.filter((p) => p.active).length} Active Popup${list.filter((p) => p.active).length === 1 ? "" : "s"}</div>
      <div class="hero-subtitle">Send targeted announcement, event, or ad modals to Students, Parents & Teachers</div>
    </div>

    ${list.length === 0
      ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("megaphone", 28)}</div><strong>No popups created yet</strong></div>`
      : `<div class="col">
          ${list.map((p) => `
            <div class="card col">
              <div class="row-between wrap">
                <div class="row wrap" style="gap:6px">
                  <span class="pill pill-info">${esc(p.kind || "ANNOUNCEMENT")}</span>
                  <span class="pill pill-accent">${esc(p.audience || "ALL")}</span>
                  <span class="pill ${p.active ? "pill-success" : "pill-warning"}">${p.active ? "Active" : "Paused"}</span>
                </div>
                <span class="subtle">${esc(String(p.frequency || "ONCE_PER_USER").replace(/_/g, " "))}</span>
              </div>
              <strong style="font-size:15px">${esc(p.title)}</strong>
              <div class="subtle" style="white-space:pre-line">${esc(p.message)}</div>
              <div class="row wrap">
                <button type="button" class="btn btn-outline btn-xs" data-act="toggle-popup-active" data-id="${esc(p.id)}" data-active="${p.active ? "1" : "0"}">${p.active ? "Pause" : "Activate"}</button>
                <button type="button" class="btn btn-outline btn-xs" style="color:var(--danger)" data-act="delete-popup" data-id="${esc(p.id)}">${svgIcon("trash", 14)} Delete</button>
              </div>
            </div>`).join("")}
        </div>`}
  `;
}

// ---------- 7. Usage Monitoring Dashboard (Admin Only) ----------
export function renderUsageMonitoringScreen(state) {
  const logs = [...(state.usageLogs || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const now = Date.now();
  const active15m = new Set(logs.filter((l) => now - tsMillis(l.createdAt) <= 15 * 60000).map((l) => l.userUid)).size;
  const active24h = new Set(logs.filter((l) => now - tsMillis(l.createdAt) <= 24 * 3600000).map((l) => l.userUid)).size;
  const grouped = {};
  logs.forEach((l) => {
    const k = l.featureKey || "OTHER";
    grouped[k] = (grouped[k] || 0) + 1;
  });
  const top = Object.entries(grouped).sort((a, b) => b[1] - a[1]).slice(0, 6);
  const bars = top.map(([label, value]) => ({ label: label.replace(/_/g, " ").slice(0, 12), value }));

  return backBar("MORE", "More", "Usage Monitoring") + `
    <div class="hero-card">
      <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>System Telemetry</span></div>
      <div class="hero-title">Usage Monitoring</div>
      <div class="hero-subtitle">Live feature usage across Android, iOS Web & Desktop Admin</div>
    </div>

    <div class="grid-3">
      <div class="card"><div class="kpi-label"><span class="kpi-dot" style="background:var(--success)"></span>Active (15m)</div><div class="kpi-value">${active15m}</div></div>
      <div class="card"><div class="kpi-label"><span class="kpi-dot" style="background:var(--info)"></span>Active (24h)</div><div class="kpi-value">${active24h}</div></div>
      <div class="card"><div class="kpi-label"><span class="kpi-dot" style="background:var(--accent)"></span>Total Events</div><div class="kpi-value">${logs.length}</div></div>
    </div>

    <div class="card col">
      <strong>Top Features Used</strong>
      ${bars.length ? renderBarChartSvg(bars) : `<div class="subtle">No usage logs recorded yet.</div>`}
    </div>

    <div class="hub-section-header"><div class="hub-section-title">Recent Activity</div></div>
    ${logs.length === 0
      ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("activity", 28)}</div><strong>No recent activity</strong></div>`
      : `<div class="col">
          ${logs.slice(0, 40).map((l) => `
            <div class="card row-between wrap">
              <div class="col"><strong>${esc(l.featureKey || "FEATURE")}</strong><span class="subtle">${esc(l.userName || l.userUid || "User")} • ${esc(l.userRole || "")}</span></div>
              <span class="subtle">${esc(formatTimestamp(l.createdAt))}</span>
            </div>`).join("")}
        </div>`}
  `;
}

// ---------- Modals ----------
function modalWrap(title, body, wide = false) {
  return `
    <div class="modal-backdrop">
      <div class="modal-card ${wide ? "wide" : ""} col-lg">
        <div class="modal-header">
          <h3 style="margin:0;font-size:18px">${esc(title)}</h3>
          <button type="button" class="icon-btn" data-act="close-modal" aria-label="Close">${svgIcon("x", 18)}</button>
        </div>
        ${body}
      </div>
    </div>`;
}

export function renderCreateOnlineTestModal() {
  const defaultDue = new Date(Date.now() + 2 * 24 * 3600000).toISOString().slice(0, 16);
  return modalWrap("Create Online Home Test", `
    <form class="col-lg" id="form-create-online-test">
      <input class="input" name="title" required minlength="2" maxlength="120" placeholder="Test Title (e.g., Chapter 4 Home Test)" />
      <div class="grid-2">
        <input class="input" name="subject" required maxlength="60" placeholder="Subject" value="Mathematics" />
        <input class="input" type="number" name="durationMinutes" min="5" max="240" required value="30" placeholder="Duration (mins)" />
      </div>
      <div class="grid-3">
        <select class="select" name="board">${BOARDS.map((b) => `<option value="${b.id}">${esc(b.label)}</option>`).join("")}</select>
        <select class="select" name="grade">${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${g === 10 ? "selected" : ""}>Class ${g}</option>`).join("")}</select>
        <select class="select" name="branch">
          <option value="ALL">All Branches</option>
          ${Object.keys(BRANCHES).map((b) => `<option value="${b}">${esc(branchLabel(b))}</option>`).join("")}
        </select>
      </div>
      <div class="grid-2">
        <select class="select" name="stream">
          <option value="ALL">All Streams (11–12)</option>
          ${SENIOR_STREAMS.map((s) => `<option value="${s.id}">${esc(s.label)}</option>`).join("")}
        </select>
        <input class="input" type="datetime-local" name="dueAt" required value="${defaultDue}" />
      </div>
      <textarea class="textarea" name="instructions" rows="2" placeholder="Instructions for students taking from home..."></textarea>
      <div class="subtle">Enter one question per line using: <code>Prompt | Marks | OptA;OptB;OptC;OptD | CorrectIdx(0-3)</code> (or just <code>Prompt | Marks</code> for written answers).</div>
      <textarea class="textarea" name="questionsLines" rows="5" required placeholder="What is 2 + 2? | 2 | 2;3;4;5 | 2&#10;Solve x² - 9 = 0 | 3"></textarea>
      <button type="submit" class="btn btn-volt btn-full">Publish Online Test</button>
    </form>
  `, true);
}

export function renderGradeOnlineTestSubmissionsModal(test, submissions) {
  const list = submissions.filter((s) => s.testId === test?.id);
  return modalWrap(`Submissions — ${test?.title || "Online Test"}`, `
    ${list.length === 0 ? `<div class="subtle">No student submissions yet.</div>` : list.map((s) => `
      <form class="card col form-grade-ot-sub" data-id="${esc(s.id)}">
        <div class="row-between wrap">
          <strong>${esc(s.studentName || "Student")}</strong>
          <span class="pill pill-info">${esc(s.status)} • Auto: ${Number(s.autoScore) || 0}/${Number(s.maxMarks) || 1}</span>
        </div>
        <div class="subtle">Submitted: ${esc(formatTimestamp(s.submittedAt))} • ${esc(s.submitReason || "MANUAL")}</div>
        <div class="grid-2">
          <input class="input" type="number" step="0.5" min="0" name="totalScore" value="${Number(s.totalScore ?? s.autoScore ?? 0)}" placeholder="Final Score" />
          <input class="input" name="teacherFeedback" value="${esc(s.teacherFeedback || "")}" placeholder="Feedback" />
        </div>
        <button type="submit" class="btn btn-sm">Save Grade</button>
      </form>
    `).join("")}
  `, true);
}

export function renderPublishCheckedPaperModal(state) {
  const students = state.students || [];
  return modalWrap("Publish Checked Paper", `
    <form class="col-lg" id="form-publish-checked-paper">
      <select class="select" name="studentId" required>
        <option value="">Select Student…</option>
        ${students.map((s) => `<option value="${esc(s.id)}">${esc(s.fullName)} — ${esc(batchDisplayLabel(s.board, s.grade, s.stream, s.branch))}</option>`).join("")}
      </select>
      <div class="grid-2">
        <input class="input" name="testTitle" required maxlength="120" placeholder="Exam / Test Title" />
        <input class="input" name="subject" required maxlength="60" placeholder="Subject" value="Mathematics" />
      </div>
      <div class="grid-2">
        <input class="input" type="number" step="0.5" min="0" name="marksObtained" required placeholder="Marks Obtained" />
        <input class="input" type="number" step="0.5" min="1" name="maxMarks" required value="50" placeholder="Max Marks" />
      </div>
      <textarea class="textarea" name="teacherFeedback" rows="2" placeholder="Overall teacher feedback..."></textarea>
      <textarea class="textarea" name="wrongQuestionsText" rows="3" placeholder="Wrong questions (one per line — optional)"></textarea>
      <textarea class="textarea" name="practiceQuestionsText" rows="3" placeholder="Practice questions (one per line — attach 3 related questions per wrong Q)"></textarea>
      <button type="submit" class="btn btn-volt btn-full">Publish Checked Paper</button>
    </form>
  `, true);
}

export function renderPracticeRuleModal(rule) {
  const mode = rule?.mode || "RELATIVE_HOURS";
  return modalWrap("Uniform Practice Deadline Rule", `
    <form class="col-lg" id="form-practice-rule">
      <select class="select" name="mode">
        <option value="RELATIVE_HOURS" ${mode === "RELATIVE_HOURS" ? "selected" : ""}>Hours after paper publish</option>
        <option value="FIXED_DATE" ${mode === "FIXED_DATE" ? "selected" : ""}>Fixed date & time</option>
      </select>
      <input class="input" type="number" name="deadlineHours" min="1" max="720" value="${Number(rule?.deadlineHours) || 48}" placeholder="Hours (1–720)" />
      <input class="input" type="datetime-local" name="fixedDeadlineAt" placeholder="Fixed deadline (if Fixed Date mode)" />
      <input class="input" name="note" maxlength="240" value="${esc(rule?.note || "")}" placeholder="Optional policy note" />
      <button type="submit" class="btn btn-volt btn-full">Save Uniform Rule</button>
    </form>
  `);
}

export function renderTimetableSlotModal(slot) {
  return modalWrap(slot ? "Edit Timetable Slot" : "Add Timetable Slot", `
    <form class="col-lg" id="form-save-tt-slot">
      <input type="hidden" name="slotId" value="${esc(slot?.id || "")}" />
      <div class="grid-3">
        <select class="select" name="day">${DAYS.map((d) => `<option value="${d.id}" ${(slot?.day || "MON") === d.id ? "selected" : ""}>${d.full}</option>`).join("")}</select>
        <input class="input" name="startTime" required placeholder="Start (e.g. 04:00 PM)" value="${esc(slot?.startTime || "04:00 PM")}" />
        <input class="input" name="endTime" required placeholder="End (e.g. 05:30 PM)" value="${esc(slot?.endTime || "05:30 PM")}" />
      </div>
      <div class="grid-2">
        <input class="input" name="subject" required maxlength="60" placeholder="Subject" value="${esc(slot?.subject || "")}" />
        <input class="input" name="teacherName" maxlength="100" placeholder="Teacher Name" value="${esc(slot?.teacherName || "")}" />
      </div>
      <div class="grid-3">
        <select class="select" name="board">${BOARDS.map((b) => `<option value="${b.id}" ${(slot?.board || "CBSE") === b.id ? "selected" : ""}>${esc(b.label)}</option>`).join("")}</select>
        <select class="select" name="grade">${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${Number(slot?.grade || 10) === g ? "selected" : ""}>Class ${g}</option>`).join("")}</select>
        <select class="select" name="branch">${Object.keys(BRANCHES).map((b) => `<option value="${b}" ${(slot?.branch || "GGC") === b ? "selected" : ""}>${esc(branchLabel(b))}</option>`).join("")}</select>
      </div>
      <div class="grid-2">
        <select class="select" name="stream">
          <option value="ALL">All Streams (11–12)</option>
          ${SENIOR_STREAMS.map((s) => `<option value="${s.id}" ${slot?.stream === s.id ? "selected" : ""}>${esc(s.label)}</option>`).join("")}
        </select>
        <input class="input" name="room" maxlength="40" placeholder="Room (optional)" value="${esc(slot?.room || "")}" />
      </div>
      <button type="submit" class="btn btn-volt btn-full">${slot ? "Update Slot" : "Save Slot"}</button>
    </form>
  `, true);
}

export function renderCreatePopupModal() {
  return modalWrap("Create Announcement Popup", `
    <form class="col-lg" id="form-create-popup">
      <input class="input" name="title" required minlength="2" maxlength="120" placeholder="Popup Title" />
      <textarea class="textarea" name="message" required minlength="2" maxlength="1500" rows="3" placeholder="Announcement / Event / Ad message..."></textarea>
      <div class="grid-3">
        <select class="select" name="kind">
          <option value="ANNOUNCEMENT">Announcement</option>
          <option value="EVENT">Event</option>
          <option value="ADVERTISEMENT">Advertisement</option>
        </select>
        <select class="select" name="audience">
          <option value="ALL">All Users</option>
          <option value="STUDENTS">Students</option>
          <option value="PARENTS">Parents</option>
          <option value="TEACHERS">Teachers</option>
        </select>
        <select class="select" name="frequency">
          <option value="ONCE_PER_USER">Once Per User</option>
          <option value="ONCE_PER_SESSION">Once Per Session</option>
        </select>
      </div>
      <button type="submit" class="btn btn-volt btn-full">Publish Popup</button>
    </form>
  `);
}

export function renderInboxNoteModal() {
  return modalWrap("Post Admin Inbox Alert", `
    <form class="col-lg" id="form-inbox-note">
      <input class="input" name="title" required minlength="2" maxlength="120" placeholder="Alert Title" />
      <select class="select" name="severity">
        <option value="INFO">Info</option>
        <option value="WARNING">Warning</option>
        <option value="CRITICAL">Critical</option>
      </select>
      <textarea class="textarea" name="message" required minlength="2" maxlength="1000" rows="3" placeholder="Details or follow-up note..."></textarea>
      <button type="submit" class="btn btn-volt btn-full">Post to Inbox</button>
    </form>
  `);
}

export function renderApplyStaffLeaveModal() {
  const today = new Date().toISOString().slice(0, 10);
  return modalWrap("Apply for Leave", `
    <form class="col-lg" id="form-staff-leave">
      <select class="select" name="category">
        <option value="CASUAL">Casual Leave</option>
        <option value="APPROVED">Approved / Planned Leave</option>
      </select>
      <div class="grid-2">
        <input class="input" type="date" name="startDate" required value="${today}" />
        <input class="input" type="date" name="endDate" required value="${today}" />
      </div>
      <textarea class="textarea" name="reason" required minlength="2" maxlength="1000" rows="3" placeholder="Reason for leave..."></textarea>
      <button type="submit" class="btn btn-volt btn-full">Submit Leave Request</button>
    </form>
  `);
}
