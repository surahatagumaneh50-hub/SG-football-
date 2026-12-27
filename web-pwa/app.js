// SG Football — iPhone Safari Progressive Web App (PWA)
// Connects directly to the same Firebase project & named Firestore database as the Android APK.

const DB_FALLBACK = "ai-studio-android-sgfootba-e07448e6-908e-4f66-8cd1-435e836ca8d4";
const MAX_FAV_COUNTRIES = 3;

const state = {
  tab: "home",
  matchFilter: "ALL",
  firebaseConfigured: false,
  firebaseReady: false,
  user: null,
  prefs: null,
  countries: [],
  teams: [],
  players: [],
  tournaments: [],
  matches: [],
  news: [],
  fb: null,
  onboarding: { step: 0, countryIds: [], teamIds: [], playerIds: [], search: "", editMode: false }
};

function esc(str) {
  return String(str ?? "")
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function initials(name) {
  const parts = String(name || "SG").trim().split(/\s+/);
  return ((parts[0]?.[0] || "") + (parts[1]?.[0] || parts[0]?.[1] || "")).toUpperCase() || "SG";
}

function toast(msg) {
  const el = document.getElementById("toast");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(window.__sgToastTimer);
  window.__sgToastTimer = setTimeout(() => el.classList.add("hidden"), 2800);
}

function setSplash(pct, text) {
  const fill = document.getElementById("splash-fill");
  const runner = document.getElementById("splash-runner");
  const status = document.getElementById("splash-status");
  if (fill) fill.style.width = `${pct}%`;
  if (runner) runner.style.left = `${pct}%`;
  if (status && text) status.textContent = text;
}

function hideSplash() {
  const splash = document.getElementById("splash-screen");
  if (!splash || splash.dataset.done === "1") return;
  splash.dataset.done = "1";
  setSplash(100, "Kickoff ready!");
  setTimeout(() => {
    splash.classList.add("fade-out");
    setTimeout(() => splash.remove(), 480);
  }, 260);
}

function spawnParticles() {
  const host = document.getElementById("splash-particles");
  if (!host) return;
  for (let i = 0; i < 16; i++) {
    const p = document.createElement("span");
    p.className = "particle";
    p.style.left = `${10 + Math.random() * 80}%`;
    p.style.top = `${15 + Math.random() * 70}%`;
    p.style.animationDelay = `${(Math.random() * 3.5).toFixed(2)}s`;
    if (i % 3 === 0) {
      p.style.background = "#FF1493";
      p.style.boxShadow = "0 0 10px #FF1493";
    }
    host.appendChild(p);
  }
}

function isIosSafari() {
  const ua = navigator.userAgent.toLowerCase();
  const isIos = /iphone|ipad|ipod/.test(ua);
  const isStandalone = window.navigator.standalone === true || window.matchMedia("(display-mode: standalone)").matches;
  return isIos && !isStandalone;
}

function hasValidFirebaseConfig() {
  const cfg = window.SG_FIREBASE_CONFIG;
  return Boolean(
    cfg &&
    cfg.apiKey &&
    !cfg.apiKey.includes("YOUR_") &&
    cfg.appId &&
    !cfg.appId.includes("YOUR_") &&
    cfg.projectId
  );
}

function countryFlag(code, name) {
  const clean = String(code || "").trim().toUpperCase();
  if (clean.length === 2 && /^[A-Z]{2}$/.test(clean)) {
    return String.fromCodePoint(...[...clean].map((c) => 127397 + c.charCodeAt(0)));
  }
  return initials(name).slice(0, 2);
}

function renderAvatar(url, fallback, sizeClass = "badge-circle") {
  if (url && /^https?:\/\//.test(url)) {
    return `<span class="${sizeClass}"><img src="${esc(url)}" alt="${esc(fallback)}" loading="lazy" /></span>`;
  }
  return `<span class="${sizeClass}">${esc(initials(fallback))}</span>`;
}

// ---------- Firebase Init (Web SDK v10 ESM) ----------
async function initFirebase() {
  if (!hasValidFirebaseConfig()) {
    state.firebaseConfigured = false;
    state.firebaseReady = true;
    const badge = document.getElementById("connection-badge");
    if (badge) badge.textContent = "Connect Firebase Web Config";
    return;
  }
  state.firebaseConfigured = true;
  setSplash(38, "Loading teams…");

  const [appMod, authMod, fsMod] = await Promise.all([
    import("https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js"),
    import("https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js"),
    import("https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js")
  ]);

  const cfg = window.SG_FIREBASE_CONFIG;
  const app = appMod.initializeApp(cfg);
  const auth = authMod.getAuth(app);
  const dbId = cfg.firestoreDatabaseId || DB_FALLBACK;
  const db = fsMod.getFirestore(app, dbId);
  state.fb = { auth, db, authMod, fsMod };

  setSplash(64, "Connecting to live matches…");

  // Handle Google Sign-In redirect results on iPhone Safari
  authMod.getRedirectResult(auth).catch(() => {});

  authMod.onAuthStateChanged(auth, async (user) => {
    state.user = user || null;
    updateHeaderAvatar();
    const badge = document.getElementById("connection-badge");
    if (badge) badge.textContent = user ? (user.displayName || user.email || "Connected") : "Live Cloud Ready";
    if (user) {
      await loadCloudData(user);
      if (state.prefs && !state.prefs.onboardingCompleted && !state.prefs.onboardingSkipped) {
        openOnboarding(state.prefs.onboardingStep || 0, false);
      }
    } else {
      state.prefs = null;
      await loadPublicTournamentsOnly();
    }
    render();
  });

  state.firebaseReady = true;
}

function updateHeaderAvatar() {
  const el = document.getElementById("header-avatar");
  if (!el) return;
  el.textContent = state.user ? initials(state.user.displayName || state.user.email) : "SG";
}

async function loadPublicTournamentsOnly() {
  if (!state.fb) return;
  const { db, fsMod } = state.fb;
  try {
    const q = fsMod.query(
      fsMod.collection(db, "tournaments"),
      fsMod.where("visibility", "==", "PUBLIC"),
      fsMod.limit(20)
    );
    const snap = await fsMod.getDocs(q);
    state.tournaments = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
    await loadMatchesFromTournaments(state.tournaments.slice(0, 8));
  } catch {
    // Public read may require auth depending on active security rules
  }
}

async function loadCloudData(user) {
  if (!state.fb) return;
  const { db, fsMod } = state.fb;
  try {
    const [prefsSnap, countriesSnap, teamsSnap, playersSnap, pubTSnap, myTSnap] = await Promise.all([
      fsMod.getDoc(fsMod.doc(db, "userPreferences", user.uid)).catch(() => null),
      fsMod.getDocs(fsMod.query(fsMod.collection(db, "countries"), fsMod.where("status", "==", "ACTIVE"))).catch(() => null),
      fsMod.getDocs(fsMod.query(fsMod.collection(db, "teams"), fsMod.limit(80))).catch(() => null),
      fsMod.getDocs(fsMod.query(fsMod.collection(db, "players"), fsMod.limit(120))).catch(() => null),
      fsMod.getDocs(fsMod.query(fsMod.collection(db, "tournaments"), fsMod.where("visibility", "==", "PUBLIC"), fsMod.limit(25))).catch(() => null),
      fsMod.getDocs(fsMod.query(fsMod.collection(db, "tournaments"), fsMod.where("ownerId", "==", user.uid), fsMod.limit(25))).catch(() => null)
    ]);

    state.prefs = prefsSnap?.exists() ? prefsSnap.data() : {
      userId: user.uid,
      favoriteCountryIds: [],
      favoriteTeamIds: [],
      favoritePlayerIds: [],
      onboardingCompleted: false,
      onboardingSkipped: false,
      onboardingStep: 0
    };
    state.countries = countriesSnap ? countriesSnap.docs.map((d) => ({ id: d.id, ...d.data() })) : [];
    state.teams = teamsSnap ? teamsSnap.docs.map((d) => ({ id: d.id, ...d.data() })).filter((t) => (t.status || "ACTIVE").toUpperCase() === "ACTIVE") : [];
    state.players = playersSnap ? playersSnap.docs.map((d) => ({ id: d.id, ...d.data() })).filter((p) => !["INACTIVE", "PENDING", "RETIRED"].includes((p.status || "ACTIVE").toUpperCase())) : [];

    const mapT = new Map();
    [pubTSnap, myTSnap].forEach((snap) => {
      snap?.docs.forEach((d) => mapT.set(d.id, { id: d.id, ...d.data() }));
    });
    state.tournaments = [...mapT.values()];
    await loadMatchesFromTournaments(state.tournaments.slice(0, 10));
  } catch (err) {
    console.warn("SG Football web sync error:", err);
  }
}

async function loadMatchesFromTournaments(tourns) {
  if (!state.fb || !tourns.length) {
    state.matches = [];
    return;
  }
  const { db, fsMod } = state.fb;
  const collected = [];
  await Promise.all(
    tourns.map(async (t) => {
      try {
        const snap = await fsMod.getDocs(fsMod.query(fsMod.collection(db, "tournaments", t.id, "matches"), fsMod.limit(20)));
        snap.docs.forEach((d) => collected.push({ id: `${t.id}:${d.id}`, matchId: d.id, tournamentId: t.id, tournamentName: t.name || "SG Cup", ...d.data() }));
      } catch { /* ignore unreadable subcollection */ }
    })
  );
  state.matches = collected;
}

async function savePreferences({ countryIds, teamIds, playerIds, completed, skipped, step }) {
  const payload = {
    userId: state.user?.uid || "",
    favoriteCountryIds: [...new Set(countryIds)].slice(0, MAX_FAV_COUNTRIES),
    favoriteTeamIds: [...new Set(teamIds)],
    favoritePlayerIds: [...new Set(playerIds)],
    onboardingCompleted: Boolean(completed),
    onboardingSkipped: Boolean(skipped),
    onboardingStep: Number(step || 0)
  };
  state.prefs = payload;
  if (!state.fb || !state.user) {
    toast("Sign in to sync favourites across Android & iPhone.");
    render();
    return;
  }
  const { db, fsMod } = state.fb;
  try {
    await fsMod.setDoc(
      fsMod.doc(db, "userPreferences", state.user.uid),
      { ...payload, updatedAt: fsMod.serverTimestamp() },
      { merge: true }
    );
    toast(completed ? "SG Football personalised!" : "Preferences saved.");
    render();
  } catch (err) {
    toast(`Save failed: ${err.message || "Check permissions"}`);
  }
}

// ---------- Rendering ----------
function render() {
  const main = document.getElementById("main-content");
  if (!main) return;
  document.querySelectorAll(".nav-tab").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.tab === state.tab);
  });

  if (state.tab === "home") main.innerHTML = renderHome();
  else if (state.tab === "matches") main.innerHTML = renderMatches();
  else if (state.tab === "tournaments") main.innerHTML = renderTournaments();
  else if (state.tab === "predictions") main.innerHTML = renderPredictions();
  else main.innerHTML = renderProfile();

  bindViewEvents();
}

