import {
  esc, formatDisplayDate, formatTimestamp, formatFileSize,
  matchesStreamTarget, renderLineChartSvg, tsMillis, attendancePercent
} from "./data.js";
import { svgIcon } from "./icons.js";

const DAYS = [
  { id: "MON", short: "Mon", full: "Monday" },
  { id: "TUE", short: "Tue", full: "Tuesday" },
  { id: "WED", short: "Wed", full: "Wednesday" },
  { id: "THU", short: "Thu", full: "Thursday" },
  { id: "FRI", short: "Fri", full: "Friday" },
  { id: "SAT", short: "Sat", full: "Saturday" },
  { id: "SUN", short: "Sun", full: "Sunday" }
];

export function todayDayId() {
  const map = ["SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"];
  return map[new Date().getDay()] || "MON";
}

export function safeParseJsonArray(raw) {
  if (Array.isArray(raw)) return raw;
  if (!raw || typeof raw !== "string") return [];
  try {
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : [];
  } catch {
    return [];
  }
}

export function safeParseJsonObject(raw) {
  if (raw && typeof raw === "object" && !Array.isArray(raw)) return raw;
  if (!raw || typeof raw !== "string") return {};
  try {
    const parsed = JSON.parse(raw);
    return parsed && typeof parsed === "object" && !Array.isArray(parsed) ? parsed : {};
  } catch {
    return {};
  }
}

export function recordMatchesStudent(item, profile, student, opts = {}) {
  const boardVal = item.board || item.targetBoard || "ALL";
  const gradeVal = item.grade ?? item.targetGrade ?? 0;
  const branchVal = item.branch || item.targetBranch || "ALL";
  const stuBoard = student?.board || profile?.board;
  const stuGrade = Number(student?.grade ?? profile?.grade ?? 10);
  const stuStream = student?.stream || profile?.stream || "FOUNDATION";
  const stuBranch = student?.branch || profile?.branch || "GGC";
  if (boardVal && boardVal !== "ALL" && boardVal !== stuBoard) return false;
  if (Number(gradeVal) > 0 && Number(gradeVal) !== stuGrade) return false;
  if (!opts.ignoreBranch && branchVal && branchVal !== "ALL" && branchVal !== stuBranch) return false;
  return matchesStreamTarget(stuGrade, stuStream, item.stream || item.targetStream, item.targetStreams);
}

export function slotSortMinutes(slot) {
  const m = String(slot.startTime || "00:00").match(/(\d{1,2}):(\d{2})\s*(AM|PM)?/i);
  if (!m) return 0;
  let hh = Number(m[1]);
  const mm = Number(m[2]);
  const ap = (m[3] || "").toUpperCase();
  if (ap === "PM" && hh < 12) hh += 12;
  if (ap === "AM" && hh === 12) hh = 0;
  return hh * 60 + mm;
}

