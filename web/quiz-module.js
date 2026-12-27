import { esc, BOARDS, BRANCHES, SENIOR_STREAMS, computeGradeLabel, tsMillis, matchesStreamTarget } from "./data.js";
import { svgIcon } from "./icons.js";

export function decodeQuizQuestions(json) {
  try {
    const arr = JSON.parse(json || "[]");
    return Array.isArray(arr) ? arr : [];
  } catch (_) {
    return [];
  }
}

export function decodeQuizAnswers(json) {
  try {
    const obj = JSON.parse(json || "{}");
    return obj && typeof obj === "object" ? obj : {};
  } catch (_) {
    return {};
  }
}

export function quizDeadlineMillis(q) {
  return tsMillis(q?.availableUntil);
}

export function isQuizDeadlinePassed(q) {
  const ms = quizDeadlineMillis(q);
  return ms > 0 && Date.now() >= ms;
}

export function isQuizOpen(q) {
  return q?.status === "ACTIVE" && !isQuizDeadlinePassed(q);
}

export function quizMatchesStudent(q, profile, student) {
  if (!q || !profile) return false;
  const boardOk = q.board === profile.board;
  const gradeOk = Number(q.grade) === Number(profile.grade);
  const streamOk = matchesStreamTarget(profile.grade, profile.stream || student?.stream, q.stream, q.targetStreams);
  const branchOk = !q.branch || q.branch === "ALL" || q.branch === profile.branch;
  const batchOk = !q.batchId || !student?.batchId || q.batchId === student.batchId;
  return boardOk && gradeOk && streamOk && branchOk && batchOk;
}

export function formatQuizDeadline(ts) {
  const ms = tsMillis(ts);
  if (!ms) return "No deadline";
  try {
    return new Date(ms).toLocaleString("en-IN", {
      day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit"
    });
  } catch (_) {
    return new Date(ms).toISOString().slice(0, 16).replace("T", " ");
  }
}

export function formatQuizCountdown(totalSeconds) {
  const s = Math.max(0, Math.floor(totalSeconds));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const sec = s % 60;
  const pad = (n) => String(n).padStart(2, "0");
  return h > 0 ? `${h}:${pad(m)}:${pad(sec)}` : `${pad(m)}:${pad(sec)}`;
}

export function formatMarks(val) {
  const num = Number(val) || 0;
  return Number.isInteger(num) ? String(num) : num.toFixed(1);
}

export function gradeQuizQuestions(questions, answersMap) {
  const maxMarks = Math.max(1, questions.reduce((sum, q) => sum + (Number(q.marks) || 1), 0));
  let score = 0;
  let correctCount = 0;
  let answeredCount = 0;
  for (const q of questions) {
    const picked = answersMap[q.id];
    if (picked !== undefined && picked !== null && Number(picked) >= 0 && Number(picked) <= 3) {
      answeredCount += 1;
      if (Number(picked) === Number(q.correctIndex)) {
        correctCount += 1;
        score += Number(q.marks) || 1;
      }
    }
  }
  const safeScore = Math.round(Math.min(score, maxMarks) * 10) / 10;
  const safeMax = Math.round(maxMarks * 10) / 10;
  const pct = Math.round(Math.min(100, Math.max(0, (safeScore / safeMax) * 100)) * 10) / 10;
  return {
    score: safeScore,
    maxMarks: safeMax,
    percentage: pct,
    gradeLabel: computeGradeLabel(pct),
    correctCount,
    answeredCount
  };
}

export function reasonMeta(reason) {
  switch (reason) {
    case "LEFT_APP":
      return { label: "Left App", full: "Auto-submitted: left tab or app", cls: "badge-danger" };
    case "TIME_EXPIRED":
      return { label: "Time Up", full: "Auto-submitted: timer expired", cls: "badge-warning" };
    case "DEADLINE_PASSED":
      return { label: "Deadline", full: "Auto-submitted: deadline passed", cls: "badge-warning" };
    case "IN_PROGRESS":
      return { label: "Active", full: "In progress", cls: "badge-info" };
    default:
      return { label: "Submitted", full: "Submitted manually", cls: "badge-success" };
  }
}

