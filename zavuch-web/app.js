import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  signOut,
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  collection,
  deleteDoc,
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
const STATUS_LABELS = {
  pending: "Тексеруде",
  approved: "Қабылданды",
  needs_revision: "Ескерту бар",
};

const els = {
  configNotice: document.getElementById("configNotice"),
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
  tabFolders: document.getElementById("tabFolders"),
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
  mReviewStatus: document.getElementById("mReviewStatus"),
  mZavuchComment: document.getElementById("mZavuchComment"),
  modalError: document.getElementById("modalError"),
  modalSuccess: document.getElementById("modalSuccess"),
  btnCloseModal: document.getElementById("btnCloseModal"),
  btnCancelModal: document.getElementById("btnCancelModal"),
  btnSaveReview: document.getElementById("btnSaveReview"),
  btnDeleteSubmission: document.getElementById("btnDeleteSubmission"),
};

let auth = null;
let db = null;
let unsubscribe = null;
let currentFirebaseUser = null;
let isZavuchUnlocked = false;
let allSubmissions = [];
let filteredSubmissions = [];
let activeView = "table";
let activeFolder = null;
let editingSubmission = null;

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

  const teachers = [...new Set(allSubmissions.map((s) => s.teacherName).filter(Boolean))].sort((a, b) =>
    a.localeCompare(b, "kk")
  );
  const classes = [...new Set(allSubmissions.map((s) => s.className || UNSPECIFIED_CLASS))].sort((a, b) => {
    if (a === UNSPECIFIED_CLASS) return 1;
    if (b === UNSPECIFIED_CLASS) return -1;
    const diff = gradeSortNumber(a) - gradeSortNumber(b);
    return diff !== 0 ? diff : a.localeCompare(b, "kk");
  });
  const subjects = [...new Set(allSubmissions.map((s) => s.subject).filter(Boolean))].sort((a, b) =>
    a.localeCompare(b, "kk")
  );

  fillSelect(els.filterTeacher, teachers, "Барлық мұғалімдер");
  fillSelect(els.filterClass, classes, "Барлық сыныптар");
  fillSelect(els.filterSubject, subjects, "Барлық пәндер");
}

function applyFiltersAndRender() {
  const q = els.filterSearch.value.trim().toLowerCase();
  const teacher = els.filterTeacher.value;
  const cls = els.filterClass.value;
  const subject = els.filterSubject.value;
  const status = els.filterStatus.value;
  const date = els.filterDate.value;

  filteredSubmissions = allSubmissions.filter((item) => {
    const folderName = item.className || UNSPECIFIED_CLASS;
    if (teacher && item.teacherName !== teacher) return false;
    if (cls && folderName !== cls) return false;
    if (subject && item.subject !== subject) return false;
    if (status && (item.reviewStatus || "pending") !== status) return false;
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
  });

  // Update KPIs across ALL school submissions
  const pendingCount = allSubmissions.filter((s) => (s.reviewStatus || "pending") === "pending").length;
  const approvedCount = allSubmissions.filter((s) => s.reviewStatus === "approved").length;
  const revisionCount = allSubmissions.filter((s) => s.reviewStatus === "needs_revision").length;
  els.kpiTotal.textContent = String(allSubmissions.length);
  els.kpiPending.textContent = String(pendingCount);
  els.kpiApproved.textContent = String(approvedCount);
  els.kpiRevision.textContent = String(revisionCount);

  els.resultCountLabel.textContent = `${filteredSubmissions.length} құжат`;

  if (activeView === "table") {
    els.tableView.hidden = false;
    els.foldersView.hidden = true;
    renderTable();
  } else {
    els.tableView.hidden = true;
    els.foldersView.hidden = false;
    renderFolders();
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
    const btnReview = makeEl("button", "btn btn-outline btn-sm", "Тексеру");
    btnReview.type = "button";
    btnReview.addEventListener("click", () => openReviewModal(item));
    tdAction.appendChild(btnReview);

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
      if (approved > 0) stats.appendChild(makeEl("span", "chip chip-approved", `Қабылданды: ${approved}`));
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

      const btn = makeEl("button", "btn btn-primary btn-sm", "Тексеру / пікір");
      btn.type = "button";
      btn.addEventListener("click", () => openReviewModal(item));

      card.append(main, btn);
      els.folderItemsList.appendChild(card);
    });
  }
}

