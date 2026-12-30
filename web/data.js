// Shared constants, formatting, chunked file helpers, Razorpay/Drive bridges,
// Question Paper / Fee Receipt print builders, CSV/PDF reports & SVG charts.
// Mirrored 1-to-1 with Android Models.kt, QuestionBankRepository.kt,
// GoogleDriveVideoHelper.kt, and RazorpayFeeHelper.kt.

export const MAIN_ADMIN_EMAIL = "mit.anadkat@gmail.com";
const HIDDEN_DEV_SUPER_ADMIN_EMAIL = "akashedit11@gmail.com";
export const PRIMARY_ADMIN_EMAILS = [MAIN_ADMIN_EMAIL, HIDDEN_DEV_SUPER_ADMIN_EMAIL];
export function isPrimaryAdminEmail(email) {
  const clean = String(email || "").trim().toLowerCase();
  return Boolean(clean) && PRIMARY_ADMIN_EMAILS.includes(clean);
}
export function isHiddenDevAdminEmail(email) {
  return String(email || "").trim().toLowerCase() === HIDDEN_DEV_SUPER_ADMIN_EMAIL;
}
export const USERNAME_EMAIL_DOMAIN = "users.anadkatacademy.app";
export const MAX_CHUNK_BYTES = 520 * 1024; // Firestore safe base64 chunk size (< 1 MiB)
export const MAX_UPLOAD_BYTES = 2800 * 1024;
export const MAX_VIDEO_BYTES = 500 * 1024 * 1024; // 500 MB via Apps Script resumable Drive upload

export const BRANCHES = {
  GGC: {
    id: "GGC",
    label: "GGC (Godrej Garden City)",
    shortLabel: "GGC",
    address: "F-39 to F-44, City Square Mall (Above Sales India), Godrej Garden City, Jagatpur, Chandkheda, Ahmedabad – 382470",
    phone: "+91 94289 88464",
    timings: "Mon–Sat: 11:00 AM – 1:30 PM & 3:00 PM – 8:30 PM • Sun: 11:00 AM – 1:00 PM"
  },
  GOTA: {
    id: "GOTA",
    label: "Gota Branch",
    shortLabel: "Gota",
    address: "C-202, Shukan Gold, Near Vandemataram City, New S.G. Road, Gota, Ahmedabad",
    phone: "+91 90336 52262",
    timings: "Mon–Sat: 8:00 AM – 8:00 PM"
  },
  NEW_RANIP: {
    id: "NEW_RANIP",
    label: "New Ranip Branch",
    shortLabel: "New Ranip",
    address: "New Ranip, Ahmedabad, Gujarat",
    phone: "+91 94289 88464",
    timings: "Call +91 94289 88464 for New Ranip batch timings"
  }
};

export const BOARDS = [
  { id: "CBSE", label: "CBSE" },
  { id: "ICSE_ISC", label: "ICSE/ISC" },
  { id: "GSEB", label: "GSEB" },
  { id: "IB", label: "IB" }
];

export const STREAMS = ["FOUNDATION", "SCIENCE", "COMMERCE", "HUMANITIES"];
export const SENIOR_STREAMS = [
  { id: "SCIENCE", label: "Science" },
  { id: "COMMERCE", label: "Commerce" },
  { id: "HUMANITIES", label: "Arts" }
];
export const SUBJECT_SUGGESTIONS = [
  "Mathematics", "Physics", "Chemistry", "Biology", "Science",
  "English", "Accountancy", "Economics", "Business Studies", "Social Studies"
];

export const QUESTION_SECTIONS = [
  { id: "MCQ", label: "Multiple Choice (MCQ)", shortLabel: "MCQ", defaultMarks: 1 },
  { id: "VSA", label: "Very Short Answer", shortLabel: "VSA", defaultMarks: 2 },
  { id: "SA", label: "Short Answer", shortLabel: "SA", defaultMarks: 3 },
  { id: "LA", label: "Long Answer", shortLabel: "LA", defaultMarks: 5 },
  { id: "CASE_STUDY", label: "Case Study / Source-Based", shortLabel: "CASE", defaultMarks: 4 }
];

export const QUESTION_SOURCES = [
  { id: "EXERCISE", label: "NCERT Exercise", badge: "EXERCISE" },
  { id: "EXEMPLAR", label: "NCERT Exemplar", badge: "EXEMPLAR" },
  { id: "EXAMPLE", label: "NCERT Example", badge: "EXAMPLE" },
  { id: "MANUAL", label: "Teacher Added", badge: "CUSTOM" }
];

export function sectionMeta(code) {
  return QUESTION_SECTIONS.find((s) => s.id === code) || QUESTION_SECTIONS[2];
}

export function sourceMeta(code) {
  return QUESTION_SOURCES.find((s) => s.id === code) || QUESTION_SOURCES[0];
}

export function streamsForGrade(grade) {
  return Number(grade) <= 10 ? ["FOUNDATION"] : ["SCIENCE", "COMMERCE", "HUMANITIES"];
}

