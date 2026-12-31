// SG Football iPhone Web App — Fan, Match Center, Tournaments, Predictions, News, Search & Profile Views
import {
  MAX_FAV_COUNTRIES, state, esc, initials, countryFlag, avatarHtml, toast, safeHttps,
  newId, openActionModal, closeActionModal, confirmDialog,
  computeStandings, generateFixturesForTournament, loadAllCloudData, saveUserPreferences
} from "./core.js";
import { openOnboarding } from "./onboarding.js";

function renderAdBanner(placement) {
  const ad = state.ads.find((a) => a.status === "ACTIVE" && (a.placement === "ALL" || a.placement === placement));
  if (!ad) return "";
  return `
    <div class="ad-banner" data-click-ad="${esc(ad.id)}">
      ${ad.mediaUrl && safeHttps(ad.mediaUrl) ? `<img src="${esc(ad.mediaUrl)}" alt="${esc(ad.title)}" style="width:52px;height:52px;border-radius:10px;object-fit:cover;" />` : `<span style="font-size:26px;">📢</span>`}
      <div class="flex-1 col" style="gap:2px;">
        <span class="tiny" style="color:#ff69b4;font-weight:800;">SPONSORED</span>
        <strong class="small truncate">${esc(ad.headline || ad.title)}</strong>
        <span class="tiny muted truncate">${esc(ad.description || "")}</span>
      </div>
      <span class="btn-small-primary">${esc(ad.ctaText || "View")}</span>
    </div>
  `;
}

export function renderMatchCard(m) {
  const status = String(m.status || "SCHEDULED").toUpperCase();
  const isLive = status === "LIVE";
  const isFt = status === "FINISHED" || status === "FULL_TIME";
  const scoreHtml = (isLive || isFt)
    ? `<div class="score-num" style="color:${isLive ? "var(--live)" : "#fff"}">${esc(m.homeScore ?? 0)} - ${esc(m.awayScore ?? 0)}</div>
       <div class="score-sub" style="color:${isLive ? "var(--live)" : "var(--text-sub)"}">${isLive ? `${esc(m.minute ?? 0)}'` : "FT"}</div>`
    : `<div class="score-sub" style="color:var(--primary);font-size:15px;">${esc(m.kickoffTime || m.matchTime || "TBD")}</div>
       <div class="score-sub">${esc(m.kickoffDate || m.matchDate || status)}</div>`;
  return `
    <div class="match-card ${isLive ? "live-glow" : ""}" data-open-match="${esc(m.id)}">
      <div class="match-meta">
        <span class="truncate">${esc(m.tournamentName || "SG Football")} · ${esc(m.roundName || "")}</span>
        <span class="pill ${isLive ? "live" : isFt ? "green" : status === "POSTPONED" || status === "CANCELLED" ? "warn" : "blue"}">
          ${isLive ? `<span class="live-dot"></span> LIVE` : esc(status)}
        </span>
      </div>
      <div class="match-teams">
        <div class="team-col">${avatarHtml(m.homeTeamLogo, m.homeShort || m.homeTeamName || "H")}<strong class="truncate" style="max-width:110px;">${esc(m.homeTeamName || "Home")}</strong></div>
        <div class="score-box">${scoreHtml}</div>
        <div class="team-col">${avatarHtml(m.awayTeamLogo, m.awayShort || m.awayTeamName || "A")}<strong class="truncate" style="max-width:110px;">${esc(m.awayTeamName || "Away")}</strong></div>
      </div>
    </div>
  `;
}

export function renderPublicView() {
  switch (state.tab) {
    case "matches": return renderMatches();
    case "tournaments": return renderTournaments();
    case "predictions": return renderPredictions();
    case "news": return renderNews();
    case "search": return renderSearch();
    case "profile": return renderProfile();
    default: return renderHome();
  }
}

