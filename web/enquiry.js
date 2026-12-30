// Public Walk-In Reception QR Enquiry form handler.
// Writes directly to the shared named Firestore database with zero login required.
import { initializeApp } from "https://www.gstatic.com/firebasejs/11.6.1/firebase-app.js";
import { getFirestore, doc, setDoc, serverTimestamp } from "https://www.gstatic.com/firebasejs/11.6.1/firebase-firestore.js";
import { FIREBASE_CONFIG, FIRESTORE_DATABASE_ID } from "./firebase-config.js";
import { BRANCHES, esc } from "./data.js";

const SUBJECT_OPTIONS = [
  "All Subjects", "Mathematics", "Physics", "Chemistry",
  "Biology", "Science", "English", "Accountancy", "Economics"
];

const app = initializeApp(FIREBASE_CONFIG);
const db = getFirestore(app, FIRESTORE_DATABASE_ID);

// Theme sync (follows system preference or saved choice)
const savedTheme = localStorage.getItem("academy_enquiry_theme") || localStorage.getItem("academy_theme");
let isDark = savedTheme ? savedTheme === "dark" : window.matchMedia?.("(prefers-color-scheme: dark)").matches;
const themeBtn = document.getElementById("theme-toggle");

function applyTheme() {
  document.documentElement.setAttribute("data-theme", isDark ? "dark" : "light");
  const meta = document.querySelector('meta[name="theme-color"]');
  if (meta) meta.setAttribute("content", isDark ? "#071C22" : "#F4F6F8");
  if (themeBtn) {
    themeBtn.innerHTML = isDark
      ? `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2m-7.07-15.07 1.41 1.41m11.32 11.32 1.41 1.41M2 12h2m16 0h2m-15.07 7.07 1.41-1.41m11.32-11.32 1.41-1.41"/></svg>`
      : `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>`;
  }
}
applyTheme();
themeBtn?.addEventListener("click", () => {
  isDark = !isDark;
  localStorage.setItem("academy_enquiry_theme", isDark ? "dark" : "light");
  applyTheme();
});

// Pre-select branch from ?branch=GGC|GOTA|NEW_RANIP
const params = new URLSearchParams(window.location.search);
const requestedBranch = String(params.get("branch") || "").trim().toUpperCase();
let selectedBranch = requestedBranch in BRANCHES ? requestedBranch : "GGC";
const branchInput = document.getElementById("enq-branch");
const branchButtons = [...document.querySelectorAll(".branch-pill")];

function syncBranchUi() {
  branchInput.value = selectedBranch;
  branchButtons.forEach((btn) => btn.classList.toggle("active", btn.dataset.branch === selectedBranch));
}
branchButtons.forEach((btn) => {
  btn.addEventListener("click", () => {
    selectedBranch = btn.dataset.branch;
    syncBranchUi();
  });
});
syncBranchUi();

// Show stream selector only for Class 11 & 12
const gradeEl = document.getElementById("enq-grade");
const streamField = document.getElementById("stream-field");
const streamEl = document.getElementById("enq-stream");
function syncStreamUi() {
  const isSenior = Number(gradeEl.value) >= 11;
  streamField.classList.toggle("hidden", !isSenior);
}
gradeEl.addEventListener("change", syncStreamUi);
syncStreamUi();

// Subject interest chips
const selectedSubjects = new Set();
const chipsRoot = document.getElementById("subject-chips");
SUBJECT_OPTIONS.forEach((subj) => {
  const btn = document.createElement("button");
  btn.type = "button";
  btn.className = "chip";
  btn.textContent = subj;
  btn.addEventListener("click", () => {
    if (subj === "All Subjects") {
      const adding = !selectedSubjects.has(subj);
      selectedSubjects.clear();
      if (adding) selectedSubjects.add(subj);
    } else {
      selectedSubjects.delete("All Subjects");
      if (selectedSubjects.has(subj)) selectedSubjects.delete(subj);
      else selectedSubjects.add(subj);
    }
    chipsRoot.querySelectorAll(".chip").forEach((c) => {
      c.classList.toggle("active", selectedSubjects.has(c.textContent));
    });
  });
  chipsRoot.appendChild(btn);
});

function genRefCode() {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let code = "";
  const arr = new Uint8Array(6);
  crypto.getRandomValues(arr);
  for (let i = 0; i < arr.length; i++) code += alphabet[arr[i] % alphabet.length];
  return `ENQ-${code}`;
}

function normalizePhone(raw) {
  return String(raw || "").replace(/[^0-9+\-() ]/g, "").trim();
}

