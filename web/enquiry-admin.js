// Admin Walk-In Enquiries Manager & Printable Reception QR Code Standee
import { BRANCHES, esc, branchLabel, boardLabel, streamLabel, formatTimestamp, tsMillis } from "./data.js";
import { svgIcon } from "./icons.js";
import { generateQrSvg } from "./qr.js";

export const ENQUIRY_STATUSES = [
  { id: "NEW", label: "New", pill: "pill-danger" },
  { id: "CALLED", label: "Called", pill: "pill-warning" },
  { id: "DEMO_BOOKED", label: "Demo Booked", pill: "pill-info" },
  { id: "ENROLLED", label: "Enrolled", pill: "pill-success" },
  { id: "CLOSED", label: "Closed", pill: "" }
];

export function enquiryStatusMeta(status) {
  return ENQUIRY_STATUSES.find((s) => s.id === status) || ENQUIRY_STATUSES[0];
}

export function buildEnquiryUrl(branch = "GGC") {
  const origin = window.location.origin;
  const basePath = window.location.pathname.replace(/[^/]*$/, "");
  const cleanBranch = branch && branch !== "ALL" && branch in BRANCHES ? branch : "";
  const url = new URL(`${basePath}enquiry.html`, origin);
  if (cleanBranch) url.searchParams.set("branch", cleanBranch);
  return url.toString();
}

export function formatDialNumber(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  if (!digits) return "";
  if (digits.length === 10) return `+91${digits}`;
  return `+${digits}`;
}

export function formatWhatsAppNumber(raw) {
  const digits = String(raw || "").replace(/\D/g, "");
  if (!digits) return "";
  if (digits.length === 10) return `91${digits}`;
  return digits;
}

function relativeTime(ts) {
  const ms = tsMillis(ts);
  if (!ms) return "Just now";
  const diffSec = Math.floor((Date.now() - ms) / 1000);
  if (diffSec < 60) return "Just now";
  if (diffSec < 3600) return `${Math.floor(diffSec / 60)}m ago`;
  if (diffSec < 86400) return `${Math.floor(diffSec / 3600)}h ago`;
  return formatTimestamp(ts);
}