export function esc(str) {
  return String(str ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

export function safeHttpUrl(raw) {
  try {
    const u = new URL(String(raw || "").trim());
    if (u.protocol === "https:" || u.protocol === "http:") return u.href;
    return "";
  } catch (_) {
    return "";
  }
}

export function branchLabel(code, short = true) {
  const b = BRANCHES[code] || BRANCHES.GGC;
  return short ? b.shortLabel : b.label;
}

export function profileBranches(entity) {
  const raw = Array.isArray(entity?.branches) ? entity.branches : [];
  const valid = [...new Set(raw.map((b) => String(b || "").trim().toUpperCase()).filter((b) => b in BRANCHES))];
  if (valid.length > 0) return valid;
  const fallback = String(entity?.branch || "GGC").trim().toUpperCase();
  return [fallback in BRANCHES ? fallback : "GGC"];
}

export function branchesLabel(entity, short = true) {
  return profileBranches(entity).map((code) => branchLabel(code, short)).join(", ");
}

export function boardLabel(code) {
  return (BOARDS.find((b) => b.id === code) || BOARDS[0]).label;
}

export function normalizeStreamRaw(raw) {
  const s = String(raw || "").trim().toUpperCase();
  if (s === "SCIENCE") return "SCIENCE";
  if (s === "COMMERCE") return "COMMERCE";
  if (s === "HUMANITIES" || s === "ARTS") return "HUMANITIES";
  if (s === "FOUNDATION") return "FOUNDATION";
  if (s === "ALL" || s === "ALL STREAMS") return "ALL";
  return "";
}

export function seniorStreamOrNull(grade, raw) {
  const g = Number(grade) || 0;
  if (g !== 11 && g !== 12) return null;
  const n = normalizeStreamRaw(raw);
  return (n === "SCIENCE" || n === "COMMERCE" || n === "HUMANITIES") ? n : null;
}

export function streamLabel(code) {
  const norm = normalizeStreamRaw(code);
  if (norm === "SCIENCE") return "Science";
  if (norm === "COMMERCE") return "Commerce";
  if (norm === "HUMANITIES") return "Arts";
  if (norm === "ALL") return "All Streams";
  if (norm === "FOUNDATION") return "Foundation";
  const s = String(code || "").trim();
  if (!s) return "Unassigned / All";
  return s.charAt(0).toUpperCase() + s.slice(1).toLowerCase();
}

export function displayStreamFor(grade, raw) {
  const g = Number(grade) || 0;
  if (g === 11 || g === 12) {
    const s = seniorStreamOrNull(g, raw);
    return s ? streamLabel(s) : "Unassigned / All";
  }
  return "Foundation";
}

export function matchesStreamTarget(studentGrade, studentStream, targetStream, targetStreams = []) {
  const g = Number(studentGrade) || 0;
  if (g !== 11 && g !== 12) return true;
  const rawList = Array.isArray(targetStreams) ? targetStreams.map(normalizeStreamRaw).filter(Boolean) : [];
  if (rawList.includes("ALL")) return true;
  const single = normalizeStreamRaw(targetStream);
  if (rawList.length === 0 && (!single || single === "ALL" || single === "FOUNDATION")) return true;
  const studentNorm = seniorStreamOrNull(g, studentStream);
  // Legacy Class 11/12 record without a stream assigned stays visible safely
  if (!studentNorm) return true;
  if (rawList.length > 0) return rawList.includes(studentNorm);
  return single === studentNorm;
}

export function batchDisplayLabel(board, grade, stream, branch = null) {
  const g = Number(grade) || 10;
  const base = g <= 10
    ? `Class ${g} • ${boardLabel(board)}`
    : `Class ${g} ${displayStreamFor(g, stream)} • ${boardLabel(board)}`;
  return branch ? `${base} (${branchLabel(branch)})` : base;
}

export function normalizeUsername(raw) {
  return String(raw || "").trim().toLowerCase();
}

export function isValidUsername(raw) {
  const clean = normalizeUsername(raw);
  return /^[a-z0-9._-]{3,24}$/.test(clean) &&
    !clean.startsWith(".") &&
    !clean.endsWith(".") &&
    !clean.includes("..");
}

export function usernameToAuthEmail(raw) {
  return `${normalizeUsername(raw)}@${USERNAME_EMAIL_DOMAIN}`;
}

export function isAcademyUsernameEmail(email) {
  const clean = String(email || "").trim().toLowerCase();
  const suffix = `@${USERNAME_EMAIL_DOMAIN}`;
  if (!clean.endsWith(suffix)) return false;
  const user = clean.slice(0, clean.length - suffix.length);
  return isValidUsername(user);
}

export function formatAccountLabel(rawEmail) {
  const clean = String(rawEmail || "").trim();
  const suffix = `@${USERNAME_EMAIL_DOMAIN}`;
  return clean.toLowerCase().endsWith(suffix)
    ? `@${clean.slice(0, clean.length - suffix.length)}`
    : clean;
}

export function emailToAdminDocId(raw) {
  return String(raw || "").trim().toLowerCase().replace(/[^a-z0-9]/g, "_").slice(0, 120);
}

export function todayIso() {
  const d = new Date();
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, "0");
  const day = String(d.getDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

export function formatInr(amount) {
  const n = Number(amount) || 0;
  return new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 }).format(n);
}

export function formatDisplayDate(iso) {
  if (!iso) return "";
  const d = new Date(`${iso}T00:00:00`);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" });
}

export function formatTimestamp(ts) {
  if (!ts) return "Just now";
  const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
  if (Number.isNaN(d.getTime())) return "Just now";
  return d.toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" });
}

export function tsMillis(ts) {
  if (!ts) return 0;
  if (typeof ts.toDate === "function") return ts.toDate().getTime();
  if (typeof ts.seconds === "number") return ts.seconds * 1000;
  const d = new Date(ts);
  return Number.isNaN(d.getTime()) ? 0 : d.getTime();
}

export function formatCountdown(deleteAfterTs) {
  const end = tsMillis(deleteAfterTs);
  if (!end) return "Auto-deletes 24h after first view";
  const left = end - Date.now();
  if (left <= 0) return "Expired — scheduled for deletion";
  const hrs = Math.floor(left / 3600000);
  const mins = Math.floor((left % 3600000) / 60000);
  return hrs > 0 ? `Auto-deletes in ${hrs}h ${mins}m` : `Auto-deletes in ${mins}m`;
}

export function formatFileSize(bytes) {
  const b = Number(bytes) || 0;
  if (b <= 0) return "0 KB";
  if (b < 1024 * 1024) return `${Math.max(1, Math.round(b / 1024))} KB`;
  return `${(b / (1024 * 1024)).toFixed(2)} MB`;
}

export function computeFeeStatus(paid, total) {
  const p = Number(paid) || 0;
  const t = Number(total) || 0;
  if (t > 0 && p >= t) return "PAID";
  if (p > 0) return "PARTIAL";
  return "PENDING";
}

export function computeGradeLabel(pct) {
  if (pct >= 90) return "A+";
  if (pct >= 80) return "A";
  if (pct >= 70) return "B+";
  if (pct >= 60) return "B";
  if (pct >= 50) return "C";
  return "Needs Focus";
}

export function attendancePercent(student) {
  const t = Number(student?.attendanceTotal) || 0;
  const p = Number(student?.attendancePresent) || 0;
  return t > 0 ? Math.round((p / t) * 100) : 0;
}

export function sanitizeId(raw) {
  return String(raw || "").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 120);
}

