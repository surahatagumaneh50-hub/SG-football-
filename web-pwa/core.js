// SG Football iPhone Web App — Shared State, Firebase SDK & Utilities
export const DB_FALLBACK = "ai-studio-android-sgfootba-e07448e6-908e-4f66-8cd1-435e836ca8d4";
export const PLATFORM_OWNER_EMAIL = "surahatagumaneh50@gmail.com";
export const MAX_FAV_COUNTRIES = 3;

export const state = {
  tab: "home", // home | matches | tournaments | predictions | news | search | profile
  matchFilter: "ALL",
  compFilter: "ALL",
  searchQuery: "",
  selectedTournamentId: null,
  firebaseConfigured: false,
  firebaseReady: false,
  user: null,
  userProfile: null,
  adminAccess: { checked: false, authorized: false, isSuperAdmin: false, role: null, permissions: [] },
  prefs: null,
  countries: [],
  adminCountries: [],
  teams: [],
  players: [],
  tournaments: [],
  matches: [],
  news: [],
  ads: [],
  broadcasts: [],
  predictions: [],
  predictionSettings: { exactScorePoints: 5, correctOutcomePoints: 2 },
  aiFeatures: [],
  // Admin datasets
  adminUsers: [],
  adminProfiles: [],
  referees: [],
  competitions: [],
  media: [],
  reports: [],
  auditLogs: [],
  platformSettings: { platformName: "SG Football", tagline: "Live. Score. Enjoy.", maintenanceMode: false, allowNewRegistrations: true, allowTournamentCreation: true, sessionTimeoutMinutes: 60, requireTwoFactorForAdmins: true },
  adminSection: "dashboard",
  adminTournamentId: "",
  adminMatchId: "",
  adminSearch: "",
  fb: null,
  renderFn: () => {},
  renderAdminFn: () => {}
};

export function esc(str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

export function safeId(raw, fallback = "item") {
  const clean = String(raw || "").trim().toLowerCase().replace(/[^a-z0-9]+/g, "_").replace(/^_+|_+$/g, "").slice(0, 64);
  return clean || `${fallback}_${Date.now()}`;
}

export function newId(prefix = "sg") {
  return `${prefix}_${Date.now()}_${Math.random().toString(36).slice(2, 7)}`;
}

export function initials(name) {
  const parts = String(name || "SG").trim().split(/\s+/);
  return ((parts[0]?.[0] || "") + (parts[1]?.[0] || parts[0]?.[1] || "")).toUpperCase() || "SG";
}

export function countryFlag(code, name) {
  const clean = String(code || "").trim().toUpperCase();
  if (clean.length === 2 && /^[A-Z]{2}$/.test(clean)) {
    return String.fromCodePoint(...[...clean].map((c) => 127397 + c.charCodeAt(0)));
  }
  return initials(name).slice(0, 2);
}

export function safeHttps(url) {
  const s = String(url || "").trim();
  return /^https:\/\/.+/.test(s) ? s : "";
}

export function avatarHtml(url, fallback, sizeClass = "") {
  const cls = `badge-circle ${sizeClass}`.trim();
  const safe = safeHttps(url);
  if (safe) return `<span class="${cls}"><img src="${esc(safe)}" alt="${esc(fallback)}" loading="lazy" /></span>`;
  return `<span class="${cls}">${esc(initials(fallback))}</span>`;
}

export function toast(msg) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window.__sgToastTimer);
  window.__sgToastTimer = setTimeout(() => el.classList.add("hidden"), 3000);
}

export function openActionModal(title, bodyHtml, onBind) {
  const modal = document.getElementById("action-modal");
  const content = document.getElementById("action-modal-content");
  content.innerHTML = `
    <div class="modal-header">
      <h2>${esc(title)}</h2>
      <button type="button" class="icon-btn" id="btn-close-action-modal" aria-label="Close">&times;</button>
    </div>
    ${bodyHtml}
  `;
  modal.classList.remove("hidden");
  document.getElementById("btn-close-action-modal").onclick = closeActionModal;
  if (onBind) onBind(content);
}

