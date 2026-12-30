/**
 * MIT Sir's Anadkat Academy — Free Spark-Plan Gemini AI Bridge (Google Apps Script)
 *
 * ONE-TIME SETUP (2 minutes, NO Firebase Blaze / NO billing card / NO CLI needed):
 * 1. Go to https://script.google.com -> New project.
 * 2. Paste this entire file into Code.gs and save.
 * 3. Click Project Settings (gear icon) -> Script Properties -> Add these properties:
 *      - GEMINI_API_KEY       : (your key from https://aistudio.google.com/apikey)
 *      - FIREBASE_WEB_API_KEY : (optional but recommended — paste the apiKey from web/firebase-config.js
 *                                so ONLY signed-in Anadkat Academy users can call this bridge)
 *      - GEMINI_MODEL         : (optional — defaults to "gemini-4-hydrogen")
 * 4. Click Deploy -> New deployment -> Select type: Web app
 *      - Execute as: Me
 *      - Who has access: Anyone
 * 5. Authorize once when Google asks, then copy the Web App URL (starts with https://script.google.com/macros/s/...)
 * 6. In the Web App (logged in as Admin): More -> Gemini AI Bridge (Free) -> Paste URL -> Test & Save.
 *
 * SECURITY:
 * - Your GEMINI_API_KEY stays strictly inside Google Apps Script Script Properties.
 * - It is NEVER sent to the browser, stored in Firestore, or committed to Git.
 */

const AI_CHECKER_HEADER = "Mit Sir's paper checking by AI";
const AI_CHECKER_DISCLAIMER =
  "AI can make mistakes. You can always cross check your sheet with subject teacher and/or at reception if you have any query in checking by AI bot.";

const ALLOWED_MIME_TYPES = {
  "image/jpeg": true,
  "image/jpg": true,
  "image/png": true,
  "image/webp": true,
  "application/pdf": true,
};

const MAX_AI_FILES = 9;
const MAX_BASE64_TOTAL = 18 * 1024 * 1024;

const AI_PAPER_CHECK_SYSTEM_INSTRUCTION = [
  "You are an expert senior board examiner for MIT Sir's Anadkat Academy (Ahmedabad, Classes 6–12 across CBSE, ICSE/ISC, GSEB, and IB boards).",
  "",
  "HEADER & DISCLAIMER:",
  '- Top header title MUST be exactly: "' + AI_CHECKER_HEADER + '"',
  '- Small disclaimer right below MUST be exactly: "' + AI_CHECKER_DISCLAIMER + '"',
  "",
  "INPUT ORDER:",
  "- The FIRST attached PDF/file(s) labeled as QUESTION PAPER are the official Question Paper (and any Answer Key/notes).",
  "- The REST of the attached PDF/image file(s) labeled as ANSWER SHEET are the student's Answer Sheet(s).",
  "- Evaluate strictly according to the STUDENT'S BOARD marking scheme (CBSE, ICSE/ISC, GSEB, or IB).",
  "",
  "GRADING & PRESENTATION RULES:",
  '1. Present a neat and clean question-wise full report. ALWAYS include exact Section name (e.g., "Section A"), Question number (e.g., "Q3"), and Sub-part label (e.g., "(a)", "(ii)") accurately to avoid any checking mistake.',
  "2. Read handwriting carefully! Verify every step, formula, sign, SI unit, balanced equation, diagram label, and final answer.",
  '3. For every question, clearly mark the student\'s mistakes in red-ink style notes ("redInkMistakes"): quote or point to the exact erroneous step/line and state what went wrong.',
  '4. Show clearly WHERE and HOW MUCH marks were cut and WHY ("marksCut" and "deductionReason").',
  '5. Provide a concise, board-standard "modelAnswer" showing the proper way to write full-mark steps and the final answer.',
  '6. For EVERY question that is WRONG, PARTIAL, or BLANK/NOT ATTEMPTED, generate EXACTLY 3 targeted practice questions WITH their final answers ("practiceQuestions": [{ "question": "...", "finalAnswer": "..." }]). For CORRECT questions, return an empty practiceQuestions array.',
  '7. NEVER invent questions not visible in the Question Paper / Answer Sheet. If a Question Paper is attached and a question is missing from the Answer Sheet, mark it "BLANK" with marksAwarded = 0 and marksCut = maxMarks.',
  "8. Ensure marksAwarded is between 0 and maxMarks, marksCut = maxMarks - marksAwarded, and totalObtained equals the sum of marksAwarded.",
  "9. Use clean Unicode math (x², √, ±, ×, ÷, π, Δ, θ, °, ≤, ≥, ≠) — NO LaTeX backslashes or dollar signs.",
  "10. Keep each field concise yet complete so even full papers fit cleanly within the output limit.",
  "11. If handwriting is blurry or cropped, clearly note that in feedback/deductionReason so the teacher or reception can cross check.",
  "12. Extract student name if visible on the paper header; otherwise return an empty string.",
].join("\n");