export function renderTeacherQuizzesScreen(state) {
  const quizzes = (state.lectureQuizzes || []).slice().sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const attempts = state.quizAttempts || [];
  const submitted = attempts.filter((a) => a.status === "SUBMITTED");
  const leftFlags = submitted.filter((a) => a.leftAppDetected).length;
  const openCount = quizzes.filter(isQuizOpen).length;
  const avgPct = submitted.length ? Math.round(submitted.reduce((s, a) => s + (Number(a.percentage) || 0), 0) / submitted.length) : 0;

  return `
    <div class="row-between wrap" style="margin-bottom:14px">
      <div class="row" style="gap:10px">
        <button class="btn btn-outline btn-sm" data-act="close-lecture-quizzes">${svgIcon("arrowLeft", 15)} Back</button>
        <div>
          <h2 style="margin:0;font-size:20px">Lecture Quizzes</h2>
          <div class="subtle">Timed end-of-lecture checks with anti-cheat leave-app lock</div>
        </div>
      </div>
      <button class="btn btn-volt btn-sm" data-act="open-quiz-editor">+ New Quiz</button>
    </div>

    <div class="kpi-grid-4" style="margin-bottom:14px">
      <div class="card">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--success)"></span>Live Quizzes</div>
        <div class="kpi-value">${openCount}</div>
        <div class="subtle">${quizzes.length} total created</div>
      </div>
      <div class="card">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent)"></span>Submissions</div>
        <div class="kpi-value">${submitted.length}</div>
        <div class="subtle">${attempts.length - submitted.length} in progress</div>
      </div>
      <div class="card">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--info)"></span>Avg Score</div>
        <div class="kpi-value">${submitted.length ? `${avgPct}%` : "—"}</div>
        <div class="subtle">Across attempts</div>
      </div>
      <div class="card">
        <div class="kpi-label"><span class="kpi-dot" style="background:${leftFlags > 0 ? "var(--danger)" : "var(--success)"}"></span>Left-App Flags</div>
        <div class="kpi-value">${leftFlags}</div>
        <div class="subtle">Auto-submitted</div>
      </div>
    </div>

    ${quizzes.length === 0 ? `
      <div class="card" style="text-align:center;padding:32px">
        <div style="font-weight:700;margin-bottom:6px">No lecture quizzes created yet</div>
        <div class="subtle" style="margin-bottom:14px">Assign a quick MCQ quiz with custom marks, deadline (e.g. 10:00 PM), timer, and auto-submit security.</div>
        <button class="btn btn-volt btn-sm" data-act="open-quiz-editor">Create First Quiz</button>
      </div>
    ` : quizzes.map((q) => {
      const qa = attempts.filter((a) => a.quizId === q.id);
      const qFlags = qa.filter((a) => a.leftAppDetected).length;
      const open = isQuizOpen(q);
      const badgeCls = open ? "badge-success" : (q.status === "CLOSED" ? "badge-danger" : "badge-warning");
      const badgeLbl = open ? "LIVE" : (q.status === "CLOSED" ? "CLOSED" : "EXPIRED");
      return `
        <div class="card col" style="margin-bottom:12px">
          <div class="row-between wrap">
            <div>
              <div style="font-weight:700;font-size:15px">${esc(q.title)}</div>
              <div class="subtle">${esc(q.subject)} • Class ${esc(q.grade)} ${esc(q.board)} ${q.branch === "ALL" ? "• All Branches" : `• ${esc(q.branch)}`}</div>
            </div>
            <span class="badge ${badgeCls}">${badgeLbl}</span>
          </div>
          <div class="row wrap" style="gap:8px;font-size:12px">
            <span class="badge badge-info">${esc(q.questionCount)} Qs • ${formatMarks(q.totalMarks)}m</span>
            <span class="badge badge-info">${svgIcon("timer", 13)} ${esc(q.durationMinutes)} min timer</span>
            <span class="badge badge-warning">Before ${esc(formatQuizDeadline(q.availableUntil))}</span>
          </div>
          <div class="row-between wrap">
            <div class="subtle" style="font-weight:600;color:${qFlags > 0 ? "var(--danger)" : "var(--accent)"}">
              ${qa.length} attempt${qa.length === 1 ? "" : "s"}${qFlags > 0 ? ` • ${qFlags} left app` : ""}
            </div>
            <div class="row wrap" style="gap:8px">
              <button class="btn btn-sm" data-act="open-quiz-results" data-id="${esc(q.id)}">Results</button>
              <button class="btn btn-outline btn-sm" data-act="toggle-quiz-status" data-id="${esc(q.id)}">${q.status === "ACTIVE" ? "Close" : "Reopen"}</button>
              <button class="btn btn-danger btn-sm" data-act="delete-quiz" data-id="${esc(q.id)}">Delete</button>
            </div>
          </div>
        </div>
      `;
    }).join("")}
  `;
}