function renderHome() {
  const favC = (state.prefs?.favoriteCountryIds || []).map((id) => state.countries.find((c) => c.id === id)).filter(Boolean);
  const favT = (state.prefs?.favoriteTeamIds || []).map((id) => state.teams.find((t) => t.id === id)).filter(Boolean);
  const favP = (state.prefs?.favoritePlayerIds || []).map((id) => state.players.find((p) => p.id === id)).filter(Boolean);
  const live = state.matches.filter((m) => String(m.status).toUpperCase() === "LIVE");
  const upcoming = state.matches.filter((m) => String(m.status || "SCHEDULED").toUpperCase() === "SCHEDULED").slice(0, 6);

  const finishBanner = (state.user && state.prefs && !state.prefs.onboardingCompleted && state.prefs.onboardingSkipped)
    ? `<div class="card blue-glow" style="background:linear-gradient(95deg,#091b34,rgba(7,91,206,0.48));">
        <div class="row-between">
          <div><strong class="small">Personalise SG Football</strong><div class="tiny muted">Finish selecting your countries, teams &amp; players.</div></div>
          <button type="button" class="btn-small-primary" data-edit-step="${esc(state.prefs.onboardingStep || 0)}">Set Up</button>
        </div>
      </div>` : "";

  const setupNotice = !state.firebaseConfigured ? `
    <div class="card warn-glow"><strong class="small" style="color:var(--warning);">Firebase Web Config Missing</strong><span class="tiny muted">Copy firebase-config.example.js to firebase-config.js to connect live data.</span></div>` : "";

  const aiSlot = state.aiFeatures.filter((f) => f.status === "PUBLISHED").slice(0, 2).map((f) => `
    <div class="card" style="background:linear-gradient(135deg,#0d1a38,#1c1638);border-color:rgba(56,189,248,0.5);">
      <div class="row-between"><span class="pill pink">AI FEATURE</span><span class="tiny muted">${esc(f.featureType || "CUSTOM")}</span></div>
      <strong>${esc(f.name)}</strong>
      <span class="small muted">${esc(f.prompt || "")}</span>
    </div>`).join("");

  return `
    <section class="hero-card">
      <span class="eyebrow">SG FOOTBALL · OFFICIAL WEB</span>
      <h2>LIVE. SCORE. ENJOY.</h2>
      <p>Full Live Match Center, Tournaments, Predictions, Personalized Feed &amp; Super Admin Control Center on your iPhone.</p>
      <div class="row wrap">
        <button type="button" class="btn-small-primary" data-nav="matches">Live Matches</button>
        ${state.adminAccess.authorized ? `<button type="button" class="btn-small-outline" style="border-color:var(--primary);color:var(--secondary);" data-action="open-admin">Open Admin Panel</button>` : `<button type="button" class="btn-small-outline" data-action="open-install">Add to Home Screen</button>`}
      </div>
    </section>

    ${setupNotice}
    ${renderAdBanner("HOME")}
    ${aiSlot}
    ${finishBanner}

    ${live.length ? `<div class="section-head"><h3><span class="live-dot" style="display:inline-block;margin-right:6px;"></span>Live Now</h3><button type="button" class="link-btn" data-nav="matches">See All</button></div>${live.slice(0, 2).map(renderMatchCard).join("")}` : ""}

    <div class="section-head"><h3>Upcoming Matches</h3><button type="button" class="link-btn" data-nav="matches">See All</button></div>
    ${upcoming.length ? upcoming.map(renderMatchCard).join("") : `
      <div class="empty-state">
        <strong>${state.user ? "No scheduled matches yet" : "Sign in to load live football data"}</strong>
        <span class="small">${state.user ? "Create a tournament & generate fixtures to see real matches here." : "Sign in with Google or Email to sync your tournaments, favourites & Admin Panel."}</span>
        ${state.user ? `<button type="button" class="btn-small-primary" data-nav="tournaments">Go to Cups</button>` : `<button type="button" class="btn-small-primary" data-action="open-auth">Sign In</button>`}
      </div>`}

    ${state.tournaments.length ? `
      <div class="section-head"><h3>Tournaments</h3><button type="button" class="link-btn" data-nav="tournaments">See All</button></div>
      <div class="h-scroll">
        ${state.tournaments.slice(0, 6).map((t) => `
          <div class="card" style="min-width:170px;cursor:pointer;" data-open-tournament="${esc(t.id)}">
            <span class="pill blue">${esc(t.format || "LEAGUE")}</span>
            <strong class="small truncate">${esc(t.name)}</strong>
            <span class="tiny muted">${esc(t.season || "")} · ${esc(t.status || "ACTIVE")}</span>
          </div>`).join("")}
      </div>` : ""}

    ${state.news.filter((n) => n.status === "PUBLISHED").length ? `
      <div class="section-head"><h3>Latest News</h3><button type="button" class="link-btn" data-nav="news">See All</button></div>
      ${state.news.filter((n) => n.status === "PUBLISHED").slice(0, 3).map((n) => `
        <div class="card" style="cursor:pointer;" data-nav="news">
          <span class="tiny" style="color:var(--secondary);font-weight:800;">${esc(n.category || "NEWS")}</span>
          <strong class="small">${esc(n.title)}</strong>
          <span class="tiny muted">${esc(n.summary || n.authorName || "")}</span>
        </div>`).join("")}` : ""}
  `;
}

function renderMatches() {
  const filters = ["ALL", "LIVE", "SCHEDULED", "FINISHED", "POSTPONED", "CANCELLED"];
  const list = state.matches.filter((m) => {
    const s = String(m.status || "SCHEDULED").toUpperCase();
    const mStatus = state.matchFilter === "ALL" || s === state.matchFilter;
    const mComp = state.compFilter === "ALL" || m.tournamentId === state.compFilter;
    return mStatus && mComp;
  });
  return `
    ${renderAdBanner("MATCHES")}
    <div class="section-head"><h3>Live Match Center</h3><span class="pill blue">${list.length}</span></div>
    <div class="chip-row">${filters.map((f) => `<button type="button" class="chip ${state.matchFilter === f ? "active" : ""}" data-match-filter="${f}">${f}</button>`).join("")}</div>
    ${state.tournaments.length ? `<div class="chip-row">
      <button type="button" class="chip ${state.compFilter === "ALL" ? "active" : ""}" data-comp-filter="ALL">All Cups</button>
      ${state.tournaments.slice(0, 10).map((t) => `<button type="button" class="chip ${state.compFilter === t.id ? "active" : ""}" data-comp-filter="${esc(t.id)}">${esc(t.shortCode || t.name)}</button>`).join("")}
    </div>` : ""}
    ${list.length ? list.map(renderMatchCard).join("") : `<div class="empty-state">No matches found for this filter.</div>`}
  `;
}

