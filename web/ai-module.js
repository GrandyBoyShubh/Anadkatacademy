// AI Features Module for MIT Sir's Anadkat Academy Web PWA
// Calls authenticated Firebase Cloud Functions (aiCheckPaper & aiAskDoubt) with zero client API keys.
import { esc, batchDisplayLabel, formatDisplayDate, todayIso } from "./data.js";
import { svgIcon } from "./icons.js";

export const AI_CHECKER_HEADER = "Mit Sir's paper checking by AI";
export const AI_CHECKER_DISCLAIMER =
  "AI can make mistakes. You can always cross check your sheet with subject teacher and/or at reception if you have any query in checking by AI bot.";

export const AI_BOARDS = ["CBSE", "ICSE/ISC", "GSEB", "IB"];

export const AI_SUBJECTS = [
  "Mathematics",
  "Physics",
  "Chemistry",
  "Biology",
  "Science",
  "English",
  "Social Science",
  "Accountancy",
  "Economics",
  "Business Studies",
  "Computer Science",
  "General"
];

function fmtMarks(val) {
  const n = Math.round((Number(val) || 0) * 2) / 2;
  return n % 1 === 0 ? String(n) : n.toFixed(1);
}

function qDisplayLabel(q, idx) {
  const sec = String(q.section || "").trim();
  const qNo = String(q.qNo || `Q${idx + 1}`).trim();
  const sub = String(q.subPart || "").trim();
  const parts = [];
  if (sec) parts.push(sec);
  if (sub && !qNo.toLowerCase().includes(sub.toLowerCase())) parts.push(`${qNo} ${sub}`);
  else parts.push(qNo);
  return parts.join(" • ");
}

function fileToBase64Raw(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = String(reader.result || "");
      const idx = result.indexOf(",");
      resolve(idx >= 0 ? result.slice(idx + 1) : result);
    };
    reader.onerror = () => reject(new Error(`Could not read ${file.name}`));
    reader.readAsDataURL(file);
  });
}

function compressImageToBase64(file, maxEdge = 1536, quality = 0.84) {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      try {
        const w = img.naturalWidth || img.width;
        const h = img.naturalHeight || img.height;
        const scale = Math.min(1, maxEdge / Math.max(w, h, 1));
        const cw = Math.max(1, Math.round(w * scale));
        const ch = Math.max(1, Math.round(h * scale));
        const canvas = document.createElement("canvas");
        canvas.width = cw;
        canvas.height = ch;
        const ctx = canvas.getContext("2d");
        ctx.fillStyle = "#FFFFFF";
        ctx.fillRect(0, 0, cw, ch);
        ctx.drawImage(img, 0, 0, cw, ch);
        const dataUrl = canvas.toDataURL("image/jpeg", quality);
        const idx = dataUrl.indexOf(",");
        resolve({
          dataBase64: idx >= 0 ? dataUrl.slice(idx + 1) : dataUrl,
          mimeType: "image/jpeg",
          previewDataUrl: dataUrl
        });
      } catch (err) {
        reject(err);
      } finally {
        URL.revokeObjectURL(url);
      }
    };
    img.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error(`Could not decode image ${file.name}`));
    };
    img.src = url;
  });
}

export async function readSingleFileForAi(file, role = "ANSWER_SHEET") {
  const mime = String(file.type || "").toLowerCase();
  const isPdf = mime === "application/pdf" || file.name.toLowerCase().endsWith(".pdf");
  if (isPdf) {
    if (file.size > 10 * 1024 * 1024) {
      throw new Error(`${file.name} is over 10 MB. Please upload a smaller PDF.`);
    }
    const dataBase64 = await fileToBase64Raw(file);
    return {
      fileName: file.name,
      mimeType: "application/pdf",
      dataBase64,
      role,
      previewDataUrl: null
    };
  }
  const compressed = await compressImageToBase64(file);
  return {
    fileName: file.name,
    mimeType: compressed.mimeType,
    dataBase64: compressed.dataBase64,
    role,
    previewDataUrl: compressed.previewDataUrl
  };
}

export async function readFilesAsAiPayload(questionFiles, answerFiles) {
  const out = [];
  for (const f of questionFiles.slice(0, 3)) {
    out.push(await readSingleFileForAi(f, "QUESTION_PAPER"));
  }
  for (const f of answerFiles.slice(0, 6)) {
    out.push(await readSingleFileForAi(f, "ANSWER_SHEET"));
  }
  const totalLen = out.reduce((acc, f) => acc + f.dataBase64.length, 0);
  if (totalLen > 18 * 1024 * 1024) {
    throw new Error("Combined files exceed 18 MB limit. Please upload fewer or smaller scans.");
  }
  return out;
}