function renderSetupNotice() {
  if (state.firebaseConfigured) return "";
  return `
    <div class="card blue-glow">
      <div class="section-head">
        <h3>Connect Your Shared Firebase Data</h3>
        <span class="pill blue">SETUP</span>
      </div>
      <p style="margin:0;font-size:13px;color:var(--text-sub);line-height:1.45;">
        This iPhone Safari PWA is ready to install on your Home Screen. Copy
        <code>firebase-config.example.js</code> to <code>firebase-config.js</code>
        and add your Firebase Web App <code>apiKey</code> &amp; <code>appId</code>
        from the Firebase Console to load the exact same live matches, tournaments,
        teams, players, and favourites as your Android APK.
      </p>
      <button type="button" class="btn-outline" data-action="open-install">View iPhone Install Steps</button>
    </div>
  `;
}

function renderMatchCard(m) {
  const status = String(m.status || "SCHEDULED").toUpperCase();
  const isLive = status === "LIVE";
  const isFt = status === "FINISHED" || status === "FULL_TIME";
  const scoreHtml = (isLive || isFt)
    ? `<div class="score-num" style="color:${isLive ? "var(--live)" : "#fff"}">${esc(m.homeScore ?? 0)} - ${esc(m.awayScore ?? 0)}</div>
       <div class="score-sub">${isLive ? `LIVE ${esc(m.minute ?? 0)}'` : "FT"}</div>`
    : `<div class="score-sub" style="color:var(--primary);font-size:14px;">${esc(m.matchTime || m.timeLabel || "TBD")}</div>
       <div class="score-sub">${esc(m.matchDate || m.dateLabel || status)}</div>`;

  return `
    <div class="match-card ${isLive ? "live-glow" : ""}" data-open-match="${esc(m.id)}">
      <div class="match-meta">
        <span>${esc(m.tournamentName || "SG Football")}</span>
        <span class="pill ${isLive ? "live" : isFt ? "green" : "blue"}">${isLive ? "● LIVE" : esc(status)}</span>
      </div>
      <div class="match-teams">
        <div class="team-col">
          ${renderAvatar(m.homeTeamLogo, m.homeTeamName || "H")}
          <strong>${esc(m.homeTeamName || "Home")}</strong>
        </div>
        <div class="score-box">${scoreHtml}</div>
        <div class="team-col">
          ${renderAvatar(m.awayTeamLogo, m.awayTeamName || "A")}
          <strong>${esc(m.awayTeamName || "Away")}</strong>
        </div>
      </div>
    </div>
  `;
}