function renderTournaments() {
  const activeT = state.selectedTournamentId ? state.tournaments.find((t) => t.id === state.selectedTournamentId) : null;
  if (activeT) {
    const tMatches = state.matches.filter((m) => m.tournamentId === activeT.id);
    const standings = computeStandings(activeT.id);
    const canManage = state.user && (activeT.ownerId === state.user.uid || (activeT.memberUids || []).includes(state.user.uid) || state.adminAccess.authorized);
    return `
      <div class="row-between">
        <button type="button" class="btn-small-outline" data-close-tournament>← Back</button>
        ${canManage ? `<button type="button" class="btn-small-primary" data-gen-fixtures="${esc(activeT.id)}">Generate Fixtures</button>` : ""}
      </div>
      <div class="hero-card">
        <span class="eyebrow">${esc(activeT.format || "LEAGUE")} · ${esc(activeT.status || "ACTIVE")}</span>
        <h2 style="font-size:22px;">${esc(activeT.name)}</h2>
        <p>${esc(activeT.description || `Season ${activeT.season || "—"} · ${activeT.country || "Global"}`)}</p>
      </div>
      <div class="card">
        <div class="section-head"><h3>Standings</h3><span class="pill blue">${standings.length} teams</span></div>
        ${standings.length ? `<div class="table-wrap"><table class="sg-table">
          <thead><tr><th>#</th><th class="left">Team</th><th>P</th><th>W</th><th>D</th><th>L</th><th>GD</th><th>PTS</th></tr></thead>
          <tbody>${standings.map((r, i) => `<tr><td>${i + 1}</td><td class="left"><strong>${esc(r.name)}</strong></td><td>${r.p}</td><td>${r.w}</td><td>${r.d}</td><td>${r.l}</td><td>${r.gf - r.ga}</td><td style="color:var(--primary);font-weight:900;">${r.pts}</td></tr>`).join("")}</tbody>
        </table></div>` : `<span class="small muted">Finish matches in this tournament to calculate live standings.</span>`}
      </div>
      <div class="section-head"><h3>Fixtures (${tMatches.length})</h3></div>
      ${tMatches.length ? tMatches.map(renderMatchCard).join("") : `<div class="empty-state">No fixtures scheduled yet.</div>`}
    `;
  }

  return `
    ${renderAdBanner("TOURNAMENTS")}
    <div class="row-between">
      <h3 style="margin:0;font-size:14px;letter-spacing:0.06em;text-transform:uppercase;">Tournaments &amp; Cups</h3>
      ${state.user ? `<button type="button" class="btn-small-primary" data-action="create-tournament">+ Create</button>` : ""}
    </div>
    ${state.tournaments.length ? state.tournaments.map((t) => `
      <div class="card" style="cursor:pointer;" data-open-tournament="${esc(t.id)}">
        <div class="row-between">
          <strong>${esc(t.name)}</strong>
          <span class="pill ${t.visibility === "PUBLIC" ? "green" : "blue"}">${esc(t.format || "LEAGUE")}</span>
        </div>
        <span class="small muted">${esc(t.season || "—")} · ${esc(t.country || "Global")} · Max ${esc(t.maxTeams || 16)} teams · ${esc(t.status || "ACTIVE")}</span>
      </div>`).join("") : `<div class="empty-state">No tournaments yet. ${state.user ? "Tap + Create to launch your first cup." : "Sign in to view or create tournaments."}</div>`}
  `;
}

function renderPredictions() {
  const upcoming = state.matches.filter((m) => String(m.status || "SCHEDULED").toUpperCase() === "SCHEDULED").slice(0, 12);
  const myPicks = state.user ? state.predictions.filter((p) => p.userId === state.user.uid) : [];
  const boardMap = new Map();
  state.predictions.forEach((p) => {
    const uid = p.userId || "u";
    const cur = boardMap.get(uid) || { uid, name: p.username || "SG Fan", pts: 0, exact: 0 };
    cur.pts += Number(p.pointsAwarded || 0);
    if (p.exactScoreHit) cur.exact++;
    boardMap.set(uid, cur);
  });
  const board = [...boardMap.values()].sort((a, b) => b.pts - a.pts).slice(0, 10);

  return `
    <div class="card blue-glow">
      <div class="row-between"><h3>Match Predictions</h3><span class="pill green">EXACT ${esc(state.predictionSettings.exactScorePoints)} PTS · WIN ${esc(state.predictionSettings.correctOutcomePoints)} PTS</span></div>
      <span class="small muted">Predict exact scores before kickoff. Non-gambling entertainment synced with Android.</span>
    </div>
    <div class="section-head"><h3>Predict Upcoming Matches</h3></div>
    ${upcoming.length ? upcoming.map((m) => {
      const existing = myPicks.find((p) => p.matchId === m.id);
      return `<div class="card">
        <div class="match-meta"><span>${esc(m.tournamentName)}</span><span>${esc(m.kickoffDate || "Upcoming")}</span></div>
        <div class="row-between">
          <strong class="small flex-1">${esc(m.homeTeamName)} vs ${esc(m.awayTeamName)}</strong>
          <button type="button" class="btn-small-primary" data-predict-match="${esc(m.id)}">${existing ? `${existing.predictedHomeScore}-${existing.predictedAwayScore} ✎` : "Predict"}</button>
        </div>
      </div>`;
    }).join("") : `<div class="empty-state">No open upcoming matches for prediction right now.</div>`}
    ${board.length ? `<div class="card">
      <div class="section-head"><h3>Leaderboard</h3></div>
      ${board.map((r, i) => `<div class="row-between small"><span><b>#${i + 1}</b> ${esc(r.name)}</span><span style="color:var(--primary);font-weight:900;">${r.pts} pts</span></div>`).join("")}
    </div>` : ""}
  `;
}

function renderNews() {
  const pub = state.news.filter((n) => n.status === "PUBLISHED");
  return `
    ${renderAdBanner("NEWS")}
    <div class="section-head"><h3>SG Football News</h3><span class="pill blue">${pub.length}</span></div>
    ${pub.length ? pub.map((n) => `
      <div class="card">
        <div class="row-between"><span class="pill blue">${esc(n.category || "NEWS")}</span><span class="tiny muted">${esc(n.authorName || "SG Desk")}</span></div>
        <strong style="font-size:15px;">${esc(n.title)}</strong>
        <p class="small muted" style="margin:0;line-height:1.5;">${esc(n.summary || n.content || "")}</p>
      </div>`).join("") : `<div class="empty-state">No published news articles yet. Admins can publish from Control Center → News &amp; Articles.</div>`}
  `;
}

