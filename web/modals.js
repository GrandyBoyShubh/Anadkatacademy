// Modal HTML builders for MIT Sir's Anadkat Academy (iOS Mobile & Desktop Admin Panel)
// Every dynamic string is escaped with esc().
import {
  BRANCHES, BOARDS, STREAMS, SENIOR_STREAMS, SUBJECT_SUGGESTIONS, QUESTION_SECTIONS, QUESTION_SOURCES,
  streamsForGrade, esc, branchLabel, profileBranches, streamLabel, batchDisplayLabel,
  formatInr, formatDisplayDate, formatTimestamp, formatCountdown,
  attendancePercent, todayIso, driveDirectStreamUrl, drivePreviewUrl,
  extractDriveFileId, installmentStatusInfo, tsMillis
} from "./data.js";
import { svgIcon } from "./icons.js";

function seniorStreamHiddenStyle(grade) {
  const g = Number(grade) || 0;
  return (g === 11 || g === 12) ? "" : "display:none";
}

function renderSingleStreamField(idPrefix, grade, currentStream) {
  const cur = ["SCIENCE", "COMMERCE", "HUMANITIES"].includes(String(currentStream || "").toUpperCase())
    ? String(currentStream).toUpperCase()
    : "SCIENCE";
  return `
    <div id="${idPrefix}-stream-wrap" style="${seniorStreamHiddenStyle(grade)}">
      <label class="field-label">Stream (Class 11–12)</label>
      <select class="select" name="stream" id="${idPrefix}-stream">
        ${SENIOR_STREAMS.map((s) => `<option value="${s.id}" ${cur === s.id ? "selected" : ""}>${esc(s.label)}</option>`).join("")}
      </select>
    </div>`;
}

function renderMultiStreamPicker(idPrefix, grade) {
  return `
    <div class="stream-picker-box" id="${idPrefix}-stream-wrap" style="${seniorStreamHiddenStyle(grade)}">
      <span class="field-label" style="margin:0">Target Stream (Class 11–12)</span>
      <div class="stream-check-grid">
        <label class="stream-check-pill"><input type="checkbox" name="targetStreams" value="ALL" checked /> All Streams</label>
        ${SENIOR_STREAMS.map((s) => `<label class="stream-check-pill"><input type="checkbox" name="targetStreams" value="${s.id}" /> ${s.label}</label>`).join("")}
      </div>
    </div>`;
}

function modalShell(title, innerHtml, wide = false) {
  return `
    <div class="modal-backdrop">
      <div class="modal-card" ${wide ? 'style="max-width:680px"' : ""} role="dialog" aria-modal="true">
        <div class="row-between">
          <h3 style="font-size:18px">${esc(title)}</h3>
          <button class="icon-btn surface" data-act="close-modal" aria-label="Close">${svgIcon("x", 18)}</button>
        </div>
        ${innerHtml}
      </div>
    </div>`;
}

export function renderAboutModal() {
  const cards = Object.values(BRANCHES).map((b) => `
    <div class="card col" style="background:var(--surface-muted)">
      <strong style="font-family:var(--font-display)">${esc(b.label)}</strong>
      <span class="muted" style="font-size:12.5px">${esc(b.address)}</span>
      <span class="mono-label" style="color:var(--accent)">${esc(b.phone)}</span>
      <span class="subtle">${esc(b.timings)}</span>
    </div>`).join("");
  return modalShell("Academy Branches", `
    <p class="muted" style="font-size:13px">MIT Sir's Anadkat Academy • Classes 6–12 (CBSE, ICSE/ISC, GSEB, IB).</p>
    <div class="col">${cards}</div>
    <button class="btn btn-full" data-act="close-modal">Done</button>
  `);
}

export function renderNotifModal(state) {
  const perm = typeof Notification === "undefined" ? "unsupported" : Notification.permission;
  const enabled = state.profile?.alertsEnabled !== false;
  return modalShell("Push & Live Alerts", `
    <div class="card col" style="background:var(--surface-muted)">
      <div class="row-between">
        <span class="mono-label muted">BROWSER PERMISSION</span>
        <span class="pill ${perm === "granted" ? "pill-success" : perm === "denied" ? "pill-danger" : "pill-warning"}">${esc(perm.toUpperCase())}</span>
      </div>
      <p class="subtle">${
        perm === "granted"
          ? "Live alerts are enabled on this device for new doubts, solved replies, attendance & fee reminders."
          : perm === "denied"
            ? "Notifications are blocked in Safari/browser settings. Re-enable them in Settings &rarr; Notifications."
            : perm === "unsupported"
              ? "Add this site to your iPhone Home Screen (Safari &rarr; Share &rarr; Add to Home Screen) on iOS 16.4+ to enable push alerts."
              : "Tap Enable Alerts below so doubts, replies, and exam notices alert you immediately."
      }</p>
    </div>
    <div class="row-between">
      <strong>Account Alerts Enabled</strong>
      <button class="chip ${enabled ? "active" : ""}" data-act="toggle-alerts">${enabled ? "ON" : "OFF"}</button>
    </div>
    <div class="col">
      ${perm === "default" ? `<button class="btn btn-full" data-act="req-notif">Enable Browser Alerts</button>` : ""}
      <button class="btn btn-outline btn-full" data-act="test-notif">Send Test Alert</button>
    </div>
  `);
}

export function renderRazorpaySettingsModal(state) {
  const pub = state.razorpayPublic || {};
  const secret = state.razorpayAdminSecret || "";
  return modalShell("Razorpay Online Tuition Fees Setup", `
    <div class="notice info">
      Keep <strong>RAZORPAY_KEY_ID</strong>, <strong>RAZORPAY_KEY_SECRET</strong>, and <strong>ADMIN_BRIDGE_SECRET</strong> inside Google Apps Script &rarr; Project Settings &rarr; Script Properties. Your secret never enters the APK or web browser!
    </div>
    <form class="col-lg" id="form-razorpay-config">
      <div>
        <label class="field-label">Apps Script Bridge Web App URL</label>
        <input class="input" name="webAppUrl" id="rzp-cfg-url" required placeholder="https://script.google.com/macros/s/.../exec" value="${esc(pub.webAppUrl || "")}" />
      </div>
      <div>
        <label class="field-label">Admin Bridge Secret (matches ADMIN_BRIDGE_SECRET)</label>
        <div class="row">
          <input class="input flex-1" name="adminSecret" id="rzp-cfg-secret" required minlength="12" maxlength="128" value="${esc(secret)}" placeholder="Min 12 characters" />
          <button class="btn btn-outline btn-sm" type="button" data-act="gen-rzp-secret">New</button>
          <button class="btn btn-outline btn-sm" type="button" data-act="copy-rzp-secret">Copy</button>
        </div>
      </div>
      <div class="row wrap">
        <button class="btn btn-outline flex-1" type="button" data-act="test-rzp-bridge">Test Connection</button>
        <button class="btn flex-1" type="submit">Save Razorpay Config</button>
      </div>
    </form>
  `, true);
}

