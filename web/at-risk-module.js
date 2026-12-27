import { BRANCHES, esc, branchLabel, batchDisplayLabel, formatInr, attendancePercent } from "./data.js";
import { svgIcon } from "./icons.js";

export function evaluateAtRiskStudents(state, opts = {}) {
  const perfThreshold = Number(opts.perfThreshold) || Number(state.atRiskPerfThreshold) || 60;
  const attThreshold = Number(opts.attThreshold) || Number(state.atRiskAttThreshold) || 75;
  const includeFees = Boolean(state.isMainAdmin);
  const critPerf = Math.max(20, perfThreshold - 20);
  const critAtt = Math.max(35, attThreshold - 15);

  const students = state.students || [];
  const results = state.results || [];
  const submittedQuizzes = (state.quizAttempts || []).filter((a) => a.status === "SUBMITTED");

  return students.map((st) => {
    const stRes = results.filter((r) => r.studentId === st.id || (st.ownerUid && r.studentOwnerUid === st.ownerUid));
    const stQuiz = submittedQuizzes.filter((q) => q.studentId === st.id || (st.ownerUid && q.studentOwnerUid === st.ownerUid));
    const allPct = [
      ...stRes.map((r) => Number(r.maxMarks) > 0 ? (Number(r.marksObtained) / Number(r.maxMarks)) * 100 : Number(r.percentage) || 0),
      ...stQuiz.map((q) => Number(q.percentage) || 0)
    ];
    const avgScore = allPct.length ? Math.round(allPct.reduce((a, b) => a + b, 0) / allPct.length) : null;
    const leftAppFlags = stQuiz.filter((q) => q.leftAppDetected).length;
    const hasAtt = Number(st.attendanceTotal) > 0;
    const attPct = hasAtt ? attendancePercent(st) : null;

    const lowPerf = avgScore !== null && avgScore < perfThreshold;
    const isCritPerf = avgScore !== null && avgScore < critPerf;
    const lowAtt = attPct !== null && attPct < attThreshold;
    const isCritAtt = attPct !== null && attPct < critAtt;

    const pendingFee = includeFees ? Math.max(0, (Number(st.totalAnnualFee) || 0) - (Number(st.paidFee) || 0)) : 0;
    const hasPendingFee = includeFees && pendingFee > 0;
    const isOverdueFee = hasPendingFee && (st.feeStatus === "PENDING" || (Number(st.paidFee) || 0) === 0);

    const reasons = [];
    let score = 0;
    if (isCritPerf) { score += 45; reasons.push(`Critical score: ${avgScore}% avg (${allPct.length} evals)`); }
    else if (lowPerf) { score += 25; reasons.push(`Low performance: ${avgScore}% avg (${allPct.length} evals)`); }

    if (isCritAtt) { score += 40; reasons.push(`Critical attendance: ${attPct}% (${st.attendancePresent}/${st.attendanceTotal})`); }
    else if (lowAtt) { score += 25; reasons.push(`Low attendance: ${attPct}% (${st.attendancePresent}/${st.attendanceTotal})`); }

    if (isOverdueFee) { score += 35; reasons.push(`Fee unpaid/overdue: ${formatInr(pendingFee)}`); }
    else if (hasPendingFee) { score += 20; reasons.push(`Pending fee balance: ${formatInr(pendingFee)}`); }

    if (leftAppFlags > 0) {
      score += Math.min(20, leftAppFlags * 10);
      reasons.push(`${leftAppFlags} quiz${leftAppFlags === 1 ? "" : "zes"} auto-submitted (left app)`);
    }

    const finalScore = Math.min(100, score);
    const flagCount = [lowPerf, lowAtt, hasPendingFee].filter(Boolean).length;
    const level = (isCritPerf || isCritAtt || isOverdueFee || flagCount >= 2 || finalScore >= 60)
      ? "CRITICAL"
      : (flagCount === 1 || leftAppFlags > 0 || finalScore >= 20)
        ? "WATCH"
        : "HEALTHY";

    return {
      student: st, level, riskScore: finalScore, avgScore, attPct, pendingFee,
      lowPerf, isCritPerf, lowAtt, isCritAtt, hasPendingFee, isOverdueFee,
      leftAppFlags, reasons, isAtRisk: level !== "HEALTHY"
    };
  }).sort((a, b) => {
    const rank = { CRITICAL: 0, WATCH: 1, HEALTHY: 2 };
    return (rank[a.level] - rank[b.level]) || (b.riskScore - a.riskScore) || String(a.student.fullName).localeCompare(String(b.student.fullName));
  });
}