function renderHome() {
  const favC = (state.prefs?.favoriteCountryIds || []).map((id) => state.countries.find((c) => c.id === id)).filter(Boolean);
  const favT = (state.prefs?.favoriteTeamIds || []).map((id) => state.teams.find((t) => t.id === id)).filter(Boolean);
  const favP = (state.prefs?.favoritePlayerIds || []).map((id) => state.players.find((p) => p.id === id)).filter(Boolean);
  const live = state.matches.filter((m) => String(m.status).toUpperCase() === "LIVE");
  const upcoming = state.matches.filter((m) => String(m.status || "SCHEDULED").toUpperCase() === "SCHEDULED").slice(0, 6);

  const finishBanner = (state.user && state.prefs && !state.prefs.onboardingCompleted && state.prefs.onboardingSkipped)
    ? `
      <div class="card blue-glow" style="background:linear-gradient(90deg,#0a1d36,rgba(7,91,206,0.45));">
        <div class="section-head">
          <div>
            <strong style="font-size:14px;">Personalise SG Football</strong>
            <div style="font-size:12px;color:var(--text-sub);margin-top:2px;">Finish picking your favourite countries, teams &amp; players.</div>
          </div>
          <button type="button" class="btn-small-primary" data-edit-step="${esc(state.prefs.onboardingStep || 0)}">Set Up</button>
        </div>
      </div>
    ` : "";

  const quickAccess = (favT.length || favP.length) ? `
    <div class="section-head"><h3>Quick Access</h3><button type="button" class="link-btn" data-edit-step="0">Edit</button></div>
    <div class="h-scroll">
      ${favT.map((t) => `<div class="quick-tile">${renderAvatar(t.logoUrl, t.shortName || t.name)}<span>${esc(t.shortName || t.name)}</span></div>`).join("")}
      ${favP.map((p) => `<div class="quick-tile">${renderAvatar(p.photoUrl, p.fullName)}<span>${esc(String(p.fullName || "").split(" ").pop())}</span></div>`).join("")}
    </div>
  ` : "";

  const myCountries = favC.length ? `
    <div class="section-head"><h3>My Countries</h3><button type="button" class="link-btn" data-edit-step="0">Edit</button></div>
    <div class="h-scroll">
      ${favC.map((c) => `<span class="chip active" style="display:inline-flex;align-items:center;gap:6px;">${esc(countryFlag(c.countryCode, c.name))} ${esc(c.name)}</span>`).join("")}
    </div>
  ` : "";

  return `
    <section class="hero-card">
      <span class="eyebrow">SG FOOTBALL · IPHONE WEB</span>
      <h2>LIVE. SCORE. ENJOY.</h2>
      <p>Follow live matches, tournaments, predictions, and your favourite countries, teams &amp; players right from Safari.</p>
      <div style="display:flex;gap:8px;flex-wrap:wrap;">
        <button type="button" class="btn-small-primary" data-nav="matches">Live Matches</button>
        <button type="button" class="btn-outline" style="min-height:38px;font-size:12px;" data-action="open-install">Add to Home Screen</button>
      </div>
    </section>

    ${renderSetupNotice()}
    ${finishBanner}
    ${quickAccess}
    ${myCountries}

    ${live.length ? `<div class="section-head"><h3>● Live Now</h3><button type="button" class="link-btn" data-nav="matches">See All</button></div>${live.slice(0, 2).map(renderMatchCard).join("")}` : ""}

    <div class="section-head">
      <h3>Upcoming Matches</h3>
      <button type="button" class="link-btn" data-nav="matches">See All</button>
    </div>
    ${upcoming.length ? upcoming.map(renderMatchCard).join("") : `
      <div class="empty-state">
        <strong>${state.firebaseConfigured ? (state.user ? "No scheduled matches yet" : "Sign in to load live matches") : "Awaiting Firebase Web Config"}</strong>
        <span>${state.firebaseConfigured && !state.user ? "Sign in with Google or Email to sync your tournaments & favourites." : "Create tournaments and fixtures in SG Football to see them live here."}</span>
        ${state.firebaseConfigured && !state.user ? `<button type="button" class="btn-small-primary" data-action="open-auth">Sign In</button>` : ""}
      </div>
    `}
  `;
}