const AI_PAPER_CHECK_RESPONSE_SCHEMA = {
  type: "OBJECT",
  properties: {
    headerTitle: { type: "STRING" },
    disclaimer: { type: "STRING" },
    boardUsed: { type: "STRING" },
    detectedStudentName: { type: "STRING" },
    totalObtained: { type: "NUMBER" },
    totalMax: { type: "NUMBER" },
    overallGrade: { type: "STRING" },
    overallSummary: { type: "STRING" },
    strengths: { type: "ARRAY", items: { type: "STRING" } },
    improvements: { type: "ARRAY", items: { type: "STRING" } },
    questions: {
      type: "ARRAY",
      items: {
        type: "OBJECT",
        properties: {
          section: { type: "STRING" },
          qNo: { type: "STRING" },
          subPart: { type: "STRING" },
          questionSnippet: { type: "STRING" },
          studentAnswerSummary: { type: "STRING" },
          status: { type: "STRING", enum: ["CORRECT", "PARTIAL", "WRONG", "BLANK"] },
          marksAwarded: { type: "NUMBER" },
          maxMarks: { type: "NUMBER" },
          marksCut: { type: "NUMBER" },
          deductionReason: { type: "STRING" },
          redInkMistakes: { type: "ARRAY", items: { type: "STRING" } },
          modelAnswer: { type: "STRING" },
          feedback: { type: "STRING" },
          practiceQuestions: {
            type: "ARRAY",
            items: {
              type: "OBJECT",
              properties: {
                question: { type: "STRING" },
                finalAnswer: { type: "STRING" },
              },
              required: ["question", "finalAnswer"],
            },
          },
        },
        required: [
          "section",
          "qNo",
          "subPart",
          "questionSnippet",
          "studentAnswerSummary",
          "status",
          "marksAwarded",
          "maxMarks",
          "marksCut",
          "deductionReason",
          "redInkMistakes",
          "modelAnswer",
          "feedback",
          "practiceQuestions",
        ],
      },
    },
  },
  required: [
    "headerTitle",
    "disclaimer",
    "boardUsed",
    "detectedStudentName",
    "totalObtained",
    "totalMax",
    "overallGrade",
    "overallSummary",
    "strengths",
    "improvements",
    "questions",
  ],
};

function jsonOut(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(
    ContentService.MimeType.JSON
  );
}

function getProp(name) {
  return String(PropertiesService.getScriptProperties().getProperty(name) || "").trim();
}

function normalizeMimeType(raw) {
  const m = String(raw || "").trim().toLowerCase();
  return m === "image/jpg" ? "image/jpeg" : m;
}

function roundHalf(n) {
  const num = Number(n);
  if (!isFinite(num)) return 0;
  return Math.round(num * 2) / 2;
}

function computeLetterGrade(pct) {
  if (pct >= 91) return "A1";
  if (pct >= 81) return "A2";
  if (pct >= 71) return "B1";
  if (pct >= 61) return "B2";
  if (pct >= 51) return "C1";
  if (pct >= 41) return "C2";
  if (pct >= 33) return "D";
  return "E";
}