export function renderStudentQuizzesScreen(state) {
  if (state.activeQuiz && state.activeQuizAttempt) {
    return renderStudentQuizRunner(state);
  }
  if (state.quizResultView) {
    return renderStudentQuizResult(state.quizResultView.quiz, state.quizResultView.attempt);
  }

  const attempts = state.quizAttempts || [];
  const attemptMap = Object.fromEntries(attempts.map((a) => [a.quizId, a]));
  const matching = (state.lectureQuizzes || [])
    .filter((q) => quizMatchesStudent(q, state.profile, state.student) || attemptMap[q.id])
    .sort((a, b) => Number(isQuizOpen(b)) - Number(isQuizOpen(a)) || quizDeadlineMillis(a) - quizDeadlineMillis(b));

  return `
    <div class="row-between wrap" style="margin-bottom:14px">
      <div class="row" style="gap:10px">
        <button class="btn btn-outline btn-sm" data-act="close-lecture-quizzes">${svgIcon("arrowLeft", 15)} Back</button>
        <div>
          <h2 style="margin:0;font-size:20px">Lecture Quizzes</h2>
          <div class="subtle">Timed checks • Switching tabs or apps auto-submits</div>
        </div>
      </div>
    </div>

    <div class="card" style="margin-bottom:14px;border-color:var(--accent)">
      <div class="row" style="gap:6px;font-weight:700;font-size:13px;color:var(--accent)">${svgIcon("shield", 16)} Anti-Cheat Protection Active</div>
      <div class="subtle">Leaving this tab, minimizing the browser, or switching apps during an active quiz immediately auto-submits your answers.</div>
    </div>

    ${matching.length === 0 ? `
      <div class="card" style="text-align:center;padding:32px">
        <div style="font-weight:700;margin-bottom:6px">No quizzes assigned right now</div>
        <div class="subtle">End-of-lecture quizzes posted by your teachers will appear here automatically.</div>
      </div>
    ` : matching.map((q) => {
      const att = attemptMap[q.id];
      const expired = isQuizDeadlinePassed(q);
      const canTake = q.status === "ACTIVE" && !expired && (!att || att.status !== "SUBMITTED");
      const meta = att?.status === "SUBMITTED" ? reasonMeta(att.submitReason) : null;
      return `
        <div class="card col" style="margin-bottom:12px">
          <div class="row-between wrap">
            <div>
              <div style="font-weight:700;font-size:15px">${esc(q.title)}</div>
              <div class="subtle">${esc(q.subject)} • By ${esc(q.authorName || "Faculty")}</div>
            </div>
            <span class="badge ${meta ? meta.cls : canTake ? "badge-success" : "badge-danger"}">
              ${meta ? meta.label : att?.status === "IN_PROGRESS" ? "Resume" : canTake ? "Open" : q.status === "CLOSED" ? "Closed" : "Expired"}
            </span>
          </div>
          <div class="row wrap" style="gap:8px;font-size:12px">
            <span class="badge badge-info">${esc(q.questionCount)} Qs • ${formatMarks(q.totalMarks)}m</span>
            <span class="badge badge-info">${svgIcon("timer", 13)} ${esc(q.durationMinutes)} min timer</span>
            <span class="badge badge-warning">Before ${esc(formatQuizDeadline(q.availableUntil))}</span>
          </div>
          ${att?.status === "SUBMITTED" ? `
            <div class="row-between wrap">
              <div style="font-weight:700">Score: ${formatMarks(att.score)} / ${formatMarks(att.maxMarks)} (${Math.round(Number(att.percentage) || 0)}%)</div>
              <button class="btn btn-outline btn-sm" data-act="view-quiz-result" data-id="${esc(q.id)}">View Result</button>
            </div>
          ` : canTake ? `
            <button class="btn btn-volt btn-sm" style="width:100%" data-act="confirm-start-quiz" data-id="${esc(q.id)}">
              ${att?.status === "IN_PROGRESS" ? "Resume Timed Quiz" : "Start Timed Quiz"}
            </button>
          ` : ""}
        </div>
      `;
    }).join("")}
  `;
}