function renderMatches() {
  const filters = ["ALL", "LIVE", "SCHEDULED", "FINISHED"];
  const list = state.matches.filter((m) => {
    const s = String(m.status || "SCHEDULED").toUpperCase();
    return state.matchFilter === "ALL" || s === state.matchFilter;
  });
  return `
    <div class="section-head"><h3>Match Center</h3><span class="pill blue">${list.length}</span></div>
    <div class="chip-row">
      ${filters.map((f) => `<button type="button" class="chip ${state.matchFilter === f ? "active" : ""}" data-match-filter="${f}">${f}</button>`).join("")}
    </div>
    ${list.length ? list.map(renderMatchCard).join("") : `<div class="empty-state">No matches found for ${esc(state.matchFilter)}.</div>`}
  `;
}

function renderTournaments() {
  return `
    <div class="section-head"><h3>Tournaments &amp; Cups</h3><span class="pill blue">${state.tournaments.length}</span></div>
    ${state.tournaments.length ? state.tournaments.map((t) => `
      <div class="card">
        <div class="section-head">
          <strong>${esc(t.name || "SG Tournament")}</strong>
          <span class="pill ${t.visibility === "PUBLIC" ? "green" : "blue"}">${esc(t.visibility || "PUBLIC")}</span>
        </div>
        <span style="font-size:12px;color:var(--text-sub);">${esc(t.format || "League")} · Season ${esc(t.season || "—")}</span>
      </div>
    `).join("") : `<div class="empty-state">No tournaments synced yet. ${state.firebaseConfigured && !state.user ? "Sign in on the Profile tab." : ""}</div>`}
  `;
}