function verifyFirebaseUser(idToken) {
  const fbApiKey = getProp("FIREBASE_WEB_API_KEY");
  if (!fbApiKey) {
    // Optional verification: skip only if admin did not configure FIREBASE_WEB_API_KEY.
    return { ok: true, skipped: true };
  }
  const token = String(idToken || "").trim();
  if (!token) {
    return { ok: false, error: "Please sign in to use AI features." };
  }
  const res = UrlFetchApp.fetch(
    "https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=" + encodeURIComponent(fbApiKey),
    {
      method: "post",
      contentType: "application/json",
      payload: JSON.stringify({ idToken: token }),
      muteHttpExceptions: true,
    }
  );
  if (res.getResponseCode() < 200 || res.getResponseCode() >= 300) {
    return { ok: false, error: "Authentication expired. Please sign in again." };
  }
  const data = JSON.parse(res.getContentText() || "{}");
  if (!data.users || !data.users.length) {
    return { ok: false, error: "Unauthorized user." };
  }
  return { ok: true, uid: data.users[0].localId };
}

function callGeminiWithFallback(opts) {
  const apiKey = getProp("GEMINI_API_KEY");
  if (!apiKey) {
    throw new Error(
      "GEMINI_API_KEY is not set. In Apps Script, open Project Settings -> Script Properties and add GEMINI_API_KEY."
    );
  }
  const customModel = getProp("GEMINI_MODEL");
  const modelSpecs = [];
  if (customModel) {
    modelSpecs.push({ modelName: customModel, thinkingLevel: opts.thinkingLevel || "LOW" });
  }
  modelSpecs.push(
    { modelName: "gemini-4-hydrogen", thinkingLevel: "LOW" },
    { modelName: "gemini-3.5-flash-lite", thinkingLevel: "MINIMAL" },
    { modelName: "gemini-3.8-flash", thinkingLevel: opts.thinkingLevel || "LOW" }
  );

  const seen = {};
  const uniqueSpecs = [];
  for (let i = 0; i < modelSpecs.length; i++) {
    const m = String(modelSpecs[i].modelName || "").trim();
    if (m && !seen[m]) {
      seen[m] = true;
      uniqueSpecs.push({ modelName: m, thinkingLevel: modelSpecs[i].thinkingLevel });
    }
  }

  const errors = [];
  for (let i = 0; i < uniqueSpecs.length; i++) {
    const spec = uniqueSpecs[i];
    const modelName = spec.modelName;
    const thinkingLevel = spec.thinkingLevel;
    const endpoint =
      "https://generativelanguage.googleapis.com/v1beta/models/" +
      encodeURIComponent(modelName) +
      ":generateContent?key=" +
      encodeURIComponent(apiKey);

    const buildPayload = function (includeThinking) {
      const generationConfig = {
        maxOutputTokens: opts.maxOutputTokens || 4096,
      };
      if (includeThinking && thinkingLevel) {
        generationConfig.thinkingConfig = { thinkingLevel: thinkingLevel };
      }
      if (opts.responseSchema) {
        generationConfig.responseMimeType = "application/json";
        generationConfig.responseSchema = opts.responseSchema;
      }
      const p = {
        contents: opts.contents,
        generationConfig: generationConfig,
      };
      if (opts.systemInstruction) {
        p.systemInstruction = { parts: [{ text: opts.systemInstruction }] };
      }
      return p;
    };

    const runAttempt = function (includeThinking) {
      return UrlFetchApp.fetch(endpoint, {
        method: "post",
        contentType: "application/json",
        payload: JSON.stringify(buildPayload(includeThinking)),
        muteHttpExceptions: true,
      });
    };

    let res = runAttempt(Boolean(thinkingLevel));
    let code = res.getResponseCode();
    let raw = res.getContentText() || "";

    // If a model doesn't support thinkingConfig, retry cleanly without it.
    if (code === 400 && thinkingLevel && raw.toLowerCase().indexOf("thinking") >= 0) {
      res = runAttempt(false);
      code = res.getResponseCode();
      raw = res.getContentText() || "";
    }

    if (code >= 200 && code < 300) {
      const json = JSON.parse(raw);
      const parts =
        json &&
        json.candidates &&
        json.candidates[0] &&
        json.candidates[0].content &&
        json.candidates[0].content.parts
          ? json.candidates[0].content.parts
          : [];
      const text = parts
        .filter(function (p) {
          return !p.thought && typeof p.text === "string";
        })
        .map(function (p) {
          return p.text;
        })
        .join("")
        .trim();
      if (text) return text;
      const reason =
        json && json.candidates && json.candidates[0] && json.candidates[0].finishReason
          ? json.candidates[0].finishReason
          : "EMPTY";
      errors.push(modelName + ": empty output (" + reason + ")");
      continue;
    }
    const errMsg = modelName + " HTTP " + code + ": " + raw.slice(0, 220);
    errors.push(errMsg);
    // Stop immediately on invalid API key / auth failure.
    if (code === 401 || code === 403) {
      throw new Error("Gemini " + errMsg);
    }
  }
  throw new Error("Gemini failed — " + errors.join(" | "));
}