function renderStudentQuizRunner(state) {
  const q = state.activeQuiz;
  const att = state.activeQuizAttempt;
  const questions = decodeQuizQuestions(q.questionsJson);
  const ans = state.activeQuizAnswers || {};
  const idx = Math.min(Math.max(0, state.activeQuizIndex || 0), Math.max(0, questions.length - 1));
  const cur = questions[idx];
  const answeredCount = Object.keys(ans).length;
  const qEnd = quizDeadlineMillis(q);
  const aEnd = tsMillis(att.deadlineAt);
  const effectiveEnd = qEnd && aEnd ? Math.min(qEnd, aEnd) : (aEnd || qEnd || Date.now() + 60000);
  const remSec = Math.max(0, Math.floor((effectiveEnd - Date.now()) / 1000));
  const labels = ["A", "B", "C", "D"];

  return `
    <div class="card col" style="border-color:var(--accent);margin-bottom:14px">
      <div class="row-between wrap">
        <div>
          <div style="font-weight:700;font-size:16px">${esc(q.title)}</div>
          <div class="subtle row" style="gap:5px">${svgIcon("shield", 13)} Leave-tab / app-switch auto-submit active</div>
        </div>
        <span class="badge ${remSec <= 60 ? "badge-danger" : "badge-warning"}" id="quiz-live-timer" style="font-size:14px;padding:6px 12px">
          ${svgIcon("timer", 14)} ${formatQuizCountdown(remSec)}
        </span>
      </div>
      <div class="subtle">Question ${idx + 1} of ${questions.length} • ${answeredCount}/${questions.length} answered</div>
    </div>

    ${cur ? `
      <div class="card col" style="margin-bottom:14px">
        <div class="row-between">
          <span class="mono-label" style="color:var(--accent)">${esc(q.subject)}</span>
          <span class="badge badge-info">${formatMarks(cur.marks)} mark${Number(cur.marks) === 1 ? "" : "s"}</span>
        </div>
        <div style="font-size:16px;font-weight:600;margin:6px 0 12px">${esc(cur.text)}</div>
        <div class="col" style="gap:8px">
          ${(cur.options || []).map((opt, oIdx) => {
            if (!String(opt || "").trim()) return "";
            const picked = Number(ans[cur.id]) === oIdx;
            return `
              <button type="button" class="btn ${picked ? "btn-volt" : "btn-outline"}"
                style="justify-content:flex-start;text-align:left;min-height:48px"
                data-act="pick-quiz-option" data-qid="${esc(cur.id)}" data-opt="${oIdx}">
                <strong>${labels[oIdx]}.</strong>&nbsp;${esc(opt)}
              </button>
            `;
          }).join("")}
        </div>
      </div>
    ` : ""}

    <div class="row-between wrap" style="gap:10px">
      <button class="btn btn-outline" ${idx === 0 ? "disabled" : ""} data-act="quiz-prev-q">${svgIcon("arrowLeft", 15)} Prev</button>
      ${idx < questions.length - 1
        ? `<button class="btn" data-act="quiz-next-q">Next ${svgIcon("arrowRight", 15)}</button>`
        : `<button class="btn btn-volt" data-act="quiz-manual-submit">Submit Quiz</button>`
      }
    </div>
    ${idx < questions.length - 1 ? `
      <button class="btn btn-outline btn-sm" style="width:100%;margin-top:10px" data-act="quiz-manual-submit">
        Finish & Submit (${answeredCount}/${questions.length} answered)
      </button>
    ` : ""}
  `;
}