export function renderDriveBridgeSettingsModal(state) {
  const br = state.driveBridge || {};
  return modalShell("Shared 5 TB Google Drive Setup", `
    <div class="notice info">
      All teachers share ONE 5 TB Google Drive via your Apps Script Web App (<code>DriveVideoBridge.gs</code>). Students get instant video streaming & 24-hour auto-deletion after first view.
    </div>
    <form class="col-lg" id="form-drive-config">
      <div>
        <label class="field-label">Drive Bridge Web App URL</label>
        <input class="input" name="webAppUrl" id="drv-cfg-url" required placeholder="https://script.google.com/macros/s/.../exec" value="${esc(br.webAppUrl || "")}" />
      </div>
      <div>
        <label class="field-label">Bridge Secret (matches BRIDGE_SECRET)</label>
        <div class="row">
          <input class="input flex-1" name="bridgeSecret" id="drv-cfg-secret" required minlength="12" maxlength="128" value="${esc(br.bridgeSecret || "")}" />
          <button class="btn btn-outline btn-sm" type="button" data-act="gen-drv-secret">New</button>
          <button class="btn btn-outline btn-sm" type="button" data-act="copy-drv-secret">Copy</button>
        </div>
      </div>
      <div>
        <label class="field-label">Drive Owner Email (Optional)</label>
        <input class="input" type="email" name="ownerEmail" value="${esc(br.ownerEmail || "")}" placeholder="academy5tb@gmail.com" />
      </div>
      <div class="row wrap">
        <button class="btn btn-outline flex-1" type="button" data-act="test-drv-bridge">Test Connection</button>
        <button class="btn flex-1" type="submit">Save Drive Bridge</button>
      </div>
    </form>
  `, true);
}

export function renderAiBridgeSettingsModal(state) {
  const br = state.aiBridge || {};
  return modalShell("Gemini AI Bridge Setup (Free Spark Plan)", `
    <div class="notice info">
      Activate <strong>AI Test Paper Checker</strong> &amp; <strong>Ask AI MIT Sir</strong> without Firebase Blaze! Paste <code>google-apps-script/GeminiAiBridge.gs</code> into <a href="https://script.google.com" target="_blank" rel="noopener">script.google.com</a>, add your <code>GEMINI_API_KEY</code> in <strong>Project Settings → Script Properties</strong> (never paste the key here), deploy as Web App (<em>Anyone</em>), and paste the <code>/exec</code> URL below.
    </div>
    <form class="col-lg" id="form-ai-config">
      <div>
        <label class="field-label">AI Bridge Web App URL</label>
        <input class="input" name="webAppUrl" id="ai-cfg-url" required placeholder="https://script.google.com/macros/s/.../exec" value="${esc(br.webAppUrl || "")}" />
      </div>
      <label class="row" style="gap:8px;cursor:pointer">
        <input type="checkbox" name="enabled" ${br.enabled !== false ? "checked" : ""} />
        <span class="subtle">Enable AI Bridge for signed-in teachers &amp; students</span>
      </label>
      <div class="row wrap">
        <button class="btn btn-outline flex-1" type="button" data-act="test-ai-bridge">Test Connection</button>
        <button class="btn flex-1" type="submit">Save AI Bridge</button>
      </div>
    </form>
  `, true);
}