function normalizeReport(parsed, fallbackBoard, expectedMaxMarks) {
  const rawQuestions = Array.isArray(parsed && parsed.questions) ? parsed.questions : [];
  const questions = rawQuestions.map(function (q, idx) {
    const rawMax = Math.max(0, roundHalf(q && q.maxMarks));
    const clampedAwarded = Math.max(
      0,
      Math.min(rawMax > 0 ? rawMax : 100, roundHalf(q && q.marksAwarded))
    );
    const rawStatus = String((q && q.status) || "").trim().toUpperCase();
    const status =
      ["CORRECT", "PARTIAL", "WRONG", "BLANK"].indexOf(rawStatus) >= 0
        ? rawStatus
        : rawStatus === "UNATTEMPTED" || rawStatus === "SKIPPED"
        ? "BLANK"
        : clampedAwarded >= rawMax && rawMax > 0
        ? "CORRECT"
        : clampedAwarded > 0
        ? "PARTIAL"
        : "WRONG";
    const marksCut =
      rawMax > 0
        ? Math.max(0, roundHalf(rawMax - clampedAwarded))
        : Math.max(0, roundHalf(q && q.marksCut));
    const rawMistakes = Array.isArray(q && q.redInkMistakes) ? q.redInkMistakes : [];
    const rawPractice = Array.isArray(q && q.practiceQuestions) ? q.practiceQuestions : [];
    return {
      section: String((q && q.section) || "").trim(),
      qNo: String((q && q.qNo) || "Q" + (idx + 1)).trim(),
      subPart: String((q && q.subPart) || "").trim(),
      questionSnippet: String((q && q.questionSnippet) || "").trim(),
      studentAnswerSummary: String((q && q.studentAnswerSummary) || "").trim(),
      status: status,
      marksAwarded: clampedAwarded,
      maxMarks: rawMax,
      marksCut: marksCut,
      deductionReason: String((q && q.deductionReason) || "").trim(),
      redInkMistakes: rawMistakes
        .map(function (m) {
          return String(m || "").trim();
        })
        .filter(Boolean)
        .slice(0, 6),
      modelAnswer: String((q && q.modelAnswer) || "").trim(),
      feedback: String((q && q.feedback) || "").trim(),
      practiceQuestions: rawPractice
        .map(function (pq) {
          return {
            question: String((pq && pq.question) || "").trim(),
            finalAnswer: String((pq && pq.finalAnswer) || "").trim(),
          };
        })
        .filter(function (pq) {
          return Boolean(pq.question);
        })
        .slice(0, 3),
    };
  });

  const sumGot = questions.length
    ? questions.reduce(function (acc, q) {
        return acc + q.marksAwarded;
      }, 0)
    : roundHalf(parsed && parsed.totalObtained);
  const sumMax = questions.length
    ? questions.reduce(function (acc, q) {
        return acc + q.maxMarks;
      }, 0)
    : roundHalf(parsed && parsed.totalMax);
  const expectedNum = Number(expectedMaxMarks);
  const totalMax =
    isFinite(expectedNum) && expectedNum > 0
      ? roundHalf(expectedNum)
      : sumMax > 0
      ? roundHalf(sumMax)
      : Math.max(roundHalf(sumGot), roundHalf(parsed && parsed.totalMax));
  const totalObtained = Math.max(0, Math.min(totalMax > 0 ? totalMax : sumGot, roundHalf(sumGot)));
  const pct = totalMax > 0 ? (totalObtained / totalMax) * 100 : 0;

  return {
    headerTitle: AI_CHECKER_HEADER,
    disclaimer: AI_CHECKER_DISCLAIMER,
    boardUsed: String((parsed && parsed.boardUsed) || fallbackBoard || "CBSE").trim(),
    detectedStudentName: String((parsed && parsed.detectedStudentName) || "").trim(),
    totalObtained: totalObtained,
    totalMax: totalMax,
    overallGrade: String((parsed && parsed.overallGrade) || "").trim() || computeLetterGrade(pct),
    overallSummary: String((parsed && parsed.overallSummary) || "Checked successfully.").trim(),
    strengths: (Array.isArray(parsed && parsed.strengths) ? parsed.strengths : [])
      .map(function (s) {
        return String(s || "").trim();
      })
      .filter(Boolean)
      .slice(0, 6),
    improvements: (Array.isArray(parsed && parsed.improvements) ? parsed.improvements : [])
      .map(function (s) {
        return String(s || "").trim();
      })
      .filter(Boolean)
      .slice(0, 6),
    questions: questions,
  };
}