function renderStudentQuizResult(quiz, att) {
  const questions = decodeQuizQuestions(quiz.questionsJson);
  const ans = decodeQuizAnswers(att.answersJson);
  const meta = reasonMeta(att.submitReason);
  const labels = ["A", "B", "C", "D"];
  return `
    <div class="row-between wrap" style="margin-bottom:14px">
      <button class="btn btn-outline btn-sm" data-act="close-quiz-result">${svgIcon("arrowLeft", 15)} Back to Quizzes</button>
    </div>
    <div class="card col" style="text-align:center;margin-bottom:14px">
      <div style="font-weight:700;font-size:17px">${esc(quiz.title)}</div>
      <div style="font-size:32px;font-weight:700;margin:6px 0">${formatMarks(att.score)} / ${formatMarks(att.maxMarks)}</div>
      <div><span class="badge ${meta.cls}">${Math.round(Number(att.percentage) || 0)}% • ${esc(att.gradeLabel)}</span></div>
      <div class="subtle" style="margin-top:6px;font-weight:600">${esc(meta.full)}</div>
    </div>
    <h3 class="section-heading">Answer Review</h3>
    ${questions.map((q, i) => {
      const picked = ans[q.id];
      const ok = picked !== undefined && Number(picked) === Number(q.correctIndex);
      return `
        <div class="card col" style="margin-bottom:10px">
          <div class="row-between">
            <strong>Q${i + 1} (${formatMarks(q.marks)}m)</strong>
            <span class="badge ${ok ? "badge-success" : "badge-danger"}">${ok ? "Correct" : "Incorrect"}</span>
          </div>
          <div>${esc(q.text)}</div>
          <div class="subtle">Your answer: ${picked !== undefined ? `${labels[picked]}. ${esc(q.options?.[picked] || "")}` : "Not answered"}</div>
          ${!ok ? `<div class="subtle" style="color:var(--accent);font-weight:600">Correct: ${labels[q.correctIndex]}. ${esc(q.options?.[q.correctIndex] || "")}</div>` : ""}
        </div>
      `;
    }).join("")}
  `;
}