export function formatRemainingSeconds(sec) {
  const s = Math.max(0, Math.floor(sec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const rem = s % 60;
  if (h > 0) return `${h}h ${String(m).padStart(2, "0")}m ${String(rem).padStart(2, "0")}s`;
  return `${String(m).padStart(2, "0")}:${String(rem).padStart(2, "0")}`;
}

export function renderTimetableScreen(state, targetProfile, targetStudent, readOnlyTitle = "Class Timetable") {
  const day = state.ttDay || todayDayId();
  const all = (state.timetableSlots || [])
    .filter((s) => recordMatchesStudent(s, targetProfile, targetStudent))
    .sort((a, b) => slotSortMinutes(a) - slotSortMinutes(b));
  const daySlots = all.filter((s) => s.day === day);

  return `
    <div class="col-lg">
      <div class="hero-card">
        <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>Read-Only Schedule</span></div>
        <div class="hero-title">${esc(readOnlyTitle)}</div>
        <div class="hero-subtitle">Weekly classes filtered for Class ${esc(targetStudent?.grade ?? targetProfile?.grade)} • ${esc(targetStudent?.board || targetProfile?.board)}</div>
      </div>

      <div class="scroll-row">
        ${DAYS.map((d) => `
          <button type="button" class="chip ${day === d.id ? "active" : ""}" data-act="tt-day" data-val="${d.id}">${d.short}</button>
        `).join("")}
      </div>

      ${daySlots.length === 0
        ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("calendar", 28)}</div><strong>No classes on ${esc(DAYS.find((d) => d.id === day)?.full || day)}</strong><div class="subtle">Select another day to view scheduled lectures.</div></div>`
        : `<div class="col">
            ${daySlots.map((slot) => `
              <div class="card row-between wrap">
                <div class="col">
                  <strong style="font-size:15px">${esc(slot.subject)}</strong>
                  <span class="subtle">${esc(slot.teacherName || "Academy Faculty")}${slot.room ? ` • Room ${esc(slot.room)}` : ""}</span>
                </div>
                <span class="pill pill-info">${esc(slot.startTime || "")} – ${esc(slot.endTime || "")}</span>
              </div>
            `).join("")}
          </div>`}
    </div>`;
}

export function renderPerformanceScreen(state, targetProfile, targetStudent) {
  const results = [...(state.results || [])].sort((a, b) => String(a.examDate || "").localeCompare(String(b.examDate || "")));
  const hw = (state.homework || []).filter((h) => recordMatchesStudent(h, targetProfile, targetStudent, { ignoreBranch: true }));
  const subs = state.submissions || [];
  const attPct = attendancePercent(targetStudent);
  const avgScore = results.length
    ? Math.round(results.reduce((acc, r) => acc + (Number(r.maxMarks) > 0 ? (Number(r.marksObtained) / Number(r.maxMarks)) * 100 : Number(r.percentage) || 0), 0) / results.length)
    : 0;
  const hwMissed = hw.filter((h) => h.submissionType === "HOME_PDF_REQUIRED" && !subs.some((s) => s.homeworkId === h.id)).length;

  const bySubject = {};
  results.forEach((r) => {
    const subj = r.subject || "General";
    const pct = Number(r.maxMarks) > 0 ? (Number(r.marksObtained) / Number(r.maxMarks)) * 100 : Number(r.percentage) || 0;
    if (!bySubject[subj]) bySubject[subj] = [];
    bySubject[subj].push(pct);
  });
  const subjRows = Object.entries(bySubject).map(([subject, arr]) => ({
    subject,
    avg: Math.round(arr.reduce((a, b) => a + b, 0) / arr.length),
    count: arr.length
  })).sort((a, b) => b.avg - a.avg);

  const chartPoints = results.map((r) => ({
    label: (r.testTitle || r.subject || "").slice(0, 8),
    value: Math.round(Number(r.maxMarks) > 0 ? (Number(r.marksObtained) / Number(r.maxMarks)) * 100 : Number(r.percentage) || 0)
  }));

  return `
    <div class="col-lg">
      <div class="grid-3">
        <div class="card">
          <div class="kpi-label"><span class="kpi-dot" style="background:var(--success)"></span>Attendance</div>
          <div class="kpi-value">${(Number(targetStudent?.attendanceTotal) || 0) === 0 ? "—" : `${attPct}%`}</div>
          <div class="subtle">${Number(targetStudent?.attendancePresent) || 0}/${Number(targetStudent?.attendanceTotal) || 0}</div>
        </div>
        <div class="card">
          <div class="kpi-label"><span class="kpi-dot" style="background:var(--info)"></span>Avg Score</div>
          <div class="kpi-value">${results.length ? `${avgScore}%` : "—"}</div>
          <div class="subtle">${results.length} test(s)</div>
        </div>
        <div class="card">
          <div class="kpi-label"><span class="kpi-dot" style="background:${hwMissed > 0 ? "var(--warning)" : "var(--success)"}"></span>HW Pending</div>
          <div class="kpi-value">${hwMissed}</div>
          <div class="subtle">PDF required</div>
        </div>
      </div>

      <div class="card col">
        <strong style="font-size:15px">Score Trend (%)</strong>
        ${chartPoints.length >= 2
          ? renderLineChartSvg(chartPoints)
          : `<div class="subtle">At least 2 graded tests are needed to display the trend chart.</div>`}
      </div>

      <div class="card col">
        <strong style="font-size:15px">Subject-Wise Average</strong>
        ${subjRows.length === 0
          ? `<div class="subtle">No subject scores recorded yet.</div>`
          : `<div class="col">
              ${subjRows.map((row) => `
                <div class="col" style="gap:4px">
                  <div class="row-between">
                    <span style="font-size:13px;font-weight:600">${esc(row.subject)}</span>
                    <span class="mono-label">${row.avg}% (${row.count})</span>
                  </div>
                  <div class="perf-bar-track"><div class="perf-bar-fill" style="width:${Math.min(100, Math.max(0, row.avg))}%"></div></div>
                </div>`).join("")}
            </div>`}
      </div>
    </div>`;
}

export function renderOnlineTestsScreen(state) {
  const activeTest = state.activeOnlineTest;
  if (activeTest) {
    const qs = safeParseJsonArray(activeTest.questionsJson);
    const answers = state.activeOnlineAnswers || {};
    const remainingSec = state.activeOnlineRemainingSec ?? Math.max(0, (Number(activeTest.durationMinutes) || 30) * 60);
    return `
      <div class="col-lg">
        <div class="card row-between wrap">
          <div class="col">
            <strong style="font-size:16px">${esc(activeTest.title)}</strong>
            <span class="subtle">${esc(activeTest.subject)} • ${qs.length} question(s)</span>
          </div>
          <span class="timer-badge ${remainingSec < 120 ? "danger" : ""}" id="online-test-timer">${svgIcon("timer", 14)} ${esc(formatRemainingSeconds(remainingSec))}</span>
        </div>

        <div class="col-lg">
          ${qs.map((q, idx) => {
            const qid = q.id || `q${idx + 1}`;
            const cur = answers[qid] ?? "";
            const isMcq = q.type === "MCQ" || (Array.isArray(q.options) && q.options.length > 0);
            return `
              <div class="card col">
                <div class="row-between wrap">
                  <span class="mono-label">Q${idx + 1}</span>
                  <span class="pill pill-info">${Number(q.marks) || 1} mark(s)</span>
                </div>
                <strong style="font-size:14.5px">${esc(q.text || q.prompt || "")}</strong>
                ${isMcq ? `
                  <div class="col">
                    ${(q.options || []).map((opt, oi) => `
                      <button type="button" class="quiz-opt ${String(cur) === String(oi) ? "selected" : ""}"
                        data-act="ot-pick" data-qid="${esc(qid)}" data-val="${oi}">
                        <span class="mono-label">${String.fromCharCode(65 + oi)}</span>
                        <span>${esc(opt)}</span>
                      </button>`).join("")}
                  </div>
                ` : `
                  <textarea class="input" rows="3" placeholder="Type your answer…" data-ot-text="${esc(qid)}">${esc(cur)}</textarea>
                `}
              </div>`;
          }).join("")}
        </div>

        <div class="row wrap">
          <button type="button" class="btn btn-outline flex-1" data-act="ot-cancel">Exit</button>
          <button type="button" class="btn btn-volt flex-1" data-act="ot-submit">Submit Test</button>
        </div>
      </div>`;
  }

  const tests = (state.onlineTests || [])
    .filter((t) => recordMatchesStudent(t, state.profile, state.student))
    .sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const subs = state.onlineTestSubmissions || [];

  return `
    <div class="col-lg">
      <div class="hero-card">
        <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>Remote Assessment Portal</span></div>
        <div class="hero-title">Online Home Tests</div>
        <div class="hero-subtitle">Take assigned tests from home with a live countdown timer</div>
      </div>

      ${tests.length === 0
        ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("laptop", 28)}</div><strong>No online tests assigned</strong><div class="subtle">Open home tests for your class & stream will appear here.</div></div>`
        : `<div class="col">
            ${tests.map((t) => {
              const sub = subs.find((s) => s.testId === t.id);
              const dueMs = tsMillis(t.dueAt);
              const expired = dueMs > 0 && Date.now() > dueMs;
              const open = t.status === "ACTIVE" && !expired && !sub;
              return `
                <div class="card col">
                  <div class="row-between wrap">
                    <div class="col">
                      <strong style="font-size:15.5px">${esc(t.title)}</strong>
                      <span class="subtle">${esc(t.subject)} • ${Number(t.durationMinutes) || 30} min • Due ${dueMs ? esc(formatTimestamp(t.dueAt)) : "Soon"}</span>
                    </div>
                    <span class="pill ${sub ? "pill-success" : open ? "pill-info" : "pill-warning"}">
                      ${sub ? `${esc(sub.status)} (${Math.round(Number(sub.percentage) || 0)}%)` : open ? "Open" : "Closed"}
                    </span>
                  </div>
                  ${sub ? `
                    <div class="notice">
                      Score: <strong>${Number(sub.totalScore ?? sub.autoScore ?? 0)} / ${Number(sub.maxMarks) || 1}</strong>
                      ${sub.teacherFeedback ? `<br/>Feedback: ${esc(sub.teacherFeedback)}` : ""}
                    </div>
                  ` : open ? `
                    <button type="button" class="btn btn-volt btn-sm" data-act="ot-start" data-id="${esc(t.id)}">Start Test Now</button>
                  ` : `<span class="subtle">This test window has closed.</span>`}
                </div>`;
            }).join("")}
          </div>`}
    </div>`;
}

export function renderCheckedPapersScreen(state, readOnly = false) {
  const papers = [...(state.checkedPapers || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const rule = state.practiceRule;
  return `
    <div class="col-lg">
      <div class="hero-card">
        <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>${readOnly ? "Read-Only Review" : "Paper Checking & Practice Loop"}</span></div>
        <div class="hero-title">Checked Papers</div>
        <div class="hero-subtitle">Review evaluated papers, wrong questions, and practice sets</div>
      </div>

      ${rule ? `
        <div class="card row-between wrap">
          <div class="col">
            <span class="mono-label" style="color:var(--accent)">UNIFORM PRACTICE DEADLINE RULE</span>
            <span class="subtle">${rule.mode === "FIXED_DATE" && rule.fixedDeadlineAt ? `Fixed deadline: ${esc(formatTimestamp(rule.fixedDeadlineAt))}` : `${Number(rule.deadlineHours) || 48} hours from paper publish`}${rule.note ? ` • ${esc(rule.note)}` : ""}</span>
          </div>
        </div>` : ""}

      ${papers.length === 0
        ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("fileCheck", 28)}</div><strong>No checked papers yet</strong><div class="subtle">Evaluated exam papers will appear here once published by your teacher.</div></div>`
        : `<div class="col-lg">
            ${papers.map((p) => {
              const qs = safeParseJsonArray(p.questionsJson);
              const wrongQs = qs.filter((q) => q.isCorrect === false || (Number(q.marksAwarded) || 0) < (Number(q.maxMarks) || 1));
              const practiceQs = safeParseJsonArray(p.practiceQuestionsJson);
              const dueMs = tsMillis(p.practiceDeadlineAt);
              return `
                <div class="card col">
                  <div class="row-between wrap">
                    <div class="col">
                      <strong style="font-size:15.5px">${esc(p.testTitle)}</strong>
                      <span class="subtle">${esc(p.subject)} • ${dueMs ? `Practice due ${esc(formatTimestamp(p.practiceDeadlineAt))}` : "No practice deadline"}</span>
                    </div>
                    <div class="row">
                      <span class="pill pill-info">${Number(p.marksObtained) || 0}/${Number(p.maxMarks) || 0}</span>
                      <span class="pill ${p.practiceStatus === "COMPLETED" ? "pill-success" : p.practiceStatus === "OVERDUE" ? "pill-danger" : "pill-warning"}">${esc(p.practiceStatus || "NONE")}</span>
                    </div>
                  </div>
                  ${p.teacherFeedback ? `<div class="notice">Teacher Feedback: ${esc(p.teacherFeedback)}</div>` : ""}
                  ${p.aiVerificationSummary ? `<div class="subtle">Verification Summary: ${esc(p.aiVerificationSummary)}</div>` : ""}
                  ${wrongQs.length > 0 ? `
                    <div class="col">
                      <span class="mono-label">WRONG QUESTIONS (${wrongQs.length})</span>
                      ${wrongQs.map((q, i) => `<div class="subtle">• Q${i + 1}: ${esc(q.question || q.text || "")} (${Number(q.marksAwarded) || 0}/${Number(q.maxMarks) || 1})</div>`).join("")}
                    </div>` : ""}
                  ${practiceQs.length > 0 ? `
                    <div class="col">
                      <span class="mono-label" style="color:var(--accent)">PRACTICE QUESTIONS (${practiceQs.length})</span>
                      ${practiceQs.map((pq, i) => `<div class="subtle">${i + 1}. ${esc(typeof pq === "string" ? pq : (pq.question || pq.text || ""))}</div>`).join("")}
                    </div>` : ""}
                  ${p.practicePdfName ? `<div class="subtle">Uploaded PDF: ${esc(p.practicePdfName)} (${formatFileSize(p.practicePdfSizeBytes || 0)})</div>` : ""}
                  ${!readOnly && p.practiceStatus !== "NONE" ? `
                    <div class="col" style="gap:6px">
                      <button type="button" class="btn btn-outline btn-sm" data-act="open-practice-upload" data-id="${esc(p.id)}">
                        ${svgIcon("upload", 15)} ${p.practicePdfName ? "Re-upload Practice PDF" : "Upload Solved Practice PDF"}
                      </button>
                      <span class="subtle" style="font-size:11.5px">Note: Automatic AI PDF checking runs on the Android app; uploaded PDFs here are saved for teacher/AI verification.</span>
                    </div>` : ""}
                </div>`;
            }).join("")}
          </div>`}
    </div>`;
}

export function renderStudentLeaveScreen(state, labelFor = "Student") {
  const list = [...(state.leaveRequests || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  return `
    <div class="col-lg">
      <div class="hero-card">
        <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>Advance Leave Notice</span></div>
        <div class="hero-title">Leave Requests</div>
        <div class="hero-subtitle">Submit advance leave requests for ${esc(labelFor)} & track approval status</div>
      </div>

      <form class="card col" id="form-student-leave">
        <strong style="font-size:15px">Apply for Leave</strong>
        <div class="grid-2">
          <div class="col" style="gap:4px">
            <label class="mono-label">Start Date</label>
            <input class="input" type="date" name="startDate" required value="${new Date().toISOString().slice(0, 10)}" />
          </div>
          <div class="col" style="gap:4px">
            <label class="mono-label">End Date</label>
            <input class="input" type="date" name="endDate" required value="${new Date().toISOString().slice(0, 10)}" />
          </div>
        </div>
        <textarea class="input" name="reason" required minlength="2" maxlength="1000" rows="2" placeholder="Reason for leave…"></textarea>
        <button type="submit" class="btn btn-volt">Submit Leave Request</button>
      </form>

      ${list.length === 0
        ? `<div class="card empty-state"><div class="empty-icon">${svgIcon("calendarX", 28)}</div><strong>No leave requests yet</strong></div>`
        : `<div class="col">
            ${list.map((r) => `
              <div class="card col">
                <div class="row-between wrap">
                  <strong class="row" style="gap:6px">${esc(formatDisplayDate(r.startDate))} ${svgIcon("arrowRight", 14)} ${esc(formatDisplayDate(r.endDate))}</strong>
                  <span class="pill ${r.status === "APPROVED" ? "pill-success" : r.status === "REJECTED" ? "pill-danger" : "pill-warning"}">${esc(r.status)}</span>
                </div>
                <span class="subtle">${esc(r.reason)}</span>
                ${r.reviewerNote ? `<div class="notice">Admin Note: ${esc(r.reviewerNote)}</div>` : ""}
              </div>`).join("")}
          </div>`}
    </div>`;
}

export function renderActivePopupOverlay(state) {
  const role = state.profile?.role || "STUDENT";
  const wantAud = role === "PARENT" ? "PARENTS" : "STUDENTS";
  const popups = (state.academyPopups || []).filter((p) => {
    if (!p.active) return false;
    if (p.audience !== "ALL" && p.audience !== wantAud) return false;
    if (state.dismissedPopupIds?.has(p.id)) return false;
    if (p.frequency === "ONCE_PER_USER") {
      try {
        if (localStorage.getItem(`popup_seen_${state.user?.uid}_${p.id}`) === "1") return false;
      } catch {}
    }
    return true;
  });
  const p = popups[0];
  if (!p) return "";
  return `
    <div class="modal-backdrop popup-overlay">
      <div class="modal-card col">
        <span class="pill pill-accent" style="align-self:flex-start">${esc(p.kind || "ANNOUNCEMENT")}</span>
        <h3 style="margin:0;font-size:20px">${esc(p.title)}</h3>
        <p class="muted" style="white-space:pre-line;font-size:14px">${esc(p.message)}</p>
        <button type="button" class="btn btn-volt btn-full" data-act="dismiss-popup" data-id="${esc(p.id)}" data-freq="${esc(p.frequency || "ONCE_PER_USER")}">Got It</button>
      </div>
    </div>`;
}

export function renderAskAiWebNoticeCard() {
  return `
    <div class="card col">
      <div class="row-between wrap">
        <strong class="row" style="font-size:15px;gap:6px">${svgIcon("sparkles", 17)} Ask AI MIT Sir</strong>
        <span class="pill pill-warning">Android App Feature</span>
      </div>
      <div class="subtle">
        Instant AI doubt solving runs through Firebase AI Logic directly inside the Android app (no web AI endpoint is enabled yet). On iOS Web, please use <strong>Ask a Teacher</strong> above to send photo or PDF doubts directly to your assigned faculty.
      </div>
    </div>`;
}