function handleCheckPaper(body) {
  const files = Array.isArray(body.files) ? body.files : [];
  if (!files.length) return jsonOut({ ok: false, error: "Attach at least 1 answer sheet PDF or image." });
  if (files.length > MAX_AI_FILES) return jsonOut({ ok: false, error: "Maximum " + MAX_AI_FILES + " files allowed per check." });

  let totalB64 = 0;
  const questionFiles = [];
  const answerFiles = [];
  for (let i = 0; i < files.length; i++) {
    const f = files[i] || {};
    const mimeType = normalizeMimeType(f.mimeType);
    if (!ALLOWED_MIME_TYPES[mimeType]) {
      return jsonOut({ ok: false, error: "Unsupported file type: " + (mimeType || "unknown") });
    }
    const b64 = String(f.dataBase64 || "").replace(/^data:[^;]+;base64,/, "").trim();
    if (!b64) return jsonOut({ ok: false, error: "Empty file data for " + (f.fileName || "attachment") });
    totalB64 += b64.length;
    if (totalB64 > MAX_BASE64_TOTAL) {
      return jsonOut({ ok: false, error: "Combined files exceed 18 MB limit. Upload fewer or smaller scans." });
    }
    const item = {
      mimeType: mimeType,
      dataBase64: b64,
      fileName: String(f.fileName || "file_" + (i + 1)).slice(0, 120),
    };
    if (String(f.role || "ANSWER_SHEET").toUpperCase() === "QUESTION_PAPER") questionFiles.push(item);
    else answerFiles.push(item);
  }
  if (!answerFiles.length) {
    return jsonOut({ ok: false, error: "Attach at least 1 student answer sheet PDF/photo." });
  }

  const board = String(body.board || "CBSE").trim().slice(0, 30);
  const grade = String(body.grade || "").trim().slice(0, 12);
  const subject = String(body.subject || "General").trim().slice(0, 60);
  const testTitle = String(body.testTitle || "Class Test").trim().slice(0, 120);
  const strictness = String(body.strictness || "STANDARD").trim().toUpperCase();
  const answerKeyNotes = String(body.answerKeyNotes || "").trim().slice(0, 3000);
  const expectedMaxMarks = body.maxMarks != null ? Number(body.maxMarks) : null;
  const isStudentSelfCheck = Boolean(body.isStudentSelfCheck);

  const strictnessRubric =
    strictness === "LENIENT"
      ? "Lenient: Award generous step-marking whenever the student shows the right concept or formula, even with minor arithmetic slips."
      : strictness === "STRICT_BOARD"
      ? "Strict Board: Require correct final answer, SI units, stated formulas, balanced equations, and neat step justification."
      : "Standard: Fair board-style step marking with appropriate deductions for calculation, sign, unit, or concept mistakes.";

  const headerLines = [
    "Header to output: " + AI_CHECKER_HEADER,
    "Disclaimer to output: " + AI_CHECKER_DISCLAIMER,
    "Mode: " + (isStudentSelfCheck ? "Student Practice Self-Check (DOES NOT alter official marks)" : "Teacher Evaluation"),
    "Test Title: " + testTitle,
    "Subject: " + subject,
    "Student Board: " + board + (grade ? " • Class " + grade : ""),
    expectedMaxMarks && expectedMaxMarks > 0 ? "Expected Total Max Marks: " + expectedMaxMarks : "",
    "Strictness: " + strictnessRubric,
    answerKeyNotes ? "Teacher / Answer Key Notes:\n" + answerKeyNotes : "",
    "",
    questionFiles.length > 0
      ? "Attached ORDER: First " + questionFiles.length + " file(s) are the QUESTION PAPER / reference. The remaining " + answerFiles.length + " file(s) are the STUDENT'S ANSWER SHEET."
      : "Attached ORDER: " + answerFiles.length + " file(s) are the STUDENT'S ANSWER SHEET (no separate Question Paper PDF attached; infer questions accurately from the sheet).",
  ]
    .filter(Boolean)
    .join("\n");

  const parts = [{ text: headerLines }];
  questionFiles.forEach(function (f, idx) {
    parts.push({ text: "QUESTION PAPER File " + (idx + 1) + ": " + f.fileName });
    parts.push({ inlineData: { mimeType: f.mimeType, data: f.dataBase64 } });
  });
  answerFiles.forEach(function (f, idx) {
    parts.push({ text: "ANSWER SHEET File " + (idx + 1) + ": " + f.fileName });
    parts.push({ inlineData: { mimeType: f.mimeType, data: f.dataBase64 } });
  });
  parts.push({
    text: "Evaluate every question strictly as per the student's board. Include proper section names, question numbers, and sub-parts. List red-ink mistakes, marks cut & exact reason, complete model answer, and EXACTLY 3 practice questions with final answers for every wrong, partial, or unattempted question. Return valid JSON matching the schema.",
  });

  const jsonText = callGeminiWithFallback({
    contents: [{ role: "user", parts: parts }],
    systemInstruction: AI_PAPER_CHECK_SYSTEM_INSTRUCTION,
    responseSchema: AI_PAPER_CHECK_RESPONSE_SCHEMA,
    maxOutputTokens: 8192,
    thinkingLevel: "LOW",
  });

  let parsed;
  try {
    parsed = JSON.parse(jsonText);
  } catch (err) {
    return jsonOut({
      ok: false,
      error: "AI returned an incomplete report. Try checking fewer pages at once (2–4 clear photos work fastest).",
    });
  }

  return jsonOut({ ok: true, report: normalizeReport(parsed, board, expectedMaxMarks) });
}