export function closeActionModal() {
  document.getElementById("action-modal").classList.add("hidden");
}

export function confirmDialog(title, message, confirmLabel, onConfirm) {
  openActionModal(title, `
    <p class="small muted" style="margin:0;line-height:1.5;">${esc(message)}</p>
    <div class="row" style="margin-top:8px;">
      <button type="button" class="btn-outline flex-1" id="btn-confirm-cancel">Cancel</button>
      <button type="button" class="btn-danger flex-1" id="btn-confirm-ok">${esc(confirmLabel || "Confirm")}</button>
    </div>
  `, (el) => {
    el.querySelector("#btn-confirm-cancel").onclick = closeActionModal;
    el.querySelector("#btn-confirm-ok").onclick = async () => {
      closeActionModal();
      await onConfirm();
    };
  });
}

export function hasValidFirebaseConfig() {
  const cfg = window.SG_FIREBASE_CONFIG;
  return Boolean(cfg && cfg.apiKey && !cfg.apiKey.includes("YOUR_") && cfg.appId && !cfg.appId.includes("YOUR_") && cfg.projectId);
}

export async function initFirebase(onSplash) {
  if (!hasValidFirebaseConfig()) {
    state.firebaseConfigured = false;
    state.firebaseReady = true;
    return;
  }
  state.firebaseConfigured = true;
  onSplash?.(35, "Connecting to Firebase…");

  const [appMod, authMod, fsMod, storageMod] = await Promise.all([
    import("https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js"),
    import("https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js"),
    import("https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js"),
    import("https://www.gstatic.com/firebasejs/10.14.1/firebase-storage.js")
  ]);

  const cfg = window.SG_FIREBASE_CONFIG;
  const app = appMod.initializeApp(cfg);
  const auth = authMod.getAuth(app);
  const dbId = cfg.firestoreDatabaseId || DB_FALLBACK;
  const db = fsMod.getFirestore(app, dbId);
  const storage = storageMod.getStorage(app);
  state.fb = { auth, db, storage, authMod, fsMod, storageMod };

  authMod.getRedirectResult(auth).catch(() => {});

  return new Promise((resolve) => {
    let first = true;
    authMod.onAuthStateChanged(auth, async (user) => {
      state.user = user || null;
      await refreshAdminAccess();
      if (user) {
        onSplash?.(66, "Loading live matches & teams…");
        await loadAllCloudData();
      } else {
        state.prefs = null;
        state.matches = [];
        state.countries = [];
        state.teams = [];
        state.players = [];
        state.tournaments = [];
        state.news = [];
        await loadPublicAdsOnly();
      }
      state.renderFn();
      if (first) {
        first = false;
        state.firebaseReady = true;
        resolve();
      }
    });
  });
}

export async function refreshAdminAccess() {
  const user = state.user;
  if (!user || !state.fb) {
    state.adminAccess = { checked: true, authorized: false, isSuperAdmin: false, role: null, permissions: [] };
    return;
  }
  const emailMatch = user.emailVerified && String(user.email || "").toLowerCase() === PLATFORM_OWNER_EMAIL.toLowerCase();
  if (emailMatch) {
    state.adminAccess = { checked: true, authorized: true, isSuperAdmin: true, role: "SUPER_ADMIN", permissions: ["ALL"] };
    return;
  }
  try {
    const snap = await state.fb.fsMod.getDoc(state.fb.fsMod.doc(state.fb.db, "adminProfiles", user.uid));
    if (snap.exists() && snap.data().status === "ACTIVE") {
      const d = snap.data();
      state.adminAccess = {
        checked: true,
        authorized: true,
        isSuperAdmin: d.role === "SUPER_ADMIN",
        role: d.role,
        permissions: Array.isArray(d.permissions) ? d.permissions : []
      };
      return;
    }
  } catch { /* ignore */ }
  state.adminAccess = { checked: true, authorized: false, isSuperAdmin: false, role: null, permissions: [] };
}