function renderSearch() {
  const q = state.searchQuery.trim().toLowerCase();
  const cHits = q ? state.countries.filter((c) => (c.name || "").toLowerCase().includes(q)) : [];
  const tHits = q ? state.teams.filter((t) => (t.name || "").toLowerCase().includes(q)) : [];
  const pHits = q ? state.players.filter((p) => (p.fullName || "").toLowerCase().includes(q)) : [];
  const mHits = q ? state.matches.filter((m) => `${m.homeTeamName} ${m.awayTeamName} ${m.tournamentName}`.toLowerCase().includes(q)) : [];
  return `
    <input class="input" id="global-search-input" placeholder="Search countries, teams, players, matches…" value="${esc(state.searchQuery)}" />
    ${!q ? `<div class="empty-state">Type to search across SG Football's live global database.</div>` : `
      ${cHits.length ? `<div class="card"><strong>Countries (${cHits.length})</strong>${cHits.slice(0, 6).map((c) => `<div class="small">${esc(countryFlag(c.countryCode, c.name))} ${esc(c.name)}</div>`).join("")}</div>` : ""}
      ${tHits.length ? `<div class="card"><strong>Teams (${tHits.length})</strong>${tHits.slice(0, 8).map((t) => `<div class="row">${avatarHtml(t.logoUrl, t.shortName || t.name, "sm")}<span class="small">${esc(t.name)} · <span class="muted">${esc(t.country || "")}</span></span></div>`).join("")}</div>` : ""}
      ${pHits.length ? `<div class="card"><strong>Players (${pHits.length})</strong>${pHits.slice(0, 8).map((p) => `<div class="row">${avatarHtml(p.photoUrl, p.fullName, "sm")}<span class="small">${esc(p.fullName)} · <span class="muted">${esc(p.teamName || "Free Agent")}</span></span></div>`).join("")}</div>` : ""}
      ${mHits.slice(0, 6).map(renderMatchCard).join("")}
      ${(!cHits.length && !tHits.length && !pHits.length && !mHits.length) ? `<div class="empty-state">No results for "${esc(state.searchQuery)}".</div>` : ""}
    `}
  `;
}

function renderProfile() {
  const u = state.user;
  const favC = (state.prefs?.favoriteCountryIds || []).map((id) => state.countries.find((c) => c.id === id)).filter(Boolean);
  const favT = (state.prefs?.favoriteTeamIds || []).map((id) => state.teams.find((t) => t.id === id)).filter(Boolean);
  const favP = (state.prefs?.favoritePlayerIds || []).map((id) => state.players.find((p) => p.id === id)).filter(Boolean);

  return `
    <div class="card blue-glow">
      <div class="row" style="gap:12px;">
        <span class="badge-circle lg" style="background:linear-gradient(135deg,var(--primary),var(--accent-blue));color:#041222;font-weight:900;">
          ${esc(u ? initials(u.displayName || u.email) : "SG")}
        </span>
        <div class="flex-1 col" style="gap:2px;">
          <strong style="font-size:17px;">${esc(u ? (u.displayName || "SG Manager") : "Guest Preview")}</strong>
          <span class="tiny" style="color:var(--secondary);">${esc(u ? (u.email || "Signed in") : "Sign in to sync with Android")}</span>
          ${state.adminAccess.authorized ? `<span class="pill green" style="align-self:flex-start;margin-top:4px;">${esc(state.adminAccess.isSuperAdmin ? "SUPER ADMIN" : state.adminAccess.role)}</span>` : ""}
        </div>
      </div>
      ${state.firebaseConfigured
        ? (u ? `<button type="button" class="btn-danger full-width" data-action="sign-out">Sign Out</button>` : `<button type="button" class="btn-primary full-width" data-action="open-auth">Sign In / Create Account</button>`)
        : `<span class="tiny muted">Add web-pwa/firebase-config.js to sign in.</span>`}
    </div>

    ${state.adminAccess.authorized ? `
      <div class="card blue-glow" style="background:linear-gradient(125deg,#0b1d3a,#073b66);">
        <strong style="font-size:15px;">🛡 SG Control Center (/admin)</strong>
        <span class="small muted">Manage Live Matches, Countries, Teams, Players, Tournaments, Fixture Generator, Users &amp; Roles, Predictions, Ads, News, Media, AI Studio &amp; Settings.</span>
        <button type="button" class="btn-primary full-width" data-action="open-admin">Open Super Admin Panel</button>
      </div>` : ""}

    <div class="card">
      <div class="section-head"><h3>My Football Preferences</h3><button type="button" class="link-btn" data-edit-step="0">Edit</button></div>
      <div class="small muted">Countries (${favC.length}/${MAX_FAV_COUNTRIES}): <b style="color:#fff;">${favC.length ? esc(favC.map((c) => c.name).join(", ")) : "None"}</b></div>
      <div class="small muted">Teams (${favT.length}): <b style="color:#fff;">${favT.length ? esc(favT.map((t) => t.shortName || t.name).join(", ")) : "None"}</b></div>
      <div class="small muted">Players (${favP.length}): <b style="color:#fff;">${favP.length ? esc(favP.map((p) => p.fullName).join(", ")) : "None"}</b></div>
      <div class="row">
        <button type="button" class="btn-primary flex-1" data-edit-step="0">Update Favourites</button>
        <button type="button" class="btn-danger" data-action="reset-prefs">Reset</button>
      </div>
    </div>

    ${(favT.length || favP.length) ? `
      <div class="card">
        <div class="section-head"><h3>Quick Access</h3><button type="button" class="link-btn" data-edit-step="0">Edit</button></div>
        <div class="h-scroll">
          ${favT.map((t) => `<div class="quick-tile">${avatarHtml(t.logoUrl, t.shortName || t.name)}<span class="truncate" style="max-width:86px;">${esc(t.shortName || t.name)}</span></div>`).join("")}
          ${favP.map((p) => `<div class="quick-tile">${avatarHtml(p.photoUrl, p.fullName)}<span class="truncate" style="max-width:86px;">${esc(String(p.fullName || "").split(" ").pop())}</span></div>`).join("")}
        </div>
      </div>` : ""}

    ${favC.length ? `
      <div class="card">
        <div class="section-head"><h3>My Countries</h3><button type="button" class="link-btn" data-edit-step="0">Edit</button></div>
        <div class="h-scroll">${favC.map((c) => `<span class="chip active" style="display:inline-flex;align-items:center;gap:6px;">${esc(countryFlag(c.countryCode, c.name))} ${esc(c.name)}</span>`).join("")}</div>
      </div>` : ""}

    <div class="card">
      <div class="section-head"><h3>My Teams</h3><button type="button" class="link-btn" data-edit-step="1">Edit</button></div>
      ${favT.length ? `<div class="h-scroll">${favT.map((t) => `<div class="quick-tile">${avatarHtml(t.logoUrl, t.shortName || t.name)}<span class="truncate" style="max-width:96px;">${esc(t.name)}</span></div>`).join("")}</div>` : `<span class="small muted">No favourite teams selected yet.</span>`}
    </div>

    <div class="card">
      <div class="section-head"><h3>My Players</h3><button type="button" class="link-btn" data-edit-step="2">Edit</button></div>
      ${favP.length ? `<div class="h-scroll">${favP.map((p) => `<div class="quick-tile">${avatarHtml(p.photoUrl, p.fullName)}<span class="truncate" style="max-width:96px;">${esc(p.fullName)}</span></div>`).join("")}</div>` : `<span class="small muted">No favourite players selected yet.</span>`}
    </div>

    ${state.broadcasts.length ? `
      <div class="card">
        <div class="section-head"><h3>Notifications Inbox</h3></div>
        ${state.broadcasts.slice(0, 5).map((b) => `<div style="border-bottom:1px solid var(--border);padding-bottom:6px;"><strong class="small">${esc(b.title)}</strong><div class="tiny muted">${esc(b.body)}</div></div>`).join("")}
      </div>` : ""}

    <div class="card">
      <div class="section-head"><h3>iPhone Safari App Mode</h3><span class="pill blue">PWA</span></div>
      <span class="small muted">Add SG Football to your iPhone Home Screen for full-screen standalone launch.</span>
      <button type="button" class="btn-outline full-width" data-action="open-install">Show Add to Home Screen Steps</button>
    </div>
  `;
}