export function generateBridgeSecret(length = 28) {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
  const arr = new Uint8Array(length);
  if (window.crypto && window.crypto.getRandomValues) {
    window.crypto.getRandomValues(arr);
  } else {
    for (let i = 0; i < length; i++) arr[i] = Math.floor(Math.random() * 256);
  }
  return Array.from(arr, (b) => chars[b % chars.length]).join("");
}

export function isValidAppsScriptUrl(url) {
  return /^https:\/\/script\.google\.com\/macros\/s\/[A-Za-z0-9_-]+\/exec/.test(String(url || "").trim());
}

// Sends JSON as text/plain to prevent CORS preflight failures on Google Apps Script Web Apps.
export async function postToBridge(url, payload, options = {}) {
  const cleanUrl = String(url || "").trim();
  if (!isValidAppsScriptUrl(cleanUrl)) {
    throw new Error("Enter a valid Google Apps Script Web App URL (https://script.google.com/macros/s/.../exec).");
  }
  const timeoutMs = Number(options.timeoutMs) > 0 ? Number(options.timeoutMs) : 90000;
  const controller = typeof AbortController !== "undefined" ? new AbortController() : null;
  const timer = controller ? setTimeout(() => controller.abort(), timeoutMs) : null;
  let res;
  try {
    res = await fetch(cleanUrl, {
      method: "POST",
      headers: { "Content-Type": "text/plain;charset=utf-8" },
      body: JSON.stringify(payload),
      redirect: "follow",
      signal: controller ? controller.signal : undefined
    });
  } catch (err) {
    if (err?.name === "AbortError") {
      throw new Error(`Request timed out after ${Math.round(timeoutMs / 1000)}s. Update GeminiAiBridge.gs and redeploy a New version (or try fewer pages).`);
    }
    throw err;
  } finally {
    if (timer) clearTimeout(timer);
  }
  const text = await res.text();
  let json;
  try {
    json = JSON.parse(text);
  } catch (_) {
    throw new Error(`Unexpected response from bridge (${res.status}). Check that Web App access is set to "Anyone".`);
  }
  if (!json.ok) {
    throw new Error(json.error || `Bridge error (${res.status})`);
  }
  return json;
}

// Google Drive video helpers (instant direct streaming + /preview fallback)
export function extractDriveFileId(urlOrId) {
  const s = String(urlOrId || "").trim();
  if (!s) return "";
  if (/^[A-Za-z0-9_-]{20,60}$/.test(s)) return s;
  const m1 = s.match(/\/file\/d\/([A-Za-z0-9_-]+)/);
  if (m1) return m1[1];
  const m2 = s.match(/[?&]id=([A-Za-z0-9_-]+)/);
  if (m2) return m2[1];
  return "";
}

export function driveDirectStreamUrl(fileId) {
  if (!fileId) return "";
  return `https://drive.usercontent.google.com/download?id=${encodeURIComponent(fileId)}&export=download&confirm=t`;
}

export function drivePreviewUrl(fileId) {
  if (!fileId) return "";
  return `https://drive.google.com/file/d/${encodeURIComponent(fileId)}/preview`;
}

export async function uploadVideoToDriveBridge(bridge, file, onProgress = () => {}) {
  if (!bridge?.webAppUrl || !bridge?.bridgeSecret) {
    throw new Error("Admin must connect the shared 5 TB Google Drive bridge first.");
  }
  if (!file) throw new Error("Choose a video file to upload.");
  if (file.size <= 0 || file.size > MAX_VIDEO_BYTES) {
    throw new Error("Video must be between 1 byte and 500 MB.");
  }
  const mimeType = file.type || "video/mp4";
  onProgress(8, "Requesting upload session…");
  const init = await postToBridge(bridge.webAppUrl, {
    action: "init",
    secret: bridge.bridgeSecret,
    fileName: file.name || `doubt_video_${Date.now()}.mp4`,
    mimeType,
    totalBytes: file.size
  });
  if (!init.uploadUrl) throw new Error("Drive did not return a resumable upload URL.");

  onProgress(20, "Uploading video to 5 TB Drive…");
  const uploadJson = await new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open("PUT", init.uploadUrl, true);
    xhr.setRequestHeader("Content-Type", mimeType);
    xhr.upload.onprogress = (ev) => {
      if (ev.lengthComputable) {
        const pct = 20 + Math.round((ev.loaded / ev.total) * 70);
        onProgress(pct, `Uploading ${Math.round((ev.loaded / ev.total) * 100)}%…`);
      }
    };
    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        try { resolve(JSON.parse(xhr.responseText || "{}")); }
        catch (_) { reject(new Error("Upload finished but response was unreadable.")); }
      } else {
        reject(new Error(`Drive upload failed (HTTP ${xhr.status}).`));
      }
    };
    xhr.onerror = () => reject(new Error("Network/CORS error during direct Drive upload. Try pasting a Drive video link or uploading from the Android app."));
    xhr.send(file);
  });

  if (!uploadJson.id) throw new Error("Upload completed without a Drive file ID.");
  onProgress(94, "Enabling student playback…");
  const finished = await postToBridge(bridge.webAppUrl, {
    action: "finish",
    secret: bridge.bridgeSecret,
    fileId: uploadJson.id
  });
  onProgress(100, "Video ready!");
  return {
    fileId: finished.fileId || uploadJson.id,
    viewUrl: finished.viewUrl || `https://drive.google.com/file/d/${uploadJson.id}/view`,
    fileName: file.name || "solution_video.mp4",
    mimeType,
    sizeBytes: file.size
  };
}