async function loadPublicAdsOnly() {
  if (!state.fb) return;
  try {
    const snap = await state.fb.fsMod.getDocs(state.fb.fsMod.query(state.fb.fsMod.collection(state.fb.db, "platformAds"), state.fb.fsMod.where("status", "==", "ACTIVE")));
    state.ads = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
  } catch { state.ads = []; }
}

export async function loadAllCloudData() {
  if (!state.fb || !state.user) return;
  const { db, fsMod } = state.fb;
  const uid = state.user.uid;
  const q = fsMod.query;
  const col = fsMod.collection;
  const wh = fsMod.where;
  const lim = fsMod.limit;

  const [prefsSnap, countriesSnap, teamsSnap, playersSnap, pubTSnap, myTSnap, newsSnap, adsSnap, predSnap, predCfgSnap, bcSnap, aiSnap, compsSnap, refsSnap] = await Promise.all([
    fsMod.getDoc(fsMod.doc(db, "userPreferences", uid)).catch(() => null),
    fsMod.getDocs(q(col(db, "countries"), wh("status", "==", "ACTIVE"))).catch(() => null),
    fsMod.getDocs(q(col(db, "teams"), lim(150))).catch(() => null),
    fsMod.getDocs(q(col(db, "players"), lim(200))).catch(() => null),
    fsMod.getDocs(q(col(db, "tournaments"), wh("visibility", "==", "PUBLIC"), lim(30))).catch(() => null),
    fsMod.getDocs(q(col(db, "tournaments"), wh("ownerId", "==", uid), lim(30))).catch(() => null),
    fsMod.getDocs(q(col(db, "platformNews"), wh("status", "==", "PUBLISHED"), lim(20))).catch(() => null),
    fsMod.getDocs(q(col(db, "platformAds"), wh("status", "==", "ACTIVE"))).catch(() => null),
    fsMod.getDocs(q(col(db, "predictions"), lim(120))).catch(() => null),
    fsMod.getDoc(fsMod.doc(db, "predictionSettings", "global")).catch(() => null),
    fsMod.getDocs(q(col(db, "broadcastNotifications"), lim(20))).catch(() => null),
    fsMod.getDocs(q(col(db, "aiFeatures"), wh("status", "==", "PUBLISHED"), lim(20))).catch(() => null),
    fsMod.getDocs(q(col(db, "competitions"), lim(30))).catch(() => null),
    fsMod.getDocs(q(col(db, "referees"), lim(40))).catch(() => null)
  ]);

  state.prefs = prefsSnap?.exists() ? prefsSnap.data() : {
    userId: uid, favoriteCountryIds: [], favoriteTeamIds: [], favoritePlayerIds: [],
    onboardingCompleted: false, onboardingSkipped: false, onboardingStep: 0
  };
  state.countries = countriesSnap ? countriesSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  state.teams = teamsSnap ? teamsSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  state.players = playersSnap ? playersSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  state.news = newsSnap ? newsSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  state.ads = adsSnap ? adsSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  state.predictions = predSnap ? predSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  if (predCfgSnap?.exists()) state.predictionSettings = { ...state.predictionSettings, ...predCfgSnap.data() };
  state.broadcasts = bcSnap ? bcSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  state.aiFeatures = aiSnap ? aiSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  state.competitions = compsSnap ? compsSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
  state.referees = refsSnap ? refsSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];

  const tMap = new Map();
  [pubTSnap, myTSnap].forEach((snap) => snap?.docs.forEach((d) => tMap.set(d.id, { id: d.id, ...d.data() })));
  state.tournaments = [...tMap.values()];
  if (!state.adminTournamentId && state.tournaments.length) state.adminTournamentId = state.tournaments[0].id;

  await loadMatchesForTournaments(state.tournaments.slice(0, 12));
}