export function renderVideoPlayerModal(doubt, mode = "INSTANT") {
  const fileId = extractDriveFileId(doubt.solutionVideoDriveFileId || doubt.solutionVideoUrl);
  const directUrl = driveDirectStreamUrl(fileId);
  const previewUrl = drivePreviewUrl(fileId);
  return modalShell(`Video Solution • ${doubt.subject || "Doubt"}`, `
    <div class="row-between wrap">
      <div class="seg-bar" style="min-width:200px">
        <button class="${mode === "INSTANT" ? "active" : ""}" data-act="video-mode" data-val="INSTANT">Instant</button>
        <button class="${mode === "DRIVE" ? "active" : ""}" data-act="video-mode" data-val="DRIVE">Drive</button>
      </div>
      <span class="subtle row" style="gap:4px">${svgIcon("timer", 14)} ${esc(formatCountdown(doubt.videoDeleteAfter))}</span>
    </div>
    <div class="video-stage">
      ${mode === "INSTANT" && directUrl
        ? `<video controls playsinline webkit-playsinline preload="metadata" src="${esc(directUrl)}"></video>`
        : `<iframe src="${esc(previewUrl)}" allow="autoplay; fullscreen" allowfullscreen></iframe>`}
    </div>
    <div class="row-between wrap">
      <span class="subtle">${esc(doubt.solutionVideoName || "Solution Video")}</span>
      <a class="btn btn-outline btn-xs" style="text-decoration:none" href="${esc(`https://drive.google.com/file/d/${encodeURIComponent(fileId)}/view`)}" target="_blank" rel="noopener noreferrer">Open in Drive</a>
    </div>
  `, true);
}

export function renderEditStudentProfileModal(profile) {
  const grade = Number(profile.grade) || 10;
  return modalShell("Edit Student Profile", `
    <form class="col-lg" id="form-edit-student-profile">
      <div>
        <label class="field-label">Full Name</label>
        <input class="input" name="displayName" required minlength="2" maxlength="100" value="${esc(profile.displayName)}" />
      </div>
      <div class="grid-2">
        <div>
          <label class="field-label">Branch</label>
          <select class="select" name="branch">
            ${Object.keys(BRANCHES).map((k) => `<option value="${k}" ${profile.branch === k ? "selected" : ""}>${esc(branchLabel(k))}</option>`).join("")}
          </select>
        </div>
        <div>
          <label class="field-label">Board</label>
          <select class="select" name="board">
            ${BOARDS.map((b) => `<option value="${b.id}" ${profile.board === b.id ? "selected" : ""}>${esc(b.label)}</option>`).join("")}
          </select>
        </div>
      </div>
      <div>
        <label class="field-label">Class</label>
        <select class="select" name="grade" id="edit-stu-grade" data-stream-toggle="edit-stu">
          ${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${grade === g ? "selected" : ""}>Class ${g}</option>`).join("")}
        </select>
      </div>
      ${renderSingleStreamField("edit-stu", grade, profile.stream)}
      <div class="grid-2">
        <div>
          <label class="field-label">Student Phone</label>
          <input class="input" name="studentPhone" required minlength="10" maxlength="20" value="${esc(profile.studentPhone)}" />
        </div>
        <div>
          <label class="field-label">Parent Phone</label>
          <input class="input" name="parentPhone" required minlength="10" maxlength="20" value="${esc(profile.parentPhone)}" />
        </div>
      </div>
      <div>
        <label class="field-label">Roll Number (Optional)</label>
        <input class="input" name="rollNumber" maxlength="30" value="${esc(profile.rollNumber || "")}" />
      </div>
      <div>
        <label class="field-label">Home Address</label>
        <textarea class="textarea" name="address" required minlength="10" maxlength="400">${esc(profile.address)}</textarea>
      </div>
      <button class="btn btn-full" type="submit">Save Profile</button>
    </form>
  `);
}

export function renderEditStudentModal(stu) {
  const grade = Number(stu.grade) || 10;
  return modalShell(`Edit Student: ${stu.fullName}`, `
    <form class="col-lg" id="form-edit-student">
      <input type="hidden" name="studentId" value="${esc(stu.id)}" />
      <input class="input" name="fullName" required minlength="2" maxlength="100" value="${esc(stu.fullName)}" />
      <div class="grid-2">
        <select class="select" name="branch">
          ${Object.keys(BRANCHES).map((k) => `<option value="${k}" ${stu.branch === k ? "selected" : ""}>${esc(branchLabel(k))}</option>`).join("")}
        </select>
        <select class="select" name="board">
          ${BOARDS.map((b) => `<option value="${b.id}" ${stu.board === b.id ? "selected" : ""}>${esc(b.label)}</option>`).join("")}
        </select>
      </div>
      <select class="select" name="grade" id="edit-stu-admin-grade" data-stream-toggle="edit-stu-admin">
        ${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${grade === g ? "selected" : ""}>Class ${g}</option>`).join("")}
      </select>
      ${renderSingleStreamField("edit-stu-admin", grade, stu.stream)}
      <div class="grid-2">
        <input class="input" name="studentPhone" required minlength="10" maxlength="20" value="${esc(stu.studentPhone)}" placeholder="Student Phone" />
        <input class="input" name="parentPhone" required minlength="10" maxlength="20" value="${esc(stu.parentPhone)}" placeholder="Parent Phone" />
      </div>
      <input class="input" name="rollNumber" maxlength="30" value="${esc(stu.rollNumber || "")}" placeholder="Roll Number" />
      <textarea class="textarea" name="address" required minlength="10" maxlength="400">${esc(stu.address)}</textarea>
      <button class="btn btn-full" type="submit">Save Student Changes</button>
    </form>
  `);
}

export function renderEditTeacherProfileModal(profile) {
  const assigned = profileBranches(profile);
  return modalShell("Faculty Profile & Subjects", `
    <p class="subtle">Students see your name, assigned branches, and subjects inside Ask a Teacher.</p>
    <form class="col-lg" id="form-edit-teacher-profile">
      <div>
        <label class="field-label">Display Name</label>
        <input class="input" name="displayName" required minlength="2" maxlength="100" value="${esc(profile.displayName)}" />
      </div>
      <div>
        <label class="field-label">Branches (select 1 or more)</label>
        <div class="stream-check-grid" data-min-one="teacherBranches">
          ${Object.keys(BRANCHES).map((k) => `
            <label class="stream-check-pill">
              <input type="checkbox" name="teacherBranches" value="${k}" ${assigned.includes(k) ? "checked" : ""} />
              <span>${esc(branchLabel(k, false))}</span>
            </label>
          `).join("")}
        </div>
      </div>
      <div>
        <label class="field-label">Subjects Taught (comma-separated)</label>
        <input class="input" name="subjects" maxlength="200" placeholder="Mathematics, Physics" value="${esc(profile.subjects || "")}" />
        <div class="subtle" style="margin-top:4px">Suggestions: ${SUBJECT_SUGGESTIONS.slice(0, 6).join(", ")}</div>
      </div>
      <button class="btn btn-full" type="submit">Save & Sync Directory</button>
    </form>
  `);
}

export function renderBatchesModal(state) {
  const batches = state.batches || [];
  const editing = state.editingBatch || null;
  const formGrade = Number(editing?.grade) || 10;
  return modalShell(editing ? "Edit Batch Timetable" : "Manage Batches & Timetables", `
    <form class="col-lg card" style="background:var(--surface-muted)" id="form-save-batch">
      <input type="hidden" name="batchId" value="${esc(editing?.id || "")}" />
      <strong class="mono-label">${editing ? "UPDATE BATCH" : "ADD NEW BATCH"}</strong>
      <input class="input" name="name" required minlength="2" maxlength="80" placeholder="Batch name (e.g., Class 10 CBSE Evening)" value="${esc(editing?.name || "")}" />
      <div class="grid-2">
        <select class="select" name="branch">
          ${Object.keys(BRANCHES).map((k) => `<option value="${k}" ${(editing?.branch || state.profile.branch || "GGC") === k ? "selected" : ""}>${esc(branchLabel(k))}</option>`).join("")}
        </select>
        <select class="select" name="board">
          ${BOARDS.map((b) => `<option value="${b.id}" ${(editing?.board || "CBSE") === b.id ? "selected" : ""}>${esc(b.label)}</option>`).join("")}
        </select>
      </div>
      <select class="select" name="grade" id="batch-grade" data-stream-toggle="batch">
        ${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${formGrade === g ? "selected" : ""}>Class ${g}</option>`).join("")}
      </select>
      ${renderSingleStreamField("batch", formGrade, editing?.stream)}
      <input class="input" name="schedule" maxlength="100" placeholder="Timings (e.g., Mon/Wed/Fri 5:00–6:30 PM)" value="${esc(editing?.schedule || "")}" />
      <input class="input" name="subjects" maxlength="200" placeholder="Subjects (e.g., Maths, Science)" value="${esc(editing?.subjects || "")}" />
      <div class="row">
        <button class="btn flex-1" type="submit">${editing ? "Update Batch" : "Create Batch"}</button>
        ${editing ? `<button class="btn btn-outline" type="button" data-act="cancel-edit-batch">Cancel</button>` : ""}
      </div>
    </form>
    <div class="mono-label muted">EXISTING BATCHES (${batches.length})</div>
    <div class="col">
      ${batches.length === 0 ? `<div class="subtle">No batches yet. Create your first batch above.</div>` :
        batches.map((b) => `
          <div class="card col">
            <div class="row-between wrap">
              <strong>${esc(b.name)}</strong>
              <span class="pill pill-info">${esc(branchLabel(b.branch))}</span>
            </div>
            <span class="subtle">${esc(batchDisplayLabel(b.board, b.grade, b.stream))} • ${esc(b.schedule || "No timings set")}</span>
            <span class="subtle">Subjects: ${esc(b.subjects || "All")}</span>
            <div class="row">
              <button class="btn btn-outline btn-sm" data-act="pick-edit-batch" data-id="${esc(b.id)}">Edit</button>
              <button class="btn btn-outline btn-sm" style="color:var(--danger)" data-act="delete-batch" data-id="${esc(b.id)}">Delete</button>
            </div>
          </div>`).join("")}
    </div>
  `, true);
}

export function renderExportModal(state) {
  return modalShell("Export Reports (PDF / CSV)", `
    <p class="subtle">Download spreadsheets for Excel/Sheets or open a print-ready PDF summary.</p>
    <div class="card col">
      <strong style="font-family:var(--font-display)">Attendance Summary</strong>
      <span class="subtle">${state.students.length} students across all branches</span>
      <div class="row wrap">
        <button class="btn btn-sm" data-act="export-att-pdf">Save / Print PDF</button>
        <button class="btn btn-outline btn-sm" data-act="export-att-csv">Download CSV</button>
      </div>
    </div>
    ${state.isMainAdmin ? `
      <div class="card col">
        <strong style="font-family:var(--font-display)">Fee Collection Summary (Admin)</strong>
        <span class="subtle">Total annual, paid, balance & status for every student</span>
        <div class="row wrap">
          <button class="btn btn-sm" data-act="export-fee-pdf">Save / Print PDF</button>
          <button class="btn btn-outline btn-sm" data-act="export-fee-csv">Download CSV</button>
        </div>
      </div>` : ""}
  `);
}