export function renderAdminEnquiriesScreen(state) {
  const all = [...(state.admissionEnquiries || [])].sort((a, b) => tsMillis(b.createdAt) - tsMillis(a.createdAt));
  const branchFilter = state.enqBranchFilter || "ALL";
  const statusFilter = state.enqStatusFilter || "ALL";
  const q = String(state.enqSearch || "").trim().toLowerCase();

  const newCnt = all.filter((x) => x.status === "NEW").length;
  const calledCnt = all.filter((x) => x.status === "CALLED").length;
  const demoCnt = all.filter((x) => x.status === "DEMO_BOOKED").length;
  const enrolledCnt = all.filter((x) => x.status === "ENROLLED").length;

  const filtered = all.filter((e) => {
    if (branchFilter !== "ALL" && e.branch !== branchFilter) return false;
    if (statusFilter !== "ALL" && e.status !== statusFilter) return false;
    if (q) {
      const hay = `${e.studentName} ${e.parentName} ${e.parentPhone} ${e.studentPhone || ""} ${e.schoolName || ""} ${e.refCode || ""} ${e.subjectsInterested || ""}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  return `
    <div class="row-between wrap" style="margin-bottom:8px;gap:8px">
      <div class="hub-back-bar" style="margin:0">
        <button type="button" class="hub-back-btn" data-nav="MORE">${svgIcon("arrowLeft", 16)} <span>More</span></button>
        <span class="hub-back-title">Walk-in Enquiries</span>
      </div>
      <div class="row wrap" style="gap:8px">
        <button type="button" class="btn btn-outline btn-sm" data-act="export-enquiries-csv">${svgIcon("download", 15)} <span>CSV</span></button>
        <button type="button" class="btn btn-sm" data-act="open-reception-qr">${svgIcon("qrCode", 16)} <span>Reception QR</span></button>
      </div>
    </div>

    <div class="stat-strip" style="margin-bottom:12px">
      <div class="stat-cell">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-2)"></span>Total</div>
        <div class="kpi-value">${all.length}</div>
        <div class="subtle">Walk-ins</div>
      </div>
      <div class="stat-cell">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--danger)"></span>New</div>
        <div class="kpi-value">${newCnt}</div>
        <div class="subtle">Call pending</div>
      </div>
      <div class="stat-cell">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--accent-3)"></span>Demo</div>
        <div class="kpi-value">${demoCnt}</div>
        <div class="subtle">${calledCnt} called</div>
      </div>
      <div class="stat-cell">
        <div class="kpi-label"><span class="kpi-dot" style="background:var(--success)"></span>Enrolled</div>
        <div class="kpi-value">${enrolledCnt}</div>
        <div class="subtle">Joined</div>
      </div>
    </div>

    <div class="card col" style="margin-bottom:12px;gap:10px">
      <div class="row wrap" style="gap:8px">
        <input class="input flex-1" style="min-width:180px" id="enq-search-input" type="search" placeholder="Search name, parent, phone, ref code…" value="${esc(state.enqSearch || "")}" />
        <select class="select" style="width:auto;min-width:128px" id="enq-branch-sel">
          <option value="ALL" ${branchFilter === "ALL" ? "selected" : ""}>All Branches</option>
          ${Object.values(BRANCHES).map((b) => `<option value="${b.id}" ${branchFilter === b.id ? "selected" : ""}>${esc(b.shortLabel)}</option>`).join("")}
        </select>
      </div>
      <div class="row wrap" style="gap:6px">
        <button type="button" class="chip ${statusFilter === "ALL" ? "active" : ""}" data-act="enq-status-filter" data-val="ALL">All (${all.length})</button>
        ${ENQUIRY_STATUSES.map((s) => {
          const cnt = all.filter((x) => x.status === s.id).length;
          return `<button type="button" class="chip ${statusFilter === s.id ? "active" : ""}" data-act="enq-status-filter" data-val="${s.id}">${esc(s.label)} (${cnt})</button>`;
        }).join("")}
      </div>
    </div>

    ${filtered.length === 0 ? `
      <div class="card col" style="text-align:center;padding:34px 20px;align-items:center">
        <div style="opacity:0.45">${svgIcon("qrCode", 44)}</div>
        <strong>${all.length === 0 ? "No walk-in enquiries yet" : "No matching enquiries"}</strong>
        <span class="subtle" style="max-width:340px">${all.length === 0 ? "Print your Reception QR standee and place it at the desk. Every scanned form appears here instantly!" : "Try clearing your search or filters."}</span>
        ${all.length === 0 ? `<button type="button" class="btn btn-sm" style="margin-top:6px" data-act="open-reception-qr">${svgIcon("qrCode", 16)} Open Reception QR</button>` : ""}
      </div>
    ` : `
      <div class="col" style="gap:12px">
        ${filtered.map((e) => {
          const st = enquiryStatusMeta(e.status);
          const dialParent = formatDialNumber(e.parentPhone);
          const waParent = formatWhatsAppNumber(e.parentPhone);
          const dialStu = formatDialNumber(e.studentPhone);
          const bName = branchLabel(e.branch, true);
          const clsLabel = `Class ${e.grade} • ${boardLabel(e.board)}${Number(e.grade) >= 11 ? ` • ${streamLabel(e.stream)}` : ""}`;
          const waText = `Namaste ${e.parentName}, thank you for visiting MIT Sir's Anadkat Academy (${bName}) for ${e.studentName} (${clsLabel}). Let us know a convenient time to discuss batch timings & a free demo class!`;
          return `
            <article class="card col" style="gap:12px">
              <div class="row-between wrap" style="gap:8px;align-items:flex-start">
                <div class="col" style="gap:3px;min-width:0;flex:1">
                  <div class="row wrap" style="gap:6px;align-items:center">
                    <strong style="font-size:16px">${esc(e.studentName)}</strong>
                    <span class="pill ${st.pill}">${esc(st.label)}</span>
                    <span class="pill">${esc(bName)}</span>
                  </div>
                  <div class="subtle">${esc(clsLabel)} • <span style="font-family:var(--font-mono)">${esc(e.refCode || "")}</span> • ${esc(relativeTime(e.createdAt))}</div>
                </div>
                <select class="select" style="width:auto;min-height:38px;padding:4px 10px;font-size:12.5px" data-enq-status-id="${esc(e.id)}" aria-label="Enquiry status">
                  ${ENQUIRY_STATUSES.map((s) => `<option value="${s.id}" ${e.status === s.id ? "selected" : ""}>${esc(s.label)}</option>`).join("")}
                </select>
              </div>

              <div class="row wrap" style="gap:12px;font-size:13.5px">
                <div><span class="subtle">Parent:</span> <strong>${esc(e.parentName)}</strong> (${esc(e.parentPhone)})</div>
                ${e.studentPhone ? `<div><span class="subtle">Student:</span> ${esc(e.studentPhone)}</div>` : ""}
                ${e.schoolName ? `<div><span class="subtle">School:</span> ${esc(e.schoolName)}</div>` : ""}
                ${e.subjectsInterested ? `<div><span class="subtle">Subjects:</span> ${esc(e.subjectsInterested)}</div>` : ""}
                ${e.preferredTiming ? `<div><span class="subtle">Timing:</span> ${esc(e.preferredTiming)}</div>` : ""}
                ${e.referralSource ? `<div><span class="subtle">Source:</span> ${esc(e.referralSource)}</div>` : ""}
              </div>

              ${e.notes ? `<div class="notice info" style="padding:9px 12px;font-size:13px">${esc(e.notes)}</div>` : ""}

              <div class="row wrap" style="gap:8px">
                ${dialParent ? `<a class="btn btn-sm" style="text-decoration:none" href="tel:${esc(dialParent)}" data-act="enq-mark-calling" data-id="${esc(e.id)}">${svgIcon("phone", 15)} <span>Call Parent</span></a>` : ""}
                ${waParent ? `<a class="btn btn-outline btn-sm" style="text-decoration:none" href="https://wa.me/${esc(waParent)}?text=${encodeURIComponent(waText)}" target="_blank" rel="noopener noreferrer">${svgIcon("whatsapp", 15)} <span>WhatsApp</span></a>` : ""}
                ${dialStu ? `<a class="btn btn-outline btn-sm" style="text-decoration:none" href="tel:${esc(dialStu)}">${svgIcon("phone", 14)} <span>Student</span></a>` : ""}
                <button type="button" class="btn btn-outline btn-xs" style="margin-left:auto;color:var(--danger)" data-act="delete-enquiry" data-id="${esc(e.id)}" aria-label="Delete enquiry">${svgIcon("trash", 14)} Delete</button>
              </div>

              <div class="row wrap" style="gap:8px;padding-top:4px;border-top:1px solid var(--border)">
                <input class="input flex-1" style="min-height:38px;font-size:13px" id="enq-note-${esc(e.id)}" placeholder="Add call note (e.g., Demo booked Sat 4 PM, call after 6 PM)…" value="${esc(e.adminNote || "")}" />
                <button type="button" class="btn btn-outline btn-xs" data-act="save-enq-note" data-id="${esc(e.id)}">Save Note</button>
              </div>
              ${e.handledByName ? `<div class="subtle" style="font-size:11.5px">Last updated by ${esc(e.handledByName)}${e.calledAt ? ` • Called ${esc(relativeTime(e.calledAt))}` : ""}</div>` : ""}
            </article>
          `;
        }).join("")}
      </div>
    `}
  `;
}

