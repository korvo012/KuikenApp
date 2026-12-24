import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  browserLocalPersistence,
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  setPersistence,
  signInWithPopup,
  signOut,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  collection,
  doc,
  getFirestore,
  onSnapshot,
  query,
  serverTimestamp,
  updateDoc,
  where,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";
import {
  FIREBASE_CONFIG,
  FIRESTORE_DATABASE_ID,
  SCHOOL_CODE,
  ZAVUCH_ADMIN_EMAIL,
  ZAVUCH_PANEL_LOGIN,
  ZAVUCH_PANEL_PASSWORD_SHA256,
} from "./firebase-config.js";

const UNSPECIFIED_CLASS = "Сынып көрсетілмеген";
const UI_UNLOCK_KEY = "kuiken_zavuch_ui_unlocked";
const STATUS_LABELS = {
  pending: "Тексеруде",
  approved: "Тексерілді ✓",
  needs_revision: "Ескерту бар",
};

const els = {
  configNotice: document.getElementById("configNotice"),
  authLoadingPanel: document.getElementById("authLoadingPanel"),
  authPanel: document.getElementById("authPanel"),
  zavuchLoginForm: document.getElementById("zavuchLoginForm"),
  zavuchLoginInput: document.getElementById("zavuchLoginInput"),
  zavuchPasswordInput: document.getElementById("zavuchPasswordInput"),
  btnZavuchLogin: document.getElementById("btnZavuchLogin"),
  authError: document.getElementById("authError"),
  googleConnectPanel: document.getElementById("googleConnectPanel"),
  googleAuthError: document.getElementById("googleAuthError"),
  btnSignIn: document.getElementById("btnSignIn"),
  btnLockFromGoogle: document.getElementById("btnLockFromGoogle"),
  deniedPanel: document.getElementById("deniedPanel"),
  deniedMessage: document.getElementById("deniedMessage"),
  btnSwitchAccount: document.getElementById("btnSwitchAccount"),
  userControls: document.getElementById("userControls"),
  userEmailLabel: document.getElementById("userEmailLabel"),
  btnSignOut: document.getElementById("btnSignOut"),
  btnExportCsv: document.getElementById("btnExportCsv"),
  dashboard: document.getElementById("dashboard"),
  dashError: document.getElementById("dashError"),
  kpiTotal: document.getElementById("kpiTotal"),
  kpiPending: document.getElementById("kpiPending"),
  kpiApproved: document.getElementById("kpiApproved"),
  kpiRevision: document.getElementById("kpiRevision"),
  filterSearch: document.getElementById("filterSearch"),
  filterTeacher: document.getElementById("filterTeacher"),
  filterClass: document.getElementById("filterClass"),
  filterSubject: document.getElementById("filterSubject"),
  filterStatus: document.getElementById("filterStatus"),
  filterDate: document.getElementById("filterDate"),
  btnResetFilters: document.getElementById("btnResetFilters"),
  resultCountLabel: document.getElementById("resultCountLabel"),
  tabTable: document.getElementById("tabTable"),
  tabSchedule: document.getElementById("tabSchedule"),
  tabFolders: document.getElementById("tabFolders"),
  tabTrash: document.getElementById("tabTrash"),
  trashCountBadge: document.getElementById("trashCountBadge"),
  scheduleView: document.getElementById("scheduleView"),
  scheduleDayChips: document.getElementById("scheduleDayChips"),
  scheduleDateInput: document.getElementById("scheduleDateInput"),
  scheduleShiftSelect: document.getElementById("scheduleShiftSelect"),
  scheduleClassSelect: document.getElementById("scheduleClassSelect"),
  scheduleSearchInput: document.getElementById("scheduleSearchInput"),
  scheduleClassesGrid: document.getElementById("scheduleClassesGrid"),
  scheduleEmpty: document.getElementById("scheduleEmpty"),
  swapModal: document.getElementById("swapModal"),
  swapModalMeta: document.getElementById("swapModalMeta"),
  swapOriginalTeacher: document.getElementById("swapOriginalTeacher"),
  swapTeacherSelect: document.getElementById("swapTeacherSelect"),
  swapCustomTeacher: document.getElementById("swapCustomTeacher"),
  btnCloseSwapModal: document.getElementById("btnCloseSwapModal"),
  btnCancelSwap: document.getElementById("btnCancelSwap"),
  btnClearSwap: document.getElementById("btnClearSwap"),
  btnSaveSwap: document.getElementById("btnSaveSwap"),
  tableView: document.getElementById("tableView"),
  tableBody: document.getElementById("tableBody"),
  tableEmpty: document.getElementById("tableEmpty"),
  foldersView: document.getElementById("foldersView"),
  folderBreadcrumb: document.getElementById("folderBreadcrumb"),
  btnFolderBack: document.getElementById("btnFolderBack"),
  activeFolderTitle: document.getElementById("activeFolderTitle"),
  foldersGrid: document.getElementById("foldersGrid"),
  folderItemsList: document.getElementById("folderItemsList"),
  foldersEmpty: document.getElementById("foldersEmpty"),
  trashView: document.getElementById("trashView"),
  trashList: document.getElementById("trashList"),
  trashEmpty: document.getElementById("trashEmpty"),
  reviewModal: document.getElementById("reviewModal"),
  modalMeta: document.getElementById("modalMeta"),
  modalTitle: document.getElementById("modalTitle"),
  mTeacherName: document.getElementById("mTeacherName"),
  mDate: document.getElementById("mDate"),
  mTopic: document.getElementById("mTopic"),
  mLearningObj: document.getElementById("mLearningObj"),
  mLessonObj: document.getElementById("mLessonObj"),
  mFileName: document.getElementById("mFileName"),
  mAiBadge: document.getElementById("mAiBadge"),
  btnTogglePdf: document.getElementById("btnTogglePdf"),
  btnDownloadPdf: document.getElementById("btnDownloadPdf"),
  btnOpenPdfTab: document.getElementById("btnOpenPdfTab"),
  btnPrintPdfFallback: document.getElementById("btnPrintPdfFallback"),
  mPdfStatusNote: document.getElementById("mPdfStatusNote"),
  pdfPreviewWrap: document.getElementById("pdfPreviewWrap"),
  pdfPreviewFrame: document.getElementById("pdfPreviewFrame"),
  mReviewStatus: document.getElementById("mReviewStatus"),
  mZavuchComment: document.getElementById("mZavuchComment"),
  modalError: document.getElementById("modalError"),
  modalSuccess: document.getElementById("modalSuccess"),
  btnCloseModal: document.getElementById("btnCloseModal"),
  btnCancelModal: document.getElementById("btnCancelModal"),
  btnSaveReview: document.getElementById("btnSaveReview"),
  btnDeleteSubmission: document.getElementById("btnDeleteSubmission"),
  btnRestoreSubmission: document.getElementById("btnRestoreSubmission"),
};

function readUiUnlockFlag() {
  try {
    return window.localStorage.getItem(UI_UNLOCK_KEY) === "1";
  } catch {
    return false;
  }
}

function writeUiUnlockFlag(unlocked) {
  try {
    if (unlocked) {
      window.localStorage.setItem(UI_UNLOCK_KEY, "1");
    } else {
      window.localStorage.removeItem(UI_UNLOCK_KEY);
    }
  } catch {
    // Ignore storage quota or private-mode restriction
  }
}