export function renderCreateAdminModal() {
  return modalShell("Add Co-Admin Account", `
    <p class="subtle">Enter a verified Google email (e.g., partner@gmail.com) or an academy username (e.g., desk1 or @desk1).</p>
    <form class="col-lg" id="form-create-admin">
      <div>
        <label class="field-label">Google Email or Academy Username</label>
        <input class="input" type="text" name="email" required placeholder="partner@gmail.com or desk1" autocomplete="off" />
      </div>
      <div>
        <label class="field-label">Display Name</label>
        <input class="input" name="displayName" required minlength="2" maxlength="100" placeholder="Co-Admin Name" />
      </div>
      <div>
        <label class="field-label">Branch Scope</label>
        <select class="select" name="branch">
          <option value="ALL">All Branches</option>
          ${Object.keys(BRANCHES).map((k) => `<option value="${k}">${esc(branchLabel(k))}</option>`).join("")}
        </select>
      </div>
      <div>
        <label class="field-label">Note (Optional)</label>
        <input class="input" name="note" maxlength="200" placeholder="Branch manager / partner" />
      </div>
      <button class="btn btn-full" type="submit">Create Co-Admin</button>
    </form>
  `);
}

export function renderUploadSubmissionModal(hw) {
  return modalShell("Upload Homework PDF", `
    <p class="subtle"><strong>${esc(hw.title)}</strong> • ${esc(hw.subject)}</p>
    <form class="col-lg" id="form-upload-submission">
      <input type="hidden" name="homeworkId" value="${esc(hw.id)}" />
      <input type="hidden" name="batchId" value="${esc(hw.batchId || "")}" />
      <div>
        <label class="field-label">Select PDF File (max 2.8 MB)</label>
        <input class="input" type="file" name="file" accept="application/pdf" required />
      </div>
      <div>
        <label class="field-label">Note for Teacher (Optional)</label>
        <textarea class="textarea" name="studentNote" maxlength="400" placeholder="Any notes or question numbers attempted..."></textarea>
      </div>
      <button class="btn btn-full" type="submit">Submit PDF</button>
    </form>
  `);
}