function renderPredictions() {
  const upcoming = state.matches.filter((m) => String(m.status || "SCHEDULED").toUpperCase() === "SCHEDULED").slice(0, 8);
  return `
    <div class="card blue-glow">
      <div class="section-head"><h3>Match Predictions</h3><span class="pill green">LIVE SYNC</span></div>
      <p style="margin:0;font-size:12px;color:var(--text-sub);">Predict scores on upcoming matches. Exact scores earn top points on the SG Football leaderboard.</p>
    </div>
    ${upcoming.length ? upcoming.map((m) => `
      <div class="card">
        <div class="match-meta"><span>${esc(m.tournamentName)}</span><span>${esc(m.matchDate || "Upcoming")}</span></div>
        <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;">
          <strong style="font-size:13px;flex:1;">${esc(m.homeTeamName)} vs ${esc(m.awayTeamName)}</strong>
          <button type="button" class="btn-small-primary" data-predict-match="${esc(m.id)}">Predict</button>
        </div>
      </div>
    `).join("") : `<div class="empty-state">Upcoming matches available for prediction will appear here automatically.</div>`}
  `;
}

function renderProfile() {
  const u = state.user;
  const favC = (state.prefs?.favoriteCountryIds || []).map((id) => state.countries.find((c) => c.id === id)).filter(Boolean);
  const favT = (state.prefs?.favoriteTeamIds || []).map((id) => state.teams.find((t) => t.id === id)).filter(Boolean);
  const favP = (state.prefs?.favoritePlayerIds || []).map((id) => state.players.find((p) => p.id === id)).filter(Boolean);

  return `
    <div class="card blue-glow">
      <div style="display:flex;align-items:center;gap:12px;">
        <span class="badge-circle" style="width:52px;height:52px;font-size:16px;background:linear-gradient(135deg,var(--primary),var(--accent-blue));color:#080B10;">
          ${esc(u ? initials(u.displayName || u.email) : "SG")}
        </span>
        <div style="flex:1;">
          <strong style="font-size:16px;display:block;">${esc(u ? (u.displayName || "SG Fan") : "Guest Preview")}</strong>
          <span style="font-size:12px;color:var(--secondary);">${esc(u ? (u.email || "Signed in") : "Sign in to sync with Android")}</span>
        </div>
      </div>
      ${state.firebaseConfigured
        ? (u
          ? `<button type="button" class="btn-danger full-width" data-action="sign-out">Sign Out</button>`
          : `<button type="button" class="btn-primary full-width" data-action="open-auth">Sign In (Google or Email)</button>`)
        : `<button type="button" class="btn-outline full-width" data-action="open-install">How to Install on iPhone</button>`
      }
    </div>

    <div class="card">
      <div class="section-head"><h3>My Football Preferences</h3><button type="button" class="link-btn" data-edit-step="0">Edit</button></div>
      <div style="font-size:12px;color:var(--text-sub);">
        Countries (${favC.length}/${MAX_FAV_COUNTRIES}): ${favC.length ? favC.map((c) => esc(c.name)).join(", ") : "None selected"}
      </div>
      <div style="font-size:12px;color:var(--text-sub);">
        Teams (${favT.length}): ${favT.length ? favT.map((t) => esc(t.shortName || t.name)).join(", ") : "None selected"}
      </div>
      <div style="font-size:12px;color:var(--text-sub);">
        Players (${favP.length}): ${favP.length ? favP.map((p) => esc(p.fullName)).join(", ") : "None selected"}
      </div>
      <div style="display:flex;gap:8px;margin-top:4px;">
        <button type="button" class="btn-primary" style="flex:1;" data-edit-step="0">Update Preferences</button>
        <button type="button" class="btn-danger" data-action="reset-prefs">Reset</button>
      </div>
    </div>

    <div class="card">
      <div class="section-head"><h3>iPhone Safari App Mode</h3><span class="pill blue">PWA</span></div>
      <p style="margin:0;font-size:12px;color:var(--text-sub);">Install SG Football directly on your iPhone Home Screen for full-screen launch without App Store downloads.</p>
      <button type="button" class="btn-outline full-width" data-action="open-install">Show Add to Home Screen Steps</button>
    </div>
  `;
}