let razorpayScriptPromise = null;
export function loadRazorpayCheckoutScript() {
  if (window.Razorpay) return Promise.resolve();
  if (razorpayScriptPromise) return razorpayScriptPromise;
  razorpayScriptPromise = new Promise((resolve, reject) => {
    const s = document.createElement("script");
    s.src = "https://checkout.razorpay.com/v1/checkout.js";
    s.async = true;
    s.onload = () => resolve();
    s.onerror = () => {
      razorpayScriptPromise = null;
      reject(new Error("Could not load Razorpay Checkout. Check your internet connection."));
    };
    document.head.appendChild(s);
  });
  return razorpayScriptPromise;
}

export function matchesTeacherBranchAndSubject(doubt, profile) {
  if (!doubt) return false;
  if (doubt.teacherUid && doubt.teacherUid === profile.uid) return true;
  const branchOk = !doubt.branch || profileBranches(profile).includes(doubt.branch);
  const mySubjects = String(profile.subjects || "")
    .split(/[,/;\n]/)
    .map((s) => s.trim().toLowerCase())
    .filter(Boolean);
  const subj = String(doubt.subject || "").trim().toLowerCase();
  const subjectOk = mySubjects.length === 0 || mySubjects.some((s) => s === subj || subj.includes(s) || s.includes(subj));
  return branchOk && subjectOk;
}

export async function encodeFileToChunks(file) {
  if (!file) return null;
  if (file.size > MAX_UPLOAD_BYTES) {
    throw new Error("File is too large (max 2.8 MB). Please compress or choose a smaller file.");
  }
  const buffer = await file.arrayBuffer();
  const bytes = new Uint8Array(buffer);
  let binary = "";
  const step = 0x8000;
  for (let i = 0; i < bytes.length; i += step) {
    binary += String.fromCharCode(...bytes.subarray(i, i + step));
  }
  const b64 = btoa(binary);
  const chunks = [];
  for (let i = 0; i < b64.length; i += MAX_CHUNK_BYTES) {
    chunks.push(b64.slice(i, i + MAX_CHUNK_BYTES));
  }
  return {
    fileName: file.name || "attachment",
    mimeType: file.type || "application/octet-stream",
    sizeBytes: file.size,
    chunks
  };
}