export function renderCreateHomeworkModal(state) {
  return modalShell("Post Homework / Worksheet", `
    <form class="col-lg" id="form-create-hw">
      <input class="input" name="title" required minlength="2" maxlength="120" placeholder="Title (e.g., Chapter 4 Quadratic Practice)" />
      <div class="grid-2">
        <input class="input" name="subject" required maxlength="60" placeholder="Subject" value="Mathematics" />
        <input class="input" type="date" name="dueDate" required value="${esc(todayIso())}" />
      </div>
      <div class="grid-2">
        <select class="select" name="board">
          ${BOARDS.map((b) => `<option value="${b.id}">${esc(b.label)}</option>`).join("")}
        </select>
        <select class="select" name="grade" id="hw-grade" data-stream-toggle="hw">
          ${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${g === 10 ? "selected" : ""}>Class ${g}</option>`).join("")}
        </select>
      </div>
      ${renderMultiStreamPicker("hw", 10)}
      <select class="select" name="submissionType">
        <option value="HOME_PDF_REQUIRED">PDF Upload Required</option>
        <option value="OPTIONAL_PDF">Optional PDF</option>
        <option value="NOTEBOOK_ONLY">Notebook Only</option>
      </select>
      <select class="select" name="batchId">
        <option value="">All matching batches</option>
        ${state.batches.map((b) => `<option value="${esc(b.id)}">${esc(b.name)}</option>`).join("")}
      </select>
      <textarea class="textarea" name="instructions" required maxlength="1500" placeholder="Instructions & questions..."></textarea>
      <div>
        <label class="field-label">Attach Worksheet PDF / Image (Optional, max 2.8 MB)</label>
        <input class="input" type="file" name="attachment" accept="application/pdf,image/*" />
      </div>
      <button class="btn btn-full" type="submit">Post Homework</button>
    </form>
  `);
}

export function renderReviewHomeworkModal(hw, subs) {
  return modalShell(`Review: ${hw.title}`, `
    ${subs.length === 0 ? `<div class="empty-state"><strong>No submissions yet</strong></div>` :
      subs.map((s) => `
        <form class="card col form-review-sub" data-id="${esc(s.id)}">
          <div class="row-between wrap">
            <strong>${esc(s.studentName)}</strong>
            <span class="pill ${s.status === "REVIEWED" ? "pill-success" : s.status === "NEEDS_REVISION" ? "pill-danger" : "pill-warning"}">${esc(s.status)}</span>
          </div>
          ${s.studentNote ? `<span class="subtle">${esc(s.studentNote)}</span>` : ""}
          ${s.chunkCount > 0 ? `<button class="btn btn-outline btn-sm" type="button" data-act="open-sub-file" data-id="${esc(s.id)}">${svgIcon("fileText", 15)} Open ${esc(s.fileName || "PDF")}</button>` : ""}
          <input class="input" name="teacherFeedback" maxlength="500" placeholder="Feedback note..." value="${esc(s.teacherFeedback || "")}" />
          <div class="row wrap">
            <select class="select flex-1" name="status">
              <option value="REVIEWED" ${s.status === "REVIEWED" ? "selected" : ""}>Reviewed</option>
              <option value="NEEDS_REVISION" ${s.status === "NEEDS_REVISION" ? "selected" : ""}>Needs Revision</option>
            </select>
            <button class="btn btn-sm" type="submit">Save</button>
          </div>
        </form>`).join("")}
  `, true);
}

export function renderPublishResultModal(state) {
  return modalShell("Publish Test Result", `
    <form class="col-lg" id="form-publish-result">
      <select class="select" name="studentId" required>
        <option value="">Select student…</option>
        ${state.students.map((s) => `<option value="${esc(s.id)}">${esc(s.fullName)} • ${esc(batchDisplayLabel(s.board, s.grade, s.stream, s.branch))}</option>`).join("")}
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
      <input class="input" name="remarks" maxlength="300" placeholder="Remarks (Optional)" />
      <button class="btn btn-full" type="submit">Publish Result</button>
    </form>
  `);
}

export function renderEditResultModal(res) {
  return modalShell(`Edit Result: ${res.studentName}`, `
    <form class="col-lg" id="form-edit-result">
      <input type="hidden" name="resultId" value="${esc(res.id)}" />
      <div class="grid-2">
        <input class="input" name="testTitle" required maxlength="120" value="${esc(res.testTitle)}" />
        <input class="input" name="subject" required maxlength="60" value="${esc(res.subject)}" />
      </div>
      <div class="grid-3">
        <input class="input" type="number" step="0.5" min="0" name="marksObtained" required value="${esc(res.marksObtained)}" />
        <input class="input" type="number" step="0.5" min="1" name="maxMarks" required value="${esc(res.maxMarks)}" />
        <input class="input" type="date" name="examDate" required value="${esc(res.examDate || todayIso())}" />
      </div>
      <input class="input" name="remarks" maxlength="300" value="${esc(res.remarks || "")}" placeholder="Remarks" />
      <button class="btn btn-full" type="submit">Save Changes</button>
    </form>
  `);
}

export function renderPostUpdateModal() {
  return modalShell("Broadcast Exam Notice", `
    <form class="col-lg" id="form-post-update">
      <input class="input" name="title" required minlength="2" maxlength="120" placeholder="Notice Title" />
      <div class="grid-2">
        <select class="select" name="category">
          <option value="EXAM_SCHEDULE">Exam Schedule</option>
          <option value="RESULT_PUBLISHED">Result Published</option>
          <option value="TIMETABLE_CHANGE">Timetable Change</option>
          <option value="HOMEWORK_POSTED">Homework Posted</option>
          <option value="GENERAL">General Notice</option>
        </select>
        <input class="input" type="date" name="examDate" />
      </div>
      <div class="grid-2">
        <select class="select" name="targetBoard">
          <option value="ALL">All Boards</option>
          ${BOARDS.map((b) => `<option value="${b.id}">${esc(b.label)}</option>`).join("")}
        </select>
        <select class="select" name="targetGrade" id="upd-grade" data-stream-toggle="upd">
          <option value="0">All Classes</option>
          ${[6,7,8,9,10,11,12].map((g) => `<option value="${g}">Class ${g}</option>`).join("")}
        </select>
      </div>
      ${renderMultiStreamPicker("upd", 0)}
      <textarea class="textarea" name="message" required minlength="2" maxlength="1500" placeholder="Announcement message..."></textarea>
      <label class="row"><input type="checkbox" name="important" value="1" /> <span>Mark as Important Alert</span></label>
      <button class="btn btn-full" type="submit">Broadcast to Students</button>
    </form>
  `);
}

export function renderEditUpdateModal(u) {
  return modalShell("Edit Notice", `
    <form class="col-lg" id="form-edit-update">
      <input type="hidden" name="updateId" value="${esc(u.id)}" />
      <input class="input" name="title" required maxlength="120" value="${esc(u.title)}" />
      <div class="grid-2">
        <select class="select" name="category">
          ${["EXAM_SCHEDULE", "RESULT_PUBLISHED", "TIMETABLE_CHANGE", "HOMEWORK_POSTED", "GENERAL"].map((c) => `<option value="${c}" ${u.category === c ? "selected" : ""}>${c.replace(/_/g, " ")}</option>`).join("")}
        </select>
        <input class="input" type="date" name="examDate" value="${esc(u.examDate || "")}" />
      </div>
      <textarea class="textarea" name="message" required maxlength="1500">${esc(u.message)}</textarea>
      <label class="row"><input type="checkbox" name="important" value="1" ${u.important ? "checked" : ""} /> <span>Important Alert</span></label>
      <button class="btn btn-full" type="submit">Save Notice</button>
    </form>
  `);
}

export function renderRequestTestModal(profile) {
  return modalShell("Request Test Announcement", `
    <form class="col-lg" id="form-request-test">
      <input class="input" name="testTitle" required minlength="2" maxlength="120" placeholder="Test Title" />
      <div class="grid-2">
        <input class="input" name="subject" required maxlength="60" placeholder="Subject" />
        <input class="input" type="date" name="proposedDate" required value="${esc(todayIso())}" />
      </div>
      <div class="grid-2">
        <select class="select" name="branch">
          ${Object.keys(BRANCHES).map((k) => `<option value="${k}" ${(profile.branch || "GGC") === k ? "selected" : ""}>${esc(branchLabel(k))}</option>`).join("")}
        </select>
        <select class="select" name="board">
          ${BOARDS.map((b) => `<option value="${b.id}">${esc(b.label)}</option>`).join("")}
        </select>
      </div>
      <select class="select" name="grade" id="req-test-grade" data-stream-toggle="req-test">
        ${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${g === 10 ? "selected" : ""}>Class ${g}</option>`).join("")}
      </select>
      ${renderSingleStreamField("req-test", 10, "SCIENCE")}
      <textarea class="textarea" name="message" maxlength="1000" placeholder="Syllabus / details for Admin approval..."></textarea>
      <button class="btn btn-full" type="submit">Send Request to Admin</button>
    </form>
  `);
}