let auth = null;
let db = null;
let unsubscribe = null;
let currentFirebaseUser = null;
let isZavuchUnlocked = readUiUnlockFlag();
let isAuthChecking = true;
let allSubmissions = [];
let activeSubmissions = [];
let trashedSubmissions = [];
let filteredSubmissions = [];
let filteredTrashed = [];
let activeView = "table";
let activeFolder = null;
let editingSubmission = null;
let activePdfObjectUrl = null;
const SCHEDULE_SWAPS_KEY = "kuiken_zavuch_schedule_swaps_v1";
const ZAVUCH_RESET_FLAG = "kuiken_zavuch_qmzh_reset_v1";
try {
  if (!window.localStorage.getItem(ZAVUCH_RESET_FLAG)) {
    window.localStorage.removeItem(SCHEDULE_SWAPS_KEY);
    window.localStorage.setItem(ZAVUCH_RESET_FLAG, "1");
  }
} catch {
  // Ignore storage restrictions
}
const DAY_LABELS = ["Дүйсенбі", "Сейсенбі", "Сәрсенбі", "Бейсенбі", "Жұма"];
let scheduleData = null;
let scheduleLoadPromise = null;
let scheduleSelectedDay = (() => {
  const jsDay = new Date().getDay(); // 0=Sun..6=Sat
  return jsDay >= 1 && jsDay <= 5 ? jsDay - 1 : 0;
})();
let scheduleSwaps = (() => {
  try {
    return JSON.parse(window.localStorage.getItem(SCHEDULE_SWAPS_KEY) || "{}") || {};
  } catch {
    return {};
  }
})();
let editingSwapContext = null;