// ---------- Match Center Modal (7 Tabs) ----------
export async function openMatchCenter(matchId, tab = "OVERVIEW") {
  const m = state.matches.find((x) => x.id === matchId);
  if (!m) return;
  let events = [];
  if (state.fb && m.tournamentId && m.matchId) {
    try {
      const snap = await state.fb.fsMod.getDocs(state.fb.fsMod.collection(state.fb.db, "tournaments", m.tournamentId, "matches", m.matchId, "events"));
      events = snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => Number(a.minute || 0) - Number(b.minute || 0));
    } catch { /* ignore */ }
  }
  const standings = computeStandings(m.tournamentId);
  const modal = document.getElementById("match-modal");
  const content = document.getElementById("match-modal-content");
  const tabs = ["OVERVIEW", "LINEUPS", "STATS", "COMMENTARY", "H2H", "STANDINGS", "RATINGS"];

  const renderTab = (t) => {
    if (t === "OVERVIEW") {
      const goals = events.filter((e) => String(e.eventType || "").includes("GOAL"));
      return `
        <div class="card"><strong>Match Info</strong>
          <div class="small muted">Date: ${esc(m.kickoffDate || "TBD")} · Time: ${esc(m.kickoffTime || "TBD")}</div>
          <div class="small muted">Venue: ${esc(m.venue || "TBD")} · Referee: ${esc(m.referee || "TBD")}</div>
          <div class="small muted">Round: ${esc(m.roundName || "—")} · Phase: ${esc(m.matchPhase || m.status || "—")}</div>
        </div>
        <div class="card"><strong>Key Events (${goals.length})</strong>
          ${goals.length ? goals.map((g) => `<div class="row-between small"><span>⚽ <b>${esc(g.playerName || "Goal")}</b> (${esc(g.teamName || "")})</span><span class="pill blue">${esc(g.minute)}'</span></div>`).join("") : `<span class="small muted">No goal events logged yet.</span>`}
        </div>`;
    }
    if (t === "LINEUPS") {
      const homeP = state.players.filter((p) => p.teamId === m.homeTeamId || p.currentTeamId === m.homeTeamId).slice(0, 11);
      const awayP = state.players.filter((p) => p.teamId === m.awayTeamId || p.currentTeamId === m.awayTeamId).slice(0, 11);
      const chunkRow = (arr, away = false) => arr.length ? `<div class="pitch-row">${arr.map((p) => `<div class="pitch-player"><span class="pitch-jersey ${away ? "away" : ""}">${esc(p.shirtNumber || "")}</span><span>${esc(String(p.fullName || "").split(" ").pop())}</span></div>`).join("")}</div>` : "";
      return (homeP.length || awayP.length) ? `
        <div class="pitch">
          ${chunkRow(homeP.slice(0, 4))}${chunkRow(homeP.slice(4, 8))}${chunkRow(homeP.slice(8, 11))}
          <hr style="width:100%;border-color:rgba(255,255,255,0.28);margin:4px 0;" />
          ${chunkRow(awayP.slice(0, 3), true)}${chunkRow(awayP.slice(3, 7), true)}${chunkRow(awayP.slice(7, 11), true)}
        </div>` : `<div class="empty-state">No registered lineups linked yet.</div>`;
    }
    if (t === "STATS") {
      const hasPoss = Number(m.homePossession || 0) > 0 || Number(m.awayPossession || 0) > 0;
      return `<div class="card"><strong>Match Statistics</strong>
        ${hasPoss ? `<div class="stat-bar-row"><div class="stat-bar-labels"><b>${m.homePossession}%</b><span>Possession</span><b>${m.awayPossession}%</b></div><div class="stat-bar-track"><div class="stat-bar-home" style="width:${m.homePossession}%"></div><div class="stat-bar-away" style="width:${m.awayPossession}%"></div></div></div>`
          : `<span class="small muted">Possession: N/A · Shots: N/A · Corners: N/A · xG: N/A (only shown when real operator data is available).</span>`}
      </div>`;
    }
    if (t === "COMMENTARY") {
      return events.length ? events.slice().reverse().map((e) => `
        <div class="card"><div class="row-between"><span class="pill blue">${esc(e.minute)}'</span><span class="tiny muted">${esc(e.eventType)}</span></div><strong class="small">${esc(e.playerName || e.teamName || "Event")}</strong><span class="tiny muted">${esc(e.description || "")}</span></div>
      `).join("") : `<div class="empty-state">Live commentary updates will appear here.</div>`;
    }
    if (t === "H2H") {
      const h2h = state.matches.filter((x) => (x.homeTeamName === m.homeTeamName && x.awayTeamName === m.awayTeamName) || (x.homeTeamName === m.awayTeamName && x.awayTeamName === m.homeTeamName));
      return h2h.length ? h2h.map(renderMatchCard).join("") : `<div class="empty-state">No previous H2H meetings recorded yet.</div>`;
    }
    if (t === "STANDINGS") {
      return standings.length ? `<div class="card table-wrap"><table class="sg-table"><thead><tr><th>#</th><th class="left">Team</th><th>P</th><th>W</th><th>D</th><th>L</th><th>PTS</th></tr></thead><tbody>${standings.map((r, i) => `<tr><td>${i + 1}</td><td class="left"><b>${esc(r.name)}</b></td><td>${r.p}</td><td>${r.w}</td><td>${r.d}</td><td>${r.l}</td><td style="color:var(--primary);font-weight:900;">${r.pts}</td></tr>`).join("")}</tbody></table></div>` : `<div class="empty-state">No standings yet.</div>`;
    }
    return `<div class="card"><strong>Player Ratings</strong><span class="small muted">Ratings appear once match operators submit verified ratings.</span></div>`;
  };

  content.innerHTML = `
    <div class="modal-header">
      <h2 class="truncate">${esc(m.tournamentName || "Match Center")}</h2>
      <button type="button" class="icon-btn" id="btn-close-mc">&times;</button>
    </div>
    <div class="card ${String(m.status).toUpperCase() === "LIVE" ? "live-glow" : "blue-glow"}">
      <div class="match-meta"><span>${esc(m.venue || "Stadium TBD")}</span><span class="pill ${String(m.status).toUpperCase() === "LIVE" ? "live" : "blue"}">${esc(m.status || "SCHEDULED")}</span></div>
      <div class="match-teams">
        <div class="team-col">${avatarHtml(m.homeTeamLogo, m.homeShort || m.homeTeamName)}<strong>${esc(m.homeTeamName)}</strong></div>
        <div class="score-box"><div class="score-num">${esc(m.homeScore ?? 0)} - ${esc(m.awayScore ?? 0)}</div><div class="score-sub">${esc(m.minute ?? 0)}'</div></div>
        <div class="team-col">${avatarHtml(m.awayTeamLogo, m.awayShort || m.awayTeamName)}<strong>${esc(m.awayTeamName)}</strong></div>
      </div>
    </div>
    <div class="chip-row">${tabs.map((t) => `<button type="button" class="chip ${tab === t ? "active" : ""}" data-mc-tab="${t}">${t}</button>`).join("")}</div>
    <div style="flex:1;overflow-y:auto;display:flex;flex-direction:column;gap:10px;">${renderTab(tab)}</div>
  `;
  modal.classList.remove("hidden");
  content.querySelector("#btn-close-mc").onclick = () => modal.classList.add("hidden");
  content.querySelectorAll("[data-mc-tab]").forEach((btn) => btn.onclick = () => openMatchCenter(matchId, btn.dataset.mcTab));
}