// ---------- Modals ----------
function openMatchModal(matchId) {
  const m = state.matches.find((x) => x.id === matchId);
  if (!m) return;
  const modal = document.getElementById("match-modal");
  const content = document.getElementById("match-modal-content");
  const possHome = Number(m.homePossession ?? 0);
  const possAway = Number(m.awayPossession ?? 0);
  const hasStats = possHome > 0 || possAway > 0;
  content.innerHTML = `
    <div class="modal-header">
      <h2>${esc(m.tournamentName || "Match Center")}</h2>
      <button type="button" class="icon-btn" id="btn-close-match">&times;</button>
    </div>
    <div class="card ${String(m.status).toUpperCase() === "LIVE" ? "live-glow" : "blue-glow"}">
      <div class="match-meta"><span>${esc(m.venue || m.stadium || "Stadium TBD")}</span><span class="pill blue">${esc(m.status || "SCHEDULED")}</span></div>
      <div class="match-teams">
        <div class="team-col">${renderAvatar(m.homeTeamLogo, m.homeTeamName || "H")}<strong>${esc(m.homeTeamName || "Home")}</strong></div>
        <div class="score-box"><div class="score-num">${esc(m.homeScore ?? 0)} - ${esc(m.awayScore ?? 0)}</div><div class="score-sub">${esc(m.minute ?? 0)}'</div></div>
        <div class="team-col">${renderAvatar(m.awayTeamLogo, m.awayTeamName || "A")}<strong>${esc(m.awayTeamName || "Away")}</strong></div>
      </div>
    </div>
    <div class="card">
      <h3 style="margin:0;font-size:13px;text-transform:uppercase;color:var(--secondary);">Statistics</h3>
      ${hasStats ? `
        <div class="stat-bar-row">
          <div class="stat-bar-labels"><strong>${possHome}%</strong><span>Possession</span><strong>${possAway}%</strong></div>
          <div class="stat-bar-track"><div class="stat-bar-home" style="width:${possHome}%"></div><div class="stat-bar-away" style="width:${possAway}%"></div></div>
        </div>
      ` : `<p style="margin:0;font-size:13px;color:var(--text-sub);">N/A — detailed statistics will appear as the match operator updates them.</p>`}
    </div>
    <div class="card">
      <h3 style="margin:0;font-size:13px;text-transform:uppercase;color:var(--secondary);">Match Info</h3>
      <div style="font-size:13px;color:var(--text-sub);">Date: ${esc(m.matchDate || "TBD")} · Time: ${esc(m.matchTime || "TBD")}</div>
      <div style="font-size:13px;color:var(--text-sub);">Referee: ${esc(m.referee || "TBD")}</div>
      <div style="font-size:13px;color:var(--text-sub);">Round: ${esc(m.roundName || m.round || "—")}</div>
    </div>
  `;
  modal.classList.remove("hidden");
  document.getElementById("btn-close-match").onclick = () => modal.classList.add("hidden");
}

function openAuthModal() {
  const modal = document.getElementById("auth-modal");
  const content = document.getElementById("auth-modal-content");
  content.innerHTML = `
    <div class="modal-header">
      <h2>Sign In to SG Football</h2>
      <button type="button" class="icon-btn" id="btn-close-auth">&times;</button>
    </div>
    <p style="margin:0;font-size:12px;color:var(--text-sub);">Use the same account as your Android APK to keep your favourite countries, teams, players and tournaments synced.</p>
    <button type="button" class="btn-primary full-width" id="btn-google-signin">Continue with Google</button>
    <div style="text-align:center;font-size:11px;color:var(--text-sub);">OR EMAIL &amp; PASSWORD</div>
    <input type="email" class="input" id="auth-email" placeholder="Email address" autocomplete="email" />
    <input type="password" class="input" id="auth-pass" placeholder="Password" autocomplete="current-password" />
    <button type="button" class="btn-outline full-width" id="btn-email-signin">Sign In with Email</button>
  `;
  modal.classList.remove("hidden");
  document.getElementById("btn-close-auth").onclick = () => modal.classList.add("hidden");
  document.getElementById("btn-google-signin").onclick = async () => {
    if (!state.fb) return;
    const { auth, authMod } = state.fb;
    const provider = new authMod.GoogleAuthProvider();
    try {
      await authMod.signInWithPopup(auth, provider);
      modal.classList.add("hidden");
    } catch {
      await authMod.signInWithRedirect(auth, provider);
    }
  };
  document.getElementById("btn-email-signin").onclick = async () => {
    if (!state.fb) return;
    const email = document.getElementById("auth-email").value.trim();
    const pass = document.getElementById("auth-pass").value;
    if (!email || !pass) return toast("Enter email and password.");
    try {
      await state.fb.authMod.signInWithEmailAndPassword(state.fb.auth, email, pass);
      modal.classList.add("hidden");
    } catch (err) {
      toast(err.message || "Sign-in failed.");
    }
  };
}

function openOnboarding(initialStep = 0, editMode = false) {
  state.onboarding = {
    step: Number(initialStep || 0),
    countryIds: [...(state.prefs?.favoriteCountryIds || [])],
    teamIds: [...(state.prefs?.favoriteTeamIds || [])],
    playerIds: [...(state.prefs?.favoritePlayerIds || [])],
    search: "",
    editMode
  };
  renderOnboarding();
  document.getElementById("onboarding-modal").classList.remove("hidden");
}