export async function loadMatchesForTournaments(tourns) {
  if (!state.fb || !tourns.length) { state.matches = []; return; }
  const { db, fsMod } = state.fb;
  const list = [];
  await Promise.all(tourns.map(async (t) => {
    try {
      const snap = await fsMod.getDocs(fsMod.query(fsMod.collection(db, "tournaments", t.id, "matches"), fsMod.limit(40)));
      snap.docs.forEach((d) => list.push({ id: `${t.id}:${d.id}`, matchId: d.id, tournamentId: t.id, tournamentName: t.name || "SG Tournament", tournamentOwnerId: t.ownerId, memberUids: t.memberUids || [t.ownerId], ...d.data() }));
    } catch { /* ignore */ }
  }));
  state.matches = list;
  if (!state.adminMatchId && list.length) state.adminMatchId = list[0].id;
}

export async function loadAdminDatasets() {
  if (!state.fb || !state.adminAccess.authorized) return;
  const { db, fsMod } = state.fb;
  const col = fsMod.collection;
  const q = fsMod.query;
  const lim = fsMod.limit;

  const [allCountries, usersSnap, profilesSnap, newsSnap, mediaSnap, adsSnap, reportsSnap, logsSnap, settingsSnap, aiSnap, allTSnap] = await Promise.all([
    fsMod.getDocs(col(db, "countries")).catch(() => null),
    fsMod.getDocs(q(col(db, "users"), lim(100))).catch(() => null),
    fsMod.getDocs(col(db, "adminProfiles")).catch(() => null),
    fsMod.getDocs(q(col(db, "platformNews"), lim(50))).catch(() => null),
    fsMod.getDocs(q(col(db, "platformMedia"), lim(50))).catch(() => null),
    fsMod.getDocs(col(db, "platformAds")).catch(() => null),
    fsMod.getDocs(q(col(db, "contentReports"), lim(50))).catch(() => null),
    fsMod.getDocs(q(col(db, "platformAuditLogs"), lim(50))).catch(() => null),
    fsMod.getDoc(fsMod.doc(db, "platformSettings", "global")).catch(() => null),
    fsMod.getDocs(q(col(db, "aiFeatures"), lim(50))).catch(() => null),
    fsMod.getDocs(q(col(db, "tournaments"), lim(50))).catch(() => null)
  ]);

  if (allCountries) state.adminCountries = allCountries.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (usersSnap) state.adminUsers = usersSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (profilesSnap) state.adminProfiles = profilesSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (newsSnap) state.news = newsSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (mediaSnap) state.media = mediaSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (adsSnap) state.ads = adsSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (reportsSnap) state.reports = reportsSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (logsSnap) state.auditLogs = logsSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (settingsSnap?.exists()) state.platformSettings = { ...state.platformSettings, ...settingsSnap.data() };
  if (aiSnap) state.aiFeatures = aiSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
  if (allTSnap) {
    state.tournaments = allTSnap.docs.map((d) => ({ id: d.id, ...d.data() }));
    if (!state.adminTournamentId && state.tournaments.length) state.adminTournamentId = state.tournaments[0].id;
    await loadMatchesForTournaments(state.tournaments.slice(0, 12));
  }
}

export async function writeAudit(action, entityType, entityId, newValue = "", reason = "") {
  if (!state.fb || !state.user || !state.adminAccess.authorized) return;
  try {
    const { db, fsMod } = state.fb;
    await fsMod.setDoc(fsMod.doc(db, "platformAuditLogs", newId("audit")), {
      actorUid: state.user.uid,
      actorEmail: String(state.user.email || "").slice(0, 160),
      actorName: String(state.user.displayName || "Admin").slice(0, 80),
      action: String(action).slice(0, 80),
      entityType: String(entityType).slice(0, 40),
      entityId: String(entityId).slice(0, 128),
      newValue: String(newValue).slice(0, 500),
      reason: String(reason).slice(0, 500),
      createdAt: fsMod.serverTimestamp()
    });
  } catch { /* non-fatal */ }
}