function todayIsoLocal() {
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, "0");
  const d = String(now.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

function saveScheduleSwaps() {
  try {
    window.localStorage.setItem(SCHEDULE_SWAPS_KEY, JSON.stringify(scheduleSwaps));
  } catch {
    // Ignore storage quota issues
  }
}

function normKey(s) {
  return String(s || "")
    .toLowerCase()
    .replace(/[«»"'’`№\s.-]+/g, "")
    .trim();
}

function swapKey(dateIso, className, lessonNumber) {
  return `${dateIso || "any"}__${normKey(className)}__${lessonNumber}`;
}

async function ensureScheduleLoaded() {
  if (scheduleData) return scheduleData;
  if (!scheduleLoadPromise) {
    scheduleLoadPromise = fetch("./class_schedules.json")
      .then((res) => {
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        return res.json();
      })
      .then((json) => {
        scheduleData = json;
        populateScheduleSelectors(json);
        return json;
      })
      .catch((err) => {
        console.error("Failed loading class_schedules.json:", err);
        scheduleLoadPromise = null;
        return null;
      });
  }
  return scheduleLoadPromise;
}

function populateScheduleSelectors(data) {
  if (!data) return;
  if (els.scheduleClassSelect && els.scheduleClassSelect.options.length <= 1) {
    const classes = (data.classes || []).map((c) => c.className).filter(Boolean);
    classes.forEach((cls) => {
      const opt = document.createElement("option");
      opt.value = cls;
      opt.textContent = cls;
      els.scheduleClassSelect.appendChild(opt);
    });
  }
  if (els.swapTeacherSelect && els.swapTeacherSelect.options.length <= 1) {
    const names = Object.values(data.teachers || {})
      .map((n) => String(n || "").trim())
      .filter(Boolean)
      .sort((a, b) => a.localeCompare(b, "kk"));
    Array.from(new Set(names)).forEach((name) => {
      const opt = document.createElement("option");
      opt.value = name;
      opt.textContent = name;
      els.swapTeacherSelect.appendChild(opt);
    });
  }
  renderScheduleDayChips();
}

function renderScheduleDayChips() {
  if (!els.scheduleDayChips) return;
  els.scheduleDayChips.textContent = "";
  DAY_LABELS.forEach((label, idx) => {
    const btn = makeEl("button", idx === scheduleSelectedDay ? "day-chip active" : "day-chip", label);
    btn.type = "button";
    btn.addEventListener("click", () => {
      scheduleSelectedDay = idx;
      renderScheduleDayChips();
      renderSchedule();
    });
    els.scheduleDayChips.appendChild(btn);
  });
}

function findMatchingSubmission(dateIso, className, subject) {
  const targetCls = normKey(className);
  const targetSub = normKey(subject);
  if (!targetCls || !targetSub) return null;
  const matches = activeSubmissions.filter((sub) => {
    const sCls = normKey(sub.className);
    const sSub = normKey(sub.subject);
    if (!sCls || !sSub) return false;
    const classOk = sCls === targetCls;
    const subjOk = sSub === targetSub || sSub.includes(targetSub) || targetSub.includes(sSub);
    return classOk && subjOk;
  });
  if (matches.length === 0) return null;
  if (dateIso) {
    const exactDate = matches.find((m) => String(m.dateIso || "").trim() === dateIso);
    if (exactDate) return exactDate;
  }
  return matches[0];
}

function openSwapModal(ctx) {
  editingSwapContext = ctx;
  const key = swapKey(ctx.dateIso, ctx.className, ctx.lessonNumber);
  const existingSwap = scheduleSwaps[key] || "";
  els.swapModalMeta.textContent = `${ctx.className} • ${DAY_LABELS[scheduleSelectedDay]} • ${ctx.lessonNumber}-сабақ (${ctx.subject})`;
  els.swapOriginalTeacher.textContent = `Негізгі мұғалім: ${ctx.originalTeachers || "Көрсетілмеген"}`;
  els.swapTeacherSelect.value = existingSwap;
  els.swapCustomTeacher.value =
    existingSwap && els.swapTeacherSelect.value !== existingSwap ? existingSwap : "";
  els.btnClearSwap.hidden = !existingSwap;
  els.swapModal.hidden = false;
}

function closeSwapModal() {
  editingSwapContext = null;
  els.swapModal.hidden = true;
}

function saveSwapFromModal() {
  if (!editingSwapContext) return;
  const chosen = els.swapCustomTeacher.value.trim() || els.swapTeacherSelect.value.trim();
  const key = swapKey(editingSwapContext.dateIso, editingSwapContext.className, editingSwapContext.lessonNumber);
  if (chosen) {
    scheduleSwaps[key] = chosen.slice(0, 80);
  } else {
    delete scheduleSwaps[key];
  }
  saveScheduleSwaps();
  closeSwapModal();
  renderSchedule();
}

function clearSwapFromModal() {
  if (!editingSwapContext) return;
  const key = swapKey(editingSwapContext.dateIso, editingSwapContext.className, editingSwapContext.lessonNumber);
  delete scheduleSwaps[key];
  saveScheduleSwaps();
  closeSwapModal();
  renderSchedule();
}

async function renderSchedule() {
  const data = await ensureScheduleLoaded();
  if (!data) {
    els.scheduleClassesGrid.textContent = "";
    els.scheduleEmpty.hidden = false;
    return;
  }
  const dateIso = els.scheduleDateInput.value || todayIsoLocal();
  if (!els.scheduleDateInput.value) els.scheduleDateInput.value = dateIso;
  const shiftFilter = els.scheduleShiftSelect.value;
  const classFilter = els.scheduleClassSelect.value;
  const q = els.scheduleSearchInput.value.trim().toLowerCase();

  els.scheduleClassesGrid.textContent = "";
  let totalLessonsShown = 0;

  (data.classes || []).forEach((clsObj) => {
    if (shiftFilter && String(clsObj.shift) !== shiftFilter) return;
    if (classFilter && clsObj.className !== classFilter) return;
    const dayLessons = Array.isArray(clsObj.days?.[scheduleSelectedDay])
      ? clsObj.days[scheduleSelectedDay]
      : [];
    const matchingLessons = dayLessons.filter((lesson) => {
      if (!q) return true;
      const teachers = (lesson.slots || []).map((s) => s.teacherName || "").join(" ");
      const swapName = scheduleSwaps[swapKey(dateIso, clsObj.className, lesson.lessonNumber)] || "";
      const hay = `${clsObj.className} ${lesson.subject} ${teachers} ${swapName}`.toLowerCase();
      return hay.includes(q);
    });
    if (matchingLessons.length === 0) return;

    const card = makeEl("article", "schedule-class-card");
    const header = makeEl("div", "schedule-class-header");
    header.append(
      makeEl("h3", "", clsObj.className),
      makeEl("span", "chip chip-ext", `${clsObj.shift}-ауысым${clsObj.homeroomTeacher ? ` • ${clsObj.homeroomTeacher}` : ""}`)
    );
    card.appendChild(header);

    const list = makeEl("div", "schedule-lesson-list");
    matchingLessons.forEach((lesson) => {
      totalLessonsShown += 1;
      const row = makeEl("div", "schedule-lesson-row");
      const left = makeEl("div", "schedule-lesson-left");
      left.appendChild(makeEl("div", "lesson-num-badge", String(lesson.lessonNumber)));

      const main = makeEl("div", "lesson-main");
      const origTeachers = Array.from(
        new Set((lesson.slots || []).map((s) => String(s.teacherName || "").trim()).filter(Boolean))
      ).join(", ");
      const matchedSub = findMatchingSubmission(dateIso, clsObj.className, lesson.subject);
      const manualSwap = scheduleSwaps[swapKey(dateIso, clsObj.className, lesson.lessonNumber)] || "";

      // Detect implicit substitution when a different teacher uploaded ҚМЖ for this lesson
      const subTeacher = String(matchedSub?.teacherName || matchedSub?.ownerName || "").trim();
      const autoSwap =
        !manualSwap &&
        subTeacher &&
        origTeachers &&
        !normKey(origTeachers).includes(normKey(subTeacher)) &&
        !normKey(subTeacher).includes(normKey(origTeachers))
          ? subTeacher
          : "";
      const activeSwap = manualSwap || autoSwap;

      const subjectRow = makeEl("div", "lesson-subject-row");
      if (matchedSub) {
        const subBtn = makeEl("button", "lesson-subject-link", `${lesson.subject} 📄`);
        subBtn.type = "button";
        subBtn.title = "ҚМЖ PDF нұсқасын ашу";
        subBtn.addEventListener("click", () => openReviewModal(matchedSub, true));
        subjectRow.appendChild(subBtn);
      } else {
        subjectRow.appendChild(makeEl("span", "lesson-subject-text", lesson.subject));
      }

      if (matchedSub?.reviewStatus === "approved") {
        subjectRow.appendChild(makeEl("span", "chip chip-signed", "✓ Тексерілді"));
      } else if (matchedSub?.reviewStatus === "needs_revision") {
        subjectRow.appendChild(makeEl("span", "chip chip-needs_revision", "! Ескерту"));
      } else if (matchedSub) {
        subjectRow.appendChild(makeEl("span", "chip chip-pending", "ҚМЖ бар"));
      }

      main.appendChild(subjectRow);

      const teacherLine = makeEl("div", "lesson-teacher-line");
      teacherLine.appendChild(makeEl("span", "", lesson.timeRange || ""));
      if (activeSwap) {
        teacherLine.appendChild(makeEl("span", "teacher-replaced", origTeachers || "—"));
        teacherLine.appendChild(
          makeEl("span", "chip chip-swap", manualSwap ? `Замен: ${manualSwap}` : `Замен (ҚМЖ): ${autoSwap}`)
        );
      } else if (origTeachers) {
        teacherLine.appendChild(makeEl("strong", "", origTeachers));
      }
      main.appendChild(teacherLine);
      left.appendChild(main);

      const btnSwap = makeEl("button", "btn btn-outline btn-sm", manualSwap ? "Өзгерту" : "+ Замен");
      btnSwap.type = "button";
      btnSwap.addEventListener("click", () =>
        openSwapModal({
          dateIso,
          className: clsObj.className,
          lessonNumber: lesson.lessonNumber,
          subject: lesson.subject,
          originalTeachers: origTeachers,
        })
      );

      row.append(left, btnSwap);
      list.appendChild(row);
    });

    card.appendChild(list);
    els.scheduleClassesGrid.appendChild(card);
  });

  els.scheduleEmpty.hidden = totalLessonsShown > 0;
  els.resultCountLabel.textContent = `${totalLessonsShown} сабақ • ${DAY_LABELS[scheduleSelectedDay]}`;
}

async function sha256Hex(text) {
  const bytes = new TextEncoder().encode(text);
  const hashBuffer = await crypto.subtle.digest("SHA-256", bytes);
  return Array.from(new Uint8Array(hashBuffer))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function safeEqualHex(a, b) {
  if (typeof a !== "string" || typeof b !== "string" || a.length !== b.length) {
    return false;
  }
  let diff = 0;
  for (let i = 0; i < a.length; i += 1) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

async function verifyZavuchCredentials(login, password) {
  const cleanLogin = String(login || "").trim().toLowerCase();
  const cleanPass = String(password || "").trim();
  if (cleanLogin !== ZAVUCH_PANEL_LOGIN.toLowerCase() || !cleanPass) {
    return false;
  }
  const digest = await sha256Hex(`${cleanLogin}:${cleanPass}`);
  return safeEqualHex(digest, ZAVUCH_PANEL_PASSWORD_SHA256);
}

function isPlaceholderConfig() {
  return (
    !FIREBASE_CONFIG.apiKey ||
    FIREBASE_CONFIG.apiKey.startsWith("YOUR_") ||
    !FIREBASE_CONFIG.appId ||
    FIREBASE_CONFIG.appId.startsWith("YOUR_")
  );
}

function setBanner(el, message) {
  if (!message) {
    el.hidden = true;
    el.textContent = "";
  } else {
    el.hidden = false;
    el.textContent = message;
  }
}

function makeEl(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text !== undefined && text !== null) node.textContent = String(text);
  return node;
}

function formatDate(iso) {
  if (!iso || !/^\d{4}-\d{2}-\d{2}$/.test(iso)) return iso || "—";
  const [y, m, d] = iso.split("-");
  return `${d}.${m}.${y}`;
}

function timestampToMillis(ts) {
  if (!ts) return 0;
  if (typeof ts.toMillis === "function") return ts.toMillis();
  if (typeof ts.seconds === "number") return ts.seconds * 1000;
  return 0;
}

function gradeSortNumber(className) {
  const match = String(className || "").match(/(\d{1,2})/);
  return match ? parseInt(match[1], 10) : 99;
}

function isAuthorizedZavuch(user) {
  return Boolean(
    user &&
      user.emailVerified === true &&
      String(user.email || "").toLowerCase() === ZAVUCH_ADMIN_EMAIL.toLowerCase()
  );
}

function statusChip(statusRaw) {
  const key = STATUS_LABELS[statusRaw] ? statusRaw : "pending";
  return makeEl("span", `chip chip-${key}`, STATUS_LABELS[key]);
}

function updateFilterOptions() {
  const fillSelect = (selectEl, values, placeholder) => {
    const prev = selectEl.value;
    selectEl.textContent = "";
    const first = makeEl("option", "", placeholder);
    first.value = "";
    selectEl.appendChild(first);
    values.forEach((v) => {
      const opt = makeEl("option", "", v);
      opt.value = v;
      selectEl.appendChild(opt);
    });
    if (values.includes(prev)) selectEl.value = prev;
  };

  const teachers = [...new Set(activeSubmissions.map((s) => s.teacherName).filter(Boolean))].sort((a, b) =>
    a.localeCompare(b, "kk")
  );
  const classes = [...new Set(activeSubmissions.map((s) => s.className || UNSPECIFIED_CLASS))].sort((a, b) => {
    if (a === UNSPECIFIED_CLASS) return 1;
    if (b === UNSPECIFIED_CLASS) return -1;
    const diff = gradeSortNumber(a) - gradeSortNumber(b);
    return diff !== 0 ? diff : a.localeCompare(b, "kk");
  });
  const subjects = [...new Set(activeSubmissions.map((s) => s.subject).filter(Boolean))].sort((a, b) =>
    a.localeCompare(b, "kk")
  );

  fillSelect(els.filterTeacher, teachers, "Барлық мұғалімдер");
  fillSelect(els.filterClass, classes, "Барлық сыныптар");
  fillSelect(els.filterSubject, subjects, "Барлық пәндер");
}

function matchesFilterQuery(item, q, teacher, cls, subject, status, date, ignoreStatus = false) {
  const folderName = item.className || UNSPECIFIED_CLASS;
  if (teacher && item.teacherName !== teacher) return false;
  if (cls && folderName !== cls) return false;
  if (subject && item.subject !== subject) return false;
  if (!ignoreStatus && status && (item.reviewStatus || "pending") !== status) return false;
  if (date && item.dateIso !== date) return false;
  if (q) {
    const hay = [
      item.teacherName,
      item.ownerName,
      item.className,
      item.subject,
      item.topic,
      item.learningObjective,
      item.lessonObjective,
      item.fileName,
      item.zavuchComment,
    ]
      .join(" ")
      .toLowerCase();
    if (!hay.includes(q)) return false;
  }
  return true;
}

function applyFiltersAndRender() {
  const q = els.filterSearch.value.trim().toLowerCase();
  const teacher = els.filterTeacher.value;
  const cls = els.filterClass.value;
  const subject = els.filterSubject.value;
  const status = els.filterStatus.value;
  const date = els.filterDate.value;

  filteredSubmissions = activeSubmissions.filter((item) =>
    matchesFilterQuery(item, q, teacher, cls, subject, status, date, false)
  );
  filteredTrashed = trashedSubmissions.filter((item) =>
    matchesFilterQuery(item, q, teacher, cls, subject, status, date, true)
  );

  // Update KPIs across ALL active (non-trashed) school submissions
  const pendingCount = activeSubmissions.filter((s) => (s.reviewStatus || "pending") === "pending").length;
  const approvedCount = activeSubmissions.filter((s) => s.reviewStatus === "approved").length;
  const revisionCount = activeSubmissions.filter((s) => s.reviewStatus === "needs_revision").length;
  els.kpiTotal.textContent = String(activeSubmissions.length);
  els.kpiPending.textContent = String(pendingCount);
  els.kpiApproved.textContent = String(approvedCount);
  els.kpiRevision.textContent = String(revisionCount);
  els.trashCountBadge.textContent = String(trashedSubmissions.length);

  if (activeView === "trash") {
    els.resultCountLabel.textContent = `Себетте: ${filteredTrashed.length} құжат`;
    els.tableView.hidden = true;
    els.scheduleView.hidden = true;
    els.foldersView.hidden = true;
    els.trashView.hidden = false;
    renderTrash();
  } else if (activeView === "schedule") {
    els.tableView.hidden = true;
    els.scheduleView.hidden = false;
    els.foldersView.hidden = true;
    els.trashView.hidden = true;
    renderSchedule();
  } else if (activeView === "folders") {
    els.resultCountLabel.textContent = `${filteredSubmissions.length} құжат`;
    els.tableView.hidden = true;
    els.scheduleView.hidden = true;
    els.foldersView.hidden = false;
    els.trashView.hidden = true;
    renderFolders();
  } else {
    els.resultCountLabel.textContent = `${filteredSubmissions.length} құжат`;
    els.tableView.hidden = false;
    els.scheduleView.hidden = true;
    els.foldersView.hidden = true;
    els.trashView.hidden = true;
    renderTable();
  }
}

function renderTable() {
  els.tableBody.textContent = "";
  if (filteredSubmissions.length === 0) {
    els.tableEmpty.hidden = false;
    return;
  }
  els.tableEmpty.hidden = true;

  filteredSubmissions.forEach((item) => {
    const tr = document.createElement("tr");

    const tdDate = makeEl("td", "", formatDate(item.dateIso));
    const tdTeacher = makeEl("td", "");
    tdTeacher.appendChild(makeEl("strong", "", item.teacherName || item.ownerName || "—"));
    if (item.ownerName && item.ownerName !== item.teacherName) {
      tdTeacher.appendChild(makeEl("span", "subtext", item.ownerName));
    }

    const tdClass = makeEl("td", "");
    tdClass.appendChild(makeEl("strong", "", item.className || UNSPECIFIED_CLASS));
    if (item.subject) {
      tdClass.appendChild(makeEl("span", "subtext", item.subject));
    }

    const tdTopic = makeEl("td", "");
    tdTopic.appendChild(makeEl("strong", "", item.topic || "—"));
    if (item.zavuchComment) {
      tdTopic.appendChild(makeEl("span", "subtext", `Пікір: ${item.zavuchComment}`));
    }

    const tdFile = makeEl("td", "");
    const ext = String(item.fileExtension || "").toUpperCase() || "FILE";
    tdFile.appendChild(makeEl("span", "chip chip-ext", ext));
    tdFile.appendChild(makeEl("span", "subtext", item.fileName || "—"));

    const tdAi = makeEl("td", "");
    tdAi.appendChild(makeEl("span", "chip chip-ai", item.aiVerified ? "5/5 ✓" : "Тексерілмеген"));

    const tdStatus = makeEl("td", "");
    tdStatus.appendChild(statusChip(item.reviewStatus));

    const tdAction = makeEl("td", "");
    const actionWrap = makeEl("div", "action-group");
    const btnPdf = makeEl("button", "btn btn-primary btn-sm", "PDF");
    btnPdf.type = "button";
    btnPdf.addEventListener("click", () => openReviewModal(item, true));
    const btnReview = makeEl("button", "btn btn-outline btn-sm", "Тексеру");
    btnReview.type = "button";
    btnReview.addEventListener("click", () => openReviewModal(item, false));
    const btnTrash = makeEl("button", "btn btn-danger-ghost btn-sm", "Себетке");
    btnTrash.type = "button";
    btnTrash.addEventListener("click", () => moveItemToTrash(item));
    actionWrap.append(btnPdf, btnReview, btnTrash);
    tdAction.appendChild(actionWrap);

    tr.append(tdDate, tdTeacher, tdClass, tdTopic, tdFile, tdAi, tdStatus, tdAction);
    els.tableBody.appendChild(tr);
  });
}

function renderFolders() {
  els.foldersGrid.textContent = "";
  els.folderItemsList.textContent = "";

  const groups = new Map();
  filteredSubmissions.forEach((item) => {
    const key = item.className || UNSPECIFIED_CLASS;
    if (!groups.has(key)) groups.set(key, []);
    groups.get(key).push(item);
  });

  if (groups.size === 0) {
    activeFolder = null;
    els.folderBreadcrumb.hidden = true;
    els.foldersGrid.hidden = true;
    els.folderItemsList.hidden = true;
    els.foldersEmpty.hidden = false;
    return;
  }
  els.foldersEmpty.hidden = true;

  if (activeFolder && !groups.has(activeFolder)) {
    activeFolder = null;
  }

  if (!activeFolder) {
    els.folderBreadcrumb.hidden = true;
    els.foldersGrid.hidden = false;
    els.folderItemsList.hidden = true;

    const sortedKeys = [...groups.keys()].sort((a, b) => {
      if (a === UNSPECIFIED_CLASS) return 1;
      if (b === UNSPECIFIED_CLASS) return -1;
      const diff = gradeSortNumber(a) - gradeSortNumber(b);
      return diff !== 0 ? diff : a.localeCompare(b, "kk");
    });

    sortedKeys.forEach((folderName) => {
      const items = groups.get(folderName);
      const pending = items.filter((i) => (i.reviewStatus || "pending") === "pending").length;
      const approved = items.filter((i) => i.reviewStatus === "approved").length;
      const revision = items.filter((i) => i.reviewStatus === "needs_revision").length;

      const card = makeEl("button", "folder-card");
      card.type = "button";
      card.appendChild(makeEl("div", "folder-icon", "📁"));
      card.appendChild(makeEl("div", "folder-title", folderName));

      const stats = makeEl("div", "folder-stats");
      stats.appendChild(makeEl("span", "chip chip-ai", `${items.length} ҚМЖ`));
      if (pending > 0) stats.appendChild(makeEl("span", "chip chip-pending", `Тексеруде: ${pending}`));
      if (approved > 0) stats.appendChild(makeEl("span", "chip chip-approved", `Тексерілді: ${approved}`));
      if (revision > 0) stats.appendChild(makeEl("span", "chip chip-needs_revision", `Ескерту: ${revision}`));
      card.appendChild(stats);

      card.addEventListener("click", () => {
        activeFolder = folderName;
        renderFolders();
      });
      els.foldersGrid.appendChild(card);
    });
  } else {
    els.folderBreadcrumb.hidden = false;
    els.activeFolderTitle.textContent = `${activeFolder} (${groups.get(activeFolder).length} ҚМЖ)`;
    els.foldersGrid.hidden = true;
    els.folderItemsList.hidden = false;

    groups.get(activeFolder).forEach((item) => {
      const card = makeEl("article", "qmzh-item-card");
      const main = makeEl("div", "qmzh-item-main");

      const topRow = makeEl("div", "folder-stats");
      topRow.appendChild(statusChip(item.reviewStatus));
      topRow.appendChild(makeEl("span", "chip chip-ext", String(item.fileExtension || "").toUpperCase()));
      topRow.appendChild(makeEl("span", "chip chip-ai", formatDate(item.dateIso)));
      main.appendChild(topRow);

      main.appendChild(makeEl("h3", "qmzh-item-title", item.topic || item.fileName || "—"));
      main.appendChild(
        makeEl(
          "div",
          "subtext",
          [item.teacherName, item.subject, item.fileName].filter(Boolean).join(" • ")
        )
      );
      if (item.zavuchComment) {
        main.appendChild(makeEl("div", "qmzh-item-comment", `Завуч пікірі: ${item.zavuchComment}`));
      }

      const actions = makeEl("div", "action-group");
      const btnPdf = makeEl("button", "btn btn-outline btn-sm", "PDF көру");
      btnPdf.type = "button";
      btnPdf.addEventListener("click", () => openReviewModal(item, true));

      const btn = makeEl("button", "btn btn-primary btn-sm", "Тексеру / пікір");
      btn.type = "button";
      btn.addEventListener("click", () => openReviewModal(item, false));

      const btnTrash = makeEl("button", "btn btn-danger-ghost btn-sm", "Себетке");
      btnTrash.type = "button";
      btnTrash.addEventListener("click", () => moveItemToTrash(item));
      actions.append(btnPdf, btn, btnTrash);

      card.append(main, actions);
      els.folderItemsList.appendChild(card);
    });
  }
}

function renderTrash() {
  els.trashList.textContent = "";
  if (filteredTrashed.length === 0) {
    els.trashEmpty.hidden = false;
    return;
  }
  els.trashEmpty.hidden = true;

  filteredTrashed.forEach((item) => {
    const card = makeEl("article", "qmzh-item-card trash-card");
    const main = makeEl("div", "qmzh-item-main");

    const topRow = makeEl("div", "folder-stats");
    const who = item.trashedBy === "teacher" ? "Себетте (мұғалім салды)" : "Себетте";
    topRow.appendChild(makeEl("span", "chip chip-trash", who));
    topRow.appendChild(makeEl("span", "chip chip-ext", String(item.fileExtension || "").toUpperCase()));
    topRow.appendChild(makeEl("span", "chip chip-ai", formatDate(item.dateIso)));
    main.appendChild(topRow);

    main.appendChild(makeEl("h3", "qmzh-item-title", item.topic || item.fileName || "—"));
    main.appendChild(
      makeEl(
        "div",
        "subtext",
        [item.teacherName || item.ownerName, item.className || UNSPECIFIED_CLASS, item.subject, item.fileName]
          .filter(Boolean)
          .join(" • ")
      )
    );
    if (item.trashedAt) {
      const ms = timestampToMillis(item.trashedAt);
      if (ms > 0) {
        main.appendChild(
          makeEl("div", "subtext", `Себетке салынған уақыты: ${new Date(ms).toLocaleString("kk-KZ")}`)
        );
      }
    }

    const actions = makeEl("div", "action-group");
    const btnPdf = makeEl("button", "btn btn-outline btn-sm", "PDF көру");
    btnPdf.type = "button";
    btnPdf.addEventListener("click", () => openReviewModal(item, true));

    const btnRestore = makeEl("button", "btn btn-restore btn-sm", "Қалпына келтіру");
    btnRestore.type = "button";
    btnRestore.addEventListener("click", () => restoreItemFromTrash(item));
    actions.append(btnPdf, btnRestore);

    card.append(main, actions);
    els.trashList.appendChild(card);
  });
}

const pdfBlobUrlCache = new Map();

function revokeActivePdfUrl() {
  if (els.pdfPreviewFrame) {
    els.pdfPreviewFrame.removeAttribute("src");
  }
  activePdfObjectUrl = null;
  if (els.pdfPreviewWrap) {
    els.pdfPreviewWrap.hidden = true;
  }
  if (els.btnTogglePdf) {
    els.btnTogglePdf.textContent = "📄 PDF ашу";
  }
}

function safePdfFileName(item) {
  const raw = String(item?.pdfFileName || item?.fileName || "qmzh.pdf").trim();
  const base = raw.replace(/\.(docx?|pdf)$/i, "").replace(/[^a-zA-Z0-9а-яА-ЯәғқңөұүһіӘҒҚҢӨҰҮҺІ._ -]/g, "_").trim() || "qmzh";
  return `${base.slice(0, 80)}.pdf`;
}

function buildPdfBlobUrl(item) {
  const b64 = String(item?.pdfBase64 || "").replace(/\s+/g, "");
  if (!b64) return null;
  const cacheKey = `${item?.id || "tmp"}_${b64.length}`;
  const cached = pdfBlobUrlCache.get(cacheKey);
  if (cached) return cached;
  try {
    const binary = window.atob(b64);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i += 1) {
      bytes[i] = binary.charCodeAt(i);
    }
    if (bytes.length < 4 || bytes[0] !== 0x25 || bytes[1] !== 0x50 || bytes[2] !== 0x44 || bytes[3] !== 0x46) {
      return null;
    }
    const blob = new Blob([bytes], { type: "application/pdf" });
    const url = URL.createObjectURL(blob);
    pdfBlobUrlCache.set(cacheKey, url);
    return url;
  } catch (err) {
    console.error("Failed to decode pdfBase64:", err);
    return null;
  }
}

function ensureActivePdfUrl() {
  if (activePdfObjectUrl) return activePdfObjectUrl;
  if (!editingSubmission) return null;
  activePdfObjectUrl = buildPdfBlobUrl(editingSubmission);
  return activePdfObjectUrl;
}

function showPdfPreview() {
  if (!editingSubmission) return;
  const url = ensureActivePdfUrl();
  if (!url) {
    setBanner(els.modalError, "Бұл жазбада PDF файл табылмады. «PDF есеп (басып шығару)» батырмасын пайдаланыңыз.");
    return;
  }
  els.pdfPreviewFrame.src = `${url}#view=FitH&toolbar=1`;
  els.pdfPreviewWrap.hidden = false;
  els.btnTogglePdf.textContent = "PDF жабу";
}

function togglePdfPreview() {
  if (!els.pdfPreviewWrap.hidden) {
    els.pdfPreviewWrap.hidden = true;
    els.btnTogglePdf.textContent = "📄 PDF ашу";
  } else {
    showPdfPreview();
  }
}

function downloadCurrentPdf() {
  if (!editingSubmission) return;
  const url = ensureActivePdfUrl();
  if (!url) {
    printLegacyPdfReport(editingSubmission);
    return;
  }
  const a = document.createElement("a");
  a.href = url;
  a.download = safePdfFileName(editingSubmission);
  document.body.appendChild(a);
  a.click();
  a.remove();
}

function openCurrentPdfInTab() {
  if (!editingSubmission) return;
  const url = ensureActivePdfUrl();
  if (!url) {
    printLegacyPdfReport(editingSubmission);
    return;
  }
  window.open(url, "_blank", "noopener");
}

function printLegacyPdfReport(item) {
  const win = window.open("", "_blank", "noopener,width=900,height=720");
  if (!win) {
    setBanner(els.modalError, "Браузер қалқымалы терезені бұғаттады. Рұқсат беріңіз.");
    return;
  }
  const docRef = win.document;
  docRef.title = safePdfFileName(item);
  const style = docRef.createElement("style");
  style.textContent =
    "body{font-family:Inter,Arial,sans-serif;padding:32px;color:#0f172a;line-height:1.5}" +
    "h1{margin:0 0 6px;font-size:20px}" +
    ".meta{color:#475569;font-size:13px;margin-bottom:20px}" +
    ".box{border:1px solid #cbd5e1;border-radius:10px;padding:12px 14px;margin-bottom:10px}" +
    ".lbl{font-size:11px;font-weight:700;color:#0f766e;text-transform:uppercase}" +
    ".val{margin-top:4px;font-size:14px;white-space:pre-wrap}";
  docRef.head.appendChild(style);

  const root = docRef.body;
  root.textContent = "";
  const heading = docRef.createElement("h1");
  heading.textContent = item.topic || "ҚМЖ есебі";
  root.appendChild(heading);

  const meta = docRef.createElement("div");
  meta.className = "meta";
  meta.textContent = [
    "Күйкен ЖББМ",
    item.className || UNSPECIFIED_CLASS,
    item.subject,
    formatDate(item.dateIso),
  ]
    .filter(Boolean)
    .join(" • ");
  root.appendChild(meta);

  const fields = [
    ["1. Мұғалімнің аты-жөні", item.teacherName || item.ownerName || "—"],
    ["2. Сабақ күні", formatDate(item.dateIso)],
    ["3. Сабақ тақырыбы", item.topic || "—"],
    ["4. Оқу мақсаты", item.learningObjective || "—"],
    ["5. Сабақ мақсаты", item.lessonObjective || "—"],
    ["Бастапқы файл", `${item.fileName || "—"} (${String(item.fileExtension || "").toUpperCase()})`],
    ["Завуч мәртебесі", STATUS_LABELS[item.reviewStatus] || STATUS_LABELS.pending],
  ];
  if (item.zavuchComment) {
    fields.push(["Завуч пікірі", item.zavuchComment]);
  }
  fields.forEach(([label, value]) => {
    const box = docRef.createElement("div");
    box.className = "box";
    const lbl = docRef.createElement("div");
    lbl.className = "lbl";
    lbl.textContent = label;
    const val = docRef.createElement("div");
    val.className = "val";
    val.textContent = value;
    box.append(lbl, val);
    root.appendChild(box);
  });

  win.focus();
  setTimeout(() => win.print(), 250);
}

function openReviewModal(item, autoOpenPdf = false) {
  revokeActivePdfUrl();
  editingSubmission = item;
  const rawExt = String(item.fileExtension || "").toUpperCase();
  const hasPdf = Boolean(String(item.pdfBase64 || "").trim());

  els.modalMeta.textContent = [item.className || UNSPECIFIED_CLASS, item.subject, formatDate(item.dateIso)]
    .filter(Boolean)
    .join(" • ");
  els.modalTitle.textContent = item.topic || "ҚМЖ тексеру";
  els.mTeacherName.textContent = item.teacherName || item.ownerName || "—";
  els.mDate.textContent = formatDate(item.dateIso);
  els.mTopic.textContent = item.topic || "—";
  els.mLearningObj.textContent = item.learningObjective || "—";
  els.mLessonObj.textContent = item.lessonObjective || "—";
  els.mFileName.textContent = `${item.fileName || "—"} (${rawExt || "FILE"})`;
  els.mAiBadge.textContent = item.aiVerified ? "ЖИ тексерген (5/5) ✓" : "Тексерілмеген";
  els.mReviewStatus.value = STATUS_LABELS[item.reviewStatus] ? item.reviewStatus : "pending";
  els.mZavuchComment.value = item.zavuchComment || "";

  els.btnTogglePdf.hidden = !hasPdf;
  els.btnDownloadPdf.hidden = !hasPdf;
  els.btnOpenPdfTab.hidden = !hasPdf;
  els.btnPrintPdfFallback.hidden = hasPdf;
  els.mPdfStatusNote.textContent = hasPdf
    ? rawExt === "PDF"
      ? `PDF құжат дайын (${item.pdfFileName || item.fileName}). Осы жерде ашып немесе жүктеп алуға болады.`
      : `Мұғалім ${rawExt || "WORD"} форматында жүктеді, жүйе автоматты түрде PDF-ке түрлендірді (${safePdfFileName(item)}).`
    : "Бұл ҚМЖ PDF алдын ала қарау нұсқасы қосылмай тұрып жүктелген. «PDF есеп (басып шығару)» арқылы PDF қылып сақтауға болады.";

  els.btnDeleteSubmission.hidden = Boolean(item.trashed);
  els.btnRestoreSubmission.hidden = !Boolean(item.trashed);
  els.btnSaveReview.hidden = Boolean(item.trashed);

  setBanner(els.modalError, "");
  setBanner(els.modalSuccess, "");
  els.reviewModal.hidden = false;

  if (autoOpenPdf && hasPdf) {
    showPdfPreview();
  }
}

function closeReviewModal() {
  revokeActivePdfUrl();
  editingSubmission = null;
  els.reviewModal.hidden = true;
}

async function saveReview() {
  if (!editingSubmission || !db) return;
  const nextStatus = els.mReviewStatus.value;
  const comment = els.mZavuchComment.value.trim().slice(0, 1000);
  setBanner(els.modalError, "");
  setBanner(els.modalSuccess, "");
  els.btnSaveReview.disabled = true;

  try {
    const ref = doc(db, "qmzh_submissions", editingSubmission.id);
    await updateDoc(ref, {
      reviewStatus: nextStatus,
      zavuchComment: comment,
      updatedAt: serverTimestamp(),
    });
    setBanner(els.modalSuccess, "Шешім сәтті сақталды! Мұғалімнің профилінде жаңартылады.");
    setTimeout(closeReviewModal, 700);
  } catch (err) {
    console.error("Review update failed:", err);
    setBanner(els.modalError, `Сақтау қатесі: ${err.message || "Рұқсат жоқ немесе желі өшірулі."}`);
  } finally {
    els.btnSaveReview.disabled = false;
  }
}

async function moveItemToTrash(item) {
  if (!item || !db) return false;
  const confirmed = window.confirm(
    `«${item.topic || item.fileName}» ҚМЖ жазбасын себетке саласыз ба? Кейін кез келген уақытта қайта қалпына келтіруге болады.`
  );
  if (!confirmed) return false;

  try {
    await updateDoc(doc(db, "qmzh_submissions", item.id), {
      trashed: true,
      trashedAt: serverTimestamp(),
      trashedBy: "zavuch",
      updatedAt: serverTimestamp(),
    });
    return true;
  } catch (err) {
    console.error("Move to trash failed:", err);
    setBanner(els.dashError, `Себетке салу қатесі: ${err.message || "Қайта көріңіз."}`);
    setBanner(els.modalError, `Себетке салу қатесі: ${err.message || "Қайта көріңіз."}`);
    return false;
  }
}

async function restoreItemFromTrash(item) {
  if (!item || !db) return false;
  try {
    await updateDoc(doc(db, "qmzh_submissions", item.id), {
      trashed: false,
      trashedAt: null,
      trashedBy: "",
      updatedAt: serverTimestamp(),
    });
    return true;
  } catch (err) {
    console.error("Restore from trash failed:", err);
    setBanner(els.dashError, `Қалпына келтіру қатесі: ${err.message || "Қайта көріңіз."}`);
    setBanner(els.modalError, `Қалпына келтіру қатесі: ${err.message || "Қайта көріңіз."}`);
    return false;
  }
}

async function deleteCurrentSubmission() {
  if (!editingSubmission || !db) return;
  els.btnDeleteSubmission.disabled = true;
  setBanner(els.modalError, "");
  try {
    const ok = await moveItemToTrash(editingSubmission);
    if (ok) closeReviewModal();
  } finally {
    els.btnDeleteSubmission.disabled = false;
  }
}

async function restoreCurrentSubmission() {
  if (!editingSubmission || !db) return;
  els.btnRestoreSubmission.disabled = true;
  setBanner(els.modalError, "");
  try {
    const ok = await restoreItemFromTrash(editingSubmission);
    if (ok) closeReviewModal();
  } finally {
    els.btnRestoreSubmission.disabled = false;
  }
}

function csvSafeCell(value) {
  let str = String(value ?? "");
  // Prevent CSV formula injection in Excel
  if (/^[=+\-@\t\r]/.test(str)) {
    str = `'${str}`;
  }
  return `"${str.replaceAll('"', '""')}"`;
}

function exportFilteredToCsv() {
  const headers = [
    "Күні",
    "Мұғалім",
    "Сынып",
    "Пән",
    "Тақырыбы",
    "Оқу мақсаты",
    "Сабақ мақсаты",
    "Файл",
    "Формат",
    "Мәртебе",
    "Завуч пікірі",
  ];
  const rows = filteredSubmissions.map((s) => [
    s.dateIso,
    s.teacherName || s.ownerName,
    s.className || UNSPECIFIED_CLASS,
    s.subject,
    s.topic,
    s.learningObjective,
    s.lessonObjective,
    s.fileName,
    String(s.fileExtension || "").toUpperCase(),
    STATUS_LABELS[s.reviewStatus] || STATUS_LABELS.pending,
    s.zavuchComment || "",
  ]);
  const csv = [headers, ...rows].map((row) => row.map(csvSafeCell).join(",")).join("\n");
  const blob = new Blob(["\uFEFF" + csv], { type: "text/csv;charset=utf-8;" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = `kuiken_qmzh_report_${new Date().toISOString().slice(0, 10)}.csv`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  URL.revokeObjectURL(url);
}

function startListening() {
  if (unsubscribe) unsubscribe();
  setBanner(els.dashError, "");

  const q = query(
    collection(db, "qmzh_submissions"),
    where("schoolCode", "==", SCHOOL_CODE)
  );
  unsubscribe = onSnapshot(
    q,
    (snapshot) => {
      allSubmissions = snapshot.docs
        .map((snap) => ({ id: snap.id, ...snap.data() }))
        .sort((a, b) => {
          const dCmp = String(b.dateIso || "").localeCompare(String(a.dateIso || ""));
          if (dCmp !== 0) return dCmp;
          return timestampToMillis(b.updatedAt) - timestampToMillis(a.updatedAt);
        });
      activeSubmissions = allSubmissions.filter((item) => !item.trashed);
      trashedSubmissions = allSubmissions
        .filter((item) => Boolean(item.trashed))
        .sort((a, b) => {
          const tDiff = timestampToMillis(b.trashedAt) - timestampToMillis(a.trashedAt);
          if (tDiff !== 0) return tDiff;
          return timestampToMillis(b.updatedAt) - timestampToMillis(a.updatedAt);
        });
      updateFilterOptions();
      applyFiltersAndRender();
    },
    (err) => {
      console.error("Firestore listener error:", err);
      setBanner(
        els.dashError,
        `Деректерді оқу қатесі: ${err.message || "Рұқсат жоқ немесе интернет өшірулі."}`
      );
    }
  );
}

function stopListening() {
  revokeActivePdfUrl();
  if (unsubscribe) {
    unsubscribe();
    unsubscribe = null;
  }
  allSubmissions = [];
  activeSubmissions = [];
  trashedSubmissions = [];
  filteredSubmissions = [];
  filteredTrashed = [];
}

function syncAuthView() {
  if (!isZavuchUnlocked) {
    stopListening();
    els.authLoadingPanel.hidden = true;
    els.configNotice.hidden = true;
    els.userControls.hidden = true;
    els.googleConnectPanel.hidden = true;
    els.deniedPanel.hidden = true;
    els.dashboard.hidden = true;
    els.authPanel.hidden = false;
    return;
  }

  if (isPlaceholderConfig()) {
    stopListening();
    els.authLoadingPanel.hidden = true;
    els.authPanel.hidden = true;
    els.googleConnectPanel.hidden = true;
    els.deniedPanel.hidden = true;
    els.dashboard.hidden = true;
    els.userControls.hidden = true;
    els.configNotice.hidden = false;
    return;
  }

  els.configNotice.hidden = true;
  if (isAuthChecking) {
    els.authPanel.hidden = true;
    els.googleConnectPanel.hidden = true;
    els.deniedPanel.hidden = true;
    els.dashboard.hidden = true;
    els.userControls.hidden = true;
    els.authLoadingPanel.hidden = false;
    return;
  }

  els.authLoadingPanel.hidden = true;
  if (!currentFirebaseUser) {
    stopListening();
    els.authPanel.hidden = true;
    els.deniedPanel.hidden = true;
    els.dashboard.hidden = true;
    els.userControls.hidden = true;
    els.googleConnectPanel.hidden = false;
    return;
  }

  els.userControls.hidden = false;
  els.userEmailLabel.textContent = `${ZAVUCH_PANEL_LOGIN} • ${currentFirebaseUser.email || ""}`;

  if (!isAuthorizedZavuch(currentFirebaseUser)) {
    stopListening();
    els.authPanel.hidden = true;
    els.googleConnectPanel.hidden = true;
    els.dashboard.hidden = true;
    els.deniedPanel.hidden = false;
    els.deniedMessage.textContent = `«${currentFirebaseUser.email || "Белгісіз аккаунт"}» аккаунтына бұлттық завуч рұқсаты берілмеген. ${ZAVUCH_ADMIN_EMAIL} аккаунтымен қосылыңыз.`;
    return;
  }

  els.authPanel.hidden = true;
  els.googleConnectPanel.hidden = true;
  els.deniedPanel.hidden = true;
  els.dashboard.hidden = false;
  startListening();
}

function bindEvents() {
  els.zavuchLoginForm.addEventListener("submit", async (e) => {
    e.preventDefault();
    setBanner(els.authError, "");
    const login = els.zavuchLoginInput.value;
    const password = els.zavuchPasswordInput.value;
    els.btnZavuchLogin.disabled = true;
    try {
      const ok = await verifyZavuchCredentials(login, password);
      if (!ok) {
        setBanner(els.authError, "Логин немесе құпия сөз қате.");
        return;
      }
      isZavuchUnlocked = true;
      writeUiUnlockFlag(true);
      els.zavuchPasswordInput.value = "";
      syncAuthView();
    } catch (err) {
      console.error("Zavuch login check failed:", err);
      setBanner(els.authError, "Тексеру кезінде қате шықты.");
    } finally {
      els.btnZavuchLogin.disabled = false;
    }
  });

  els.btnSignIn.addEventListener("click", async () => {
    if (!auth) return;
    setBanner(els.googleAuthError, "");
    try {
      const provider = new GoogleAuthProvider();
      provider.setCustomParameters({ prompt: "select_account" });
      await signInWithPopup(auth, provider);
    } catch (err) {
      console.error("Google sign-in error:", err);
      setBanner(els.googleAuthError, `Кіру сәтсіз болды: ${err.message || "Қайта көріңіз."}`);
    }
  });

  const lockAndSignOut = async () => {
    isZavuchUnlocked = false;
    writeUiUnlockFlag(false);
    els.zavuchPasswordInput.value = "";
    stopListening();
    if (auth && currentFirebaseUser) {
      await signOut(auth);
    }
    syncAuthView();
  };

  const switchGoogleAccount = async () => {
    stopListening();
    if (auth && currentFirebaseUser) {
      await signOut(auth);
    }
    syncAuthView();
  };

  els.btnSignOut.addEventListener("click", lockAndSignOut);
  els.btnLockFromGoogle.addEventListener("click", lockAndSignOut);
  els.btnSwitchAccount.addEventListener("click", switchGoogleAccount);
  els.btnExportCsv.addEventListener("click", exportFilteredToCsv);

  [
    els.filterSearch,
    els.filterTeacher,
    els.filterClass,
    els.filterSubject,
    els.filterStatus,
    els.filterDate,
  ].forEach((input) => {
    input.addEventListener("input", applyFiltersAndRender);
    input.addEventListener("change", applyFiltersAndRender);
  });

  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      if (!els.swapModal.hidden) closeSwapModal();
      else if (!els.reviewModal.hidden) closeReviewModal();
    }
  });

  els.btnResetFilters.addEventListener("click", () => {
    els.filterSearch.value = "";
    els.filterTeacher.value = "";
    els.filterClass.value = "";
    els.filterSubject.value = "";
    els.filterStatus.value = "";
    els.filterDate.value = "";
    applyFiltersAndRender();
  });

  const setViewMode = (mode) => {
    activeView = mode;
    [
      [els.tabTable, "table"],
      [els.tabSchedule, "schedule"],
      [els.tabFolders, "folders"],
      [els.tabTrash, "trash"],
    ].forEach(([btn, key]) => {
      const selected = mode === key;
      btn.classList.toggle("active", selected);
      btn.setAttribute("aria-selected", selected ? "true" : "false");
    });
    applyFiltersAndRender();
  };

  els.tabTable.addEventListener("click", () => setViewMode("table"));
  els.tabSchedule.addEventListener("click", () => setViewMode("schedule"));
  els.tabFolders.addEventListener("click", () => setViewMode("folders"));
  els.tabTrash.addEventListener("click", () => setViewMode("trash"));

  if (els.scheduleDateInput) {
    els.scheduleDateInput.value = todayIsoLocal();
    els.scheduleDateInput.addEventListener("change", () => {
      const val = els.scheduleDateInput.value;
      if (val) {
        const dt = new Date(`${val}T12:00:00`);
        const jsDay = dt.getDay();
        if (jsDay >= 1 && jsDay <= 5) {
          scheduleSelectedDay = jsDay - 1;
          renderScheduleDayChips();
        }
      }
      renderSchedule();
    });
  }
  [els.scheduleShiftSelect, els.scheduleClassSelect, els.scheduleSearchInput].forEach((el) => {
    if (!el) return;
    el.addEventListener("input", renderSchedule);
    el.addEventListener("change", renderSchedule);
  });

  els.btnCloseSwapModal.addEventListener("click", closeSwapModal);
  els.btnCancelSwap.addEventListener("click", closeSwapModal);
  els.btnSaveSwap.addEventListener("click", saveSwapFromModal);
  els.btnClearSwap.addEventListener("click", clearSwapFromModal);
  els.swapModal.addEventListener("click", (e) => {
    if (e.target === els.swapModal) closeSwapModal();
  });

  els.btnFolderBack.addEventListener("click", () => {
    activeFolder = null;
    renderFolders();
  });

  els.btnCloseModal.addEventListener("click", closeReviewModal);
  els.btnCancelModal.addEventListener("click", closeReviewModal);
  els.btnTogglePdf.addEventListener("click", togglePdfPreview);
  els.btnDownloadPdf.addEventListener("click", downloadCurrentPdf);
  els.btnOpenPdfTab.addEventListener("click", openCurrentPdfInTab);
  els.btnPrintPdfFallback.addEventListener("click", () => {
    if (editingSubmission) printLegacyPdfReport(editingSubmission);
  });
  els.reviewModal.addEventListener("click", (e) => {
    if (e.target === els.reviewModal) closeReviewModal();
  });
  els.btnSaveReview.addEventListener("click", saveReview);
  els.btnDeleteSubmission.addEventListener("click", deleteCurrentSubmission);
  els.btnRestoreSubmission.addEventListener("click", restoreCurrentSubmission);
  window.addEventListener("beforeunload", revokeActivePdfUrl);
}

async function bootstrap() {
  bindEvents();
  syncAuthView();

  if (isPlaceholderConfig()) {
    isAuthChecking = false;
    syncAuthView();
    return;
  }

  const app = initializeApp(FIREBASE_CONFIG);
  auth = getAuth(app);
  try {
    await setPersistence(auth, browserLocalPersistence);
  } catch (err) {
    console.warn("Could not enforce local auth persistence:", err);
  }
  db = getFirestore(app, FIRESTORE_DATABASE_ID);

  onAuthStateChanged(auth, (user) => {
    isAuthChecking = false;
    currentFirebaseUser = user || null;
    syncAuthView();
  });
}

bootstrap();