export function renderAddStudentModal(state) {
  return modalShell("Enroll New Student", `
    <form class="col-lg" id="form-add-student">
      <input class="input" name="fullName" required minlength="2" maxlength="100" placeholder="Student Full Name" />
      <div class="grid-2">
        <select class="select" name="branch">
          ${Object.keys(BRANCHES).map((k) => `<option value="${k}" ${(state.dirBranch || "GGC") === k ? "selected" : ""}>${esc(branchLabel(k))}</option>`).join("")}
        </select>
        <select class="select" name="board">
          ${BOARDS.map((b) => `<option value="${b.id}">${esc(b.label)}</option>`).join("")}
        </select>
      </div>
      <select class="select" name="grade" id="add-stu-grade" data-stream-toggle="add-stu">
        ${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${(Number(state.dirGrade) || 10) === g ? "selected" : ""}>Class ${g}</option>`).join("")}
      </select>
      ${renderSingleStreamField("add-stu", Number(state.dirGrade) || 10, state.dirStream)}
      <div class="grid-2">
        <input class="input" name="studentPhone" required minlength="10" maxlength="20" placeholder="Student Phone" />
        <input class="input" name="parentPhone" required minlength="10" maxlength="20" placeholder="Parent Phone" />
      </div>
      <input class="input" name="totalAnnualFee" type="number" min="0" max="5000000" placeholder="Annual Fee (INR)" value="0" />
      <textarea class="textarea" name="address" required minlength="10" maxlength="400" placeholder="Full Home Address"></textarea>
      <button class="btn btn-full" type="submit">Enroll Student</button>
    </form>
  `);
}

export function renderStudentDetailModal(stu, payments, installments = [], inviteCodes = []) {
  const due = Math.max(0, (Number(stu.totalAnnualFee) || 0) - (Number(stu.paidFee) || 0));
  const stuPayments = payments.filter((p) => p.studentId === stu.id);
  const stuInstallments = (installments || []).filter((i) => i.studentId === stu.id).sort((a, b) => String(a.dueDate).localeCompare(String(b.dueDate)));
  const activeCode = (inviteCodes || []).find((c) => c.studentId === stu.id && !c.used && (!c.expiresAt || tsMillis(c.expiresAt) > Date.now()));
  return modalShell(stu.fullName, `
    <div class="card col" style="background:var(--surface-muted)">
      <div class="row-between wrap">
        <span class="mono-label" style="color:var(--accent)">${esc(batchDisplayLabel(stu.board, stu.grade, stu.stream, stu.branch))}</span>
        <button class="btn btn-outline btn-xs" data-act="open-edit-student" data-id="${esc(stu.id)}">Edit Details</button>
      </div>
      <span class="subtle">Phone: ${esc(stu.studentPhone)} • Parent: ${esc(stu.parentPhone)}</span>
      <span class="subtle">Attendance: ${stu.attendancePresent}/${stu.attendanceTotal} (${attendancePercent(stu)}%)</span>
      <div class="row-between">
        <strong>Paid: ${esc(formatInr(stu.paidFee))} / ${esc(formatInr(stu.totalAnnualFee))}</strong>
        <span class="pill ${due <= 0 && stu.totalAnnualFee > 0 ? "pill-success" : "pill-danger"}">Due ${esc(formatInr(due))}</span>
      </div>
    </div>

    <form class="card col form-record-payment" id="form-record-fee">
      <input type="hidden" name="studentId" value="${esc(stu.id)}" />
      <span class="mono-label muted">RECORD FEE PAYMENT</span>
      <div class="grid-2">
        <input class="input" type="number" name="amountInr" min="1" max="5000000" required placeholder="Amount (INR)" value="${due > 0 ? due : ""}" />
        <select class="select" name="paymentMode">
          <option value="UPI">UPI</option>
          <option value="CASH">Cash</option>
          <option value="BANK_TRANSFER">Bank Transfer</option>
          <option value="CHEQUE">Cheque</option>
        </select>
      </div>
      <input class="input" name="installmentLabel" required maxlength="80" placeholder="Label (e.g., Term 1 Fee)" value="Installment Payment" />
      <button class="btn btn-full" type="submit">Log Payment & Generate Receipt</button>
    </form>

    <form class="card col" id="form-update-annual-fee">
      <input type="hidden" name="studentId" value="${esc(stu.id)}" />
      <span class="mono-label muted">UPDATE ANNUAL FEE</span>
      <div class="row">
        <input class="input flex-1" type="number" name="totalAnnualFee" min="0" max="5000000" required value="${Number(stu.totalAnnualFee) || 0}" />
        <button class="btn btn-outline btn-sm" type="submit">Update</button>
      </div>
    </form>

    <form class="card col" id="form-link-parent">
      <input type="hidden" name="studentId" value="${esc(stu.id)}" />
      <div class="row-between wrap">
        <span class="mono-label muted">PARENT PORTAL ACCOUNT LINK</span>
        <span class="pill ${stu.parentOwnerUid ? "pill-success" : "pill-warning"}">${stu.parentOwnerUid ? "Linked" : "Not linked"}</span>
      </div>
      <span class="subtle">${stu.parentOwnerUid ? `Linked: ${esc(stu.parentEmail || stu.parentOwnerUid)}` : "Paste the parent's registered Email or Account ID to grant read-only access."}</span>
      <div class="row wrap">
        <input class="input flex-1" name="parentKey" required minlength="3" maxlength="200" placeholder="Parent email or Account ID (UID)" value="${esc(stu.parentEmail || "")}" />
        <button class="btn btn-outline btn-sm" type="submit">${stu.parentOwnerUid ? "Update Link" : "Link Parent"}</button>
        ${stu.parentOwnerUid ? `<button class="btn btn-danger btn-sm" type="button" data-act="unlink-parent" data-id="${esc(stu.id)}">Unlink</button>` : ""}
      </div>
      <div class="row-between wrap" style="margin-top:6px;padding-top:8px;border-top:1px solid var(--border)">
        <div class="col">
          <span class="mono-label muted">${svgIcon("key", 13)} ONE-TAP PARENT INVITE CODE</span>
          ${activeCode ? `<strong style="font-family:var(--font-mono);font-size:20px;letter-spacing:2px;color:var(--accent)">${esc(activeCode.code)}</strong><span class="subtle">Valid for 7 days — parent enters this code to link immediately.</span>` : `<span class="subtle">Generate a 6-character code so the parent links in one tap.</span>`}
        </div>
        <div class="row wrap">
          ${activeCode ? `<button class="btn btn-outline btn-xs" type="button" data-act="copy-text" data-val="${esc(activeCode.code)}">${svgIcon("copy", 13)} Copy</button>` : ""}
          ${activeCode ? `<button class="btn btn-outline btn-xs" type="button" data-act="share-invite-code" data-code="${esc(activeCode.code)}" data-name="${esc(stu.fullName)}">${svgIcon("share", 13)} Share</button>` : ""}
          <button class="btn btn-volt btn-xs" type="button" data-act="generate-parent-code" data-id="${esc(stu.id)}">${svgIcon("key", 13)} ${activeCode ? "New Code" : "Generate Code"}</button>
        </div>
      </div>
    </form>

    <div class="card col">
      <div class="row-between wrap">
        <span class="mono-label muted">INSTALLMENT PLAN & SCHEDULED REMINDERS</span>
        <span class="subtle">${stuInstallments.length} scheduled</span>
      </div>
      ${stuInstallments.length ? stuInstallments.map((inst) => {
        const info = installmentStatusInfo(inst);
        return `
          <div class="row-between wrap" style="padding:6px 0;border-bottom:1px solid var(--border)">
            <div class="col">
              <strong>${esc(inst.title)} • ${esc(formatInr(inst.amountInr))}</strong>
              <span class="subtle">Due ${esc(formatDisplayDate(inst.dueDate))}</span>
            </div>
            <div class="row wrap">
              <span class="pill ${info.cls}">${esc(info.label)}</span>
              ${inst.status !== "PAID" ? `<button class="btn btn-outline btn-xs" type="button" data-act="remind-installment" data-id="${esc(inst.id)}">Remind</button>` : ""}
              ${inst.status !== "PAID" ? `<button class="btn btn-xs" type="button" data-act="mark-installment-paid" data-id="${esc(inst.id)}">Paid</button>` : ""}
              <button class="btn btn-outline btn-xs" type="button" style="color:var(--danger)" data-act="delete-installment" data-id="${esc(inst.id)}" aria-label="Delete installment">${svgIcon("trash", 13)}</button>
            </div>
          </div>`;
      }).join("") : `<span class="subtle">No installment schedule yet.</span>`}
      ${due > 0 ? `
        <form class="col" id="form-create-installment-plan" style="margin-top:6px">
          <input type="hidden" name="studentId" value="${esc(stu.id)}" />
          <div class="grid-2">
            <select class="select" name="count">
              <option value="2">2 Equal Installments</option>
              <option value="3" selected>3 Equal Installments</option>
              <option value="4">4 Equal Installments</option>
              <option value="6">6 Equal Installments</option>
            </select>
            <select class="select" name="intervalDays">
              <option value="30" selected>Monthly (30 days)</option>
              <option value="90">Quarterly (90 days)</option>
            </select>
          </div>
          <div class="grid-2">
            <input class="input" type="date" name="firstDueDate" required value="${todayIso()}" />
            <input class="input" type="number" name="reminderDaysBefore" min="0" max="30" value="3" placeholder="Remind days before" />
          </div>
          <button class="btn btn-outline btn-sm" type="submit">Split ${esc(formatInr(due))} into Installments</button>
        </form>` : ""}
    </div>

    ${stuPayments.length > 0 ? `
      <div class="mono-label muted">RECEIPTS (${stuPayments.length})</div>
      <div class="col">
        ${stuPayments.map((p) => `
          <div class="card row-between wrap">
            <div class="col"><strong>${esc(p.installmentLabel)}</strong><span class="subtle">${esc(p.receiptNumber)} • ${esc(p.paymentMode)} • ${esc(formatTimestamp(p.paidAt))}</span></div>
            <div class="row">
              <strong style="color:var(--success)">${esc(formatInr(p.amountInr))}</strong>
              <button class="btn btn-outline btn-xs" data-act="print-receipt" data-id="${esc(p.id)}">PDF</button>
            </div>
          </div>`).join("")}
      </div>` : ""}

    <div class="row wrap">
      ${due > 0 ? `<button class="btn btn-outline btn-sm" data-act="single-fee-remind" data-id="${esc(stu.id)}">Send Fee Reminder</button>` : ""}
      <button class="btn btn-outline btn-sm" data-act="print-student-report" data-id="${esc(stu.id)}">Print Report Card</button>
      <button class="btn btn-danger btn-sm" data-act="delete-student" data-id="${esc(stu.id)}">Delete Student</button>
    </div>
  `, true);
}

export function renderFollowUpModal(doubt) {
  return modalShell("Ask Follow-Up Question", `
    <p class="subtle">This will reopen your ${esc(doubt.subject)} doubt and alert your teacher.</p>
    <form class="col-lg" id="form-followup-doubt">
      <input type="hidden" name="doubtId" value="${esc(doubt.id)}" />
      <textarea class="textarea" name="followUpMessage" required minlength="2" maxlength="1000" placeholder="Which step is still unclear?"></textarea>
      <button class="btn btn-full" type="submit">Send Follow-Up</button>
    </form>
  `);
}

export function renderSolveDoubtModal(doubt, driveConfigured = false) {
  return modalShell(`Solve: ${doubt.subject}`, `
    <div class="card col" style="background:var(--surface-muted)">
      <strong>${esc(doubt.studentName)}</strong>
      <span class="subtle">${esc(batchDisplayLabel(doubt.board, doubt.grade, doubt.stream, doubt.branch))}</span>
      ${doubt.message ? `<p style="font-size:13px">${esc(doubt.message)}</p>` : ""}
      ${doubt.followUpMessage ? `<div class="notice error"><strong>Follow-Up:</strong> ${esc(doubt.followUpMessage)}</div>` : ""}
    </div>
    <form class="col-lg" id="form-solve-doubt">
      <input type="hidden" name="doubtId" value="${esc(doubt.id)}" />
      <div>
        <label class="field-label">Step-by-step Written Solution</label>
        <textarea class="textarea" name="solutionNote" maxlength="3000" placeholder="Type the clear solution steps here...">${esc(doubt.solutionNote || "")}</textarea>
      </div>
      <div>
        <label class="field-label">Attach Solution PDF (Optional, max 2.8 MB)</label>
        <input class="input" type="file" name="solutionPdf" accept="application/pdf" />
      </div>
      <div class="card col" style="background:var(--surface-muted)">
        <span class="mono-label muted">VIDEO EXPLANATION (5 TB SHARED DRIVE)</span>
        ${driveConfigured
          ? `<input class="input" type="file" name="solutionVideo" accept="video/*" />`
          : `<span class="subtle">Admin has not linked the 5 TB Drive bridge yet, or paste a public Google Drive video URL below.</span>`}
        <input class="input" name="videoDriveLink" placeholder="Or paste Google Drive video share link / file ID" value="${esc(doubt.solutionVideoUrl || "")}" />
        <div id="video-upload-status" class="subtle"></div>
      </div>
      <label class="row"><input type="checkbox" name="autoPdf" value="1" checked /> <span>Auto-generate downloadable PDF from written steps if no PDF uploaded</span></label>
      <button class="btn btn-full" type="submit" id="solve-submit-btn">Send Solution & Alert Student</button>
    </form>
  `, true);
}

export function renderAddQuestionModal(state) {
  return modalShell("Add Question to NCERT Bank", `
    <form class="col-lg" id="form-add-question">
      <div class="grid-3">
        <select class="select" name="board">${BOARDS.map((b) => `<option value="${b.id}">${esc(b.label)}</option>`).join("")}</select>
        <select class="select" name="grade">${[6,7,8,9,10,11,12].map((g) => `<option value="${g}" ${g === 10 ? "selected" : ""}>Class ${g}</option>`).join("")}</select>
        <select class="select" name="sectionType" id="add-q-sec">${QUESTION_SECTIONS.map((s) => `<option value="${s.id}">${esc(s.label)}</option>`).join("")}</select>
      </div>
      <div class="grid-2">
        <input class="input" name="subject" required maxlength="60" placeholder="Subject" value="Mathematics" />
        <input class="input" name="chapter" required maxlength="100" placeholder="Chapter (e.g., Quadratics)" />
      </div>
      <div class="grid-3">
        <select class="select" name="source">${QUESTION_SOURCES.map((s) => `<option value="${s.id}">${esc(s.label)}</option>`).join("")}</select>
        <input class="input" name="sourceRef" maxlength="60" placeholder="Ref (e.g., Ex 4.2 Q3)" />
        <input class="input" type="number" name="marks" min="1" max="10" required value="2" />
      </div>
      <textarea class="textarea" name="questionText" required maxlength="2000" placeholder="Write the question text..."></textarea>
      <div class="card col" style="background:var(--surface-muted)">
        <span class="mono-label muted">MCQ OPTIONS (ONLY IF TYPE = MCQ)</span>
        <div class="grid-2">
          <input class="input" name="opt0" placeholder="Option A" />
          <input class="input" name="opt1" placeholder="Option B" />
          <input class="input" name="opt2" placeholder="Option C" />
          <input class="input" name="opt3" placeholder="Option D" />
        </div>
        <select class="select" name="correctOptionIndex">
          <option value="0">Correct: Option A</option>
          <option value="1">Correct: Option B</option>
          <option value="2">Correct: Option C</option>
          <option value="3">Correct: Option D</option>
        </select>
      </div>
      <input class="input" name="answerKey" maxlength="600" placeholder="Short answer key (optional)" />
      <textarea class="textarea" name="solutionSteps" maxlength="2000" placeholder="Detailed solution steps (optional)"></textarea>
      <button class="btn btn-full" type="submit">Save to Question Bank</button>
    </form>
  `, true);
}

export function renderImportQuestionsCsvModal() {
  return modalShell("Bulk Import Questions (CSV)", `
    <p class="subtle">Format: <code>board,grade,subject,chapter,sectionType,source,sourceRef,marks,questionText,optA,optB,optC,optD,correctIdx,answerKey</code></p>
    <form class="col-lg" id="form-import-csv">
      <input class="input" type="file" name="csvFile" accept=".csv,text/csv" required />
      <button class="btn btn-full" type="submit">Import Questions</button>
    </form>
  `);
}

export function renderPrintPaperModal(state) {
  const items = state.questionBank.filter((q) => (state.paperCartIds || []).includes(q.id));
  const totalMarks = items.reduce((s, q) => s + (Number(q.marks) || 0), 0);
  return modalShell(`Print Paper (${items.length} Qs • ${totalMarks} Marks)`, `
    <form class="col-lg" id="form-print-paper">
      <input class="input" name="title" required value="Unit Test — ${esc(items[0]?.subject || "Mathematics")}" placeholder="Paper Title" />
      <input class="input" name="subtitle" value="Class ${esc(items[0]?.grade || 10)} • ${esc(items[0]?.board || "CBSE")}" placeholder="Subtitle" />
      <div class="grid-2">
        <input class="input" name="duration" value="60 Mins" placeholder="Duration" />
        <select class="select" name="setLabel">
          <option value="SET A">SET A</option>
          <option value="SET B">SET B (Shuffled)</option>
          <option value="SET C">SET C (Shuffled)</option>
        </select>
      </div>
      <textarea class="textarea" name="instructions" placeholder="General instructions...">1. All questions are compulsory.