export function openPredictionEditor(matchId) {
  if (!state.user) { openAuthModal(); return; }
  const m = state.matches.find((x) => x.id === matchId);
  if (!m) return;
  const existing = state.predictions.find((p) => p.matchId === matchId && p.userId === state.user.uid);
  openActionModal(`Predict: ${m.homeTeamName} vs ${m.awayTeamName}`, `
    <div class="grid-2">
      <div class="col"><label class="label">${esc(m.homeShort || m.homeTeamName)}</label><input type="number" min="0" max="30" class="input" id="pred-h" value="${esc(existing?.predictedHomeScore ?? 1)}" /></div>
      <div class="col"><label class="label">${esc(m.awayShort || m.awayTeamName)}</label><input type="number" min="0" max="30" class="input" id="pred-a" value="${esc(existing?.predictedAwayScore ?? 0)}" /></div>
    </div>
    <button type="button" class="btn-primary full-width" id="btn-save-pred">Save Prediction</button>
  `, (el) => {
    el.querySelector("#btn-save-pred").onclick = async () => {
      const hs = Math.max(0, Math.min(30, parseInt(el.querySelector("#pred-h").value || "0", 10)));
      const as = Math.max(0, Math.min(30, parseInt(el.querySelector("#pred-a").value || "0", 10)));
      const outcome = hs > as ? "HOME_WIN" : hs < as ? "AWAY_WIN" : "DRAW";
      const pid = existing?.id || `${state.user.uid}_${matchId.replace(/[^a-zA-Z0-9_-]/g, "_")}`;
      const { db, fsMod } = state.fb;
      try {
        await fsMod.setDoc(fsMod.doc(db, "predictions", pid), {
          userId: state.user.uid,
          username: String(state.user.displayName || state.user.email || "SG Fan").slice(0, 80),
          matchId,
          homeTeamName: m.homeTeamName || "",
          awayTeamName: m.awayTeamName || "",
          predictedHomeScore: hs,
          predictedAwayScore: as,
          outcome,
          locked: false,
          pointsAwarded: 0,
          calculationStatus: "PENDING",
          calculationVersion: 1,
          submittedAt: existing?.submittedAt || fsMod.serverTimestamp(),
          updatedAt: fsMod.serverTimestamp()
        });
        toast("Prediction saved!");
        closeActionModal();
        await loadAllCloudData();
        state.renderFn();
      } catch (err) { toast(err.message || "Prediction failed."); }
    };
  });
}