function handleAskDoubt(body) {
  const questionText = String(body.questionText || "").trim().slice(0, 4000);
  const subject = String(body.subject || "General").trim().slice(0, 60);
  const board = String(body.board || "CBSE").trim().slice(0, 30);
  const grade = String(body.grade || "").trim().slice(0, 12);
  const rawHistory = Array.isArray(body.history) ? body.history.slice(-10) : [];
  const attachment = body.attachment && typeof body.attachment === "object" ? body.attachment : null;

  if (!questionText && !attachment) {
    return jsonOut({ ok: false, error: "Type a question or attach a photo/PDF first." });
  }

  const systemInstruction = [
    "You are AI MIT Sir, the friendly expert tutor for MIT Sir's Anadkat Academy (Ahmedabad, Classes 6–12 across CBSE, ICSE/ISC, GSEB, and IB boards).",
    "Student context: Board = " + board + (grade ? ", Class = " + grade : "") + ", Subject = " + subject + ".",
    "Explain step by step in a neat, encouraging, board-exam-ready way.",
    "Highlight the exact final answer clearly at the end.",
    "Use clean Unicode math (x², √, ±, ×, ÷, π, Δ, θ, °, ≤, ≥, ≠) — NO LaTeX backslashes or dollar signs.",
    "If the student attached a photo/PDF with a mistake, gently point out the exact step where the error occurred and show the correct working.",
  ].join("\n");

  const contents = [];
  for (let i = 0; i < rawHistory.length; i++) {
    const turn = rawHistory[i];
    const role = turn && turn.role === "model" ? "model" : "user";
    const text = String((turn && turn.text) || "").trim().slice(0, 3000);
    if (text) contents.push({ role: role, parts: [{ text: text }] });
  }

  const userParts = [];
  if (attachment && attachment.dataBase64 && attachment.mimeType) {
    const mimeType = normalizeMimeType(attachment.mimeType);
    if (!ALLOWED_MIME_TYPES[mimeType]) {
      return jsonOut({ ok: false, error: "Unsupported attachment type: " + mimeType });
    }
    const b64 = String(attachment.dataBase64).replace(/^data:[^;]+;base64,/, "").trim();
    if (b64.length > MAX_BASE64_TOTAL) {
      return jsonOut({ ok: false, error: "Attachment exceeds size limit." });
    }
    userParts.push({ inlineData: { mimeType: mimeType, data: b64 } });
  }
  userParts.push({
    text: questionText || "Please solve the question shown in the attached image/PDF step by step.",
  });
  contents.push({ role: "user", parts: userParts });

  const reply = callGeminiWithFallback({
    contents: contents,
    systemInstruction: systemInstruction,
    maxOutputTokens: 2048,
    thinkingLevel: "MINIMAL",
  });

  return jsonOut({ ok: true, reply: reply });
}