export function renderReceptionQrModal(state) {
  const branch = state.qrBranch || "GGC";
  const url = buildEnquiryUrl(branch);
  const qrSvg = generateQrSvg(url, { sizePx: 248, fg: "#0C3540", bg: "#FFFFFF", margin: 3 });
  const bInfo = branch !== "ALL" && BRANCHES[branch] ? BRANCHES[branch] : null;
  const label = bInfo ? bInfo.label : "All Branches (Visitor Chooses)";

  return `
    <div class="modal-backdrop">
      <div class="modal-card" style="max-width:480px" role="dialog" aria-modal="true">
        <div class="row-between">
          <h3 style="font-size:18px">Reception Enquiry QR</h3>
          <button type="button" class="icon-btn surface" data-act="close-modal" aria-label="Close">${svgIcon("x", 18)}</button>
        </div>
        <div class="col" style="gap:14px">
          <div class="row wrap" style="gap:6px">
            <button type="button" class="chip ${branch === "GGC" ? "active" : ""}" data-act="qr-branch" data-val="GGC">GGC</button>
            <button type="button" class="chip ${branch === "GOTA" ? "active" : ""}" data-act="qr-branch" data-val="GOTA">Gota</button>
            <button type="button" class="chip ${branch === "NEW_RANIP" ? "active" : ""}" data-act="qr-branch" data-val="NEW_RANIP">New Ranip</button>
            <button type="button" class="chip ${branch === "ALL" ? "active" : ""}" data-act="qr-branch" data-val="ALL">All</button>
          </div>

          <div style="background:#FFFFFF;border:1px solid var(--border);border-radius:20px;padding:18px;text-align:center">
            <div style="font-family:var(--font-display);font-weight:800;font-size:15px;color:#0C3540;margin-bottom:4px">Scan for Admission Enquiry</div>
            <div style="font-size:12px;color:#425C64;margin-bottom:12px">${esc(label)}</div>
            <div style="display:inline-flex;padding:10px;border-radius:16px;border:2px solid #98B22D;background:#FFFFFF">
              ${qrSvg}
            </div>
            <div style="font-size:11.5px;color:#637B82;margin-top:10px">MIT Sir's Anadkat Academy • Classes 6–12</div>
          </div>

          <div class="field">
            <label class="field-label">Direct Enquiry Link</label>
            <div class="row" style="gap:6px">
              <input class="input flex-1" id="qr-direct-url" readonly value="${esc(url)}" style="font-family:var(--font-mono);font-size:11.5px" />
              <button type="button" class="btn btn-outline btn-xs" data-act="copy-qr-url">${svgIcon("copy", 14)} Copy</button>
            </div>
          </div>

          <div class="row wrap" style="gap:8px">
            <a class="btn btn-outline flex-1" style="text-decoration:none;text-align:center" href="${esc(url)}" target="_blank" rel="noopener noreferrer">${svgIcon("external", 15)} Open Form</a>
            <button type="button" class="btn btn-outline flex-1" data-act="download-qr-png">${svgIcon("download", 15)} PNG</button>
            <button type="button" class="btn flex-1" data-act="print-qr-standee">${svgIcon("fileText", 15)} Print Standee</button>
          </div>
          <div class="subtle" style="font-size:12px;text-align:center">Tip: If opened from a local preview URL, print after deploying to your live Firebase Hosting domain so phones can scan it anywhere.</div>
        </div>
      </div>
    </div>
  `;
}