export function renderAtRiskScreen(state) {
  const isMainAdmin = Boolean(state.isMainAdmin);
  const perfT = Number(state.atRiskPerfThreshold) || 60;
  const attT = Number(state.atRiskAttThreshold) || 75;
  const filter = state.atRiskFilter || "AT_RISK";
  const branch = state.atRiskBranch || "ALL";
  const q = String(state.atRiskSearch || "").trim().toLowerCase();

  const all = evaluateAtRiskStudents(state, { perfThreshold: perfT, attThreshold: attT });
  const scoped = all.filter((x) => {
    if (branch !== "ALL" && x.student.branch !== branch) return false;
    if (q) {
      const hay = `${x.student.fullName || ""} ${x.student.rollNumber || ""} ${x.student.parentName || ""}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  const critCount = scoped.filter((x) => x.level === "CRITICAL").length;
  const watchCount = scoped.filter((x) => x.level === "WATCH").length;
  const healthyCount = scoped.filter((x) => x.level === "HEALTHY").length;
  const lowPerfCount = scoped.filter((x) => x.lowPerf).length;
  const lowAttCount = scoped.filter((x) => x.lowAtt).length;
  const feeCount = scoped.filter((x) => x.hasPendingFee).length;
  const totalDues = scoped.reduce((s, x) => s + x.pendingFee, 0);

  const list = scoped.filter((x) => {
    if (filter === "AT_RISK") return x.isAtRisk;
    if (filter === "CRITICAL") return x.level === "CRITICAL";
    if (filter === "WATCH") return x.level === "WATCH";
    if (filter === "LOW_PERF") return x.lowPerf;
    if (filter === "LOW_ATT") return x.lowAtt;
    if (filter === "FEES") return x.hasPendingFee;
    if (filter === "HEALTHY") return x.level === "HEALTHY";
    return true;
  });

  const filters = [
    ["AT_RISK", `At-Risk (${critCount + watchCount})`],
    ["CRITICAL", `Critical (${critCount})`],
    ["WATCH", `Watch (${watchCount})`],
    ["LOW_PERF", `Low Score (${lowPerfCount})`],
    ["LOW_ATT", `Low Attend (${lowAttCount})`],
    ...(isMainAdmin ? [["FEES", `Pending Fees (${feeCount})`]] : []),
    ["HEALTHY", `On Track (${healthyCount})`],
    ["ALL", `All (${scoped.length})`]
  ];

  return `
    <div class="row-between wrap" style="margin-bottom:14px">
      <div class="row" style="gap:10px">
        <button class="btn btn-outline btn-sm" data-act="close-at-risk">${svgIcon("arrowLeft", 15)} Back</button>
        <div>
          <h2 style="margin:0;font-size:20px">At-Risk Students</h2>
          <div class="subtle">${critCount + watchCount} flagged out of ${scoped.length} students</div>
        </div>
      </div>
      <div class="row wrap" style="gap:6px">
        <select id="at-risk-branch-sel" style="width:auto">
          <option value="ALL" ${branch==="ALL"?"selected":""}>All Branches</option>
          ${Object.keys(BRANCHES).map((code) => `<option value="${code}" ${branch===code?"selected":""}>${esc(branchLabel(code))}</option>`).join("")}
        </select>
        <select id="at-risk-perf-sel" style="width:auto" title="Performance threshold">
          ${[50,60,70].map((v) => `<option value="${v}" ${perfT===v?"selected":""}>Score &lt; ${v}%</option>`).join("")}
        </select>
        <select id="at-risk-att-sel" style="width:auto" title="Attendance threshold">
          ${[65,75,80].map((v) => `<option value="${v}" ${attT===v?"selected":""}>Attend &lt; ${v}%</option>`).join("")}
        </select>
      </div>
    </div>

    <div class="kpi-grid-4" style="margin-bottom:14px">
      <div class="card clickable" data-act="at-risk-filter" data-val="CRITICAL">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--danger)"></span>Critical</div>
        <div class="kpi-value">${critCount}</div>
        <div class="subtle">Urgent follow-up</div>
      </div>
      <div class="card clickable" data-act="at-risk-filter" data-val="WATCH">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--warning)"></span>Watchlist</div>
        <div class="kpi-value">${watchCount}</div>
        <div class="subtle">1 warning flag</div>
      </div>
      <div class="card clickable" data-act="at-risk-filter" data-val="HEALTHY">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--success)"></span>On Track</div>
        <div class="kpi-value">${healthyCount}</div>
        <div class="subtle">Meeting targets</div>
      </div>
      ${isMainAdmin ? `
        <div class="card clickable" data-act="at-risk-filter" data-val="FEES">
          <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent)"></span>Flagged Dues</div>
          <div class="kpi-value">${esc(formatInr(totalDues))}</div>
          <div class="subtle">${feeCount} student(s)</div>
        </div>
      ` : `
        <div class="card clickable" data-act="at-risk-filter" data-val="LOW_PERF">
          <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent)"></span>Low Score</div>
          <div class="kpi-value">${lowPerfCount}</div>
          <div class="subtle">Below ${perfT}% avg</div>
        </div>
      `}
    </div>

    <input id="at-risk-search-input" type="search" placeholder="Search student, roll #, or parent…" value="${esc(state.atRiskSearch || "")}" style="margin-bottom:10px" />

    <div class="row wrap" style="gap:6px;margin-bottom:14px">
      ${filters.map(([key, lbl]) => `
        <button class="btn btn-sm ${filter === key ? "btn-volt" : "btn-outline"}" data-act="at-risk-filter" data-val="${key}">${esc(lbl)}</button>
      `).join("")}
    </div>

    ${list.length === 0 ? `
      <div class="card" style="text-align:center;padding:28px">
        <div style="font-weight:700;margin-bottom:4px">No students in this filter</div>
        <div class="subtle">Try switching status indicators or adjusting score/attendance thresholds.</div>
      </div>
    ` : list.map((a) => {
      const st = a.student;
      const badgeCls = a.level === "CRITICAL" ? "badge-danger" : a.level === "WATCH" ? "badge-warning" : "badge-success";
      const phone = st.parentPhone || st.studentPhone || "";
      return `
        <div class="card col" style="margin-bottom:10px">
          <div class="row-between wrap">
            <div>
              <div style="font-weight:700;font-size:15px">${esc(st.fullName)}</div>
              <div class="subtle">${st.rollNumber ? `#${esc(st.rollNumber)} • ` : ""}${esc(batchDisplayLabel(st.board, st.grade, st.stream, st.branch))}</div>
            </div>
            <span class="badge ${badgeCls}">${a.level} • ${a.riskScore}</span>
          </div>
          <div class="row wrap" style="gap:6px">
            <span class="badge ${a.isCritPerf ? "badge-danger" : a.lowPerf ? "badge-warning" : "badge-info"}">${a.avgScore !== null ? `Score ${a.avgScore}%` : "No Scores"}</span>
            <span class="badge ${a.isCritAtt ? "badge-danger" : a.lowAtt ? "badge-warning" : "badge-info"}">${a.attPct !== null ? `Attend ${a.attPct}%` : "No Attend"}</span>
            ${isMainAdmin ? `<span class="badge ${a.isOverdueFee ? "badge-danger" : a.hasPendingFee ? "badge-warning" : "badge-success"}">${a.hasPendingFee ? `Due ${esc(formatInr(a.pendingFee))}` : "Fees Clear"}</span>` : ""}
            ${a.leftAppFlags > 0 ? `<span class="badge badge-danger">${a.leftAppFlags} Left App</span>` : ""}
          </div>
          ${a.reasons.length ? `<div class="subtle" style="line-height:1.5">${a.reasons.map((r) => `• ${esc(r)}`).join("<br/>")}</div>` : ""}
          <div class="row wrap" style="gap:8px">
            ${phone ? `<a class="btn btn-outline btn-sm" href="tel:${esc(phone)}">${svgIcon("phone", 14)} ${st.parentPhone ? "Call Parent" : "Call"}</a>` : ""}
            ${isMainAdmin ? `<button class="btn btn-sm" data-act="open-student-detail" data-id="${esc(st.id)}">View Profile</button>` : ""}
          </div>
        </div>
      `;
    }).join("")}
  `;
}