export async function uploadImageToStorage(folder, entityId, file) {
  if (!state.fb) throw new Error("Firebase not initialized");
  const { storage, storageMod } = state.fb;
  const cleanName = String(file.name || "img.jpg").replace(/[^a-zA-Z0-9._-]/g, "_").slice(-40);
  const path = `sg_football/${folder}/${safeId(entityId)}_${Date.now()}_${cleanName}`;
  const ref = storageMod.ref(storage, path);
  await storageMod.uploadBytes(ref, file);
  return storageMod.getDownloadURL(ref);
}

export async function saveUserPreferences({ countryIds, teamIds, playerIds, completed, skipped, step }) {
  const payload = {
    userId: state.user?.uid || "",
    favoriteCountryIds: [...new Set(countryIds)].slice(0, MAX_FAV_COUNTRIES),
    favoriteTeamIds: [...new Set(teamIds)].slice(0, 100),
    favoritePlayerIds: [...new Set(playerIds)].slice(0, 200),
    onboardingCompleted: Boolean(completed),
    onboardingSkipped: Boolean(skipped),
    onboardingStep: Number(step || 0)
  };
  state.prefs = payload;
  if (!state.fb || !state.user) {
    toast("Sign in to sync favourites across iPhone & Android.");
    return;
  }
  const { db, fsMod } = state.fb;
  await fsMod.setDoc(fsMod.doc(db, "userPreferences", state.user.uid), {
    ...payload,
    updatedAt: fsMod.serverTimestamp()
  });
  toast(completed ? "SG Football personalised!" : "Preferences updated.");
}

export function computeStandings(tournamentId) {
  const matches = state.matches.filter((m) => m.tournamentId === tournamentId && ["FINISHED", "FULL_TIME"].includes(String(m.status).toUpperCase()));
  const table = new Map();
  const ensure = (id, name) => {
    if (!table.has(id)) table.set(id, { id, name, p: 0, w: 0, d: 0, l: 0, gf: 0, ga: 0, pts: 0 });
    return table.get(id);
  };
  matches.forEach((m) => {
    const hs = Number(m.homeScore || 0);
    const as = Number(m.awayScore || 0);
    const h = ensure(m.homeTeamId || m.homeTeamName, m.homeTeamName || "Home");
    const a = ensure(m.awayTeamId || m.awayTeamName, m.awayTeamName || "Away");
    h.p++; a.p++; h.gf += hs; h.ga += as; a.gf += as; a.ga += hs;
    if (hs > as) { h.w++; a.l++; h.pts += 3; }
    else if (hs < as) { a.w++; h.l++; a.pts += 3; }
    else { h.d++; a.d++; h.pts++; a.pts++; }
  });
  return [...table.values()].sort((a, b) => (b.pts - a.pts) || ((b.gf - b.ga) - (a.gf - a.ga)) || (b.gf - a.gf));
}