function openReviewModal(item) {
  editingSubmission = item;
  els.modalMeta.textContent = [item.className || UNSPECIFIED_CLASS, item.subject, formatDate(item.dateIso)]
    .filter(Boolean)
    .join(" • ");
  els.modalTitle.textContent = item.topic || "ҚМЖ тексеру";
  els.mTeacherName.textContent = item.teacherName || item.ownerName || "—";
  els.mDate.textContent = formatDate(item.dateIso);
  els.mTopic.textContent = item.topic || "—";
  els.mLearningObj.textContent = item.learningObjective || "—";
  els.mLessonObj.textContent = item.lessonObjective || "—";
  els.mFileName.textContent = `${item.fileName || "—"} (${String(item.fileExtension || "").toUpperCase()})`;
  els.mAiBadge.textContent = item.aiVerified ? "ЖИ тексерген (5/5) ✓" : "Тексерілмеген";
  els.mReviewStatus.value = STATUS_LABELS[item.reviewStatus] ? item.reviewStatus : "pending";
  els.mZavuchComment.value = item.zavuchComment || "";
  setBanner(els.modalError, "");
  setBanner(els.modalSuccess, "");
  els.reviewModal.hidden = false;
}

function closeReviewModal() {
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

async function deleteCurrentSubmission() {
  if (!editingSubmission || !db) return;
  const confirmed = window.confirm(
    `«${editingSubmission.topic || editingSubmission.fileName}» ҚМЖ жазбасын базадан өшіресіз бе?`
  );
  if (!confirmed) return;

  els.btnDeleteSubmission.disabled = true;
  setBanner(els.modalError, "");
  try {
    await deleteDoc(doc(db, "qmzh_submissions", editingSubmission.id));
    closeReviewModal();
  } catch (err) {
    console.error("Delete failed:", err);
    setBanner(els.modalError, `Өшіру қатесі: ${err.message || "Қайта көріңіз."}`);
  } finally {
    els.btnDeleteSubmission.disabled = false;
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
  if (unsubscribe) {
    unsubscribe();
    unsubscribe = null;
  }
  allSubmissions = [];
  filteredSubmissions = [];
}

function syncAuthView() {
  if (!isZavuchUnlocked) {
    stopListening();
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
    els.authPanel.hidden = true;
    els.googleConnectPanel.hidden = true;
    els.deniedPanel.hidden = true;
    els.dashboard.hidden = true;
    els.userControls.hidden = true;
    els.configNotice.hidden = false;
    return;
  }

  els.configNotice.hidden = true;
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
    if (e.key === "Escape" && !els.reviewModal.hidden) {
      closeReviewModal();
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

  els.tabTable.addEventListener("click", () => {
    activeView = "table";
    els.tabTable.classList.add("active");
    els.tabTable.setAttribute("aria-selected", "true");
    els.tabFolders.classList.remove("active");
    els.tabFolders.setAttribute("aria-selected", "false");
    applyFiltersAndRender();
  });

  els.tabFolders.addEventListener("click", () => {
    activeView = "folders";
    els.tabFolders.classList.add("active");
    els.tabFolders.setAttribute("aria-selected", "true");
    els.tabTable.classList.remove("active");
    els.tabTable.setAttribute("aria-selected", "false");
    applyFiltersAndRender();
  });

  els.btnFolderBack.addEventListener("click", () => {
    activeFolder = null;
    renderFolders();
  });

  els.btnCloseModal.addEventListener("click", closeReviewModal);
  els.btnCancelModal.addEventListener("click", closeReviewModal);
  els.reviewModal.addEventListener("click", (e) => {
    if (e.target === els.reviewModal) closeReviewModal();
  });
  els.btnSaveReview.addEventListener("click", saveReview);
  els.btnDeleteSubmission.addEventListener("click", deleteCurrentSubmission);
}

function bootstrap() {
  bindEvents();
  syncAuthView();

  if (isPlaceholderConfig()) {
    return;
  }

  const app = initializeApp(FIREBASE_CONFIG);
  auth = getAuth(app);
  db = getFirestore(app, FIRESTORE_DATABASE_ID);

  onAuthStateChanged(auth, (user) => {
    currentFirebaseUser = user || null;
    syncAuthView();
  });
}

bootstrap();