function showError(msg) {
  const box = document.getElementById("error-box");
  box.textContent = msg;
  box.classList.add("show");
  box.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

function clearError() {
  const box = document.getElementById("error-box");
  box.textContent = "";
  box.classList.remove("show");
}

function boardLabel(code) {
  if (code === "ICSE_ISC") return "ICSE / ISC";
  return code;
}

const form = document.getElementById("enquiry-form");
const submitBtn = document.getElementById("submit-btn");
const formView = document.getElementById("form-view");
const successView = document.getElementById("success-view");

form.addEventListener("submit", async (e) => {
  e.preventDefault();
  clearError();

  // Honeypot anti-spam check
  if (form.website?.value?.trim()) return;

  const branch = selectedBranch in BRANCHES ? selectedBranch : "GGC";
  const studentName = String(form.studentName.value || "").trim().slice(0, 100);
  const studentPhone = normalizePhone(form.studentPhone.value).slice(0, 20);
  const parentName = String(form.parentName.value || "").trim().slice(0, 100);
  const parentPhone = normalizePhone(form.parentPhone.value).slice(0, 20);
  const grade = Number(form.grade.value);
  const board = String(form.board.value || "CBSE");
  const stream = grade <= 10 ? "FOUNDATION" : String(streamEl.value || "SCIENCE");
  const schoolName = String(form.schoolName.value || "").trim().slice(0, 150);
  const subjectsInterested = [...selectedSubjects].join(", ").slice(0, 300);
  const preferredTiming = String(form.preferredTiming.value || "Flexible").slice(0, 40);
  const referralSource = String(form.referralSource.value || "Walk-in").slice(0, 60);
  const notes = String(form.notes.value || "").trim().slice(0, 600);

  if (studentName.length < 2) { showError("Please enter the student's full name."); return; }
  if (parentName.length < 2) { showError("Please enter the parent or guardian's name."); return; }
  const parentDigits = parentPhone.replace(/\D/g, "");
  if (parentDigits.length < 10) { showError("Please enter a valid 10-digit parent mobile number so reception can call you."); return; }
  if (studentPhone && studentPhone.replace(/\D/g, "").length < 10) { showError("Student mobile number must have at least 10 digits (or leave it blank)."); return; }

  const refCode = genRefCode();
  const docId = `enq_${Date.now()}_${refCode.slice(4).toLowerCase()}`;

  const payload = {
    refCode,
    branch,
    studentName,
    parentName,
    parentPhone,
    grade,
    board,
    stream,
    status: "NEW",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp()
  };
  if (studentPhone) payload.studentPhone = studentPhone;
  if (schoolName) payload.schoolName = schoolName;
  if (subjectsInterested) payload.subjectsInterested = subjectsInterested;
  if (preferredTiming) payload.preferredTiming = preferredTiming;
  if (referralSource) payload.referralSource = referralSource;
  if (notes) payload.notes = notes;

  submitBtn.disabled = true;
  submitBtn.textContent = "Submitting…";
  try {
    await setDoc(doc(db, "admissionEnquiries", docId), payload);

    const bInfo = BRANCHES[branch] || BRANCHES.GGC;
    document.getElementById("success-ref").textContent = refCode;
    document.getElementById("success-summary").innerHTML = `
      <div class="summary-row"><span>Student</span><strong>${esc(studentName)}</strong></div>
      <div class="summary-row"><span>Class &amp; Board</span><strong>Class ${grade} • ${esc(boardLabel(board))}${grade >= 11 ? ` • ${esc(stream)}` : ""}</strong></div>
      <div class="summary-row"><span>Parent</span><strong>${esc(parentName)} (${esc(parentPhone)})</strong></div>
      <div class="summary-row"><span>Branch</span><strong>${esc(bInfo.label)}</strong></div>
      ${subjectsInterested ? `<div class="summary-row"><span>Subjects</span><strong>${esc(subjectsInterested)}</strong></div>` : ""}
      <div class="summary-row"><span>Preferred Time</span><strong>${esc(preferredTiming)}</strong></div>
    `;
    document.getElementById("success-branch-info").innerHTML = `
      <strong>${esc(bInfo.label)}</strong><br/>
      ${esc(bInfo.address)}<br/>
      <span>${esc(bInfo.timings)}</span>
    `;
    const telDigits = bInfo.phone.replace(/[^\d+]/g, "");
    const waDigits = bInfo.phone.replace(/\D/g, "");
    const waMsg = `Hello! I just submitted an admission enquiry (${refCode}) for ${studentName} (Class ${grade}, ${boardLabel(board)}) at ${bInfo.shortLabel} branch.`;
    document.getElementById("btn-call-branch").href = `tel:${telDigits}`;
    document.getElementById("btn-wa-branch").href = `https://wa.me/${waDigits}?text=${encodeURIComponent(waMsg)}`;

    formView.classList.add("hidden");
    successView.classList.remove("hidden");
    window.scrollTo({ top: 0, behavior: "smooth" });
  } catch (err) {
    console.error("Enquiry submit failed:", err);
    showError(err?.message?.includes("permission")
      ? "Could not submit right now. Please notify reception desk."
      : "Network error — please check your internet and try again.");
  } finally {
    submitBtn.disabled = false;
    submitBtn.textContent = "Submit Enquiry";
  }
});

document.getElementById("btn-new-enquiry")?.addEventListener("click", () => {
  form.reset();
  selectedSubjects.clear();
  chipsRoot.querySelectorAll(".chip").forEach((c) => c.classList.remove("active"));
  syncBranchUi();
  syncStreamUi();
  clearError();
  successView.classList.add("hidden");
  formView.classList.remove("hidden");
  window.scrollTo({ top: 0, behavior: "smooth" });
});