export async function generateFixturesForTournament(tournament, teamList, mode = "LEAGUE") {
  if (!state.fb || !state.user) throw new Error("Sign in required.");
  if (teamList.length < 2) throw new Error("Add at least 2 teams first.");
  const { db, fsMod } = state.fb;
  const ownerId = tournament.ownerId || state.user.uid;
  const memberUids = Array.isArray(tournament.memberUids) && tournament.memberUids.length ? tournament.memberUids : [ownerId];
  const pairs = [];
  if (mode === "KNOCKOUT") {
    for (let i = 0; i + 1 < teamList.length; i += 2) {
      pairs.push({ home: teamList[i], away: teamList[i + 1], roundName: "Knockout Round", roundOrder: 1, matchday: 1 });
    }
  } else {
    const list = [...teamList];
    if (list.length % 2 === 1) list.push(null);
    const n = list.length;
    for (let round = 0; round < n - 1; round++) {
      for (let i = 0; i < n / 2; i++) {
        const home = list[i];
        const away = list[n - 1 - i];
        if (home && away) {
          pairs.push({ home, away, roundName: `Matchday ${round + 1}`, roundOrder: round + 1, matchday: round + 1 });
        }
      }
      list.splice(1, 0, list.pop());
    }
  }
  const today = new Date();
  let created = 0;
  for (let idx = 0; idx < pairs.length; idx++) {
    const p = pairs[idx];
    const d = new Date(today.getTime() + p.matchday * 86400000);
    const mId = newId("match");
    await fsMod.setDoc(fsMod.doc(db, "tournaments", tournament.id, "matches", mId), {
      ownerId,
      memberUids,
      visibility: tournament.visibility || "PUBLIC",
      tournamentId: tournament.id,
      homeTeamId: p.home.id,
      homeTeamName: p.home.name,
      homeShort: String(p.home.shortName || p.home.name).slice(0, 8),
      homeColorHex: p.home.primaryColorHex || "#00A8FF",
      awayTeamId: p.away.id,
      awayTeamName: p.away.name,
      awayShort: String(p.away.shortName || p.away.name).slice(0, 8),
      awayColorHex: p.away.primaryColorHex || "#FF1493",
      homeScore: 0, awayScore: 0,
      roundName: p.roundName,
      roundOrder: p.roundOrder,
      matchday: p.matchday,
      kickoffDate: d.toISOString().slice(0, 10),
      kickoffTime: "16:00",
      venue: p.home.stadium || "Main Stadium",
      status: "SCHEDULED",
      matchPhase: "NOT_STARTED",
      minute: 0,
      createdAt: fsMod.serverTimestamp(),
      updatedAt: fsMod.serverTimestamp()
    });
    created++;
  }
  await loadMatchesForTournaments(state.tournaments.slice(0, 12));
  return created;
}

// --- Central Web PWA Permission Engine (mirrors Android SgPermissionEngine.kt) ---
export function hasRole(roleId, scope = "PLATFORM") {
  if (!state.user || !roleId) return false;
  const target = String(roleId).toUpperCase();
  const access = state.adminAccess || {};
  if (scope === "PLATFORM") {
    return (target === "SUPER_ADMIN" && !!access.isSuperAdmin) ||
      String(access.role || "").toUpperCase() === target;
  }
  return false;
}

export function hasPermission(permKey) {
  if (!state.user || !permKey) return false;
  const access = state.adminAccess || {};
  if (access.isSuperAdmin) return true;
  const perms = Array.isArray(access.permissions) ? access.permissions : [];
  return perms.includes("ALL") || perms.includes(permKey);
}

export function canManagePlatform(requiredPerm = "") {
  if (!state.user) return false;
  const access = state.adminAccess || {};
  if (access.isSuperAdmin) return true;
  if (!requiredPerm) return !!access.authorized;
  return hasPermission(requiredPerm);
}

export function canManageTeam(team) {
  if (!state.user || !team) return false;
  if (hasPermission("MANAGE_TEAMS")) return true;
  const uid = state.user.uid;
  return team.ownerId === uid || team.managerUid === uid || (Array.isArray(team.managerUids) && team.managerUids.includes(uid));
}

export function canManageTournament(tournament) {
  if (!state.user || !tournament) return false;
  if (hasPermission("MANAGE_TOURNAMENTS")) return true;
  const uid = state.user.uid;
  return tournament.ownerId === uid || (Array.isArray(tournament.memberUids) && tournament.memberUids.includes(uid));
}

export function canPublishContent(authorUid = "", requiredPerm = "publisher.create_news") {
  if (!state.user) return false;
  if (hasPermission("MANAGE_CONTENT") || hasPermission("MANAGE_NEWS")) return true;
  if (!hasPermission(requiredPerm)) return false;
  if (requiredPerm === "publisher.edit_own_news" || requiredPerm === "publisher.delete_own_drafts") {
    return !authorUid || authorUid === state.user.uid;
  }
  return true;
}