export function openCreateTournamentModal() {
  if (!state.user) { openAuthModal(); return; }
  openActionModal("Create Tournament", `
    <label class="label">Tournament Name *</label>
    <input class="input" id="ct-name" placeholder="SG Champions Cup" />
    <div class="grid-2">
      <div class="col"><label class="label">Short Code</label><input class="input" id="ct-code" maxlength="10" placeholder="SGCC" /></div>
      <div class="col"><label class="label">Season</label><input class="input" id="ct-season" value="2026" /></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Format</label><select class="input" id="ct-format"><option value="LEAGUE">League</option><option value="CHAMPIONS_LEAGUE">Champions League</option><option value="WORLD_CUP">World Cup</option><option value="KNOCKOUT">Knockout</option><option value="SWISS">Swiss</option></select></div>
      <div class="col"><label class="label">Max Teams</label><input type="number" class="input" id="ct-max" value="16" min="2" max="64" /></div>
    </div>
    <div class="col"><label class="label">Country</label><input class="input" id="ct-country" placeholder="Spain / The Gambia" /></div>
    <button type="button" class="btn-primary full-width" id="btn-ct-save">Launch Tournament</button>
  `, (el) => {
    el.querySelector("#btn-ct-save").onclick = async () => {
      const name = el.querySelector("#ct-name").value.trim();
      if (name.length < 2) return toast("Enter a tournament name.");
      const { db, fsMod } = state.fb;
      const tid = newId("tourn");
      try {
        await fsMod.setDoc(fsMod.doc(db, "tournaments", tid), {
          ownerId: state.user.uid,
          memberUids: [state.user.uid],
          name,
          shortCode: el.querySelector("#ct-code").value.trim().toUpperCase().slice(0, 16) || name.slice(0, 6).toUpperCase(),
          country: el.querySelector("#ct-country").value.trim().slice(0, 60),
          season: el.querySelector("#ct-season").value.trim().slice(0, 24) || "2026",
          format: el.querySelector("#ct-format").value,
          status: "ACTIVE",
          visibility: "PUBLIC",
          registrationMode: "MANUAL",
          maxTeams: Math.max(2, Math.min(64, parseInt(el.querySelector("#ct-max").value || "16", 10))),
          groupCount: 1, winPoints: 3, drawPoints: 1, lossPoints: 0, matchDurationMinutes: 90,
          createdAt: fsMod.serverTimestamp(), updatedAt: fsMod.serverTimestamp()
        });
        toast("Tournament created!");
        closeActionModal();
        await loadAllCloudData();
        state.renderFn();
      } catch (err) { toast(err.message || "Failed to create tournament."); }
    };
  });
}