function renderOnboarding() {
  const ob = state.onboarding;
  const host = document.getElementById("onboarding-content");
  const titles = [
    ["Which countries do you follow?", `Choose up to ${MAX_FAV_COUNTRIES} countries (${ob.countryIds.length}/${MAX_FAV_COUNTRIES})`],
    ["Choose your favourite teams", `${ob.teamIds.length} selected`],
    ["Follow your favourite players", `${ob.playerIds.length} selected`],
    ["You're ready for SG Football", "Review your favourites before exploring."]
  ];
  const q = ob.search.trim().toLowerCase();

  let bodyHtml = "";
  if (ob.step === 0) {
    const items = state.countries.filter((c) => !q || (c.name || "").toLowerCase().includes(q));
    bodyHtml = items.length ? `<div class="grid-2">${items.map((c) => {
      const sel = ob.countryIds.includes(c.id);
      return `<div class="select-card ${sel ? "selected" : ""}" data-toggle-country="${esc(c.id)}">
        ${sel ? `<span class="select-check">✓</span>` : ""}
        <span style="font-size:28px;">${esc(countryFlag(c.countryCode, c.name))}</span>
        <strong>${esc(c.name)}</strong>
      </div>`;
    }).join("")}</div>` : `<div class="empty-state">No active countries configured yet in Super Admin → Football Database.</div>`;
  } else if (ob.step === 1) {
    const items = state.teams.filter((t) => !q || (t.name || "").toLowerCase().includes(q));
    bodyHtml = items.length ? `<div class="grid-2">${items.map((t) => {
      const sel = ob.teamIds.includes(t.id);
      return `<div class="select-card ${sel ? "selected" : ""}" data-toggle-team="${esc(t.id)}">
        ${sel ? `<span class="select-check">✓</span>` : ""}
        ${renderAvatar(t.logoUrl, t.shortName || t.name)}
        <strong style="font-size:12px;">${esc(t.name)}</strong>
        <span style="font-size:10px;color:var(--text-sub);">${esc(t.country || "Global")}</span>
      </div>`;
    }).join("")}</div>` : `<div class="empty-state">No teams found yet. Add teams from Super Admin → Football Database.</div>`;
  } else if (ob.step === 2) {
    const items = state.players.filter((p) => !q || (p.fullName || "").toLowerCase().includes(q));
    bodyHtml = items.length ? `<div class="grid-2">${items.map((p) => {
      const sel = ob.playerIds.includes(p.id);
      return `<div class="select-card ${sel ? "selected" : ""}" data-toggle-player="${esc(p.id)}">
        ${sel ? `<span class="select-check">✓</span>` : ""}
        ${renderAvatar(p.photoUrl, p.fullName)}
        <strong style="font-size:12px;">${esc(p.fullName)}</strong>
        <span style="font-size:10px;color:var(--text-sub);">${esc(p.primaryPosition || p.position || "CM")} · ${esc(p.teamName || "Free Agent")}</span>
      </div>`;
    }).join("")}</div>` : `<div class="empty-state">No players found yet. Register players from Super Admin → Football Database.</div>`;
  } else {
    bodyHtml = `
      <div class="card blue-glow">
        <strong>Countries (${ob.countryIds.length}/${MAX_FAV_COUNTRIES})</strong>
        <span style="font-size:12px;color:var(--text-sub);">${ob.countryIds.map((id) => esc(state.countries.find((c) => c.id === id)?.name || id)).join(", ") || "None"}</span>
      </div>
      <div class="card">
        <strong>Teams (${ob.teamIds.length})</strong>
        <span style="font-size:12px;color:var(--text-sub);">${ob.teamIds.map((id) => esc(state.teams.find((t) => t.id === id)?.name || id)).join(", ") || "None"}</span>
      </div>
      <div class="card">
        <strong>Players (${ob.playerIds.length})</strong>
        <span style="font-size:12px;color:var(--text-sub);">${ob.playerIds.map((id) => esc(state.players.find((p) => p.id === id)?.fullName || id)).join(", ") || "None"}</span>
      </div>
    `;
  }

  host.innerHTML = `
    <div class="modal-header">
      <h2>Step ${ob.step + 1} of 4</h2>
      <button type="button" class="link-btn" id="ob-skip">${ob.editMode ? "Cancel" : "Skip"}</button>
    </div>
    <div style="height:5px;border-radius:999px;background:var(--border);overflow:hidden;">
      <div style="height:100%;width:${(ob.step + 1) * 25}%;background:linear-gradient(90deg,var(--primary),var(--secondary));"></div>
    </div>
    <div>
      <h3 style="margin:4px 0;font-size:20px;">${titles[ob.step][0]}</h3>
      <p style="margin:0;font-size:12px;color:var(--text-sub);">${titles[ob.step][1]}</p>
    </div>
    ${ob.step < 3 ? `<input class="input" id="ob-search" placeholder="Search…" value="${esc(ob.search)}" />` : ""}
    <div style="flex:1;overflow-y:auto;">${bodyHtml}</div>
    <div style="display:flex;gap:8px;">
      ${ob.step > 0 ? `<button type="button" class="btn-outline" id="ob-back">Back</button>` : ""}
      <button type="button" class="btn-primary" style="flex:1;" id="ob-next">
        ${ob.step === 3 ? "START EXPLORING SG FOOTBALL" : "Continue"}
      </button>
    </div>
  `;

  document.getElementById("ob-skip").onclick = async () => {
    document.getElementById("onboarding-modal").classList.add("hidden");
    if (!ob.editMode) {
      await savePreferences({ countryIds: ob.countryIds, teamIds: ob.teamIds, playerIds: ob.playerIds, completed: false, skipped: true, step: ob.step });
    }
  };
  const backBtn = document.getElementById("ob-back");
  if (backBtn) backBtn.onclick = () => { ob.step--; ob.search = ""; renderOnboarding(); };
  document.getElementById("ob-next").onclick = async () => {
    if (ob.step < 3) { ob.step++; ob.search = ""; renderOnboarding(); return; }
    document.getElementById("onboarding-modal").classList.add("hidden");
    await savePreferences({ countryIds: ob.countryIds, teamIds: ob.teamIds, playerIds: ob.playerIds, completed: true, skipped: false, step: 4 });
  };
  const searchEl = document.getElementById("ob-search");
  if (searchEl) searchEl.oninput = (e) => { ob.search = e.target.value; renderOnboarding(); };

  host.querySelectorAll("[data-toggle-country]").forEach((el) => {
    el.onclick = () => {
      const id = el.dataset.toggleCountry;
      if (ob.countryIds.includes(id)) ob.countryIds = ob.countryIds.filter((x) => x !== id);
      else if (ob.countryIds.length >= MAX_FAV_COUNTRIES) toast(`You can select up to ${MAX_FAV_COUNTRIES} countries.`);
      else ob.countryIds = [...ob.countryIds, id];
      renderOnboarding();
    };
  });
  host.querySelectorAll("[data-toggle-team]").forEach((el) => {
    el.onclick = () => {
      const id = el.dataset.toggleTeam;
      ob.teamIds = ob.teamIds.includes(id) ? ob.teamIds.filter((x) => x !== id) : [...ob.teamIds, id];
      renderOnboarding();
    };
  });
  host.querySelectorAll("[data-toggle-player]").forEach((el) => {
    el.onclick = () => {
      const id = el.dataset.togglePlayer;
      ob.playerIds = ob.playerIds.includes(id) ? ob.playerIds.filter((x) => x !== id) : [...ob.playerIds, id];
      renderOnboarding();
    };
  });
}