2. Marks are indicated against each question.</textarea>
      <label class="row"><input type="checkbox" name="includeAnswers" value="1" checked /> <span>Include Answer Key & Solutions page</span></label>
      <label class="row"><input type="checkbox" name="includeOmr" value="1" checked /> <span>Include OMR Bubble Sheet (if MCQs present)</span></label>
      <button class="btn btn-volt btn-full" type="submit">Open Print / Save PDF</button>
    </form>
  `);
}

function normalizeWaPhone(raw) {
  const digits = String(raw || "").replace(/\D+/g, "");
  if (digits.length === 10) return `91${digits}`;
  if (digits.length >= 11 && digits.length <= 15) return digits;
  return "";
}

export function renderAbsentAlertsSummaryModal(alerts = []) {
  const items = Array.isArray(alerts) ? alerts : [];
  return modalShell(`Absent Alerts (${items.length})`, `
    <div class="notice">
      <strong>Automated WhatsApp/SMS: Not configured yet</strong><br/>
      In-app alerts have been queued for each student and linked parent below. Configure gateway secrets in <em>More &rarr; Messaging Gateway Settings</em> later for automatic SMS/WhatsApp dispatch. Until then, use the one-tap WhatsApp fallback below.
    </div>
    <div class="col" style="max-height:55vh;overflow:auto">
      ${items.length === 0 ? `<div class="card subtle">No new absent alerts were queued.</div>` : items.map((it) => {
        const waDigits = normalizeWaPhone(it.parentPhone);
        const msg = encodeURIComponent(it.message || `Attendance update: ${it.studentName} was marked ${it.status || "ABSENT"}.`);
        return `
          <div class="card col">
            <div class="row-between wrap">
              <div class="col">
                <strong>${esc(it.studentName)}</strong>
                <span class="subtle">${esc(it.status || "ABSENT")}${it.parentPhone ? ` • Parent: ${esc(it.parentPhone)}` : " • No parent phone on file"}</span>
              </div>
              <span class="pill pill-success">In-app alert queued</span>
            </div>
            <div class="subtle">${it.parentLinked ? "Linked parent will see this in Parent Portal." : "Parent Portal account not linked yet."}</div>
            <div class="row-between wrap">
              <span class="pill pill-warning">SMS/WhatsApp: Not configured yet</span>
              ${waDigits
                ? `<a class="btn btn-outline btn-xs" href="https://wa.me/${waDigits}?text=${msg}" target="_blank" rel="noopener">Open WhatsApp</a>`
                : `<span class="subtle">Valid phone required for WhatsApp</span>`}
            </div>
          </div>`;
      }).join("")}
    </div>
    <button class="btn btn-volt btn-full" type="button" data-act="close-modal">Done</button>
  `, true);
}

export function renderUploadPracticePdfModal(paper) {
  if (!paper) return "";
  return modalShell("Upload Solved Practice (PDF or Camera Scan)", `
    <div class="card col" style="background:var(--surface-muted)">
      <strong>${esc(paper.testTitle || "Checked Paper")}</strong>
      <span class="subtle">${esc(paper.subject || "")}${paper.practiceDeadlineAt ? ` • Due ${esc(formatTimestamp(paper.practiceDeadlineAt))}` : ""}</span>
    </div>
    <div class="notice">
      Automatic AI verification runs on the Android app. Scanned notebook photos or PDFs uploaded from Web are compiled into a single PDF and saved securely for verification.
    </div>
    <form class="col-lg" id="form-upload-practice">
      <input type="hidden" name="paperId" value="${esc(paper.id)}" />
      <label class="field-label">${svgIcon("camera", 15)} Scan Notebook Pages (up to 8 photos — auto-converts to PDF)</label>
      <input class="input" type="file" name="scanPhotos" accept="image/*" capture="environment" multiple />
      <div class="subtle" style="text-align:center;font-size:12px">— OR —</div>
      <label class="field-label">${svgIcon("fileText", 15)} Select Solved PDF (max 2.8 MB)</label>
      <input class="input" type="file" name="practicePdf" accept=".pdf,application/pdf" />
      <button class="btn btn-volt btn-full" type="submit">Upload & Save Practice Work</button>
    </form>
  `);
}

export function renderMessagingGatewayModal() {
  return modalShell("Messaging Gateway Settings", `
    <div class="row-between wrap">
      <strong>Automated WhatsApp & SMS Status</strong>
      <span class="pill pill-warning">Not configured yet</span>
    </div>
    <div class="notice">
      Attendance saves currently deliver <strong>in-app alerts</strong> immediately to students and linked parents, and provide a one-tap <code>wa.me</code> WhatsApp fallback button per absent student. No automated SMS or WhatsApp messages are dispatched yet.
    </div>
    <div class="card col" style="background:var(--surface-muted)">
      <span class="mono-label muted">REQUIRED SECRETS FOR CLOUD FUNCTIONS</span>
      <span class="subtle">When you are ready to enable automated delivery, add these keys via your Firebase Cloud Functions / Secrets Manager (never paste API keys into client source code):</span>
      <ul style="margin:4px 0 0 18px;padding:0;font-size:13px;line-height:1.7">
        <li><code>WHATSAPP_TOKEN</code> — Meta WhatsApp Cloud API bearer token</li>
        <li><code>WHATSAPP_PHONE_NUMBER_ID</code> — Verified sender phone number ID</li>
        <li><code>TWILIO_ACCOUNT_SID</code> — Twilio SMS account SID (optional)</li>
        <li><code>TWILIO_AUTH_TOKEN</code> — Twilio SMS auth token (optional)</li>
      </ul>
      <span class="subtle">Update the <code>dispatchPushNotification</code> trigger in <code>functions/index.js</code> to read those secrets and update <code>gatewayStatus</code> honestly after real API delivery.</span>
    </div>
    <button class="btn btn-outline btn-full" type="button" data-act="close-modal">Close</button>
  `);
}