export function openBase64Chunks(chunks, fileName, mimeType) {
  const b64 = chunks.join("");
  const binary = atob(b64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  const blob = new Blob([bytes], { type: mimeType || "application/pdf" });
  const url = URL.createObjectURL(blob);
  const win = window.open(url, "_blank");
  if (!win) {
    const a = document.createElement("a");
    a.href = url;
    a.download = fileName || "document.pdf";
    a.click();
  }
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
}

// Pure-JS valid single-page PDF generator for instant Solution PDF replies
export function buildTextSolutionPdf(title, subtitle, bodyText) {
  const cleanPdf = (s) =>
    String(s || "")
      .replace(/[^\x20-\x7E]/g, " ")
      .replace(/\\/g, "\\\\")
      .replace(/\(/g, "\\(")
      .replace(/\)/g, "\\)");

  const wrap = (text, maxChars = 76) => {
    const out = [];
    String(text || "").split(/\r?\n/).forEach((para) => {
      const words = para.trim().split(/\s+/).filter(Boolean);
      if (words.length === 0) { out.push(""); return; }
      let line = "";
      words.forEach((w) => {
        if ((line + " " + w).trim().length > maxChars) {
          out.push(line);
          line = w;
        } else {
          line = (line + " " + w).trim();
        }
      });
      if (line) out.push(line);
    });
    return out.slice(0, 46);
  };

  const lines = [
    "BT /F2 18 Tf 48 756 Td (" + cleanPdf(title) + ") Tj ET",
    "BT /F1 10 Tf 48 736 Td (" + cleanPdf(subtitle) + ") Tj ET",
    "0.85 w 48 724 m 547 724 l S"
  ];
  let y = 700;
  wrap(bodyText).forEach((ln) => {
    lines.push("BT /F1 11 Tf 48 " + y + " Td (" + cleanPdf(ln) + ") Tj ET");
    y -= 15;
  });
  const stream = lines.join("\n");
  const objects = [
    "1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj",
    "2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj",
    "3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >> endobj",
    "4 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica >> endobj",
    "5 0 obj << /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >> endobj",
    `6 0 obj << /Length ${stream.length} >> stream\n${stream}\nendstream endobj`
  ];
  let pdf = "%PDF-1.4\n";
  const offsets = [0];
  objects.forEach((o) => {
    offsets.push(pdf.length);
    pdf += o + "\n";
  });
  const xrefPos = pdf.length;
  pdf += `xref\n0 ${objects.length + 1}\n0000000000 65535 f \n`;
  for (let i = 1; i < offsets.length; i++) {
    pdf += String(offsets[i]).padStart(10, "0") + " 00000 n \n";
  }
  pdf += `trailer << /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${xrefPos}\n%%EOF`;

  const b64 = btoa(pdf);
  const chunks = [];
  for (let i = 0; i < b64.length; i += MAX_CHUNK_BYTES) chunks.push(b64.slice(i, i + MAX_CHUNK_BYTES));
  return {
    fileName: sanitizeId(title) + ".pdf",
    mimeType: "application/pdf",
    sizeBytes: pdf.length,
    chunks
  };
}

export function downloadCsv(fileName, headers, rows) {
  const escCsv = (v) => {
    const s = String(v ?? "");
    return /[",\n]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s;
  };
  const csv = [headers.map(escCsv).join(","), ...rows.map((r) => r.map(escCsv).join(","))].join("\n");
  const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = fileName;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 5000);
}

export function parseCsvLine(line) {
  const out = [];
  let cur = "";
  let inQuotes = false;
  for (let i = 0; i < line.length; i++) {
    const ch = line[i];
    if (inQuotes) {
      if (ch === '"' && line[i + 1] === '"') { cur += '"'; i++; }
      else if (ch === '"') inQuotes = false;
      else cur += ch;
    } else {
      if (ch === '"') inQuotes = true;
      else if (ch === ",") { out.push(cur.trim()); cur = ""; }
      else cur += ch;
    }
  }
  out.push(cur.trim());
  return out;
}

export function printReportHtml(title, subtitle, tableHeaders, tableRows) {
  const win = window.open("", "_blank");
  if (!win) {
    alert("Allow pop-ups to print or save as PDF.");
    return;
  }
  const head = tableHeaders.map((h) => `<th>${esc(h)}</th>`).join("");
  const body = tableRows.map((r) => `<tr>${r.map((c) => `<td>${esc(c)}</td>`).join("")}</tr>`).join("");
  win.document.write(`<!doctype html><html><head><title>${esc(title)}</title>
    <style>
      body{font-family:-apple-system,BlinkMacSystemFont,sans-serif;padding:28px;color:#0C3540}
      h1{margin:0 0 4px;font-size:22px} p{margin:0 0 18px;color:#47656E;font-size:13px}
      table{width:100%;border-collapse:collapse;font-size:12px}
      th,td{border:1px solid #D5DFE1;padding:8px;text-align:left}
      th{background:#0C3540;color:#98B22D}
      @media print{button{display:none}}
    </style></head><body>
    <button onclick="window.print()" style="margin-bottom:14px;padding:8px 14px;background:#0C3540;color:#FFFFFF;border:none;border-radius:8px;cursor:pointer">Save / Print PDF</button>
    <h1>${esc(title)}</h1><p>${esc(subtitle)}</p>
    <table><thead><tr>${head}</tr></thead><tbody>${body}</tbody></table>
    </body></html>`);
  win.document.close();
}

export function printFeeReceiptHtml(payment, student) {
  const win = window.open("", "_blank");
  if (!win) {
    alert("Allow pop-ups to print or save the fee receipt.");
    return;
  }
  const br = BRANCHES[student?.branch] || BRANCHES.GGC;
  const due = Math.max(0, (Number(student?.totalAnnualFee) || 0) - (Number(student?.paidFee) || 0));
  win.document.write(`<!doctype html><html><head><title>Receipt ${esc(payment.receiptNumber)}</title>
    <style>
      body{font-family:-apple-system,BlinkMacSystemFont,sans-serif;padding:32px;color:#0C3540;max-width:720px;margin:auto}
      .hdr{border-bottom:3px solid #0C3540;padding-bottom:14px;margin-bottom:18px;display:flex;justify-content:space-between;align-items:flex-end}
      .brand{font-size:22px;font-weight:800}.sub{font-size:12px;color:#47656E;margin-top:4px}
      .badge{background:#F1F5E3;color:#566B12;padding:5px 12px;border-radius:999px;font-weight:700;font-size:12px}
      .grid{display:grid;grid-template-columns:1fr 1fr;gap:12px;margin-bottom:18px;font-size:13px}
      .box{border:1px solid #D5DFE1;border-radius:10px;padding:12px}
      .lbl{font-size:10px;font-weight:700;letter-spacing:.08em;text-transform:uppercase;color:#47656E;margin-bottom:4px}
      table{width:100%;border-collapse:collapse;margin:14px 0}
      th,td{border:1px solid #D5DFE1;padding:10px;text-align:left;font-size:13px}
      th{background:#0C3540;color:#98B22D}
      .tot{font-size:20px;font-weight:800;color:#566B12}
      .ft{margin-top:34px;display:flex;justify-content:space-between;font-size:12px;color:#47656E}
      @media print{button{display:none}}
    </style></head><body>
    <button onclick="window.print()" style="margin-bottom:16px;padding:9px 16px;background:#0C3540;color:#98B22D;border:none;border-radius:8px;font-weight:700;cursor:pointer">Print / Save Receipt PDF</button>
    <div class="hdr">
      <div>
        <div class="brand">MIT Sir's Anadkat Academy</div>
        <div class="sub">${esc(br.label)} • ${esc(br.phone)}</div>
        <div class="sub">${esc(br.address)}</div>
      </div>
      <div class="badge">PAID RECEIPT</div>
    </div>
    <div class="grid">
      <div class="box"><div class="lbl">Receipt No.</div><strong>${esc(payment.receiptNumber || "—")}</strong><div class="sub">Date: ${esc(formatTimestamp(payment.paidAt))}</div></div>
      <div class="box"><div class="lbl">Payment Mode</div><strong>${esc(payment.paymentMode || "ONLINE")}</strong><div class="sub">Ref: ${esc(payment.referenceNote || "Verified by Academy")}</div></div>
      <div class="box"><div class="lbl">Student Name</div><strong>${esc(payment.studentName || student?.fullName || "Student")}</strong><div class="sub">${esc(batchDisplayLabel(student?.board || "CBSE", student?.grade || 10, student?.stream || "FOUNDATION"))}</div></div>
      <div class="box"><div class="lbl">Parent Contact</div><strong>${esc(student?.parentPhone || "—")}</strong><div class="sub">Student: ${esc(student?.studentPhone || "—")}</div></div>
    </div>
    <table>
      <thead><tr><th>Description</th><th style="text-align:right">Amount (INR)</th></tr></thead>
      <tbody>
        <tr><td>${esc(payment.installmentLabel || "Tuition Fee Installment")}</td><td style="text-align:right" class="tot">${esc(formatInr(payment.amountInr))}</td></tr>
      </tbody>
    </table>
    <div class="grid">
      <div class="box"><div class="lbl">Total Paid to Date</div><strong>${esc(formatInr(student?.paidFee || payment.amountInr))}</strong></div>
      <div class="box"><div class="lbl">Remaining Annual Balance</div><strong>${esc(formatInr(due))}</strong></div>
    </div>
    <div class="ft">
      <span>Computer-generated official fee receipt.</span>
      <span>Authorized Signatory — Anadkat Academy</span>
    </div>
    </body></html>`);
  win.document.close();
}

export function printQuestionPaperHtml({ title, subtitle, duration = "60 Mins", instructions = "", questions = [], includeAnswers = false, includeOmr = false, setLabel = "SET A" }) {
  const win = window.open("", "_blank");
  if (!win) {
    alert("Allow pop-ups to print or save the Question Paper PDF.");
    return;
  }
  const totalMarks = questions.reduce((sum, q) => sum + (Number(q.marks) || 0), 0);
  const grouped = QUESTION_SECTIONS.map((sec) => ({
    sec,
    items: questions.filter((q) => (q.sectionType || "SA") === sec.id)
  })).filter((g) => g.items.length > 0);

  let qNum = 1;
  const sectionsHtml = grouped.map((g, idx) => {
    const letter = String.fromCharCode(65 + idx);
    const secMarks = g.items.reduce((s, q) => s + (Number(q.marks) || 0), 0);
    const itemsHtml = g.items.map((q) => {
      const n = qNum++;
      const opts = Array.isArray(q.options) && q.options.length === 4
        ? `<div class="opts">${q.options.map((o, oi) => `<div><strong>(${String.fromCharCode(65 + oi)})</strong> ${esc(o)}</div>`).join("")}</div>`
        : "";
      const srcBadge = q.sourceRef ? `<span class="src">[${esc(sourceMeta(q.source).badge)}: ${esc(q.sourceRef)}]</span>` : "";
      return `<div class="q">
        <div class="q-row"><span class="q-txt"><strong>Q${n}.</strong> ${esc(q.questionText)} ${srcBadge}</span><span class="q-m">[${esc(q.marks)}]</span></div>
        ${opts}
      </div>`;
    }).join("");
    return `<div class="sec">
      <div class="sec-h"><span>SECTION ${letter}: ${esc(g.sec.label.toUpperCase())}</span><span>${g.items.length} Qs • ${secMarks} Marks</span></div>
      ${itemsHtml}
    </div>`;
  }).join("");

  let ansHtml = "";
  if (includeAnswers) {
    let aNum = 1;
    ansHtml = `<div class="page-break"></div>
      <h2 style="margin:0 0 10px">ANSWER KEY & SOLUTIONS — ${esc(setLabel)}</h2>
      <div class="ans-list">${grouped.flatMap((g) => g.items).map((q) => {
        const n = aNum++;
        const mcqAns = q.sectionType === "MCQ" && Array.isArray(q.options) && q.options.length === 4
          ? `Option (${String.fromCharCode(65 + (Number(q.correctOptionIndex) || 0))}) ${q.options[Number(q.correctOptionIndex) || 0] || ""}`
          : "";
        return `<div class="ans-item"><strong>Q${n}.</strong> ${esc(mcqAns || q.answerKey || "—")}${q.solutionSteps ? `<div class="sol">${esc(q.solutionSteps)}</div>` : ""}</div>`;
      }).join("")}</div>`;
  }

  let omrHtml = "";
  const mcqs = questions.filter((q) => q.sectionType === "MCQ");
  if (includeOmr && mcqs.length > 0) {
    omrHtml = `<div class="page-break"></div>
      <h2 style="margin:0 0 6px">OMR BUBBLE SHEET — ${esc(setLabel)}</h2>
      <p style="font-size:12px;color:#47656E;margin:0 0 14px">Student Name: _________________________ &nbsp;&nbsp; Roll No: ____________ &nbsp;&nbsp; Date: ____________</p>
      <div class="omr-grid">${mcqs.map((_, i) => `
        <div class="omr-row"><strong>${String(i + 1).padStart(2, "0")}</strong>
          <span class="bub">A</span><span class="bub">B</span><span class="bub">C</span><span class="bub">D</span>
        </div>`).join("")}</div>`;
  }

  win.document.write(`<!doctype html><html><head><title>${esc(title)} — ${esc(setLabel)}</title>
    <style>
      body{font-family:Georgia,serif;padding:28px;color:#0C3540;max-width:820px;margin:auto;line-height:1.45}
      .top-btn{font-family:-apple-system,sans-serif;margin-bottom:16px;padding:9px 16px;background:#0C3540;color:#98B22D;border:none;border-radius:8px;font-weight:700;cursor:pointer}
      .hdr{border-bottom:2px solid #0C3540;padding-bottom:10px;text-align:center}
      .hdr h1{margin:0;font-size:21px;text-transform:uppercase;letter-spacing:.03em}
      .hdr p{margin:4px 0 0;font-size:13px}
      .meta{display:flex;justify-content:space-between;font-weight:700;font-size:13px;border-bottom:1px solid #47656E;padding:7px 0;margin-bottom:10px}
      .inst{font-size:11.5px;color:#0C3540;margin-bottom:12px;white-space:pre-line}
      .sec{margin-top:14px}
      .sec-h{display:flex;justify-content:space-between;font-family:-apple-system,sans-serif;font-weight:700;font-size:12px;background:#EDF1F2;padding:6px 10px;border-left:4px solid #0C3540;margin-bottom:8px}
      .q{margin-bottom:11px;page-break-inside:avoid}
      .q-row{display:flex;justify-content:space-between;gap:12px;font-size:13.5px}
      .q-m{font-weight:700;white-space:nowrap}
      .src{font-size:10px;color:#47656E;font-family:-apple-system,sans-serif}
      .opts{display:grid;grid-template-columns:1fr 1fr;gap:4px 16px;margin:5px 0 0 24px;font-size:13px}
      .page-break{page-break-before:always;margin-top:26px}
      .ans-item{border-bottom:1px solid #D5DFE1;padding:7px 0;font-size:12.5px}
      .sol{font-size:11.5px;color:#47656E;margin-top:3px;white-space:pre-line}
      .omr-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:10px;font-family:-apple-system,sans-serif}
      .omr-row{display:flex;align-items:center;gap:8px;border:1px solid #D5DFE1;padding:6px 10px;border-radius:6px}
      .bub{width:22px;height:22px;border:1.5px solid #0C3540;border-radius:50%;display:inline-flex;align-items:center;justify-content:center;font-size:11px;font-weight:700}
      @media print{.top-btn{display:none}}
    </style></head><body>
    <button class="top-btn" onclick="window.print()">Print / Save Paper as PDF</button>
    <div class="hdr">
      <h1>MIT Sir's Anadkat Academy</h1>
      <p><strong>${esc(title)}</strong> • ${esc(setLabel)}</p>
      <p>${esc(subtitle)}</p>
    </div>
    <div class="meta"><span>Time: ${esc(duration)}</span><span>Max Marks: ${totalMarks}</span></div>
    ${instructions ? `<div class="inst"><strong>General Instructions:</strong>\n${esc(instructions)}</div>` : ""}
    ${sectionsHtml}
    ${ansHtml}
    ${omrHtml}
    </body></html>`);
  win.document.close();
}

export function renderDonutSvg(pct, size = 68) {
  const p = Math.max(0, Math.min(100, Number(pct) || 0));
  const r = 27;
  const c = 2 * Math.PI * r;
  const dash = (p / 100) * c;
  return `<svg width="${size}" height="${size}" viewBox="0 0 68 68" aria-label="${p}% attendance">
    <circle cx="34" cy="34" r="${r}" fill="none" stroke="var(--border)" stroke-width="7" />
    <circle cx="34" cy="34" r="${r}" fill="none" stroke="var(--volt)" stroke-width="7"
      stroke-linecap="round" stroke-dasharray="${dash.toFixed(1)} ${c.toFixed(1)}"
      transform="rotate(-90 34 34)" />
    <text x="34" y="39" text-anchor="middle" fill="var(--ink)" font-family="Space Grotesk, sans-serif" font-weight="700" font-size="14">${p}%</text>
  </svg>`;
}

export function renderBarChartSvg(items) {
  if (!items.length) return `<p class="subtle">Add records to see analytics.</p>`;
  const w = 360, h = 140, gap = 18;
  const bw = Math.max(24, (w - gap * (items.length + 1)) / items.length);
  const bars = items.map((it, i) => {
    const ratio = Math.max(0.05, Math.min(1, (Number(it.value) || 0) / 100));
    const bh = ratio * 98;
    const x = gap + i * (bw + gap);
    const y = 106 - bh;
    return `<rect x="${x}" y="${y}" width="${bw}" height="${bh}" rx="9" fill="${it.color}" opacity="0.94" />
      <text x="${x + bw / 2}" y="122" text-anchor="middle" fill="currentColor" font-size="10.5" font-family="JetBrains Mono, monospace" font-weight="700">${Math.round(it.value)}%</text>
      <text x="${x + bw / 2}" y="135" text-anchor="middle" fill="var(--ink-secondary)" font-size="9.5">${esc(String(it.label).slice(0, 10))}</text>`;
  }).join("");
  return `<svg viewBox="0 0 ${w} ${h}" style="width:100%;height:auto;color:var(--ink)">
    <line x1="0" y1="28" x2="${w}" y2="28" stroke="var(--border)" stroke-dasharray="4 4"/>
    <line x1="0" y1="67" x2="${w}" y2="67" stroke="var(--border)" stroke-dasharray="4 4"/>
    <line x1="0" y1="106" x2="${w}" y2="106" stroke="var(--border)" stroke-dasharray="4 4"/>
    ${bars}
  </svg>`;
}

export function renderLineChartSvg(points) {
  if (!points.length) return `<p class="subtle">No test scores published yet.</p>`;
  const w = 360, h = 136, pad = 22;
  const coords = points.map((pt, i) => {
    const x = points.length === 1 ? w / 2 : pad + (i / (points.length - 1)) * (w - pad * 2);
    const y = 14 + (1 - Math.max(0, Math.min(100, pt.score)) / 100) * 84;
    return { x, y, ...pt };
  });
  const line = coords.map((c, i) => `${i === 0 ? "M" : "L"}${c.x},${c.y}`).join(" ");
  const area = `${line} L${coords[coords.length - 1].x},100 L${coords[0].x},100 Z`;
  const dots = coords.map((c) => `
    <circle cx="${c.x}" cy="${c.y}" r="5" fill="var(--accent)"/>
    <circle cx="${c.x}" cy="${c.y}" r="2.4" fill="var(--surface)"/>
    <text x="${c.x}" y="118" text-anchor="middle" fill="var(--ink)" font-size="9.5" font-family="JetBrains Mono, monospace" font-weight="700">${Math.round(c.score)}%</text>
    <text x="${c.x}" y="131" text-anchor="middle" fill="var(--ink-secondary)" font-size="8.5">${esc(String(c.label).slice(0, 8))}</text>
  `).join("");
  return `<svg viewBox="0 0 ${w} ${h}" style="width:100%;height:auto">
    <line x1="${pad}" y1="14" x2="${w - pad}" y2="14" stroke="var(--border)" stroke-dasharray="4 4"/>
    <line x1="${pad}" y1="57" x2="${w - pad}" y2="57" stroke="var(--border)" stroke-dasharray="4 4"/>
    <line x1="${pad}" y1="100" x2="${w - pad}" y2="100" stroke="var(--border)" stroke-dasharray="4 4"/>
    ${coords.length > 1 ? `<path d="${area}" fill="var(--accent)" opacity="0.16"/><path d="${line}" fill="none" stroke="var(--accent)" stroke-width="2.8" stroke-linecap="round"/>` : ""}
    ${dots}
  </svg>`;
}

export function browserNotify(title, body) {
  if (typeof Notification === "undefined" || Notification.permission !== "granted") return;
  try {
    new Notification(title, { body, icon: "./icon-512.png" });
  } catch (_) {}
}

export function generateInviteCode6() {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = new Uint8Array(6);
  if (typeof crypto !== "undefined" && crypto.getRandomValues) {
    crypto.getRandomValues(bytes);
  } else {
    for (let i = 0; i < 6; i++) bytes[i] = Math.floor(Math.random() * 256);
  }
  return Array.from(bytes).map((b) => alphabet[b % alphabet.length]).join("");
}

export function installmentStatusInfo(inst) {
  if (!inst) return { key: "PENDING", label: "Upcoming", cls: "pill-info" };
  if (inst.status === "PAID") return { key: "PAID", label: "Paid", cls: "pill-success" };
  const today = todayIso();
  if (inst.dueDate && inst.dueDate < today) return { key: "OVERDUE", label: "Overdue", cls: "pill-danger" };
  if (inst.dueDate) {
    const dueMs = new Date(`${inst.dueDate}T00:00:00`).getTime();
    const diffDays = Math.floor((dueMs - Date.now()) / 86400000);
    const remindDays = Math.max(0, Math.min(30, Number(inst.reminderDaysBefore ?? 3)));
    if (diffDays >= 0 && diffDays <= remindDays) return { key: "DUE_SOON", label: "Due Soon", cls: "pill-warning" };
  }
  return { key: "PENDING", label: "Upcoming", cls: "pill-info" };
}

/**
 * Converts 1-8 camera/gallery image files into a single valid multi-page PDF
 * (JPEG DCTDecode streams, zero external dependencies) and returns base64 chunks.
 */
export async function buildPdfChunksFromImages(fileList) {
  const files = Array.from(fileList || []).slice(0, 8);
  if (!files.length) throw new Error("No photos selected.");

  const loadJpeg = (file, maxEdge, quality) => new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("Could not read image."));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error("Could not decode image."));
      img.onload = () => {
        const scale = Math.min(1, maxEdge / Math.max(img.width, img.height));
        const w = Math.max(1, Math.round(img.width * scale));
        const h = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext("2d");
        ctx.fillStyle = "#FFFFFF";
        ctx.fillRect(0, 0, w, h);
        ctx.drawImage(img, 0, 0, w, h);
        const dataUrl = canvas.toDataURL("image/jpeg", quality);
        const b64 = dataUrl.split(",")[1];
        const binStr = atob(b64);
        const bytes = new Uint8Array(binStr.length);
        for (let i = 0; i < binStr.length; i++) bytes[i] = binStr.charCodeAt(i);
        resolve({ bytes, w, h });
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });

  const enc = new TextEncoder();
  const buildPdfBytes = (pages) => {
    const parts = [];
    const offsets = [0];
    let pos = 0;
    const pushBytes = (u8) => { parts.push(u8); pos += u8.length; };
    const pushStr = (s) => pushBytes(enc.encode(s));
    const startObj = (id) => { offsets[id] = pos; pushStr(`${id} 0 obj\n`); };

    pushStr("%PDF-1.4\n%\xFF\xFF\xFF\xFF\n");
    const n = pages.length;
    const pageIds = [];
    let nextId = 3;
    for (let i = 0; i < n; i++) pageIds.push(nextId + i * 3);

    startObj(1);
    pushStr(`<< /Type /Catalog /Pages 2 0 R >>\nendobj\n`);
    startObj(2);
    pushStr(`<< /Type /Pages /Kids [${pageIds.map((id) => `${id} 0 R`).join(" ")}] /Count ${n} >>\nendobj\n`);

    pages.forEach((pg, i) => {
      const pId = pageIds[i];
      const imgId = pId + 1;
      const cId = pId + 2;
      const ptW = 595;
      const ptH = Math.max(200, Math.min(960, Math.round((pg.h / pg.w) * ptW)));
      const content = `q ${ptW} 0 0 ${ptH} 0 0 cm /Im0 Do Q\n`;
      const contentBytes = enc.encode(content);

      startObj(pId);
      pushStr(`<< /Type /Page /Parent 2 0 R /Resources << /XObject << /Im0 ${imgId} 0 R >> >> /MediaBox [0 0 ${ptW} ${ptH}] /Contents ${cId} 0 R >>\nendobj\n`);

      startObj(imgId);
      pushStr(`<< /Type /XObject /Subtype /Image /Width ${pg.w} /Height ${pg.h} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${pg.bytes.length} >>\nstream\n`);
      pushBytes(pg.bytes);
      pushStr(`\nendstream\nendobj\n`);

      startObj(cId);
      pushStr(`<< /Length ${contentBytes.length} >>\nstream\n`);
      pushBytes(contentBytes);
      pushStr(`endstream\nendobj\n`);
    });

    const xrefPos = pos;
    const totalObjs = 2 + n * 3;
    pushStr(`xref\n0 ${totalObjs + 1}\n0000000000 65535 f \n`);
    for (let id = 1; id <= totalObjs; id++) {
      pushStr(`${String(offsets[id]).padStart(10, "0")} 00000 n \n`);
    }
    pushStr(`trailer\n<< /Size ${totalObjs + 1} /Root 1 0 R >>\nstartxref\n${xrefPos}\n%%EOF`);

    const merged = new Uint8Array(pos);
    let writeAt = 0;
    for (const chunk of parts) { merged.set(chunk, writeAt); writeAt += chunk.length; }
    return merged;
  };

  const passes = [[1080, 0.72], [900, 0.6], [760, 0.48]];
  for (const [edge, q] of passes) {
    const pages = await Promise.all(files.map((f) => loadJpeg(f, edge, q)));
    const pdfBytes = buildPdfBytes(pages);
    if (pdfBytes.length <= 2_600_000) {
      let bin = "";
      for (let i = 0; i < pdfBytes.length; i++) bin += String.fromCharCode(pdfBytes[i]);
      const b64 = btoa(bin);
      const chunks = [];
      for (let i = 0; i < b64.length; i += 500000) chunks.push(b64.slice(i, i + 500000));
      return { fileName: `practice_scan_${Date.now()}.pdf`, sizeBytes: pdfBytes.length, chunks };
    }
  }
  throw new Error("Scanned pages exceed 2.6 MB even after compression. Try fewer photos.");
}