export function openAuthModal() {
  const modal = document.getElementById("auth-modal");
  const content = document.getElementById("auth-modal-content");
  content.innerHTML = `
    <div class="modal-header"><h2>Sign In to SG Football</h2><button type="button" class="icon-btn" id="btn-close-auth">&times;</button></div>
    <p class="small muted" style="margin:0;">Use your same SG Football account to sync across Android APK &amp; iPhone Safari (and unlock Super Admin if authorized).</p>
    <button type="button" class="btn-primary full-width" id="btn-google-signin">Continue with Google</button>
    <div class="tiny muted" style="text-align:center;">OR EMAIL &amp; PASSWORD</div>
    <input type="email" class="input" id="auth-email" placeholder="Email address" autocomplete="email" />
    <input type="password" class="input" id="auth-pass" placeholder="Password (6+ chars)" autocomplete="current-password" />
    <div class="row">
      <button type="button" class="btn-outline flex-1" id="btn-email-signin">Sign In</button>
      <button type="button" class="btn-outline flex-1" id="btn-email-signup">Create Account</button>
    </div>
  `;
  modal.classList.remove("hidden");
  content.querySelector("#btn-close-auth").onclick = () => modal.classList.add("hidden");
  content.querySelector("#btn-google-signin").onclick = async () => {
    if (!state.fb) return;
    const { auth, authMod } = state.fb;
    const provider = new authMod.GoogleAuthProvider();
    try { await authMod.signInWithPopup(auth, provider); modal.classList.add("hidden"); }
    catch { await authMod.signInWithRedirect(auth, provider); }
  };
  content.querySelector("#btn-email-signin").onclick = async () => {
    const email = content.querySelector("#auth-email").value.trim().toLowerCase();
    const pass = content.querySelector("#auth-pass").value;
    if (!email || !pass) return toast("Enter email & password.");
    try {
      const cred = await state.fb.authMod.signInWithEmailAndPassword(state.fb.auth, email, pass);
      modal.classList.add("hidden");
      if (cred?.user && !cred.user.emailVerified && typeof state.fb.authMod.sendEmailVerification === "function") {
        toast("Please verify your email address (check your inbox & Spam folder).");
      }
    }
    catch (err) {
      const code = String(err?.code || "");
      if (code === "auth/invalid-credential" || code === "auth/invalid-login-credentials" || code === "auth/wrong-password") {
        toast("Incorrect email or password. If you signed up with Google, use Google Sign-In instead.");
      } else {
        toast(err.message || "Sign-in failed.");
      }
    }
  };
  content.querySelector("#btn-email-signup").onclick = async () => {
    const email = content.querySelector("#auth-email").value.trim().toLowerCase();
    const pass = content.querySelector("#auth-pass").value;
    if (!email || pass.length < 6) return toast("Enter valid email & 6+ char password.");
    try {
      const cred = await state.fb.authMod.createUserWithEmailAndPassword(state.fb.auth, email, pass);
      if (cred?.user && typeof state.fb.authMod.sendEmailVerification === "function") {
        try {
          state.fb.auth.useDeviceLanguage?.();
          await state.fb.authMod.sendEmailVerification(cred.user);
          toast(`Account created! Verification link sent to ${email}. Check inbox & Spam folder.`);
        } catch (vErr) {
          toast(`Account created, but verification email failed: ${vErr?.message || "try again later."}`);
        }
      } else {
        toast("Account created!");
      }
      modal.classList.add("hidden");
    }
    catch (err) { toast(err.message || "Registration failed."); }
  };
}

export function bindPublicEvents(openAdminFn) {
  document.querySelectorAll("[data-nav]").forEach((el) => el.onclick = () => { state.selectedTournamentId = null; state.tab = el.dataset.nav; state.renderFn(); });
  document.querySelectorAll("[data-match-filter]").forEach((el) => el.onclick = () => { state.matchFilter = el.dataset.matchFilter; state.renderFn(); });
  document.querySelectorAll("[data-comp-filter]").forEach((el) => el.onclick = () => { state.compFilter = el.dataset.compFilter; state.renderFn(); });
  document.querySelectorAll("[data-open-match]").forEach((el) => el.onclick = () => openMatchCenter(el.dataset.openMatch));
  document.querySelectorAll("[data-open-tournament]").forEach((el) => el.onclick = () => { state.tab = "tournaments"; state.selectedTournamentId = el.dataset.openTournament; state.renderFn(); });
  document.querySelectorAll("[data-close-tournament]").forEach((el) => el.onclick = () => { state.selectedTournamentId = null; state.renderFn(); });
  document.querySelectorAll("[data-gen-fixtures]").forEach((el) => el.onclick = async () => {
    const t = state.tournaments.find((x) => x.id === el.dataset.genFixtures);
    if (!t) return;
    try {
      const count = await generateFixturesForTournament(t, state.teams.slice(0, 8), t.format === "KNOCKOUT" ? "KNOCKOUT" : "LEAGUE");
      toast(`Generated ${count} fixtures!`);
      state.renderFn();
    } catch (err) { toast(err.message || "Fixture error."); }
  });
  document.querySelectorAll("[data-predict-match]").forEach((el) => el.onclick = () => openPredictionEditor(el.dataset.predictMatch));
  document.querySelectorAll("[data-edit-step]").forEach((el) => el.onclick = () => openOnboarding(Number(el.dataset.editStep || 0), true));
  document.querySelectorAll("[data-action='create-tournament']").forEach((el) => el.onclick = openCreateTournamentModal);
  document.querySelectorAll("[data-action='open-auth']").forEach((el) => el.onclick = openAuthModal);
  document.querySelectorAll("[data-action='open-admin']").forEach((el) => el.onclick = openAdminFn);
  document.querySelectorAll("[data-action='open-install']").forEach((el) => el.onclick = () => document.getElementById("install-modal").classList.remove("hidden"));
  document.querySelectorAll("[data-action='sign-out']").forEach((el) => el.onclick = async () => { if (state.fb) await state.fb.authMod.signOut(state.fb.auth); toast("Signed out."); });
  document.querySelectorAll("[data-action='reset-prefs']").forEach((el) => el.onclick = () => confirmDialog("Reset Preferences?", "Clears your favourite countries, teams & players and re-opens onboarding.", "Reset", async () => {
    await saveUserPreferences({ countryIds: [], teamIds: [], playerIds: [], completed: false, skipped: false, step: 0 });
    openOnboarding(0, false);
    state.renderFn();
  }));
  document.querySelectorAll("[data-click-ad]").forEach((el) => el.onclick = async () => {
    const ad = state.ads.find((a) => a.id === el.dataset.clickAd);
    if (!ad) return;
    if (state.fb && state.user) {
      state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "platformAds", ad.id), { clicks: (ad.clicks || 0) + 1, updatedAt: state.fb.fsMod.serverTimestamp() }).catch(() => {});
    }
    if (safeHttps(ad.targetUrl)) window.open(ad.targetUrl, "_blank", "noopener");
  });
  const searchEl = document.getElementById("global-search-input");
  if (searchEl) searchEl.oninput = (e) => {
    state.searchQuery = e.target.value;
    const pos = e.target.selectionStart;
    state.renderFn();
    const next = document.getElementById("global-search-input");
    if (next) { next.focus(); next.setSelectionRange(pos, pos); }
  };
}