export function printReceptionQrStandee(branch = "GGC") {
  const url = buildEnquiryUrl(branch);
  const qrSvg = generateQrSvg(url, { sizePx: 360, fg: "#0C3540", bg: "#FFFFFF", margin: 3 });
  const bInfo = branch !== "ALL" && BRANCHES[branch] ? BRANCHES[branch] : null;
  const branchHeading = bInfo ? bInfo.label : "All Ahmedabad Branches";
  const branchDetails = bInfo
    ? `${esc(bInfo.address)}<br/>Phone: ${esc(bInfo.phone)} • ${esc(bInfo.timings)}`
    : "GGC • Gota • New Ranip • Classes 6–12 (CBSE, ICSE/ISC, GSEB, IB)";
  const iconSrc = `${window.location.origin}${window.location.pathname.replace(/[^/]*$/, "")}icon-512.png`;

  const w = window.open("", "_blank", "width=820,height=980");
  if (!w) return false;
  w.document.write(`<!DOCTYPE html><html><head><meta charset="utf-8"><title>Reception Enquiry QR — Anadkat Academy</title>
    <link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;600;700&family=Plus+Jakarta+Sans:wght@700;800&display=swap" rel="stylesheet">
    <style>
      @page { size: A4 portrait; margin: 16mm; }
      body { margin: 0; font-family: "Inter", sans-serif; color: #0C3540; background: #FFFFFF; display: flex; justify-content: center; }
      .poster { width: 100%; max-width: 680px; border: 4px solid #0C3540; border-radius: 32px; padding: 40px 36px; text-align: center; box-sizing: border-box; position: relative; }
      .crest { width: 76px; height: 76px; border-radius: 18px; border: 2px solid #98B22D; margin-bottom: 14px; }
      .badge { display: inline-block; background: #EFF4DC; color: #3F4F0C; border: 1.5px solid #98B22D; border-radius: 999px; padding: 6px 18px; font-weight: 700; font-size: 13px; letter-spacing: 0.06em; text-transform: uppercase; margin-bottom: 14px; }
      h1 { font-family: "Plus Jakarta Sans", sans-serif; font-size: 34px; margin: 0 0 8px; line-height: 1.15; letter-spacing: -0.02em; }
      .sub { font-size: 16px; color: #425C64; margin: 0 0 26px; }
      .qr-box { display: inline-flex; padding: 20px; border: 4px solid #98B22D; border-radius: 26px; background: #FFFFFF; box-shadow: 0 12px 28px rgba(12,53,64,0.10); }
      .steps { display: grid; grid-template-columns: repeat(3, 1fr); gap: 14px; margin: 28px 0 24px; }
      .step { background: #F4F6F8; border-radius: 16px; padding: 14px 10px; font-size: 13px; }
      .step b { display: block; font-family: "Plus Jakarta Sans", sans-serif; color: #0C3540; margin-bottom: 4px; font-size: 14px; }
      .branch { background: #0C3540; color: #FFFFFF; border-radius: 18px; padding: 16px 20px; font-size: 13.5px; line-height: 1.55; }
      .branch strong { color: #DFEF96; font-size: 15px; display: block; margin-bottom: 4px; }
      .url { font-size: 11px; color: #637B82; margin-top: 14px; word-break: break-all; }
    </style></head><body>
    <div class="poster">
      <img src="${esc(iconSrc)}" alt="Anadkat Academy" class="crest" /><br/>
      <div class="badge">Skip the Paper Form</div>
      <h1>Admission Enquiry</h1>
      <p class="sub">MIT Sir's Anadkat Academy • Classes 6–12 (CBSE, ICSE/ISC, GSEB, IB)</p>
      <div class="qr-box">${qrSvg}</div>
      <div class="steps">
        <div class="step"><b>1. Open Camera</b>Point your phone at this QR code</div>
        <div class="step"><b>2. Fill 30-Sec Form</b>Share student class &amp; parent phone</div>
        <div class="step"><b>3. Get a Quick Call</b>Timings &amp; demo class details</div>
      </div>
      <div class="branch"><strong>${esc(branchHeading)}</strong>${branchDetails}</div>
      <div class="url">${esc(url)}</div>
    </div>
    <script>window.onload = () => { setTimeout(() => window.print(), 300); };</script>
    </body></html>`);
  w.document.close();
  return true;
}