function wrapCanvasText(ctx, text, maxWidth) {
  const words = String(text || "").split(/\s+/).filter(Boolean);
  if (words.length === 0) return [];
  const lines = [];
  let current = words[0];
  for (let i = 1; i < words.length; i += 1) {
    const test = `${current} ${words[i]}`;
    if (ctx.measureText(test).width <= maxWidth) {
      current = test;
    } else {
      lines.push(current);
      current = words[i];
    }
  }
  lines.push(current);
  return lines;
}

function loadImage(src) {
  return new Promise((resolve, reject) => {
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = reject;
    img.src = src;
  });
}

export async function generateRedInkAnnotatedSheets(report, answerPreviewItems, meta = {}) {
  const imageItems = (answerPreviewItems || []).filter((it) => it && it.previewDataUrl);
  if (!imageItems.length || !report) return [];
  const red = "#C62828";
  const dark = "#0C3540";
  const mistakes = (report.questions || [])
    .flatMap((q, idx) => {
      const label = qDisplayLabel(q, idx);
      if (Array.isArray(q.redInkMistakes) && q.redInkMistakes.length > 0) {
        return q.redInkMistakes.map((m) => `X ${label}: ${m}`);
      }
      if (q.status !== "CORRECT" && (q.deductionReason || q.marksCut > 0)) {
        return `X ${label} (-${fmtMarks(q.marksCut)}): ${q.deductionReason || q.feedback || q.status}`;
      }
      return [];
    })
    .slice(0, 6);

  const results = [];
  for (let i = 0; i < imageItems.length; i += 1) {
    const item = imageItems[i];
    try {
      const img = await loadImage(item.previewDataUrl);
      const W = 900;
      const pad = 28;
      const headerH = 112;
      const contentW = W - pad * 2;
      const scale = contentW / Math.max(img.naturalWidth || img.width || 1, 1);
      const drawH = Math.min(1050, Math.round((img.naturalHeight || img.height || 600) * scale));
      const footerH = Math.max(76, 48 + Math.max(1, mistakes.length) * 22);
      const H = headerH + drawH + footerH + pad * 2;

      const canvas = document.createElement("canvas");
      canvas.width = W;
      canvas.height = H;
      const ctx = canvas.getContext("2d");

      ctx.fillStyle = "#FFFFFF";
      ctx.fillRect(0, 0, W, H);

      // Top dark banner
      ctx.fillStyle = dark;
      ctx.fillRect(pad, pad, contentW, 88);

      ctx.fillStyle = "#FFFFFF";
      ctx.font = "bold 24px sans-serif";
      ctx.fillText(AI_CHECKER_HEADER, pad + 18, pad + 34);

      ctx.fillStyle = "#DCECEE";
      ctx.font = "italic 11.5px sans-serif";
      const discLines = wrapCanvasText(ctx, AI_CHECKER_DISCLAIMER, contentW - 140);
      discLines.slice(0, 2).forEach((ln, li) => {
        ctx.fillText(ln, pad + 18, pad + 56 + li * 15);
      });

      // Red score stamp circle
      const cx = pad + contentW - 58;
      const cy = pad + 44;
      ctx.fillStyle = "#FFFFFF";
      ctx.beginPath();
      ctx.arc(cx, cy, 34, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = red;
      ctx.lineWidth = 3.5;
      ctx.stroke();

      ctx.fillStyle = red;
      ctx.textAlign = "center";
      ctx.font = "bold 18px sans-serif";
      ctx.fillText(fmtMarks(report.totalObtained), cx, cy - 3);
      ctx.beginPath();
      ctx.moveTo(cx - 20, cy + 3);
      ctx.lineTo(cx + 20, cy + 3);
      ctx.lineWidth = 1.5;
      ctx.stroke();
      ctx.font = "12px sans-serif";
      ctx.fillText(`/ ${fmtMarks(report.totalMax)}`, cx, cy + 19);
      ctx.textAlign = "left";

      // Subtitle bar
      ctx.fillStyle = "#37474F";
      ctx.font = "bold 13px sans-serif";
      const subText = `${meta.testTitle || "Class Test"} • ${meta.subject || "General"} • Board: ${report.boardUsed || meta.board || "CBSE"} • Page ${i + 1}${meta.isStudent ? " • Self-Check (No official mark change)" : ""}`;
      ctx.fillText(subText.slice(0, 95), pad, pad + 106);

      // Answer sheet photo
      const imgY = pad + headerH;
      ctx.drawImage(img, pad, imgY, contentW, drawH);
      ctx.strokeStyle = red;
      ctx.lineWidth = 2.5;
      ctx.strokeRect(pad, imgY, contentW, drawH);

      // Red-ink corner stamp on photo
      ctx.fillStyle = "rgba(255, 240, 240, 0.92)";
      ctx.fillRect(pad + contentW - 210, imgY + 14, 196, 52);
      ctx.strokeStyle = red;
      ctx.lineWidth = 2;
      ctx.strokeRect(pad + contentW - 210, imgY + 14, 196, 52);
      ctx.fillStyle = red;
      ctx.font = "bold 14px sans-serif";
      ctx.fillText(`CHECKED: ${fmtMarks(report.totalObtained)} / ${fmtMarks(report.totalMax)}`, pad + contentW - 198, imgY + 36);
      const reviewCount = (report.questions || []).filter((q) => q.status !== "CORRECT").length;
      ctx.font = "12px sans-serif";
      ctx.fillText(`${reviewCount} item(s) flagged in red`, pad + contentW - 198, imgY + 55);

      // Red-ink footer box
      const footY = imgY + drawH + 14;
      ctx.fillStyle = "#FFF0F0";
      ctx.fillRect(pad, footY, contentW, footerH);
      ctx.strokeStyle = red;
      ctx.lineWidth = 1.5;
      ctx.strokeRect(pad, footY, contentW, footerH);
      ctx.fillStyle = red;
      ctx.font = "bold 13px sans-serif";
      ctx.fillText("Red-Ink Mistake Highlights:", pad + 12, footY + 22);
      ctx.font = "12px sans-serif";
      if (mistakes.length === 0) {
        ctx.fillText("Great work! No major red-ink errors flagged. See full report below.", pad + 12, footY + 44);
      } else {
        mistakes.forEach((m, mi) => {
          ctx.fillText(m.slice(0, 108), pad + 12, footY + 44 + mi * 20);
        });
      }

      results.push({
        fileName: `red_ink_page_${i + 1}.png`,
        dataUrl: canvas.toDataURL("image/png")
      });
    } catch {
      // Skip non-decodable image cleanly
    }
  }
  return results;
}

export function printAiCheckedReportHtml(report, meta = {}, annotatedSheets = []) {
  if (!report) return;
  const pct = report.totalMax > 0 ? Math.round((report.totalObtained / report.totalMax) * 100) : 0;
  const rowsHtml = (report.questions || []).map((q, idx) => {
    const label = qDisplayLabel(q, idx);
    const isOk = q.status === "CORRECT";
    const statusColor = isOk ? "#1B5E20" : q.status === "PARTIAL" ? "#B45309" : "#C62828";
    const mistakesHtml = (q.redInkMistakes || []).length
      ? `<div class="red-box"><strong>Red-Ink Mistakes:</strong><ul>${q.redInkMistakes.map((m) => `<li>${esc(m)}</li>`).join("")}</ul></div>`
      : "";
    const cutHtml = q.marksCut > 0 || q.deductionReason
      ? `<div class="cut-line">Marks cut: <strong>−${esc(fmtMarks(q.marksCut))}</strong>${q.deductionReason ? ` — ${esc(q.deductionReason)}` : ""}</div>`
      : "";
    const modelHtml = q.modelAnswer
      ? `<div class="model-box"><strong>Model Answer (How to Write):</strong><div style="white-space:pre-line;margin-top:4px">${esc(q.modelAnswer)}</div></div>`
      : "";
    const practiceHtml = (q.practiceQuestions || []).length
      ? `<div class="practice-box"><strong>3 Practice Questions (with Final Answers):</strong><ol>${q.practiceQuestions.map((pq) => `<li>${esc(pq.question)} ${pq.finalAnswer ? `<span class="ans">[Ans: ${esc(pq.finalAnswer)}]</span>` : ""}</li>`).join("")}</ol></div>`
      : "";
    return `
      <div class="q-card">
        <div class="q-head">
          <div><strong>${esc(label)}</strong> <span class="badge" style="color:${statusColor};border-color:${statusColor}">${esc(q.status)}</span></div>
          <div style="color:${statusColor};font-weight:700">${esc(fmtMarks(q.marksAwarded))} / ${esc(fmtMarks(q.maxMarks))}</div>
        </div>
        ${q.questionSnippet ? `<div class="q-snip">${esc(q.questionSnippet)}</div>` : ""}
        ${q.studentAnswerSummary ? `<div class="q-stu"><strong>Student wrote:</strong> ${esc(q.studentAnswerSummary)}</div>` : ""}
        ${cutHtml}
        ${mistakesHtml}
        ${modelHtml}
        ${practiceHtml}
      </div>`;
  }).join("");

  const sheetsHtml = (annotatedSheets || []).map((s, i) => `
    <div class="sheet-page">
      <div class="sheet-cap">Red-Ink Annotated Answer Sheet — Page ${i + 1}</div>
      <img src="${s.dataUrl}" alt="Red-ink annotated page ${i + 1}" />
    </div>`).join("");

  const html = `<!DOCTYPE html>
<html><head><meta charset="utf-8"><title>${esc(AI_CHECKER_HEADER)}</title>
<style>
  body { font-family: system-ui, -apple-system, sans-serif; margin: 24px; color: #0C3540; line-height: 1.45; }
  .banner { background: #0C3540; color: #fff; padding: 18px 20px; border-radius: 10px; display:flex; justify-content:space-between; align-items:center; gap:16px; }
  .banner h1 { margin: 0; font-size: 21px; }
  .disc { font-size: 11px; color: #dcecee; margin-top: 4px; font-style: italic; }
  .stamp { background: #fff; color: #C62828; border: 3px solid #C62828; border-radius: 999px; width: 76px; height: 76px; display:flex; flex-direction:column; align-items:center; justify-content:center; font-weight:800; flex-shrink:0; }
  .stamp .m { font-size: 18px; line-height: 1.05; border-bottom: 1.5px solid #C62828; padding: 0 8px 2px; }
  .stamp .t { font-size: 11px; padding-top: 2px; }
  .meta { margin: 12px 0; font-size: 13px; color: #37474F; display:flex; flex-wrap:wrap; gap:14px; }
  .self-note { background: #E3F2FD; color: #0D47A1; padding: 8px 12px; border-radius: 6px; font-size: 12px; font-weight:600; margin-bottom:12px; }
  .q-card { border: 1px solid #cbd5e1; border-radius: 8px; padding: 12px 14px; margin-bottom: 12px; page-break-inside: avoid; }
  .q-head { display:flex; justify-content:space-between; align-items:center; gap:8px; margin-bottom:6px; font-size: 14px; }
  .badge { border:1px solid; border-radius:999px; padding:1px 8px; font-size:10px; font-weight:700; margin-left:6px; }
  .q-snip { font-size: 12.5px; color: #475569; margin-bottom:4px; }
  .q-stu { font-size: 12.5px; margin-bottom:4px; }
  .cut-line { color:#C62828; font-size:12.5px; margin:4px 0; }
  .red-box { background:#FFF0F0; border-left:3px solid #C62828; color:#B71C1C; padding:6px 10px; border-radius:4px; font-size:12px; margin:6px 0; }
  .red-box ul { margin:4px 0 0 18px; padding:0; }
  .model-box { background:#EEF8F0; border-left:3px solid #1B5E20; color:#1B5E20; padding:6px 10px; border-radius:4px; font-size:12px; margin:6px 0; }
  .practice-box { background:#F4F7FA; border-left:3px solid #0C3540; padding:6px 10px; border-radius:4px; font-size:12px; margin:6px 0; }
  .practice-box ol { margin:4px 0 0 18px; padding:0; }
  .ans { color:#1B5E20; font-weight:700; }
  .sheet-page { page-break-before: always; text-align:center; }
  .sheet-cap { font-weight:700; color:#C62828; margin-bottom:8px; font-size:13px; }
  .sheet-page img { max-width: 100%; border: 1.5px solid #C62828; border-radius: 6px; }
  @media print { body { margin: 12px; } }
</style></head><body>
  <div class="banner">
    <div>
      <h1>${esc(AI_CHECKER_HEADER)}</h1>
      <div class="disc">${esc(AI_CHECKER_DISCLAIMER)}</div>
    </div>
    <div class="stamp"><div class="m">${esc(fmtMarks(report.totalObtained))}</div><div class="t">/ ${esc(fmtMarks(report.totalMax))}</div></div>
  </div>
  <div class="meta">
    <span><strong>Test:</strong> ${esc(meta.testTitle || "Class Test")}</span>
    <span><strong>Subject:</strong> ${esc(meta.subject || "General")}</span>
    <span><strong>Board:</strong> ${esc(report.boardUsed || meta.board || "CBSE")}</span>
    <span><strong>Grade:</strong> ${esc(report.overallGrade)} (${pct}%)</span>
    <span><strong>Date:</strong> ${esc(formatDisplayDate(todayIso()))}</span>
    ${meta.studentName || report.detectedStudentName ? `<span><strong>Student:</strong> ${esc(meta.studentName || report.detectedStudentName)}</span>` : ""}
  </div>
  ${meta.isStudent ? `<div class="self-note">Practice Self-Check Report • Does NOT change official marks.</div>` : ""}
  <p style="font-size:13px"><strong>Overall Summary:</strong> ${esc(report.overallSummary || "")}</p>
  ${rowsHtml}
  ${sheetsHtml}
  <p style="font-size:11px;color:#64748b;font-style:italic;margin-top:16px">${esc(AI_CHECKER_DISCLAIMER)}</p>
</body></html>`;

  const w = window.open("", "_blank");
  if (!w) {
    alert("Allow pop-ups to print or save the PDF report.");
    return;
  }
  w.document.open();
  w.document.write(html);
  w.document.close();
  setTimeout(() => { try { w.focus(); w.print(); } catch {} }, 350);
}

export function renderAiCheckerView(state, { isStudent = false } = {}) {
  const report = state.aiCheckerReport;
  const meta = state.aiCheckerMeta || {};
  const annotatedUrls = state.aiAnnotatedUrls || [];
  const students = state.students || [];
  const profile = state.profile || {};
  const defaultBoard = (() => {
    const raw = String(state.aiCheckerBoard || profile.board || "CBSE").toUpperCase();
    if (raw.includes("ICSE") || raw.includes("ISC")) return "ICSE/ISC";
    if (raw.includes("GSEB")) return "GSEB";
    if (raw.includes("IB")) return "IB";
    return "CBSE";
  })();
  const defaultSubject = state.aiCheckerSubject || (profile.subjects ? String(profile.subjects).split(",")[0].trim() : "Mathematics");
  const busy = Boolean(state.aiCheckerBusy);
  const errMsg = state.aiCheckerError || "";

  const headerBanner = `
    <div class="hero-card">
      <div class="hero-top-row">
        <span class="hero-eyebrow"><span class="hero-dot"></span>${isStudent ? "Practice Self-Check • Does NOT change marks" : "AI Evaluation Studio • Gemini Vision"}</span>
      </div>
      <div class="hero-title">${esc(AI_CHECKER_HEADER)}</div>
      <div class="hero-subtitle" style="font-size:12px;font-style:italic;opacity:0.9">${esc(AI_CHECKER_DISCLAIMER)}</div>
    </div>
    ${isStudent ? `
      <div class="notice info" style="display:flex;align-items:center;gap:8px">
        ${svgIcon("shield", 18)}
        <span><strong>Practice Self-Check:</strong> You can check any paper and receive a full red-ink report, model answers, and 3 practice questions with final answers. This does <strong>NOT</strong> change official marks.</span>
      </div>` : ""}`;

  if (!report) {
    return `
      ${headerBanner}
      <form class="card col-lg" id="form-ai-check-paper">
        <div class="row-between wrap">
          <strong style="font-family:var(--font-display);font-size:17px">Paper & Board Setup</strong>
          <span class="pill pill-info">${esc(isStudent ? "Read-Only Self-Check" : "Teacher Grading")}</span>
        </div>
        <div class="grid-2">
          <div class="col" style="gap:4px">
            <label class="mono-label muted">TEST TITLE</label>
            <input class="input" name="testTitle" maxlength="120" value="${esc(state.aiCheckerTestTitle || (isStudent ? "Practice Self-Check" : "Class Test"))}" required />
          </div>
          <div class="col" style="gap:4px">
            <label class="mono-label muted">MAX MARKS</label>
            <input class="input" type="number" step="0.5" min="1" name="maxMarks" value="${esc(state.aiCheckerMaxMarks || "25")}" required />
          </div>
        </div>
        <div class="grid-3">
          <div class="col" style="gap:4px">
            <label class="mono-label muted">SUBJECT</label>
            <select class="select" name="subject">
              ${AI_SUBJECTS.map((s) => `<option value="${esc(s)}" ${defaultSubject === s ? "selected" : ""}>${esc(s)}</option>`).join("")}
            </select>
          </div>
          <div class="col" style="gap:4px">
            <label class="mono-label muted">STUDENT'S BOARD</label>
            <select class="select" name="board">
              ${AI_BOARDS.map((b) => `<option value="${esc(b)}" ${defaultBoard === b ? "selected" : ""}>${esc(b)}</option>`).join("")}
            </select>
          </div>
          <div class="col" style="gap:4px">
            <label class="mono-label muted">STRICTNESS</label>
            <select class="select" name="strictness">
              <option value="LENIENT" ${state.aiCheckerStrictness === "LENIENT" ? "selected" : ""}>Lenient (Step-friendly)</option>
              <option value="STANDARD" ${!state.aiCheckerStrictness || state.aiCheckerStrictness === "STANDARD" ? "selected" : ""}>Standard Board</option>
              <option value="STRICT_BOARD" ${state.aiCheckerStrictness === "STRICT_BOARD" ? "selected" : ""}>Strict Board</option>
            </select>
          </div>
        </div>
        ${!isStudent ? `
          <div class="col" style="gap:4px">
            <label class="mono-label muted">LINK STUDENT (OPTIONAL — FOR SAVING MARKS)</label>
            <select class="select" name="studentId">
              <option value="">— Pick student later or after checking —</option>
              ${students.map((s) => `<option value="${esc(s.id)}" ${state.aiCheckerStudentId === s.id ? "selected" : ""}>${esc(s.fullName)} • ${esc(batchDisplayLabel(s.board, s.grade, s.stream, s.branch))}</option>`).join("")}
            </select>
          </div>` : ""}

        <div class="card col" style="background:rgba(12,53,64,0.04);border-style:dashed">
          <div class="row-between wrap">
            <strong class="row" style="gap:6px">${svgIcon("fileText", 16)} 1. Question Paper (First PDF / Photo)</strong>
            <span class="subtle">Up to 3 files</span>
          </div>
          <span class="subtle">Attach the Question Paper FIRST so AI labels every Section, Question No., and Sub-part accurately.</span>
          <input class="input" type="file" name="questionFiles" accept="application/pdf,image/*" multiple />
          <textarea class="textarea" name="answerKeyNotes" rows="2" maxlength="3000" placeholder="Optional marking scheme or answer key notes (e.g. Section A Q1: 14.5 cm [2m])">${esc(state.aiCheckerNotes || "")}</textarea>
        </div>

        <div class="card col" style="background:rgba(152,178,45,0.06);border-style:dashed">
          <div class="row-between wrap">
            <strong class="row" style="gap:6px">${svgIcon("camera", 16)} 2. Answer Sheet(s) — Rest of Files *</strong>
            <span class="subtle">1–6 PDF or photos</span>
          </div>
          <span class="subtle">Attach all handwritten or typed answer-sheet pages here (PDF or clear photos).</span>
          <input class="input" type="file" name="answerFiles" accept="application/pdf,image/*" multiple required />
        </div>

        ${errMsg ? `<div class="notice error">${esc(errMsg)}</div>` : ""}
        <button class="btn btn-volt btn-full" type="submit" ${busy ? "disabled" : ""}>
          ${busy ? `<span class="boot-spinner" style="width:16px;height:16px;border-width:2px"></span> Checking Paper & Preparing Red-Ink Report…` : `${svgIcon("sparkles", 17)} ${isStudent ? "Self-Check Paper with AI" : "Check Paper with AI"}`}
        </button>
      </form>`;
  }

  // Graded report view
  const pct = report.totalMax > 0 ? Math.round((report.totalObtained / report.totalMax) * 100) : 0;
  const wrongCount = (report.questions || []).filter((q) => q.status !== "CORRECT").length;
  const linkedStu = !isStudent && meta.studentId ? students.find((s) => s.id === meta.studentId) : null;

  return `
    ${headerBanner}
    <div class="card col-lg" style="border:2px solid rgba(198,40,40,0.35)">
      <div class="row-between wrap" style="gap:12px">
        <div class="col" style="gap:4px;flex:1;min-width:200px">
          <div style="color:#C62828;font-weight:800;font-size:18px;font-family:var(--font-display)">${esc(AI_CHECKER_HEADER)}</div>
          <div style="font-size:11px;font-style:italic" class="muted">${esc(AI_CHECKER_DISCLAIMER)}</div>
          <div class="row wrap" style="gap:6px;margin-top:4px">
            <span class="pill pill-info">${esc(report.boardUsed || meta.board || "CBSE")}</span>
            <span class="pill ${pct >= 75 ? "pill-success" : pct >= 45 ? "pill-warning" : "pill-danger"}">Grade ${esc(report.overallGrade)} • ${pct}%</span>
            ${isStudent ? `<span class="pill pill-warning">Self-Check • Official Marks Unchanged</span>` : ""}
          </div>
          <div class="subtle" style="margin-top:2px">
            <strong>${esc(meta.testTitle || "Class Test")}</strong> • ${esc(meta.subject || "General")}
            ${linkedStu ? ` • ${esc(linkedStu.fullName)}` : report.detectedStudentName ? ` • ${esc(report.detectedStudentName)}` : ""}
          </div>
        </div>
        <div style="width:80px;height:80px;border-radius:999px;border:3px solid #C62828;background:rgba(198,40,40,0.08);display:flex;flex-direction:column;align-items:center;justify-content:center;color:#C62828;flex-shrink:0">
          <span style="font-size:20px;font-weight:800;line-height:1.1;border-bottom:1.5px solid #C62828;padding:0 8px 2px">${esc(fmtMarks(report.totalObtained))}</span>
          <span style="font-size:11px;font-weight:700;padding-top:2px">/ ${esc(fmtMarks(report.totalMax))}</span>
        </div>
      </div>

      <div style="font-size:13.5px">${esc(report.overallSummary || "")}</div>

      <div class="row wrap" style="gap:8px">
        <button class="btn btn-volt" type="button" data-act="ai-print-report">${svgIcon("download", 16)} Print / Save Red-Ink Report PDF</button>
        ${!isStudent ? `
          <button class="btn" type="button" data-act="ai-save-result" ${busy ? "disabled" : ""}>${svgIcon("checkCircle", 16)} ${linkedStu ? `Save Marks to ${esc(linkedStu.fullName)}` : "Save Marks to Student"}</button>
          <button class="btn btn-outline" type="button" data-act="ai-publish-practice" ${busy ? "disabled" : ""}>${svgIcon("sparkles", 16)} ${wrongCount > 0 ? `Publish Paper + ${wrongCount * 3} Practice Qs` : "Publish Checked Paper"}</button>
        ` : ""}
        <button class="btn btn-outline" type="button" data-act="ai-reset-checker">${svgIcon("sync", 16)} Check Another Paper</button>
      </div>
      ${!isStudent ? `
        <div class="row wrap" style="gap:8px;align-items:center">
          <span class="subtle">Link / Change Student:</span>
          <select class="select" style="max-width:300px" data-act="ai-pick-student">
            <option value="">Select student…</option>
            ${students.map((s) => `<option value="${esc(s.id)}" ${meta.studentId === s.id ? "selected" : ""}>${esc(s.fullName)} • ${esc(batchDisplayLabel(s.board, s.grade, s.stream, s.branch))}</option>`).join("")}
          </select>
        </div>` : ""}
      ${errMsg ? `<div class="notice error">${esc(errMsg)}</div>` : ""}
    </div>

    ${annotatedUrls.length > 0 ? `
      <div class="card col">
        <div class="row-between wrap">
          <strong class="row" style="gap:6px;color:#C62828">${svgIcon("fileCheck", 17)} Red-Ink Annotated Answer Sheet (${annotatedUrls.length})</strong>
          <span class="subtle">Tap download or use Print PDF above</span>
        </div>
        <div class="grid-2" style="gap:12px">
          ${annotatedUrls.map((s, i) => `
            <div class="col" style="gap:6px">
              <img src="${s.dataUrl}" alt="Red-ink annotated page ${i + 1}" style="width:100%;border-radius:10px;border:1.5px solid #C62828" />
              <a class="btn btn-outline btn-sm" style="text-decoration:none" href="${s.dataUrl}" download="${esc(s.fileName)}">${svgIcon("download", 14)} Download Page ${i + 1}</a>
            </div>`).join("")}
        </div>
      </div>` : ""}

    ${(report.strengths?.length || report.improvements?.length) ? `
      <div class="grid-2">
        ${report.strengths?.length ? `
          <div class="card col">
            <strong style="color:var(--success)">Strengths</strong>
            <ul style="margin:0;padding-left:18px;font-size:13px">${report.strengths.map((s) => `<li>${esc(s)}</li>`).join("")}</ul>
          </div>` : ""}
        ${report.improvements?.length ? `
          <div class="card col">
            <strong style="color:var(--warning)">Areas to Improve</strong>
            <ul style="margin:0;padding-left:18px;font-size:13px">${report.improvements.map((s) => `<li>${esc(s)}</li>`).join("")}</ul>
          </div>` : ""}
      </div>` : ""}

    <div class="row-between wrap" style="margin-top:4px">
      <strong>Question-Wise Report${isStudent ? " (Read-Only Marks)" : " (Adjust ±0.5 if needed)"}</strong>
      <span class="subtle">${(report.questions || []).length} question(s)</span>
    </div>

    <div class="col-lg">
      ${(report.questions || []).map((q, idx) => {
        const label = qDisplayLabel(q, idx);
        const pillCls = q.status === "CORRECT" ? "pill-success" : q.status === "PARTIAL" ? "pill-warning" : "pill-danger";
        const hasRed = q.marksCut > 0 || q.deductionReason || (q.redInkMistakes || []).length > 0;
        return `
          <div class="card col">
            <div class="row-between wrap" style="gap:8px">
              <div class="row wrap" style="gap:8px;align-items:center">
                <strong style="font-size:15px">${esc(label)}</strong>
                <span class="pill ${pillCls}">${esc(q.status)}</span>
              </div>
              <div class="row" style="gap:6px;align-items:center">
                ${!isStudent ? `<button class="btn btn-outline btn-xs" type="button" data-act="ai-adjust-mark" data-idx="${idx}" data-delta="-0.5" aria-label="Subtract 0.5 mark">−0.5</button>` : ""}
                <strong style="color:${q.status === "CORRECT" ? "var(--success)" : "#C62828"}">${esc(fmtMarks(q.marksAwarded))} / ${esc(fmtMarks(q.maxMarks))}</strong>
                ${!isStudent ? `<button class="btn btn-outline btn-xs" type="button" data-act="ai-adjust-mark" data-idx="${idx}" data-delta="0.5" aria-label="Add 0.5 mark">+0.5</button>` : ""}
              </div>
            </div>
            ${q.questionSnippet ? `<div class="subtle">${esc(q.questionSnippet)}</div>` : ""}
            ${q.studentAnswerSummary ? `<div style="font-size:13px"><strong>Written:</strong> ${esc(q.studentAnswerSummary)}</div>` : ""}
            ${hasRed ? `
              <div class="col" style="gap:4px;padding:10px;border-radius:10px;background:rgba(198,40,40,0.09);border-left:3px solid #C62828;color:#C62828;font-size:13px">
                ${q.marksCut > 0 || q.deductionReason ? `<div><strong>Marks Cut: −${esc(fmtMarks(q.marksCut))}</strong>${q.deductionReason ? ` • ${esc(q.deductionReason)}` : q.feedback ? ` • ${esc(q.feedback)}` : ""}</div>` : ""}
                ${(q.redInkMistakes || []).map((m) => `<div>• ${esc(m)}</div>`).join("")}
              </div>` : q.feedback ? `<div class="notice">${esc(q.feedback)}</div>` : ""}
            ${q.modelAnswer ? `
              <div class="col" style="gap:3px;padding:10px;border-radius:10px;background:rgba(27,94,32,0.09);border-left:3px solid #2E7D32;font-size:13px">
                <strong style="color:#2E7D32">Model Answer (How to Write)</strong>
                <div style="white-space:pre-line">${esc(q.modelAnswer)}</div>
              </div>` : ""}
            ${(q.practiceQuestions || []).length > 0 ? `
              <div class="col" style="gap:6px;padding:10px;border-radius:10px;background:rgba(12,53,64,0.05);border-left:3px solid var(--accent);font-size:13px">
                <strong>3 Practice Questions (with Final Answers)</strong>
                <ol style="margin:0;padding-left:18px;display:flex;flex-direction:column;gap:5px">
                  ${q.practiceQuestions.map((pq) => `
                    <li>
                      <span>${esc(pq.question)}</span>
                      ${pq.finalAnswer ? `<div style="color:var(--success);font-weight:700;font-size:12px;margin-top:2px">Final Answer: ${esc(pq.finalAnswer)}</div>` : ""}
                    </li>`).join("")}
                </ol>
              </div>` : ""}
          </div>`;
      }).join("")}
    </div>`;
}

export function renderAskAiView(state) {
  const msgs = state.aiDoubtMessages || [];
  const busy = Boolean(state.aiDoubtBusy);
  const errMsg = state.aiDoubtError || "";
  const profile = state.profile || {};
  const subject = state.aiDoubtSubject || (profile.subjects ? String(profile.subjects).split(",")[0].trim() : "Mathematics");

  return `
    <div class="hero-card">
      <div class="hero-top-row"><span class="hero-eyebrow"><span class="hero-dot"></span>Instant Step-by-Step Tutor</span></div>
      <div class="hero-title">Ask AI MIT Sir</div>
      <div class="hero-subtitle">Ask any question or attach a photo/PDF of a problem for clean board-exam-style solutions.</div>
    </div>

    <div class="card col-lg">
      <div class="row-between wrap">
        <span class="mono-label muted">CONVERSATION (${msgs.length})</span>
        ${msgs.length > 0 ? `<button class="btn btn-outline btn-xs" type="button" data-act="ai-clear-doubt">${svgIcon("trash", 14)} Clear Chat</button>` : ""}
      </div>
      <div class="col" style="gap:10px;max-height:460px;overflow-y:auto;padding-right:4px">
        ${msgs.length === 0 ? `
          <div class="empty-state" style="padding:20px">
            <div class="empty-icon">${svgIcon("sparkles", 26)}</div>
            <strong>Ask your first doubt</strong>
            <span class="subtle">Type a question below or upload a photo/PDF of your notebook or textbook problem.</span>
          </div>` : msgs.map((m) => `
            <div style="align-self:${m.role === "user" ? "flex-end" : "flex-start"};max-width:88%;padding:10px 14px;border-radius:14px;background:${m.role === "user" ? "var(--primary)" : "var(--surface-muted, rgba(12,53,64,0.06))"};color:${m.role === "user" ? "var(--on-primary)" : "inherit"};font-size:13.5px;white-space:pre-line">
              <div style="font-size:10px;font-weight:700;opacity:0.75;margin-bottom:3px">${m.role === "user" ? "YOU" : "AI MIT SIR"}</div>
              <div>${esc(m.text)}</div>
              ${m.attachmentName ? `<div style="font-size:11px;margin-top:4px;opacity:0.8">Attached: ${esc(m.attachmentName)}</div>` : ""}
            </div>`).join("")}
      </div>
      ${errMsg ? `<div class="notice error">${esc(errMsg)}</div>` : ""}
      <form class="col" id="form-ai-ask-doubt" style="gap:8px;border-top:1px solid var(--border);padding-top:12px">
        <div class="grid-2">
          <select class="select" name="subject">
            ${AI_SUBJECTS.map((s) => `<option value="${esc(s)}" ${subject === s ? "selected" : ""}>${esc(s)}</option>`).join("")}
          </select>
          <input class="input" type="file" name="attachment" accept="image/*,application/pdf" />
        </div>
        <textarea class="textarea" name="questionText" rows="2" maxlength="4000" placeholder="Type your doubt here (or attach a photo/PDF above)…"></textarea>
        <button class="btn btn-volt btn-full" type="submit" ${busy ? "disabled" : ""}>
          ${busy ? `<span class="boot-spinner" style="width:16px;height:16px;border-width:2px"></span> Thinking…` : `${svgIcon("send", 16)} Ask AI MIT Sir`}
        </button>
      </form>
    </div>`;
}