function bindViewEvents() {
  document.querySelectorAll("[data-nav]").forEach((el) => {
    el.onclick = () => { state.tab = el.dataset.nav; render(); };
  });
  document.querySelectorAll("[data-match-filter]").forEach((el) => {
    el.onclick = () => { state.matchFilter = el.dataset.matchFilter; render(); };
  });
  document.querySelectorAll("[data-open-match]").forEach((el) => {
    el.onclick = () => openMatchModal(el.dataset.openMatch);
  });
  document.querySelectorAll("[data-edit-step]").forEach((el) => {
    el.onclick = () => openOnboarding(Number(el.dataset.editStep || 0), true);
  });
  document.querySelectorAll("[data-predict-match]").forEach((el) => {
    el.onclick = () => {
      if (!state.user) return openAuthModal();
      openMatchModal(el.dataset.predictMatch);
      toast("Predictions sync inside the full match view.");
    };
  });
  document.querySelectorAll("[data-action='open-install']").forEach((el) => {
    el.onclick = () => document.getElementById("install-modal").classList.remove("hidden");
  });
  document.querySelectorAll("[data-action='open-auth']").forEach((el) => {
    el.onclick = () => openAuthModal();
  });
  document.querySelectorAll("[data-action='sign-out']").forEach((el) => {
    el.onclick = async () => {
      if (state.fb) await state.fb.authMod.signOut(state.fb.auth);
      toast("Signed out.");
    };
  });
  document.querySelectorAll("[data-action='reset-prefs']").forEach((el) => {
    el.onclick = async () => {
      if (!confirm("Reset your favourite countries, teams and players?")) return;
      await savePreferences({ countryIds: [], teamIds: [], playerIds: [], completed: false, skipped: false, step: 0 });
      openOnboarding(0, false);
    };
  });
}

// ---------- Boot ----------
function boot() {
  spawnParticles();
  setSplash(24, "Preparing the pitch…");

  document.querySelectorAll(".nav-tab").forEach((btn) => {
    btn.onclick = () => { state.tab = btn.dataset.tab; render(); };
  });
  document.getElementById("btn-install-guide").onclick = () => document.getElementById("install-modal").classList.remove("hidden");
  document.getElementById("btn-header-profile").onclick = () => { state.tab = "profile"; render(); };
  document.getElementById("btn-close-install").onclick = () => document.getElementById("install-modal").classList.add("hidden");
  document.getElementById("btn-got-it-install").onclick = () => document.getElementById("install-modal").classList.add("hidden");

  // iOS Safari Add to Home Screen banner
  const banner = document.getElementById("ios-install-banner");
  if (isIosSafari() && !localStorage.getItem("sg_ios_banner_dismissed")) {
    banner.classList.remove("hidden");
  }
  document.getElementById("btn-banner-how").onclick = () => document.getElementById("install-modal").classList.remove("hidden");
  document.getElementById("btn-banner-dismiss").onclick = () => {
    banner.classList.add("hidden");
    localStorage.setItem("sg_ios_banner_dismissed", "1");
  };

  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }

  render();
  initFirebase()
    .catch((err) => console.warn("Firebase init skipped:", err))
    .finally(() => {
      setSplash(92, "Getting everything ready…");
      render();
      hideSplash();
    });
}

boot();