function doPost(e) {
  try {
    const body = JSON.parse((e && e.postData && e.postData.contents) || "{}");
    const action = String(body.action || "").trim();

    if (action === "ping") {
      const hasKey = Boolean(getProp("GEMINI_API_KEY"));
      const authCheck = Boolean(getProp("FIREBASE_WEB_API_KEY"));
      return jsonOut({
        ok: hasKey,
        hasGeminiKey: hasKey,
        authCheckEnabled: authCheck,
        message: hasKey
          ? "Gemini AI Bridge ready" + (authCheck ? " (Auth-verified)." : ".")
          : "Connected, but GEMINI_API_KEY is missing in Script Properties.",
        error: hasKey
          ? undefined
          : "Add GEMINI_API_KEY in Apps Script -> Project Settings -> Script Properties.",
      });
    }

    const authResult = verifyFirebaseUser(body.idToken);
    if (!authResult.ok) {
      return jsonOut({ ok: false, error: authResult.error || "Unauthorized." });
    }

    if (action === "aiCheckPaper") {
      return handleCheckPaper(body);
    }
    if (action === "aiAskDoubt") {
      return handleAskDoubt(body);
    }

    return jsonOut({ ok: false, error: "Unknown action: " + action });
  } catch (err) {
    return jsonOut({ ok: false, error: String((err && err.message) || err || "Bridge error.") });
  }
}

function doGet() {
  const hasKey = Boolean(getProp("GEMINI_API_KEY"));
  const model = getProp("GEMINI_MODEL") || "gemini-4-hydrogen";
  return jsonOut({
    ok: hasKey,
    service: "Anadkat Academy Gemini AI Bridge",
    hasGeminiKey: hasKey,
    defaultModel: model,
    authCheckEnabled: Boolean(getProp("FIREBASE_WEB_API_KEY")),
  });
}