export function renderQuizEditorModal(state) {
  const defaultDeadline = (() => {
    const d = new Date();
    d.setHours(22, 0, 0, 0);
    if (d.getTime() <= Date.now() + 30 * 60000) d.setDate(d.getDate() + 1);
    const pad = (n) => String(n).padStart(2, "0");
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
  })();
  const drafts = state.quizDraftQuestions?.length
    ? state.quizDraftQuestions
    : [{ id: "q1", text: "", marks: 1, options: ["", "", "", ""], correctIndex: 0 }];

  return `
    <div class="modal-backdrop" data-act="close-modal">
      <div class="modal-card modal-wide" onclick="event.stopPropagation()">
        <div class="modal-head">
          <h3>Create Lecture Quiz</h3>
          <button class="icon-btn" data-act="close-modal" aria-label="Close">${svgIcon("x", 18)}</button>
        </div>
        <form id="form-create-lecture-quiz" class="col" style="gap:10px">
          <label class="field"><span>Quiz Title *</span><input name="title" required placeholder="e.g., Quadratics Exit Check" /></label>
          <div class="grid-2">
            <label class="field"><span>Subject *</span><input name="subject" required value="Maths" /></label>
            <label class="field"><span>Timer (minutes) *</span><input name="durationMinutes" type="number" min="1" max="180" value="15" required /></label>
          </div>
          <div class="grid-2">
            <label class="field"><span>Board</span>
              <select class="select" name="board">${BOARDS.map((b) => `<option value="${b.id}">${esc(b.label)}</option>`).join("")}</select>
            </label>
            <label class="field"><span>Class</span>
              <select class="select" name="grade" id="quiz-grade">${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${g===10?"selected":""}>Class ${g}</option>`).join("")}</select>
            </label>
          </div>
          <label class="field"><span>Branch</span>
            <select class="select" name="branch">
              <option value="ALL">All Branches</option>
              ${Object.keys(BRANCHES).map((code) => `<option value="${code}">${esc(BRANCHES[code].shortLabel)}</option>`).join("")}
            </select>
          </label>
          <div class="stream-picker-box" id="quiz-stream-box" style="display:none">
            <span class="field-label" style="margin:0">Stream (Class 11–12)</span>
            <div class="stream-check-grid">
              <label class="stream-check-pill"><input type="checkbox" name="targetStreams" value="ALL" checked /> All Streams</label>
              ${SENIOR_STREAMS.map((s) => `<label class="stream-check-pill"><input type="checkbox" name="targetStreams" value="${s.id}" /> ${s.label}</label>`).join("")}
            </div>
          </div>
          <label class="field"><span>Availability Deadline (must complete before) *</span>
            <input name="availableUntil" type="datetime-local" value="${defaultDeadline}" required />
          </label>
          <label class="field"><span>Instructions</span>
            <textarea name="instructions" rows="2">Answer all questions before the timer ends. Switching tabs/apps auto-submits immediately.</textarea>
          </label>

          <div class="row-between">
            <strong>Questions (${drafts.length})</strong>
            <button type="button" class="btn btn-outline btn-sm" data-act="quiz-draft-add-q">+ Add Question</button>
          </div>
          <div id="quiz-draft-list" class="col" style="gap:10px">
            ${drafts.map((q, i) => `
              <div class="card col" style="padding:12px;gap:8px">
                <div class="row-between">
                  <strong>Question ${i + 1}</strong>
                  <div class="row" style="gap:6px">
                    <input type="number" step="0.5" min="0.5" max="100" value="${q.marks}" data-qfield="marks" data-qidx="${i}" style="width:74px" aria-label="Marks" />
                    ${drafts.length > 1 ? `<button type="button" class="btn btn-danger btn-sm" data-act="quiz-draft-rm-q" data-qidx="${i}" aria-label="Remove">${svgIcon("x", 14)}</button>` : ""}
                  </div>
                </div>
                <textarea rows="2" placeholder="Question prompt..." data-qfield="text" data-qidx="${i}" required>${esc(q.text)}</textarea>
                <div class="grid-2" style="gap:6px">
                  ${["A","B","C","D"].map((lbl, oIdx) => `
                    <div class="row" style="gap:6px">
                      <input type="radio" name="correct_${i}" ${Number(q.correctIndex)===oIdx?"checked":""} data-qfield="correct" data-qidx="${i}" data-oidx="${oIdx}" />
                      <input type="text" placeholder="Option ${lbl}" value="${esc(q.options?.[oIdx] || "")}" data-qfield="opt" data-qidx="${i}" data-oidx="${oIdx}" class="flex-1" />
                    </div>
                  `).join("")}
                </div>
              </div>
            `).join("")}
          </div>
          <div class="row-end" style="gap:8px;margin-top:8px">
            <button type="button" class="btn btn-outline" data-act="close-modal">Cancel</button>
            <button type="submit" class="btn btn-volt">Publish Quiz</button>
          </div>
        </form>
      </div>
    </div>
  `;
}

export function renderQuizResultsModal(state, quizId) {
  const quiz = (state.lectureQuizzes || []).find((q) => q.id === quizId);
  if (!quiz) return "";
  const list = (state.quizAttempts || []).filter((a) => a.quizId === quizId)
    .sort((a, b) => tsMillis(b.submittedAt || b.startedAt) - tsMillis(a.submittedAt || a.startedAt));
  return `
    <div class="modal-backdrop" data-act="close-modal">
      <div class="modal-card modal-wide" onclick="event.stopPropagation()">
        <div class="modal-head">
          <h3>${esc(quiz.title)} — Results</h3>
          <button class="icon-btn" data-act="close-modal" aria-label="Close">${svgIcon("x", 18)}</button>
        </div>
        ${list.length === 0 ? `<div class="subtle" style="padding:18px;text-align:center">No attempts yet.</div>` : list.map((a) => {
          const meta = reasonMeta(a.submitReason);
          return `
            <div class="card row-between wrap" style="margin-bottom:8px;padding:12px">
              <div>
                <div style="font-weight:700">${esc(a.studentName)} ${a.rollNumber ? `<span class="subtle">#${esc(a.rollNumber)}</span>` : ""}</div>
                <div class="subtle">
                  ${a.status === "SUBMITTED" ? `${formatMarks(a.score)}/${formatMarks(a.maxMarks)} (${Math.round(Number(a.percentage) || 0)}% • ${esc(a.gradeLabel)})` : "Currently in progress..."}
                </div>
              </div>
              <div class="row" style="gap:8px">
                <span class="badge ${meta.cls}">${meta.label}</span>
                <button class="btn btn-outline btn-sm" data-act="reset-quiz-attempt" data-id="${esc(a.id)}">Reset</button>
              </div>
            </div>
          `;
        }).join("")}
      </div>
    </div>
  `;
}
