// SG Football iPhone Web App — Complete Super Admin Control Center (/admin)
import {
  state, esc, safeId, newId, initials, countryFlag, safeHttps, avatarHtml, toast,
  openActionModal, closeActionModal, confirmDialog,
  loadAdminDatasets, loadAllCloudData, loadMatchesForTournaments,
  writeAudit, uploadImageToStorage, computeStandings, generateFixturesForTournament
} from "./core.js";
import { openCreateTournamentModal } from "./views-public.js";
import { buildTournamentWatchUrl, shareLiveUrl, openLivePreviewMode } from "./live-preview.js";
import {
  renderAdminTeamOwnershipSection,
  renderAdminRegistrationRequestsSection,
  renderAdminSecurityCodesSection
} from "./org-team-mgmt.js";

const ADMIN_HUBS = [
  { id: "command", label: "⚡ Command", items: [
    { id: "dashboard", label: "📊 Overview" },
    { id: "live_preview", label: "📡 Live Watch URLs" },
    { id: "live_control", label: "🔴 Live Score Console" }
  ]},
  { id: "tournaments", label: "🏆 Tournaments", items: [
    { id: "tournaments", label: "🏆 Cups" },
    { id: "fixtures", label: "⚡ Fixtures" },
    { id: "matches", label: "📅 Schedule" },
    { id: "standings", label: "📈 Standings" },
    { id: "competitions", label: "🌐 Competitions" },
    { id: "referees", label: "🧑‍⚖️ Referees" }
  ]},
  { id: "database", label: "🗄 Database", items: [
    { id: "db_overview", label: "🗄 Hub" },
    { id: "db_countries", label: "🌍 Countries" },
    { id: "db_teams", label: "🛡 Teams" },
    { id: "db_players", label: "🏃 Players" }
  ]},
  { id: "content", label: "📰 Content", items: [
    { id: "news", label: "📰 News" },
    { id: "media", label: "🖼 Media" },
    { id: "predictions", label: "🎯 Predictions" }
  ]},
  { id: "growth", label: "📢 Growth", items: [
    { id: "ads", label: "📢 Ads" },
    { id: "notifications", label: "🔔 Broadcasts" },
    { id: "reports", label: "🚩 Reports" },
    { id: "team_ownership", label: "🛡 Team Ownership" },
    { id: "registration_requests", label: "📨 Reg. Requests" },
    { id: "security_codes", label: "🔐 Security Codes" }
  ]},
  { id: "system", label: "⚙️ System", items: [
    { id: "users_roles", label: "👥 Users & Roles" },
    { id: "ai_studio", label: "🤖 AI Studio" },
    { id: "audit_logs", label: "🧾 Audit Logs" },
    { id: "settings", label: "⚙️ Settings" }
  ]}
];

const ADMIN_SECTIONS = ADMIN_HUBS.flatMap((h) => h.items);
function findHubForSection(secId) {
  return ADMIN_HUBS.find((h) => h.items.some((i) => i.id === secId)) || ADMIN_HUBS[0];
}

const TEAM_TYPES = ["CLUB", "NATIONAL_TEAM"];
const TEAM_CATEGORIES = ["SENIOR", "YOUTH", "WOMENS", "ACADEMY", "FUTSAL", "VETERANS", "AMATEUR", "CLUB", "NATIONAL_TEAM"];
const PLAYER_POSITIONS = ["GK", "CB", "RB", "LB", "RWB", "LWB", "DEF", "CDM", "CM", "CAM", "RM", "LM", "MID", "RW", "LW", "ST", "CF", "SS", "FWD"];
const PLAYER_STATUSES = ["ACTIVE", "INACTIVE", "PENDING", "INJURED", "SUSPENDED", "LOANED", "FREE_AGENT", "RETIRED"];
const ADMIN_ROLES = ["SUPER_ADMIN", "PLATFORM_ADMIN", "TOURNAMENT_OWNER", "TOURNAMENT_ADMIN", "COMPETITION_MANAGER", "MATCH_OPERATOR", "REFEREE", "STATISTICIAN", "TEAM_MANAGER", "MEDIA_MANAGER"];
const MATCH_STATUSES = ["SCHEDULED", "LIVE", "FINISHED", "POSTPONED", "CANCELLED", "ABANDONED"];
const MATCH_PHASES = ["NOT_STARTED", "FIRST_HALF", "HALF_TIME", "SECOND_HALF", "EXTRA_TIME_1", "EXTRA_TIME_HT", "EXTRA_TIME_2", "PENALTY_SHOOTOUT", "FULL_TIME", "POSTPONED", "ABANDONED", "CANCELLED"];
const EVENT_TYPES = ["GOAL", "PENALTY_GOAL", "OWN_GOAL", "FREE_KICK_GOAL", "HEADER_GOAL", "YELLOW_CARD", "SECOND_YELLOW", "RED_CARD", "SUBSTITUTION", "INJURY", "VAR_DECISION", "CORNER", "OFFSIDE", "KICKOFF", "HALF_TIME", "FULL_TIME"];
const AD_TYPES = ["BANNER", "ADAPTIVE_BANNER", "LARGE_BANNER", "MEDIUM_RECTANGLE", "NATIVE", "COLLAPSIBLE_BANNER", "INTERSTITIAL", "REWARDED_VIDEO", "APP_OPEN"];
const AD_SIZES = ["STANDARD_320x50", "LARGE_320x100", "MEDIUM_RECT_300x250", "FULL_BANNER_468x60", "LEADERBOARD_728x90", "ADAPTIVE_FULL", "NATIVE_CARD", "FULLSCREEN", "CUSTOM"];
const AD_PLACEMENTS = ["ALL", "HOME", "MATCHES", "TOURNAMENTS", "NEWS", "LIVE_TV"];
const AI_TYPES = ["DESIGN", "FOOTBALL", "TOURNAMENT", "MATCH", "PLATFORM", "SPECIAL_MATCH_THEME"];

let localFilter = { teamType: "ALL", playerPos: "ALL", matchTourn: "ALL", fixtureMode: "LEAGUE" };

export async function openAdminPanel(section = null) {
  if (!state.adminAccess.authorized) {
    toast("Admin access required.");
    return;
  }
  if (section) state.adminSection = section;
  const modal = document.getElementById("admin-modal");
  modal.classList.remove("hidden");
  renderAdminPanel(true);
  await loadAdminDatasets();
  renderAdminPanel(false);
}

export function closeAdminPanel() {
  document.getElementById("admin-modal").classList.add("hidden");
}

function getAdminCountries() {
  return state.adminCountries.length ? state.adminCountries : state.countries;
}

function optUploadField(fileInputId, urlInputId, label, currentUrl = "") {
  return `
    <div class="col" style="gap:4px;">
      <label class="label">${esc(label)} (HTTPS URL or Upload)</label>
      <input class="input" id="${esc(urlInputId)}" placeholder="https://…" value="${esc(currentUrl)}" />
      <input type="file" accept="image/*" class="input" id="${esc(fileInputId)}" style="padding:8px;min-height:42px;font-size:12px;" />
    </div>
  `;
}

async function resolveImageUrl(el, fileInputId, urlInputId, folder, entityId) {
  const fileEl = el.querySelector(`#${fileInputId}`);
  const urlVal = String(el.querySelector(`#${urlInputId}`)?.value || "").trim();
  const file = fileEl?.files?.[0];
  if (file) {
    toast("Uploading image…");
    return await uploadImageToStorage(folder, entityId, file);
  }
  return safeHttps(urlVal);
}

function formatTs(ts) {
  if (!ts) return "—";
  try {
    const d = typeof ts.toDate === "function" ? ts.toDate() : new Date(ts);
    return isNaN(d.getTime()) ? "—" : d.toLocaleString(undefined, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });
  } catch { return "—"; }
}

function sectionGo(id) {
  state.adminSection = id;
  state.adminSearch = "";
  renderAdminPanel(false);
}

export function renderAdminPanel(loading = false) {
  if (!state.adminAccess.authorized) { closeAdminPanel(); return; }
  const host = document.getElementById("admin-modal-content");
  if (!host) return;

  const bodyHtml = loading
    ? `<div class="empty-state"><strong>Loading Control Center…</strong><span class="small">Syncing live Firestore collections &amp; security roles.</span></div>`
    : renderSectionBody(state.adminSection);

  const activeHub = findHubForSection(state.adminSection);

  host.innerHTML = `
    <div class="modal-header" style="padding-bottom:6px;border-bottom:1px solid var(--border);position:sticky;top:0;background:var(--bg-main);z-index:5;">
      <div class="col" style="gap:2px;min-width:0;">
        <div class="row" style="gap:6px;">
          <h2 class="truncate" style="font-size:16px;">🛡 SG Control Center</h2>
          <span class="pill green">${esc(state.adminAccess.isSuperAdmin ? "V1.0 FINAL" : (state.adminAccess.role || "ADMIN"))}</span>
        </div>
        <span class="tiny muted truncate">${esc(state.user?.email || "")}</span>
      </div>
      <div class="row" style="gap:6px;">
        <button type="button" class="icon-btn" id="btn-admin-refresh" aria-label="Refresh">↻</button>
        <button type="button" class="icon-btn" id="btn-admin-close" aria-label="Close">&times;</button>
      </div>
    </div>
    <div class="chip-row" style="padding-top:6px;flex-shrink:0;">
      ${ADMIN_HUBS.map((h) => `<button type="button" class="chip ${activeHub.id === h.id ? "active" : ""}" data-admin-sec="${h.items[0].id}" style="font-weight:800;">${h.label}</button>`).join("")}
    </div>
    ${activeHub.items.length > 1 ? `
      <div class="chip-row" style="padding-top:2px;padding-bottom:4px;border-bottom:1px solid rgba(255,255,255,0.06);flex-shrink:0;">
        ${activeHub.items.map((s) => `<button type="button" class="chip ${state.adminSection === s.id ? "active" : ""}" data-admin-sec="${s.id}" style="font-size:11px;min-height:36px;">${s.label}</button>`).join("")}
      </div>` : ""}
    <div style="flex:1;overflow-y:auto;display:flex;flex-direction:column;gap:12px;padding-bottom:16px;">
      ${bodyHtml}
    </div>
  `;

  host.querySelector("#btn-admin-close").onclick = closeAdminPanel;
  host.querySelector("#btn-admin-refresh").onclick = async () => {
    renderAdminPanel(true);
    await loadAllCloudData();
    await loadAdminDatasets();
    renderAdminPanel(false);
    toast("Admin data refreshed.");
  };
  host.querySelectorAll("[data-admin-sec]").forEach((btn) => btn.onclick = () => sectionGo(btn.dataset.adminSec));
  if (!loading) bindAdminSectionEvents(host);
}

function renderSectionBody(sec) {
  switch (sec) {
    case "live_preview": return renderLivePreviewAdmin();
    case "live_control": return renderLiveControl();
    case "matches": return renderMatchesAdmin();
    case "db_overview": return renderDbOverview();
    case "db_countries": return renderDbCountries();
    case "db_teams": return renderDbTeams();
    case "db_players": return renderDbPlayers();
    case "tournaments": return renderTournamentsAdmin();
    case "fixtures": return renderFixturesAdmin();
    case "competitions": return renderCompetitionsAdmin();
    case "referees": return renderRefereesAdmin();
    case "standings": return renderStandingsAdmin();
    case "users_roles": return renderUsersRolesAdmin();
    case "predictions": return renderPredictionsAdmin();
    case "news": return renderNewsAdmin();
    case "media": return renderMediaAdmin();
    case "ads": return renderAdsAdmin();
    case "notifications": return renderNotificationsAdmin();
    case "reports": return renderReportsAdmin();
    case "team_ownership":
      setTimeout(() => { const el = document.getElementById("sgGovTeamOwn"); if (el) renderAdminTeamOwnershipSection(el); }, 0);
      return `<div id="sgGovTeamOwn"><div class="card muted">Loading team ownership…</div></div>`;
    case "registration_requests":
      setTimeout(() => { const el = document.getElementById("sgGovRegReqs"); if (el) renderAdminRegistrationRequestsSection(el); }, 0);
      return `<div id="sgGovRegReqs"><div class="card muted">Loading registration requests…</div></div>`;
    case "security_codes":
      setTimeout(() => { const el = document.getElementById("sgGovSecCodes"); if (el) renderAdminSecurityCodesSection(el); }, 0);
      return `<div id="sgGovSecCodes"><div class="card muted">Loading security codes…</div></div>`;
    case "ai_studio": return renderAiStudioAdmin();
    case "audit_logs": return renderAuditLogsAdmin();
    case "settings": return renderSettingsAdmin();
    default: return renderDashboard();
  }
}

// ---------- 1. DASHBOARD ----------
function renderDashboard() {
  const countries = getAdminCountries();
  const liveCount = state.matches.filter((m) => String(m.status).toUpperCase() === "LIVE").length;
  const openReports = state.reports.filter((r) => r.status === "OPEN").length;
  const activeAds = state.ads.filter((a) => a.status === "ACTIVE").length;

  const kpis = [
    ["Users", state.adminUsers.length, "users_roles", "var(--primary)"],
    ["Tournaments", state.tournaments.length, "tournaments", "var(--secondary)"],
    ["Teams", state.teams.length, "db_teams", "var(--success)"],
    ["Players", state.players.length, "db_players", "#a78bfa"],
    ["Matches", state.matches.length, "matches", "var(--primary)"],
    ["Live Now", liveCount, "live_control", "var(--live)"],
    ["Active Ads", activeAds, "ads", "#ff69b4"],
    ["Open Reports", openReports, "reports", "var(--warning)"]
  ];

  const chartVals = [
    ["Countries", countries.length],
    ["Teams", state.teams.length],
    ["Players", state.players.length],
    ["Cups", state.tournaments.length],
    ["Matches", state.matches.length],
    ["News", state.news.length]
  ];
  const maxVal = Math.max(1, ...chartVals.map((x) => x[1]));

  const liveUrlCount = state.tournaments.filter((t) => t.visibility === "PUBLIC" && t.livePreviewEnabled !== false).length;
  const featuredT = state.tournaments.find((t) => t.id === state.adminTournamentId) || state.tournaments[0];
  const watchUrl = featuredT ? buildTournamentWatchUrl(featuredT) : "";

  return `
    ${featuredT ? `
      <div class="card" style="background:linear-gradient(135deg,#0A1D3B,#071226);border-color:rgba(0,168,255,0.6);gap:8px;">
        <div class="row-between">
          <div class="col" style="gap:2px;min-width:0;">
            <span class="tiny" style="color:var(--secondary);font-weight:800;">📡 PUBLIC LIVE PREVIEW URL</span>
            <strong class="truncate" style="color:#fff;font-size:15px;">${esc(featuredT.name)}</strong>
          </div>
          <span class="pill ${featuredT.livePreviewEnabled !== false && featuredT.visibility === "PUBLIC" ? "green" : "warning"}">${featuredT.livePreviewEnabled !== false && featuredT.visibility === "PUBLIC" ? "LIVE" : "PAUSED"}</span>
        </div>
        <div class="tiny muted truncate" style="font-family:monospace;">${esc(watchUrl)}</div>
        <div class="row" style="gap:6px;">
          <button type="button" class="btn-small-primary flex-1" id="btn-dash-lp-watch">Watch Live</button>
          <button type="button" class="btn-small-outline flex-1" id="btn-dash-lp-share">Share URL</button>
          <button type="button" class="btn-small-outline flex-1" data-admin-jump="live_preview">Configure</button>
        </div>
      </div>` : ""}
    <div class="kpi-grid">
      ${kpis.map(([label, val, target, color]) => `
        <div class="kpi-card" data-admin-jump="${target}">
          <span class="kpi-value" style="color:${color};">${val}</span>
          <span class="kpi-label">${label}</span>
        </div>`).join("")}
    </div>
    <div class="card">
      <div class="section-head"><h3>Quick Control Actions</h3><span class="pill green">V1.0 FINAL</span></div>
      <div class="grid-2">
        <button type="button" class="btn-small-primary" data-admin-jump="live_control">🔴 Live Score</button>
        <button type="button" class="btn-small-outline" data-admin-jump="live_preview">📡 Watch URLs (${liveUrlCount})</button>
        <button type="button" class="btn-small-outline" data-admin-jump="matches">📅 Schedule Match</button>
        <button type="button" class="btn-small-outline" data-admin-jump="tournaments">🏆 Tournaments</button>
        <button type="button" class="btn-small-outline" data-admin-jump="db_teams">🛡 Teams &amp; Players</button>
        <button type="button" class="btn-small-outline" data-admin-jump="notifications">🔔 Broadcast Alert</button>
      </div>
    </div>
    <div class="card blue-glow">
      <div class="section-head"><h3>Platform Totals</h3><span class="pill blue">LIVE CLOUD</span></div>
      <div class="bar-chart">
        ${chartVals.map(([l, v]) => `
          <div class="bar-col">
            <span class="tiny" style="font-weight:800;">${v}</span>
            <div class="bar-fill" style="height:${Math.max(8, Math.round((v / maxVal) * 86))}px;"></div>
            <span class="tiny muted">${l}</span>
          </div>`).join("")}
      </div>
    </div>
    <div class="card">
      <div class="section-head"><h3>Version 1.0 Launch Readiness</h3></div>
      <div class="col" style="gap:6px;font-size:12px;">
        <div class="row-between"><span>Public tournament active</span><strong style="color:${state.tournaments.length ? "var(--success)" : "var(--warning)"};">${state.tournaments.length ? "Ready ✓" : "Add cup"}</strong></div>
        <div class="row-between"><span>Live Watch URL enabled</span><strong style="color:${liveUrlCount ? "var(--success)" : "var(--warning)"};">${liveUrlCount ? `${liveUrlCount} live ✓` : "Enable"}</strong></div>
        <div class="row-between"><span>Matches scheduled</span><strong style="color:${state.matches.length ? "var(--success)" : "var(--warning)"};">${state.matches.length ? `${state.matches.length} ready ✓` : "Schedule"}</strong></div>
        <div class="row-between"><span>Open moderation reports</span><strong style="color:${openReports === 0 ? "var(--success)" : "var(--warning)"};">${openReports === 0 ? "Clear ✓" : `${openReports} open`}</strong></div>
      </div>
    </div>
    <div class="card">
      <div class="section-head"><h3>Recent Audit Logs</h3><button type="button" class="link-btn" data-admin-jump="audit_logs">All</button></div>
      ${state.auditLogs.length ? state.auditLogs.slice().sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0)).slice(0, 6).map((l) => `
        <div style="border-bottom:1px solid var(--border);padding-bottom:6px;">
          <div class="row-between"><strong class="small">${esc(l.action)}</strong><span class="tiny muted">${formatTs(l.createdAt)}</span></div>
          <span class="tiny muted">${esc(l.entityType)} · ${esc(l.actorName || "Admin")} · ${esc(l.newValue || "")}</span>
        </div>`).join("") : `<span class="small muted">No audit records yet.</span>`}
    </div>
  `;
}

// ---------- 1B. LIVE PREVIEW BROADCAST URLs ----------
function renderLivePreviewAdmin() {
  if (!state.tournaments.length) {
    return `<div class="empty-state"><strong>No tournaments yet</strong><span class="small muted">Create a tournament first to publish a shareable live preview URL.</span></div>`;
  }
  const t = state.tournaments.find((x) => x.id === state.adminTournamentId) || state.tournaments[0];
  state.adminTournamentId = t.id;
  const watchUrl = buildTournamentWatchUrl(t);
  const enabled = t.livePreviewEnabled !== false;
  const liveCount = state.matches.filter((m) => m.tournamentId === t.id && String(m.status).toUpperCase() === "LIVE").length;

  return `
    <div class="col" style="gap:6px;">
      <label class="label">Select Tournament to Broadcast</label>
      <select class="input" id="lp-tourn-select">
        ${state.tournaments.map((x) => `<option value="${esc(x.id)}" ${x.id === t.id ? "selected" : ""}>[${x.livePreviewEnabled !== false && x.visibility === "PUBLIC" ? "LIVE URL" : "OFF"}] ${esc(x.name)}</option>`).join("")}
      </select>
    </div>
    <div class="card blue-glow" style="gap:10px;">
      <div class="row-between">
        <div>
          <strong style="font-size:15px;">${esc(t.name)}</strong>
          <div class="tiny muted">${enabled && t.visibility === "PUBLIC" ? `Public viewers can watch (${liveCount} live now)` : "Public link paused or private"}</div>
        </div>
        <label class="row" style="gap:6px;cursor:pointer;">
          <span class="tiny">${enabled ? "ON" : "OFF"}</span>
          <input type="checkbox" id="lp-enabled" ${enabled ? "checked" : ""} style="width:20px;height:20px;" />
        </label>
      </div>
      <div style="padding:10px;border-radius:10px;background:#0A1424;border:1px solid rgba(0,168,255,0.35);">
        <div class="tiny" style="color:var(--secondary);font-weight:800;">PUBLIC SHAREABLE WATCH URL</div>
        <div class="small" style="font-family:monospace;word-break:break-all;margin:4px 0 8px;">${esc(watchUrl)}</div>
        <div class="row" style="gap:6px;">
          <button type="button" class="btn-small-primary flex-1" id="btn-lp-adm-share">Share URL</button>
          <button type="button" class="btn-small-outline flex-1" id="btn-lp-adm-open">Open Preview</button>
        </div>
      </div>
      <div class="col" style="gap:4px;">
        <label class="label">Live Video Stream URL (Optional HTTPS YouTube / HLS)</label>
        <input class="input" id="lp-stream-url" placeholder="https://youtube.com/live/…" value="${esc(t.liveStreamUrl || "")}" />
      </div>
      <div class="col" style="gap:4px;">
        <label class="label">Broadcast Headline / Ticker Message</label>
        <input class="input" id="lp-message" maxlength="300" placeholder="e.g. Finals Live — Kickoff 16:00!" value="${esc(t.livePreviewMessage || "")}" />
      </div>
      <div class="col" style="gap:4px;">
        <label class="label">Custom Short Link Tag (Optional)</label>
        <input class="input" id="lp-slug" maxlength="40" placeholder="e.g. summer-cup-2026" value="${esc(t.shareSlug || "")}" />
      </div>
      <button type="button" class="btn-primary full-width" id="btn-lp-adm-save">Save Broadcast Settings</button>
    </div>
    <div class="card">
      <div class="section-head"><h3>All Tournament Live URLs</h3></div>
      ${state.tournaments.map((item) => {
        const u = buildTournamentWatchUrl(item);
        const live = item.visibility === "PUBLIC" && item.livePreviewEnabled !== false;
        return `
          <div style="padding:8px 0;border-bottom:1px solid rgba(255,255,255,0.06);display:flex;flex-direction:column;gap:6px;">
            <div class="row-between">
              <strong class="small truncate">${esc(item.name)}</strong>
              <span class="pill ${live ? "green" : "warning"}">${live ? "LIVE" : "OFF"}</span>
            </div>
            <span class="tiny muted truncate" style="font-family:monospace;">${esc(u)}</span>
            <div class="row" style="gap:6px;">
              <button type="button" class="btn-small-outline flex-1" data-lp-share-id="${esc(item.id)}">Share</button>
              <button type="button" class="btn-small-primary flex-1" data-lp-open-id="${esc(item.id)}">Watch</button>
            </div>
          </div>`;
      }).join("")}
    </div>
  `;
}

// ---------- 2. LIVE MATCH OPERATOR ----------
function renderLiveControl() {
  if (!state.matches.length) return `<div class="empty-state">No matches found. Schedule matches first under Matches or Fixtures.</div>`;
  const m = state.matches.find((x) => x.id === state.adminMatchId) || state.matches[0];
  state.adminMatchId = m.id;
  const st = String(m.status || "SCHEDULED").toUpperCase();

  return `
    <div class="col">
      <label class="label">Select Match to Operate</label>
      <select class="input" id="lc-match-select">
        ${state.matches.map((x) => `<option value="${esc(x.id)}" ${x.id === m.id ? "selected" : ""}>[${esc(x.status)}] ${esc(x.homeTeamName)} ${x.homeScore ?? 0}-${x.awayScore ?? 0} ${esc(x.awayTeamName)} (${esc(x.tournamentName)})</option>`).join("")}
      </select>
    </div>
    <div class="card ${st === "LIVE" ? "live-glow" : "blue-glow"}">
      <div class="match-meta"><span>${esc(m.tournamentName)} · ${esc(m.roundName || "")}</span><span class="pill ${st === "LIVE" ? "live" : "blue"}">${esc(st)} · ${esc(m.matchPhase || "NOT_STARTED")}</span></div>
      <div class="match-teams">
        <div class="team-col">
          ${avatarHtml(m.homeTeamLogo, m.homeShort || m.homeTeamName)}
          <strong class="truncate" style="max-width:110px;">${esc(m.homeTeamName)}</strong>
          <div class="row" style="gap:4px;">
            <button type="button" class="btn-small-outline" data-lc-score="h:-1">−</button>
            <button type="button" class="btn-small-primary" data-lc-score="h:1">+1 Goal</button>
          </div>
        </div>
        <div class="score-box">
          <div class="score-num" style="color:${st === "LIVE" ? "var(--live)" : "#fff"};">${esc(m.homeScore ?? 0)} - ${esc(m.awayScore ?? 0)}</div>
          <div class="row" style="justify-content:center;gap:4px;margin-top:4px;">
            <input type="number" id="lc-minute" class="input" style="width:66px;min-height:38px;text-align:center;padding:4px;" min="0" max="150" value="${esc(m.minute ?? 0)}" />
            <button type="button" class="btn-small-outline" id="btn-lc-minute">Set '</button>
          </div>
        </div>
        <div class="team-col">
          ${avatarHtml(m.awayTeamLogo, m.awayShort || m.awayTeamName)}
          <strong class="truncate" style="max-width:110px;">${esc(m.awayTeamName)}</strong>
          <div class="row" style="gap:4px;">
            <button type="button" class="btn-small-outline" data-lc-score="a:-1">−</button>
            <button type="button" class="btn-small-primary" data-lc-score="a:1">+1 Goal</button>
          </div>
        </div>
      </div>
      <div class="row wrap" style="justify-content:center;margin-top:6px;">
        <button type="button" class="btn-small-primary" data-lc-phase="LIVE:FIRST_HALF">Kickoff (LIVE)</button>
        <button type="button" class="btn-small-outline" data-lc-phase="LIVE:HALF_TIME">Half-Time</button>
        <button type="button" class="btn-small-outline" data-lc-phase="LIVE:SECOND_HALF">2nd Half</button>
        <button type="button" class="btn-small-outline" data-lc-phase="FINISHED:FULL_TIME">Full-Time</button>
        <button type="button" class="btn-small-danger" data-lc-phase="POSTPONED:POSTPONED">Postpone</button>
        <button type="button" class="btn-small-danger" data-lc-phase="CANCELLED:CANCELLED">Cancel</button>
      </div>
    </div>
    <div class="card">
      <div class="section-head"><h3>Record Live Event / Commentary</h3></div>
      <div class="grid-2">
        <div class="col"><label class="label">Event Type</label><select class="input" id="ev-type">${EVENT_TYPES.map((t) => `<option value="${t}">${t}</option>`).join("")}</select></div>
        <div class="col"><label class="label">Team Side</label><select class="input" id="ev-side"><option value="HOME">HOME (${esc(m.homeShort || "H")})</option><option value="AWAY">AWAY (${esc(m.awayShort || "A")})</option><option value="OFFICIAL">OFFICIAL</option></select></div>
      </div>
      <div class="grid-2">
        <div class="col"><label class="label">Player Name</label><input class="input" id="ev-player" placeholder="e.g. Lamine Yamal" /></div>
        <div class="col"><label class="label">Minute</label><input type="number" class="input" id="ev-min" min="0" max="150" value="${esc(m.minute ?? 0)}" /></div>
      </div>
      <div class="col"><label class="label">Commentary Note</label><input class="input" id="ev-desc" placeholder="Curled into the top corner!" /></div>
      <button type="button" class="btn-primary full-width" id="btn-ev-save">Publish Match Event</button>
    </div>
  `;
}

// ---------- 3. MATCHES MANAGEMENT ----------
function renderMatchesAdmin() {
  const q = state.adminSearch.trim().toLowerCase();
  const list = state.matches.filter((m) => {
    const mT = localFilter.matchTourn === "ALL" || m.tournamentId === localFilter.matchTourn;
    const mQ = !q || `${m.homeTeamName} ${m.awayTeamName} ${m.venue || ""} ${m.roundName || ""}`.toLowerCase().includes(q);
    return mT && mQ;
  });
  return `
    <div class="row-between">
      <h3 style="margin:0;font-size:14px;">All Matches (${list.length})</h3>
      <button type="button" class="btn-small-primary" id="btn-admin-new-match">+ Schedule Match</button>
    </div>
    <input class="input" id="admin-search-input" placeholder="Search match, team, venue…" value="${esc(state.adminSearch)}" />
    <select class="input" id="admin-match-tourn-filter">
      <option value="ALL">All Tournaments</option>
      ${state.tournaments.map((t) => `<option value="${esc(t.id)}" ${localFilter.matchTourn === t.id ? "selected" : ""}>${esc(t.name)}</option>`).join("")}
    </select>
    ${list.length ? list.map((m) => `
      <div class="card">
        <div class="match-meta"><span>${esc(m.tournamentName)} · ${esc(m.roundName || "—")}</span><span class="pill ${m.status === "LIVE" ? "live" : m.status === "FINISHED" ? "green" : m.status === "POSTPONED" || m.status === "CANCELLED" ? "warn" : "blue"}">${esc(m.status)}</span></div>
        <div class="row-between">
          <div class="col" style="gap:2px;">
            <strong class="small">${esc(m.homeTeamName)} ${m.homeScore ?? 0} - ${m.awayScore ?? 0} ${esc(m.awayTeamName)}</strong>
            <span class="tiny muted">${esc(m.kickoffDate || "TBD")} ${esc(m.kickoffTime || "")} · ${esc(m.venue || "Venue TBD")} · Ref: ${esc(m.referee || "TBD")}</span>
          </div>
        </div>
        <div class="row wrap">
          <button type="button" class="btn-small-primary" data-edit-match="${esc(m.id)}">Edit Details</button>
          <button type="button" class="btn-small-outline" data-operate-match="${esc(m.id)}">Operate</button>
          <button type="button" class="btn-small-outline" data-status-match="${esc(m.id)}:POSTPONED">Postpone</button>
          <button type="button" class="btn-small-danger" data-delete-match="${esc(m.id)}">Delete</button>
        </div>
      </div>`).join("") : `<div class="empty-state">No matches found.</div>`}
  `;
}

// ---------- 4. DATABASE OVERVIEW ----------
function renderDbOverview() {
  const cs = getAdminCountries();
  const activeC = cs.filter((c) => c.status === "ACTIVE").length;
  const activeT = state.teams.filter((t) => String(t.status || "ACTIVE") === "ACTIVE").length;
  const clubs = state.teams.filter((t) => t.teamType !== "NATIONAL_TEAM").length;
  const nats = state.teams.filter((t) => t.teamType === "NATIONAL_TEAM").length;
  const dbLogs = state.auditLogs.filter((l) => ["COUNTRY", "TEAM", "PLAYER", "TRANSFER"].includes(String(l.entityType || "").toUpperCase()));

  return `
    <div class="kpi-grid">
      <div class="kpi-card" data-admin-jump="db_countries"><span class="kpi-value" style="color:var(--primary);">${cs.length}</span><span class="kpi-label">Countries (${activeC} active)</span></div>
      <div class="kpi-card" data-admin-jump="db_teams"><span class="kpi-value" style="color:var(--success);">${state.teams.length}</span><span class="kpi-label">Teams (${clubs} Clubs · ${nats} NT)</span></div>
      <div class="kpi-card" data-admin-jump="db_players"><span class="kpi-value" style="color:#a78bfa;">${state.players.length}</span><span class="kpi-label">Players Registered</span></div>
      <div class="kpi-card" data-admin-jump="db_teams"><span class="kpi-value" style="color:var(--secondary);">${activeT}</span><span class="kpi-label">Active Teams</span></div>
    </div>
    <div class="card">
      <div class="section-head"><h3>Database Quick Actions</h3></div>
      <div class="grid-2">
        <button type="button" class="btn-small-primary" id="btn-ov-add-country">+ Add Country</button>
        <button type="button" class="btn-small-primary" id="btn-ov-add-team">+ Add Team</button>
        <button type="button" class="btn-small-primary" id="btn-ov-add-player">+ Add Player</button>
        <button type="button" class="btn-small-outline" data-admin-jump="db_countries">View Countries</button>
      </div>
    </div>
    <div class="card">
      <div class="section-head"><h3>Football DB Audit Activity</h3></div>
      ${dbLogs.length ? dbLogs.slice(0, 8).map((l) => `<div style="border-bottom:1px solid var(--border);padding-bottom:6px;"><div class="row-between"><strong class="small">${esc(l.action)}</strong><span class="tiny muted">${formatTs(l.createdAt)}</span></div><span class="tiny muted">${esc(l.entityType)} · ${esc(l.newValue || "")}</span></div>`).join("") : `<span class="small muted">No database changes logged yet.</span>`}
    </div>
  `;
}

// ---------- 5. COUNTRIES ----------
function renderDbCountries() {
  const q = state.adminSearch.trim().toLowerCase();
  const cs = getAdminCountries().filter((c) => !q || `${c.name} ${c.countryCode} ${c.fifaCode || ""}`.toLowerCase().includes(q));
  return `
    <div class="row-between">
      <h3 style="margin:0;font-size:14px;">Countries (${cs.length})</h3>
      <button type="button" class="btn-small-primary" id="btn-add-country">+ Add Country</button>
    </div>
    <input class="input" id="admin-search-input" placeholder="Search country name or code…" value="${esc(state.adminSearch)}" />
    ${cs.length ? cs.map((c) => {
      const refTeams = state.teams.filter((t) => t.countryId === c.id || (t.country || "").toLowerCase() === (c.name || "").toLowerCase()).length;
      return `<div class="card">
        <div class="row-between">
          <div class="row"><span style="font-size:26px;">${esc(countryFlag(c.countryCode, c.name))}</span><div class="col" style="gap:1px;"><strong>${esc(c.name)}</strong><span class="tiny muted">${esc(c.countryCode)} · FIFA ${esc(c.fifaCode || "—")} · ${refTeams} teams</span></div></div>
          <span class="pill ${c.status === "ACTIVE" ? "green" : "warn"}">${esc(c.status)}</span>
        </div>
        <div class="row">
          <button type="button" class="btn-small-outline flex-1" data-edit-country="${esc(c.id)}">Edit</button>
          <button type="button" class="btn-small-outline flex-1" data-toggle-country="${esc(c.id)}">${c.status === "ACTIVE" ? "Deactivate" : "Activate"}</button>
          <button type="button" class="btn-small-danger" data-del-country="${esc(c.id)}">Delete</button>
        </div>
      </div>`;
    }).join("") : `<div class="empty-state">No countries configured yet. Tap + Add Country to seed SG Football's onboarding list.</div>`}
  `;
}

// ---------- 6. TEAMS ----------
function renderDbTeams() {
  const q = state.adminSearch.trim().toLowerCase();
  const list = state.teams.filter((t) => {
    const mType = localFilter.teamType === "ALL" || String(t.teamType || "CLUB").toUpperCase() === localFilter.teamType;
    const mQ = !q || `${t.name} ${t.shortName || ""} ${t.country || ""}`.toLowerCase().includes(q);
    return mType && mQ;
  });
  return `
    <div class="row-between">
      <h3 style="margin:0;font-size:14px;">Global Teams (${list.length})</h3>
      <button type="button" class="btn-small-primary" id="btn-add-team">+ Add Team</button>
    </div>
    <input class="input" id="admin-search-input" placeholder="Search team name or country…" value="${esc(state.adminSearch)}" />
    <div class="chip-row">
      ${[["ALL", "All"], ["CLUB", "Clubs"], ["NATIONAL_TEAM", "National Teams"]].map(([v, l]) => `<button type="button" class="chip ${localFilter.teamType === v ? "active" : ""}" data-admin-tt="${v}">${l}</button>`).join("")}
    </div>
    ${list.length ? list.map((t) => `
      <div class="card">
        <div class="row-between">
          <div class="row">${avatarHtml(t.logoUrl, t.shortName || t.name)}<div class="col" style="gap:1px;"><strong>${esc(t.name)}</strong><span class="tiny muted">${esc(t.shortName || "")} · ${esc(t.country || "Global")} · ${esc(t.teamType || "CLUB")}</span></div></div>
          <span class="pill ${(t.status || "ACTIVE") === "ACTIVE" ? "green" : "warn"}">${esc(t.status || "ACTIVE")}</span>
        </div>
        <div class="row">
          <button type="button" class="btn-small-outline flex-1" data-edit-team="${esc(t.id)}">Edit</button>
          <button type="button" class="btn-small-outline flex-1" data-toggle-team="${esc(t.id)}">${(t.status || "ACTIVE") === "ACTIVE" ? "Deactivate" : "Activate"}</button>
          <button type="button" class="btn-small-danger" data-del-team="${esc(t.id)}">Delete</button>
        </div>
      </div>`).join("") : `<div class="empty-state">No teams match. Tap + Add Team.</div>`}
  `;
}

// ---------- 7. PLAYERS ----------
function renderDbPlayers() {
  const q = state.adminSearch.trim().toLowerCase();
  const list = state.players.filter((p) => {
    const pos = String(p.primaryPosition || p.position || "CM").toUpperCase();
    const mPos = localFilter.playerPos === "ALL" || pos === localFilter.playerPos || (localFilter.playerPos === "DEF" && ["CB", "RB", "LB", "RWB", "LWB"].includes(pos)) || (localFilter.playerPos === "MID" && ["CDM", "CM", "CAM", "RM", "LM"].includes(pos)) || (localFilter.playerPos === "FWD" && ["ST", "CF", "SS", "RW", "LW"].includes(pos));
    const mQ = !q || `${p.fullName} ${p.teamName || ""} ${p.nationality || ""}`.toLowerCase().includes(q);
    return mPos && mQ;
  });
  return `
    <div class="row-between">
      <h3 style="margin:0;font-size:14px;">Global Players (${list.length})</h3>
      <button type="button" class="btn-small-primary" id="btn-add-player">+ Add Player</button>
    </div>
    <input class="input" id="admin-search-input" placeholder="Search player, club, nationality…" value="${esc(state.adminSearch)}" />
    <div class="chip-row">
      ${["ALL", "GK", "DEF", "MID", "FWD"].map((pos) => `<button type="button" class="chip ${localFilter.playerPos === pos ? "active" : ""}" data-admin-pp="${pos}">${pos}</button>`).join("")}
    </div>
    ${list.length ? list.map((p) => `
      <div class="card">
        <div class="row-between">
          <div class="row">${avatarHtml(p.photoUrl, p.fullName)}<div class="col" style="gap:1px;"><strong>${esc(p.fullName)} (#${esc(p.shirtNumber || "—")})</strong><span class="tiny muted">${esc(p.primaryPosition || p.position || "CM")} · ${esc(p.teamName || "Free Agent")} · ${esc(p.nationality || "")}</span></div></div>
          <span class="pill ${(p.status || "ACTIVE") === "ACTIVE" ? "green" : "warn"}">${esc(p.status || "ACTIVE")}</span>
        </div>
        <div class="row">
          <button type="button" class="btn-small-outline flex-1" data-edit-player="${esc(p.id)}">Edit / Transfer</button>
          <button type="button" class="btn-small-outline flex-1" data-toggle-player="${esc(p.id)}">${(p.status || "ACTIVE") === "ACTIVE" ? "Deactivate" : "Activate"}</button>
          <button type="button" class="btn-small-danger" data-del-player="${esc(p.id)}">Delete</button>
        </div>
      </div>`).join("") : `<div class="empty-state">No players found. Tap + Add Player.</div>`}
  `;
}

// ---------- 8. TOURNAMENTS ----------
function renderTournamentsAdmin() {
  return `
    <div class="row-between">
      <h3 style="margin:0;font-size:14px;">All Tournaments (${state.tournaments.length})</h3>
      <button type="button" class="btn-small-primary" id="btn-adm-create-tourn">+ Create Cup</button>
    </div>
    ${state.tournaments.length ? state.tournaments.map((t) => `
      <div class="card">
        <div class="row-between"><strong>${esc(t.name)}</strong><span class="pill ${t.status === "ACTIVE" || t.status === "PUBLISHED" ? "green" : "warn"}">${esc(t.status || "ACTIVE")}</span></div>
        <span class="tiny muted">${esc(t.format || "LEAGUE")} · ${esc(t.season || "—")} · ${esc(t.country || "Global")} · Max ${esc(t.maxTeams || 16)}</span>
        <div class="row wrap">
          <button type="button" class="btn-small-primary" data-t-fixtures="${esc(t.id)}">Fixtures</button>
          <button type="button" class="btn-small-outline" data-t-status="${esc(t.id)}:ACTIVE">Active</button>
          <button type="button" class="btn-small-outline" data-t-status="${esc(t.id)}:SUSPENDED">Suspend</button>
          <button type="button" class="btn-small-outline" data-t-status="${esc(t.id)}:ARCHIVED">Archive</button>
          <button type="button" class="btn-small-danger" data-t-del="${esc(t.id)}">Delete</button>
        </div>
      </div>`).join("") : `<div class="empty-state">No tournaments yet.</div>`}
  `;
}

// ---------- 9. FIXTURE GENERATOR ----------
function renderFixturesAdmin() {
  if (!state.tournaments.length) return `<div class="empty-state">Create a tournament first.</div>`;
  const tid = state.adminTournamentId || state.tournaments[0].id;
  state.adminTournamentId = tid;
  const activeTeams = state.teams.filter((t) => (t.status || "ACTIVE") === "ACTIVE");
  return `
    <div class="card blue-glow">
      <div class="section-head"><h3>Automatic Fixture Generator</h3></div>
      <label class="label">Select Tournament</label>
      <select class="input" id="fx-tourn">${state.tournaments.map((t) => `<option value="${esc(t.id)}" ${t.id === tid ? "selected" : ""}>${esc(t.name)} (${esc(t.format)})</option>`).join("")}</select>
      <label class="label">Generation Mode</label>
      <select class="input" id="fx-mode">
        <option value="LEAGUE" ${localFilter.fixtureMode === "LEAGUE" ? "selected" : ""}>League Round-Robin</option>
        <option value="KNOCKOUT" ${localFilter.fixtureMode === "KNOCKOUT" ? "selected" : ""}>Knockout Bracket</option>
      </select>
      <label class="label">Select Teams (${activeTeams.length} active available)</label>
      <div class="col" style="max-height:220px;overflow-y:auto;gap:4px;">
        ${activeTeams.map((t, i) => `
          <label class="row small" style="padding:6px 8px;border-radius:10px;background:var(--bg-secondary);">
            <input type="checkbox" class="fx-team-chk" value="${esc(t.id)}" ${i < 8 ? "checked" : ""} />
            <span>${esc(t.name)} (${esc(t.country || "Global")})</span>
          </label>`).join("")}
      </div>
      <button type="button" class="btn-primary full-width" id="btn-fx-generate">⚡ Generate Fixtures</button>
    </div>
  `;
}

// ---------- 10. COMPETITIONS & REFEREES ----------
function renderCompetitionsAdmin() {
  return `
    <div class="row-between"><h3 style="margin:0;font-size:14px;">Global Competitions (${state.competitions.length})</h3><button type="button" class="btn-small-primary" id="btn-add-comp">+ Add</button></div>
    ${state.competitions.length ? state.competitions.map((c) => `
      <div class="card">
        <div class="row-between"><strong>${esc(c.name)} (${esc(c.shortName)})</strong><span class="pill ${c.status === "ACTIVE" ? "green" : "blue"}">${esc(c.status)}</span></div>
        <span class="tiny muted">${esc(c.country || "Global")} · Season ${esc(c.season || "—")}</span>
        <div class="row">
          <button type="button" class="btn-small-outline flex-1" data-edit-comp="${esc(c.id)}">Edit</button>
          ${state.adminAccess.isSuperAdmin ? `<button type="button" class="btn-small-danger" data-del-comp="${esc(c.id)}">Delete</button>` : ""}
        </div>
      </div>`).join("") : `<div class="empty-state">No competitions registered yet.</div>`}
  `;
}

function renderRefereesAdmin() {
  return `
    <div class="row-between"><h3 style="margin:0;font-size:14px;">Global Referees (${state.referees.length})</h3><button type="button" class="btn-small-primary" id="btn-add-ref">+ Add</button></div>
    ${state.referees.length ? state.referees.map((r) => `
      <div class="card">
        <div class="row-between"><strong>${esc(r.fullName)}</strong><span class="pill ${r.status === "AVAILABLE" ? "green" : r.status === "ASSIGNED" ? "blue" : "warn"}">${esc(r.status)}</span></div>
        <span class="tiny muted">${esc(r.nationality || "—")} · License: ${esc(r.licenseLevel || "Standard")}</span>
        <div class="row">
          <button type="button" class="btn-small-outline flex-1" data-edit-ref="${esc(r.id)}">Edit</button>
          ${state.adminAccess.isSuperAdmin ? `<button type="button" class="btn-small-danger" data-del-ref="${esc(r.id)}">Delete</button>` : ""}
        </div>
      </div>`).join("") : `<div class="empty-state">No referees registered yet.</div>`}
  `;
}

// ---------- 11. STANDINGS ----------
function renderStandingsAdmin() {
  if (!state.tournaments.length) return `<div class="empty-state">No tournaments yet.</div>`;
  const tid = state.adminTournamentId || state.tournaments[0].id;
  state.adminTournamentId = tid;
  const rows = computeStandings(tid);
  return `
    <select class="input" id="st-tourn">${state.tournaments.map((t) => `<option value="${esc(t.id)}" ${t.id === tid ? "selected" : ""}>${esc(t.name)}</option>`).join("")}</select>
    <div class="card table-wrap">
      ${rows.length ? `<table class="sg-table">
        <thead><tr><th>#</th><th class="left">Team</th><th>P</th><th>W</th><th>D</th><th>L</th><th>GF</th><th>GA</th><th>GD</th><th>PTS</th></tr></thead>
        <tbody>${rows.map((r, i) => `<tr><td>${i + 1}</td><td class="left"><b>${esc(r.name)}</b></td><td>${r.p}</td><td>${r.w}</td><td>${r.d}</td><td>${r.l}</td><td>${r.gf}</td><td>${r.ga}</td><td>${r.gf - r.ga}</td><td style="color:var(--primary);font-weight:900;">${r.pts}</td></tr>`).join("")}</tbody>
      </table>` : `<span class="small muted">Mark matches FINISHED to calculate live standings.</span>`}
    </div>
  `;
}

// ---------- 12. USERS & ROLES ----------
function renderUsersRolesAdmin() {
  const q = state.adminSearch.trim().toLowerCase();
  const users = state.adminUsers.filter((u) => !q || `${u.displayName} ${u.email || ""}`.toLowerCase().includes(q));
  return `
    <div class="card blue-glow">
      <div class="row-between"><h3>Admin Profiles (${state.adminProfiles.length})</h3>${state.adminAccess.isSuperAdmin ? `<button type="button" class="btn-small-primary" id="btn-assign-role">+ Assign Role</button>` : ""}</div>
      ${state.adminProfiles.length ? state.adminProfiles.map((ap) => `
        <div class="row-between" style="border-bottom:1px solid var(--border);padding-bottom:6px;">
          <div class="col" style="gap:1px;"><strong class="small">${esc(ap.displayName)}</strong><span class="tiny muted">${esc(ap.email || ap.uid)}</span></div>
          <div class="row" style="gap:4px;"><span class="pill ${ap.status === "ACTIVE" ? "green" : "warn"}">${esc(ap.role)}</span>${(state.adminAccess.isSuperAdmin && ap.uid !== state.user?.uid) ? `<button type="button" class="btn-small-outline" data-toggle-admin="${esc(ap.uid)}">${ap.status === "ACTIVE" ? "Pause" : "Enable"}</button>` : ""}</div>
        </div>`).join("") : `<span class="small muted">Owner account active. Assign additional admins here.</span>`}
    </div>
    <input class="input" id="admin-search-input" placeholder="Search registered users…" value="${esc(state.adminSearch)}" />
    <div class="section-head"><h3>Registered Users (${users.length})</h3></div>
    ${users.length ? users.map((u) => {
      const st = u.accountStatus || u.status || "ACTIVE";
      return `<div class="card">
        <div class="row-between">
          <div class="col" style="gap:1px;"><strong class="small">${esc(u.displayName || "User")}</strong><span class="tiny muted">${esc(u.email || u.id)}</span></div>
          <span class="pill ${st === "ACTIVE" ? "green" : "warn"}">${esc(st)}</span>
        </div>
        ${state.adminAccess.isSuperAdmin ? `<div class="row">
          <button type="button" class="btn-small-outline flex-1" data-toggle-user="${esc(u.id)}">${st === "ACTIVE" ? "Suspend User" : "Reactivate User"}</button>
          <button type="button" class="btn-small-primary" data-promote-user="${esc(u.id)}">Grant Role</button>
        </div>` : ""}
      </div>`;
    }).join("") : `<div class="empty-state">No user profiles synced yet.</div>`}
  `;
}

// ---------- 13. PREDICTIONS ----------
function renderPredictionsAdmin() {
  return `
    <div class="card blue-glow">
      <h3>Prediction Scoring Rules</h3>
      <div class="grid-2">
        <div class="col"><label class="label">Exact Score Pts</label><input type="number" class="input" id="ps-exact" min="0" max="50" value="${esc(state.predictionSettings.exactScorePoints ?? 5)}" /></div>
        <div class="col"><label class="label">Correct Outcome Pts</label><input type="number" class="input" id="ps-outcome" min="0" max="50" value="${esc(state.predictionSettings.correctOutcomePoints ?? 2)}" /></div>
      </div>
      <button type="button" class="btn-primary full-width" id="btn-ps-save">Save Scoring Settings</button>
    </div>
    <div class="card">
      <div class="row-between"><h3>Submitted Picks (${state.predictions.length})</h3><button type="button" class="btn-small-primary" id="btn-score-finished">Score Finished Matches</button></div>
      ${state.predictions.length ? state.predictions.slice(0, 30).map((p) => `
        <div class="row-between" style="border-bottom:1px solid var(--border);padding-bottom:6px;">
          <div class="col" style="gap:1px;"><strong class="small">${esc(p.username || "Fan")}: ${esc(p.homeTeamName)} ${p.predictedHomeScore}-${p.predictedAwayScore} ${esc(p.awayTeamName)}</strong><span class="tiny muted">${esc(p.calculationStatus || "PENDING")} · Locked: ${p.locked ? "Yes" : "No"}</span></div>
          <span class="pill ${p.calculationStatus === "SCORED" ? "green" : "blue"}">${esc(p.pointsAwarded ?? 0)} pts</span>
        </div>`).join("") : `<span class="small muted">No predictions submitted yet.</span>`}
    </div>
  `;
}

// ---------- 14. NEWS ----------
function renderNewsAdmin() {
  return `
    <div class="row-between"><h3 style="margin:0;font-size:14px;">News &amp; Articles (${state.news.length})</h3><button type="button" class="btn-small-primary" id="btn-add-news">+ New Article</button></div>
    ${state.news.length ? state.news.map((n) => `
      <div class="card">
        <div class="row-between"><span class="pill ${n.status === "PUBLISHED" ? "green" : n.status === "DRAFT" ? "blue" : "warn"}">${esc(n.status)}</span><span class="tiny muted">${esc(n.category || "NEWS")}</span></div>
        <strong>${esc(n.title)}</strong>
        <span class="tiny muted">${esc(n.summary || "")}</span>
        <div class="row wrap">
          <button type="button" class="btn-small-outline" data-edit-news="${esc(n.id)}">Edit</button>
          <button type="button" class="btn-small-primary" data-news-status="${esc(n.id)}:PUBLISHED">Publish</button>
          <button type="button" class="btn-small-outline" data-news-status="${esc(n.id)}:DRAFT">Draft</button>
          ${state.adminAccess.isSuperAdmin ? `<button type="button" class="btn-small-danger" data-del-news="${esc(n.id)}">Delete</button>` : ""}
        </div>
      </div>`).join("") : `<div class="empty-state">No articles yet. Tap + New Article.</div>`}
  `;
}

// ---------- 15. MEDIA ----------
function renderMediaAdmin() {
  return `
    <div class="row-between"><h3 style="margin:0;font-size:14px;">Media Moderation (${state.media.length})</h3><button type="button" class="btn-small-primary" id="btn-add-media">+ Add Media</button></div>
    ${state.media.length ? state.media.map((m) => `
      <div class="card">
        <div class="row">
          ${m.mediaType === "PHOTO" && safeHttps(m.mediaUrl) ? `<img src="${esc(m.mediaUrl)}" alt="${esc(m.title)}" style="width:54px;height:54px;border-radius:10px;object-fit:cover;" />` : `<span style="font-size:28px;">🎬</span>`}
          <div class="flex-1 col" style="gap:2px;"><strong class="small">${esc(m.title)}</strong><span class="tiny muted">${esc(m.mediaType)} · ${esc(m.category)}</span></div>
          <span class="pill ${m.status === "APPROVED" ? "green" : m.status === "REJECTED" ? "warn" : "blue"}">${esc(m.status)}</span>
        </div>
        <div class="row">
          <button type="button" class="btn-small-primary flex-1" data-media-status="${esc(m.id)}:APPROVED">Approve</button>
          <button type="button" class="btn-small-outline flex-1" data-media-status="${esc(m.id)}:REJECTED">Reject</button>
          <button type="button" class="btn-small-danger" data-del-media="${esc(m.id)}">Delete</button>
        </div>
      </div>`).join("") : `<div class="empty-state">No media items yet.</div>`}
  `;
}

// ---------- 16. ADS ----------
function renderAdsAdmin() {
  return `
    <div class="row-between"><h3 style="margin:0;font-size:14px;">Platform Ads (${state.ads.length})</h3><button type="button" class="btn-small-primary" id="btn-add-ad">+ Create Ad</button></div>
    ${state.ads.length ? state.ads.map((a) => `
      <div class="card">
        <div class="row-between"><strong>${esc(a.title)}</strong><span class="pill ${a.status === "ACTIVE" ? "green" : "warn"}">${esc(a.status)}</span></div>
        <span class="tiny muted">${esc(a.adType)} · ${esc(a.placement)} · Views: ${a.impressions || 0} · Clicks: ${a.clicks || 0}</span>
        <div class="row wrap">
          <button type="button" class="btn-small-outline" data-edit-ad="${esc(a.id)}">Edit</button>
          <button type="button" class="btn-small-primary" data-ad-status="${esc(a.id)}:${a.status === "ACTIVE" ? "PAUSED" : "ACTIVE"}">${a.status === "ACTIVE" ? "Pause" : "Activate"}</button>
          <button type="button" class="btn-small-danger" data-del-ad="${esc(a.id)}">Delete</button>
        </div>
      </div>`).join("") : `<div class="empty-state">No ads created yet.</div>`}
  `;
}

// ---------- 17. BROADCAST NOTIFICATIONS ----------
function renderNotificationsAdmin() {
  return `
    <div class="card blue-glow">
      <h3>Send Broadcast Notification</h3>
      <label class="label">Title *</label><input class="input" id="bc-title" placeholder="Live Final Starting Soon!" />
      <label class="label">Message *</label><textarea class="input" id="bc-body" placeholder="Tap to enter SG Football Live Match Center."></textarea>
      <div class="grid-2">
        <div class="col"><label class="label">Category</label><select class="input" id="bc-cat"><option value="MATCH">MATCH</option><option value="TOURNAMENT">TOURNAMENT</option><option value="NEWS">NEWS</option><option value="SYSTEM">SYSTEM</option></select></div>
        <div class="col"><label class="label">Audience</label><select class="input" id="bc-aud"><option value="ALL_USERS">ALL_USERS</option><option value="TOURNAMENT_FOLLOWERS">TOURNAMENT_FOLLOWERS</option><option value="TEAM_FOLLOWERS">TEAM_FOLLOWERS</option><option value="SINGLE_USER">SINGLE_USER</option></select></div>
      </div>
      <button type="button" class="btn-primary full-width" id="btn-bc-send">Send Broadcast</button>
    </div>
    <div class="section-head"><h3>Broadcast History (${state.broadcasts.length})</h3></div>
    ${state.broadcasts.map((b) => `<div class="card"><div class="row-between"><strong class="small">${esc(b.title)}</strong><span class="pill blue">${esc(b.audience)}</span></div><span class="tiny muted">${esc(b.body)}</span></div>`).join("")}
  `;
}

// ---------- 18. REPORTS ----------
function renderReportsAdmin() {
  return `
    <div class="section-head"><h3>Content Reports (${state.reports.length})</h3></div>
    ${state.reports.length ? state.reports.map((r) => `
      <div class="card">
        <div class="row-between"><strong class="small">${esc(r.targetType)}: ${esc(r.targetId)}</strong><span class="pill ${r.status === "OPEN" ? "warn" : "green"}">${esc(r.status)}</span></div>
        <span class="tiny muted">${esc(r.reason)}</span>
        <div class="row">
          <button type="button" class="btn-small-primary flex-1" data-rep-status="${esc(r.id)}:RESOLVED">Resolve</button>
          <button type="button" class="btn-small-outline flex-1" data-rep-status="${esc(r.id)}:DISMISSED">Dismiss</button>
        </div>
      </div>`).join("") : `<div class="empty-state">No moderation reports open.</div>`}
  `;
}

// ---------- 19. AI STUDIO ----------
function renderAiStudioAdmin() {
  return `
    <div class="card blue-glow">
      <h3>🤖 AI Feature Builder</h3>
      <span class="tiny muted">Create dynamic SG Football feature blueprints synced directly with Android &amp; iPhone Web App.</span>
      <label class="label">Feature Name *</label><input class="input" id="ai-name" placeholder="Champions Final Neon Theme" />
      <label class="label">Feature Type</label>
      <select class="input" id="ai-type">${AI_TYPES.map((t) => `<option value="${t}">${t}</option>`).join("")}</select>
      <label class="label">Feature Prompt *</label><textarea class="input" id="ai-prompt" placeholder="Describe the card, banner, match theme, or enhancement…"></textarea>
      <button type="button" class="btn-primary full-width" id="btn-ai-create">Save Feature Draft</button>
    </div>
    <div class="section-head"><h3>Saved Features (${state.aiFeatures.length})</h3></div>
    ${state.aiFeatures.length ? state.aiFeatures.map((f) => `
      <div class="card">
        <div class="row-between"><strong>${esc(f.name)}</strong><span class="pill ${f.status === "PUBLISHED" ? "green" : f.status === "DISABLED" ? "warn" : "blue"}">${esc(f.status)}</span></div>
        <span class="tiny muted">${esc(f.featureType)} · v${f.version || 1}</span>
        <span class="small muted">${esc(f.prompt || "")}</span>
        <div class="row wrap">
          <button type="button" class="btn-small-primary" data-ai-status="${esc(f.id)}:PUBLISHED">Publish</button>
          <button type="button" class="btn-small-outline" data-ai-status="${esc(f.id)}:TESTING">Test</button>
          <button type="button" class="btn-small-outline" data-ai-status="${esc(f.id)}:DISABLED">Disable</button>
          <button type="button" class="btn-small-danger" data-ai-del="${esc(f.id)}">Delete</button>
        </div>
      </div>`).join("") : `<div class="empty-state">No AI features created yet.</div>`}
  `;
}

// ---------- 20. AUDIT LOGS ----------
function renderAuditLogsAdmin() {
  const q = state.adminSearch.trim().toLowerCase();
  const logs = state.auditLogs.slice().sort((a, b) => (b.createdAt?.seconds || 0) - (a.createdAt?.seconds || 0))
    .filter((l) => !q || `${l.action} ${l.entityType} ${l.actorName} ${l.newValue}`.toLowerCase().includes(q));
  return `
    <input class="input" id="admin-search-input" placeholder="Search audit logs…" value="${esc(state.adminSearch)}" />
    ${logs.length ? logs.map((l) => `
      <div class="card">
        <div class="row-between"><strong class="small">${esc(l.action)}</strong><span class="tiny muted">${formatTs(l.createdAt)}</span></div>
        <span class="tiny muted">${esc(l.entityType)} · ${esc(l.entityId)} · by ${esc(l.actorName || l.actorEmail || "Admin")}</span>
        ${l.newValue ? `<span class="tiny" style="color:var(--secondary);">${esc(l.newValue)}</span>` : ""}
      </div>`).join("") : `<div class="empty-state">No audit logs found.</div>`}
  `;
}

// ---------- 21. GLOBAL SETTINGS ----------
function renderSettingsAdmin() {
  const s = state.platformSettings;
  const dis = state.adminAccess.isSuperAdmin ? "" : "disabled";
  return `
    <div class="card blue-glow">
      <h3>Global Platform Settings</h3>
      ${!state.adminAccess.isSuperAdmin ? `<span class="tiny" style="color:var(--warning);">Super Admin required to save global settings.</span>` : ""}
      <label class="label">Platform Name</label><input class="input" id="set-name" value="${esc(s.platformName)}" ${dis} />
      <label class="label">Tagline</label><input class="input" id="set-tagline" value="${esc(s.tagline)}" ${dis} />
      <label class="label">Session Timeout (Minutes)</label><input type="number" min="5" max="1440" class="input" id="set-timeout" value="${esc(s.sessionTimeoutMinutes ?? 60)}" ${dis} />
      <label class="row small"><input type="checkbox" id="set-maint" ${s.maintenanceMode ? "checked" : ""} ${dis} /> Maintenance Mode</label>
      <label class="row small"><input type="checkbox" id="set-reg" ${s.allowNewRegistrations !== false ? "checked" : ""} ${dis} /> Allow New Registrations</label>
      <label class="row small"><input type="checkbox" id="set-tourn" ${s.allowTournamentCreation !== false ? "checked" : ""} ${dis} /> Allow Tournament Creation</label>
      <label class="row small"><input type="checkbox" id="set-2fa" ${s.requireTwoFactorForAdmins !== false ? "checked" : ""} ${dis} /> Require 2FA for Admins</label>
      ${state.adminAccess.isSuperAdmin ? `<button type="button" class="btn-primary full-width" id="btn-set-save">Save Global Settings</button>` : ""}
    </div>
  `;
}

// ---------- EVENT BINDINGS & CRUD MODALS ----------
function bindAdminSectionEvents(host) {
  host.querySelectorAll("[data-admin-jump]").forEach((el) => el.onclick = () => sectionGo(el.dataset.adminJump));

  // Dashboard Live Preview quick buttons
  const dashWatch = host.querySelector("#btn-dash-lp-watch");
  if (dashWatch) dashWatch.onclick = () => {
    const t = state.tournaments.find((x) => x.id === state.adminTournamentId) || state.tournaments[0];
    if (t) { closeAdminPanel(); openLivePreviewMode(t.id); }
  };
  const dashShare = host.querySelector("#btn-dash-lp-share");
  if (dashShare) dashShare.onclick = () => {
    const t = state.tournaments.find((x) => x.id === state.adminTournamentId) || state.tournaments[0];
    if (t) shareLiveUrl(t);
  };

  // Live Preview Broadcast Manager
  const lpSel = host.querySelector("#lp-tourn-select");
  if (lpSel) lpSel.onchange = () => { state.adminTournamentId = lpSel.value; renderAdminPanel(false); };
  host.querySelector("#btn-lp-adm-share")?.addEventListener("click", () => {
    const t = state.tournaments.find((x) => x.id === state.adminTournamentId);
    if (t) shareLiveUrl(t);
  });
  host.querySelector("#btn-lp-adm-open")?.addEventListener("click", () => {
    const t = state.tournaments.find((x) => x.id === state.adminTournamentId);
    if (t) { closeAdminPanel(); openLivePreviewMode(t.id); }
  });
  host.querySelectorAll("[data-lp-share-id]").forEach((btn) => btn.onclick = () => {
    const t = state.tournaments.find((x) => x.id === btn.dataset.lpShareId);
    if (t) shareLiveUrl(t);
  });
  host.querySelectorAll("[data-lp-open-id]").forEach((btn) => btn.onclick = () => {
    closeAdminPanel();
    openLivePreviewMode(btn.dataset.lpOpenId);
  });
  host.querySelector("#btn-lp-adm-save")?.addEventListener("click", async () => {
    const t = state.tournaments.find((x) => x.id === state.adminTournamentId);
    if (!t || !state.fb) return;
    const enabled = Boolean(host.querySelector("#lp-enabled")?.checked);
    const streamUrl = String(host.querySelector("#lp-stream-url")?.value || "").trim();
    if (streamUrl && !streamUrl.startsWith("https://")) {
      toast("Stream URL must start with https://");
      return;
    }
    const msg = String(host.querySelector("#lp-message")?.value || "").trim().slice(0, 300);
    const slug = String(host.querySelector("#lp-slug")?.value || "").trim().toLowerCase().replace(/[^a-z0-9_-]/g, "-").replace(/^-+|-+$/g, "").slice(0, 64);
    try {
      const { db, fsMod } = state.fb;
      await fsMod.updateDoc(fsMod.doc(db, "tournaments", t.id), {
        livePreviewEnabled: enabled,
        liveStreamUrl: streamUrl.slice(0, 500),
        livePreviewMessage: msg,
        shareSlug: slug,
        updatedAt: fsMod.serverTimestamp()
      });
      t.livePreviewEnabled = enabled;
      t.liveStreamUrl = streamUrl.slice(0, 500);
      t.livePreviewMessage = msg;
      t.shareSlug = slug;
      await writeAudit("TOURNAMENT_LIVE_PREVIEW", "TOURNAMENT", t.id, "", enabled ? "ENABLED" : "DISABLED", "Updated via Web Control Center");
      toast(enabled ? "Live preview URL updated & LIVE!" : "Public live preview paused.");
      renderAdminPanel(false);
    } catch (e) {
      toast(e?.message || "Could not save broadcast settings.");
    }
  });

  const searchEl = host.querySelector("#admin-search-input");
  if (searchEl) {
    searchEl.oninput = (e) => {
      state.adminSearch = e.target.value;
      const pos = e.target.selectionStart;
      renderAdminPanel(false);
      const next = document.getElementById("admin-search-input");
      if (next) { next.focus(); next.setSelectionRange(pos, pos); }
    };
  }

  // Live Control
  const lcSel = host.querySelector("#lc-match-select");
  if (lcSel) lcSel.onchange = () => { state.adminMatchId = lcSel.value; renderAdminPanel(false); };
  host.querySelectorAll("[data-lc-score]").forEach((btn) => btn.onclick = async () => {
    const [side, deltaStr] = btn.dataset.lcScore.split(":");
    const delta = parseInt(deltaStr, 10);
    const m = state.matches.find((x) => x.id === state.adminMatchId);
    if (!m) return;
    const patch = side === "h" ? { homeScore: Math.max(0, Math.min(50, Number(m.homeScore || 0) + delta)) } : { awayScore: Math.max(0, Math.min(50, Number(m.awayScore || 0) + delta)) };
    await updateMatchDoc(m, patch, "LIVE_SCORE_UPDATE");
  });
  const btnMin = host.querySelector("#btn-lc-minute");
  if (btnMin) btnMin.onclick = async () => {
    const m = state.matches.find((x) => x.id === state.adminMatchId);
    if (!m) return;
    const min = Math.max(0, Math.min(150, parseInt(host.querySelector("#lc-minute").value || "0", 10)));
    await updateMatchDoc(m, { minute: min }, "LIVE_MINUTE_UPDATE");
  };
  host.querySelectorAll("[data-lc-phase]").forEach((btn) => btn.onclick = async () => {
    const [status, matchPhase] = btn.dataset.lcPhase.split(":");
    const m = state.matches.find((x) => x.id === state.adminMatchId);
    if (!m) return;
    await updateMatchDoc(m, { status, matchPhase }, "MATCH_PHASE_UPDATE");
  });
  const btnEv = host.querySelector("#btn-ev-save");
  if (btnEv) btnEv.onclick = async () => {
    const m = state.matches.find((x) => x.id === state.adminMatchId);
    if (!m || !state.fb) return;
    const { db, fsMod } = state.fb;
    const side = host.querySelector("#ev-side").value;
    const eventType = host.querySelector("#ev-type").value;
    const minute = Math.max(0, Math.min(150, parseInt(host.querySelector("#ev-min").value || "0", 10)));
    try {
      await fsMod.setDoc(fsMod.doc(db, "tournaments", m.tournamentId, "matches", m.matchId, "events", newId("ev")), {
        ownerId: m.tournamentOwnerId || state.user.uid,
        memberUids: Array.isArray(m.memberUids) && m.memberUids.length ? m.memberUids : [m.tournamentOwnerId || state.user.uid],
        visibility: m.visibility || "PUBLIC",
        matchId: m.matchId,
        tournamentId: m.tournamentId,
        teamSide: side,
        teamId: side === "HOME" ? (m.homeTeamId || "") : side === "AWAY" ? (m.awayTeamId || "") : "",
        teamName: side === "HOME" ? (m.homeTeamName || "") : side === "AWAY" ? (m.awayTeamName || "") : "Official",
        playerName: host.querySelector("#ev-player").value.trim().slice(0, 80),
        eventType,
        minute,
        description: host.querySelector("#ev-desc").value.trim().slice(0, 400),
        verificationStatus: "CONFIRMED",
        createdBy: state.user.uid,
        createdAt: fsMod.serverTimestamp(),
        updatedAt: fsMod.serverTimestamp()
      });
      await writeAudit("MATCH_EVENT_CREATED", "MATCH", m.matchId, `${eventType} ${minute}'`);
      toast("Match event published!");
      renderAdminPanel(false);
    } catch (err) { toast(err.message || "Could not publish event."); }
  };

  // Matches admin
  const mTF = host.querySelector("#admin-match-tourn-filter");
  if (mTF) mTF.onchange = () => { localFilter.matchTourn = mTF.value; renderAdminPanel(false); };
  const btnNewM = host.querySelector("#btn-admin-new-match");
  if (btnNewM) btnNewM.onclick = () => openScheduleMatchModal();
  host.querySelectorAll("[data-edit-match]").forEach((btn) => btn.onclick = () => openEditMatchModal(btn.dataset.editMatch));
  host.querySelectorAll("[data-operate-match]").forEach((btn) => btn.onclick = () => { state.adminMatchId = btn.dataset.operateMatch; sectionGo("live_control"); });
  host.querySelectorAll("[data-status-match]").forEach((btn) => btn.onclick = async () => {
    const [id, st] = btn.dataset.statusMatch.split(":");
    const m = state.matches.find((x) => x.id === id);
    if (m) await updateMatchDoc(m, { status: st, matchPhase: st }, "MATCH_STATUS_CHANGE");
  });
  host.querySelectorAll("[data-delete-match]").forEach((btn) => btn.onclick = () => {
    const m = state.matches.find((x) => x.id === btn.dataset.deleteMatch);
    if (!m) return;
    confirmDialog("Delete Match?", `Remove ${m.homeTeamName} vs ${m.awayTeamName}?`, "Delete", async () => {
      try {
        await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "tournaments", m.tournamentId, "matches", m.matchId));
        await writeAudit("MATCH_DELETED", "MATCH", m.matchId, `${m.homeTeamName} vs ${m.awayTeamName}`);
        await loadMatchesForTournaments(state.tournaments.slice(0, 12));
        toast("Match deleted.");
        renderAdminPanel(false);
        state.renderFn();
      } catch (err) { toast(err.message || "Delete failed."); }
    });
  });

  // DB Overview quick buttons
  const ovC = host.querySelector("#btn-ov-add-country"); if (ovC) ovC.onclick = () => openCountryModal();
  const ovT = host.querySelector("#btn-ov-add-team"); if (ovT) ovT.onclick = () => openTeamModal();
  const ovP = host.querySelector("#btn-ov-add-player"); if (ovP) ovP.onclick = () => openPlayerModal();

  // Countries
  const addC = host.querySelector("#btn-add-country"); if (addC) addC.onclick = () => openCountryModal();
  host.querySelectorAll("[data-edit-country]").forEach((b) => b.onclick = () => openCountryModal(getAdminCountries().find((c) => c.id === b.dataset.editCountry)));
  host.querySelectorAll("[data-toggle-country]").forEach((b) => b.onclick = async () => {
    const c = getAdminCountries().find((x) => x.id === b.dataset.toggleCountry);
    if (!c) return;
    const next = c.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    try {
      await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "countries", c.id), { status: next, updatedAt: state.fb.fsMod.serverTimestamp() });
      await writeAudit("COUNTRY_STATUS", "COUNTRY", c.id, next);
      await loadAllCloudData(); await loadAdminDatasets(); renderAdminPanel(false);
      toast(`Country set to ${next}`);
    } catch (err) { toast(err.message || "Update failed."); }
  });
  host.querySelectorAll("[data-del-country]").forEach((b) => b.onclick = () => {
    const c = getAdminCountries().find((x) => x.id === b.dataset.delCountry);
    if (!c) return;
    const refs = state.teams.filter((t) => t.countryId === c.id).length + state.players.filter((p) => p.nationalityCountryId === c.id).length;
    if (refs > 0) return toast(`Cannot delete: ${refs} linked teams/players. Deactivate instead.`);
    confirmDialog("Delete Country?", `Delete ${c.name} permanently?`, "Delete", async () => {
      try {
        await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "countries", c.id));
        await writeAudit("COUNTRY_DELETED", "COUNTRY", c.id, c.name);
        await loadAllCloudData(); await loadAdminDatasets(); renderAdminPanel(false); toast("Country deleted.");
      } catch (err) { toast(err.message || "Delete failed."); }
    });
  });

  // Teams
  host.querySelectorAll("[data-admin-tt]").forEach((b) => b.onclick = () => { localFilter.teamType = b.dataset.adminTt; renderAdminPanel(false); });
  const addT = host.querySelector("#btn-add-team"); if (addT) addT.onclick = () => openTeamModal();
  host.querySelectorAll("[data-edit-team]").forEach((b) => b.onclick = () => openTeamModal(state.teams.find((t) => t.id === b.dataset.editTeam)));
  host.querySelectorAll("[data-toggle-team]").forEach((b) => b.onclick = async () => {
    const t = state.teams.find((x) => x.id === b.dataset.toggleTeam);
    if (!t) return;
    const next = (t.status || "ACTIVE") === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    try {
      await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "teams", t.id), { status: next, updatedAt: state.fb.fsMod.serverTimestamp() });
      await writeAudit("TEAM_STATUS", "TEAM", t.id, `${t.name}: ${next}`);
      await loadAllCloudData(); renderAdminPanel(false); toast(`Team set to ${next}`);
    } catch (err) { toast(err.message || "Update failed."); }
  });
  host.querySelectorAll("[data-del-team]").forEach((b) => b.onclick = () => {
    const t = state.teams.find((x) => x.id === b.dataset.delTeam);
    if (!t) return;
    confirmDialog("Delete Team?", `Delete ${t.name}?`, "Delete", async () => {
      try {
        await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "teams", t.id));
        await writeAudit("TEAM_DELETED", "TEAM", t.id, t.name);
        await loadAllCloudData(); renderAdminPanel(false); toast("Team deleted.");
      } catch (err) { toast(err.message || "Delete failed."); }
    });
  });

  // Players
  host.querySelectorAll("[data-admin-pp]").forEach((b) => b.onclick = () => { localFilter.playerPos = b.dataset.adminPp; renderAdminPanel(false); });
  const addP = host.querySelector("#btn-add-player"); if (addP) addP.onclick = () => openPlayerModal();
  host.querySelectorAll("[data-edit-player]").forEach((b) => b.onclick = () => openPlayerModal(state.players.find((p) => p.id === b.dataset.editPlayer)));
  host.querySelectorAll("[data-toggle-player]").forEach((b) => b.onclick = async () => {
    const p = state.players.find((x) => x.id === b.dataset.togglePlayer);
    if (!p) return;
    const next = (p.status || "ACTIVE") === "ACTIVE" ? "INACTIVE" : "ACTIVE";
    try {
      await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "players", p.id), { status: next, updatedAt: state.fb.fsMod.serverTimestamp() });
      await writeAudit("PLAYER_STATUS", "PLAYER", p.id, `${p.fullName}: ${next}`);
      await loadAllCloudData(); renderAdminPanel(false); toast(`Player set to ${next}`);
    } catch (err) { toast(err.message || "Update failed."); }
  });
  host.querySelectorAll("[data-del-player]").forEach((b) => b.onclick = () => {
    const p = state.players.find((x) => x.id === b.dataset.delPlayer);
    if (!p) return;
    confirmDialog("Delete Player?", `Delete ${p.fullName}?`, "Delete", async () => {
      try {
        await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "players", p.id));
        await writeAudit("PLAYER_DELETED", "PLAYER", p.id, p.fullName);
        await loadAllCloudData(); renderAdminPanel(false); toast("Player deleted.");
      } catch (err) { toast(err.message || "Delete failed."); }
    });
  });

  // Tournaments
  const addTr = host.querySelector("#btn-adm-create-tourn"); if (addTr) addTr.onclick = openCreateTournamentModal;
  host.querySelectorAll("[data-t-fixtures]").forEach((b) => b.onclick = () => { state.adminTournamentId = b.dataset.tFixtures; sectionGo("fixtures"); });
  host.querySelectorAll("[data-t-status]").forEach((b) => b.onclick = async () => {
    const [tid, status] = b.dataset.tStatus.split(":");
    try {
      await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "tournaments", tid), { status, updatedAt: state.fb.fsMod.serverTimestamp() });
      await writeAudit("TOURNAMENT_STATUS", "TOURNAMENT", tid, status);
      await loadAdminDatasets(); renderAdminPanel(false); toast(`Tournament → ${status}`);
    } catch (err) { toast(err.message || "Update failed."); }
  });
  host.querySelectorAll("[data-t-del]").forEach((b) => b.onclick = () => {
    const t = state.tournaments.find((x) => x.id === b.dataset.tDel);
    if (!t) return;
    confirmDialog("Delete Tournament?", `Delete ${t.name}?`, "Delete", async () => {
      try {
        await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "tournaments", t.id));
        await writeAudit("TOURNAMENT_DELETED", "TOURNAMENT", t.id, t.name);
        await loadAllCloudData(); await loadAdminDatasets(); renderAdminPanel(false); toast("Tournament deleted.");
      } catch (err) { toast(err.message || "Delete failed."); }
    });
  });

  // Fixtures
  const fxT = host.querySelector("#fx-tourn"); if (fxT) fxT.onchange = () => { state.adminTournamentId = fxT.value; };
  const fxM = host.querySelector("#fx-mode"); if (fxM) fxM.onchange = () => { localFilter.fixtureMode = fxM.value; };
  const btnFx = host.querySelector("#btn-fx-generate");
  if (btnFx) btnFx.onclick = async () => {
    const t = state.tournaments.find((x) => x.id === host.querySelector("#fx-tourn").value);
    const ids = [...host.querySelectorAll(".fx-team-chk:checked")].map((c) => c.value);
    const picked = state.teams.filter((x) => ids.includes(x.id));
    if (!t) return;
    try {
      const n = await generateFixturesForTournament(t, picked, host.querySelector("#fx-mode").value);
      await writeAudit("FIXTURES_GENERATED", "TOURNAMENT", t.id, `${n} matches`);
      toast(`Generated ${n} matches!`);
      sectionGo("matches");
    } catch (err) { toast(err.message || "Fixture error."); }
  };

  // Competitions & Referees
  const addComp = host.querySelector("#btn-add-comp"); if (addComp) addComp.onclick = () => openCompetitionModal();
  host.querySelectorAll("[data-edit-comp]").forEach((b) => b.onclick = () => openCompetitionModal(state.competitions.find((x) => x.id === b.dataset.editComp)));
  host.querySelectorAll("[data-del-comp]").forEach((b) => b.onclick = () => confirmDialog("Delete Competition?", "Remove this competition?", "Delete", async () => {
    await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "competitions", b.dataset.delComp));
    await loadAllCloudData(); renderAdminPanel(false);
  }));
  const addRef = host.querySelector("#btn-add-ref"); if (addRef) addRef.onclick = () => openRefereeModal();
  host.querySelectorAll("[data-edit-ref]").forEach((b) => b.onclick = () => openRefereeModal(state.referees.find((x) => x.id === b.dataset.editRef)));
  host.querySelectorAll("[data-del-ref]").forEach((b) => b.onclick = () => confirmDialog("Delete Referee?", "Remove this referee?", "Delete", async () => {
    await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "referees", b.dataset.delRef));
    await loadAllCloudData(); renderAdminPanel(false);
  }));

  // Standings
  const stT = host.querySelector("#st-tourn"); if (stT) stT.onchange = () => { state.adminTournamentId = stT.value; renderAdminPanel(false); };

  // Users & Roles
  const btnRole = host.querySelector("#btn-assign-role"); if (btnRole) btnRole.onclick = () => openAssignRoleModal();
  host.querySelectorAll("[data-promote-user]").forEach((b) => b.onclick = () => openAssignRoleModal(state.adminUsers.find((u) => u.id === b.dataset.promoteUser)));
  host.querySelectorAll("[data-toggle-admin]").forEach((b) => b.onclick = async () => {
    const ap = state.adminProfiles.find((x) => x.uid === b.dataset.toggleAdmin);
    if (!ap || ap.uid === state.user?.uid) return;
    const next = ap.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
    try {
      await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "adminProfiles", ap.uid), { status: next, updatedAt: state.fb.fsMod.serverTimestamp() });
      await writeAudit("ADMIN_STATUS", "ADMIN_PROFILE", ap.uid, next);
      await loadAdminDatasets(); renderAdminPanel(false);
    } catch (err) { toast(err.message || "Update failed."); }
  });
  host.querySelectorAll("[data-toggle-user]").forEach((b) => b.onclick = async () => {
    const u = state.adminUsers.find((x) => x.id === b.dataset.toggleUser);
    if (!u) return;
    const next = (u.accountStatus || u.status || "ACTIVE") === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
    try {
      await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "users", u.id), { accountStatus: next, status: next, updatedAt: state.fb.fsMod.serverTimestamp() });
      await writeAudit("USER_STATUS", "USER", u.id, next);
      await loadAdminDatasets(); renderAdminPanel(false); toast(`User → ${next}`);
    } catch (err) { toast(err.message || "Update failed."); }
  });

  // Predictions
  const btnPs = host.querySelector("#btn-ps-save");
  if (btnPs) btnPs.onclick = async () => {
    const exactScorePoints = Math.max(0, Math.min(50, parseInt(host.querySelector("#ps-exact").value || "5", 10)));
    const correctOutcomePoints = Math.max(0, Math.min(50, parseInt(host.querySelector("#ps-outcome").value || "2", 10)));
    try {
      await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "predictionSettings", "global"), {
        exactScorePoints, correctOutcomePoints, updatedAt: state.fb.fsMod.serverTimestamp()
      });
      state.predictionSettings = { exactScorePoints, correctOutcomePoints };
      await writeAudit("PREDICTION_SETTINGS", "PREDICTIONS", "global", `Exact ${exactScorePoints} / Win ${correctOutcomePoints}`);
      toast("Prediction rules saved!");
    } catch (err) { toast(err.message || "Save failed."); }
  };
  const btnScore = host.querySelector("#btn-score-finished");
  if (btnScore) btnScore.onclick = async () => {
    let scored = 0;
    const { exactScorePoints, correctOutcomePoints } = state.predictionSettings;
    for (const p of state.predictions) {
      if (p.calculationStatus === "SCORED") continue;
      const m = state.matches.find((x) => x.id === p.matchId && ["FINISHED", "FULL_TIME"].includes(String(x.status).toUpperCase()));
      if (!m) continue;
      const hs = Number(m.homeScore || 0); const as = Number(m.awayScore || 0);
      const actualOutcome = hs > as ? "HOME_WIN" : hs < as ? "AWAY_WIN" : "DRAW";
      const exactScoreHit = Number(p.predictedHomeScore) === hs && Number(p.predictedAwayScore) === as;
      const outcomeHit = p.outcome === actualOutcome;
      const pointsAwarded = exactScoreHit ? Number(exactScorePoints) : outcomeHit ? Number(correctOutcomePoints) : 0;
      try {
        await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "predictions", p.id), {
          pointsAwarded, outcomeHit, exactScoreHit,
          calculationStatus: "SCORED", calculationVersion: Number(p.calculationVersion || 1) + 1,
          locked: true, lockedAt: state.fb.fsMod.serverTimestamp(), updatedAt: state.fb.fsMod.serverTimestamp()
        });
        scored++;
      } catch { /* skip */ }
    }
    await loadAllCloudData(); renderAdminPanel(false); toast(`Scored ${scored} predictions.`);
  };

  // News
  const addNews = host.querySelector("#btn-add-news"); if (addNews) addNews.onclick = () => openNewsModal();
  host.querySelectorAll("[data-edit-news]").forEach((b) => b.onclick = () => openNewsModal(state.news.find((n) => n.id === b.dataset.editNews)));
  host.querySelectorAll("[data-news-status]").forEach((b) => b.onclick = async () => {
    const [id, status] = b.dataset.newsStatus.split(":");
    await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "platformNews", id), { status, updatedAt: state.fb.fsMod.serverTimestamp() });
    await writeAudit("NEWS_STATUS", "NEWS", id, status);
    await loadAdminDatasets(); renderAdminPanel(false);
  });
  host.querySelectorAll("[data-del-news]").forEach((b) => b.onclick = () => confirmDialog("Delete Article?", "Delete permanently?", "Delete", async () => {
    await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "platformNews", b.dataset.delNews));
    await loadAdminDatasets(); renderAdminPanel(false);
  }));

  // Media
  const addMed = host.querySelector("#btn-add-media"); if (addMed) addMed.onclick = () => openMediaModal();
  host.querySelectorAll("[data-media-status]").forEach((b) => b.onclick = async () => {
    const [id, status] = b.dataset.mediaStatus.split(":");
    await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "platformMedia", id), { status });
    await loadAdminDatasets(); renderAdminPanel(false);
  });
  host.querySelectorAll("[data-del-media]").forEach((b) => b.onclick = () => confirmDialog("Delete Media?", "Delete permanently?", "Delete", async () => {
    await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "platformMedia", b.dataset.delMedia));
    await loadAdminDatasets(); renderAdminPanel(false);
  }));

  // Ads
  const addAd = host.querySelector("#btn-add-ad"); if (addAd) addAd.onclick = () => openAdModal();
  host.querySelectorAll("[data-edit-ad]").forEach((b) => b.onclick = () => openAdModal(state.ads.find((a) => a.id === b.dataset.editAd)));
  host.querySelectorAll("[data-ad-status]").forEach((b) => b.onclick = async () => {
    const [id, status] = b.dataset.adStatus.split(":");
    await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "platformAds", id), { status, updatedAt: state.fb.fsMod.serverTimestamp() });
    await writeAudit("AD_STATUS", "AD", id, status);
    await loadAdminDatasets(); renderAdminPanel(false);
  });
  host.querySelectorAll("[data-del-ad]").forEach((b) => b.onclick = () => confirmDialog("Delete Ad?", "Delete permanently?", "Delete", async () => {
    await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "platformAds", b.dataset.delAd));
    await loadAdminDatasets(); renderAdminPanel(false);
  }));

  // Broadcasts
  const btnBc = host.querySelector("#btn-bc-send");
  if (btnBc) btnBc.onclick = async () => {
    const title = host.querySelector("#bc-title").value.trim();
    const body = host.querySelector("#bc-body").value.trim();
    if (title.length < 2 || body.length < 2) return toast("Enter title & message.");
    const id = newId("bc");
    try {
      await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "broadcastNotifications", id), {
        title: title.slice(0, 120), body: body.slice(0, 500),
        category: host.querySelector("#bc-cat").value,
        audience: host.querySelector("#bc-aud").value,
        createdBy: state.user.uid,
        createdAt: state.fb.fsMod.serverTimestamp()
      });
      await writeAudit("BROADCAST_SENT", "NOTIFICATION", id, title);
      await loadAllCloudData(); renderAdminPanel(false); toast("Broadcast sent!");
    } catch (err) { toast(err.message || "Broadcast failed."); }
  };

  // Reports
  host.querySelectorAll("[data-rep-status]").forEach((b) => b.onclick = async () => {
    const [id, status] = b.dataset.repStatus.split(":");
    await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "contentReports", id), {
      status, resolutionNote: `Marked ${status} from iPhone Control Center`, updatedAt: state.fb.fsMod.serverTimestamp()
    });
    await loadAdminDatasets(); renderAdminPanel(false); toast(`Report → ${status}`);
  });

  // AI Studio
  const btnAi = host.querySelector("#btn-ai-create");
  if (btnAi) btnAi.onclick = async () => {
    const name = host.querySelector("#ai-name").value.trim();
    const prompt = host.querySelector("#ai-prompt").value.trim();
    const featureType = host.querySelector("#ai-type").value;
    if (name.length < 2 || prompt.length < 3) return toast("Enter feature name & prompt.");
    const id = newId("aif");
    const spec = JSON.stringify({ name, featureType, prompt, platform: "CROSS_PLATFORM", generatedAt: new Date().toISOString() }, null, 2);
    try {
      await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "aiFeatures", id), {
        name: name.slice(0, 100), featureType, prompt: prompt.slice(0, 2000),
        status: "DRAFT", version: 1, generatedFiles: spec,
        createdBy: state.user.uid,
        createdAt: state.fb.fsMod.serverTimestamp(), updatedAt: state.fb.fsMod.serverTimestamp()
      });
      await writeAudit("AI_FEATURE_CREATED", "AI_FEATURE", id, name);
      await loadAdminDatasets(); renderAdminPanel(false); toast("Feature draft saved!");
    } catch (err) { toast(err.message || "Could not create feature."); }
  };
  host.querySelectorAll("[data-ai-status]").forEach((b) => b.onclick = async () => {
    const [id, status] = b.dataset.aiStatus.split(":");
    try {
      await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "aiFeatures", id), { status, updatedAt: state.fb.fsMod.serverTimestamp() });
      await writeAudit("AI_FEATURE_STATUS", "AI_FEATURE", id, status);
      await loadAdminDatasets(); renderAdminPanel(false); toast(`Feature → ${status}`);
    } catch (err) { toast(err.message || "Update failed."); }
  });
  host.querySelectorAll("[data-ai-del]").forEach((b) => b.onclick = () => confirmDialog("Delete Feature?", "Delete permanently?", "Delete", async () => {
    await state.fb.fsMod.deleteDoc(state.fb.fsMod.doc(state.fb.db, "aiFeatures", b.dataset.aiDel));
    await loadAdminDatasets(); renderAdminPanel(false);
  }));

  // Settings
  const btnSet = host.querySelector("#btn-set-save");
  if (btnSet) btnSet.onclick = async () => {
    const payload = {
      platformName: host.querySelector("#set-name").value.trim().slice(0, 60) || "SG Football",
      tagline: host.querySelector("#set-tagline").value.trim().slice(0, 100) || "Live. Score. Enjoy.",
      sessionTimeoutMinutes: Math.max(5, Math.min(1440, parseInt(host.querySelector("#set-timeout").value || "60", 10))),
      maintenanceMode: host.querySelector("#set-maint").checked,
      allowNewRegistrations: host.querySelector("#set-reg").checked,
      allowTournamentCreation: host.querySelector("#set-tourn").checked,
      requireTwoFactorForAdmins: host.querySelector("#set-2fa").checked,
      updatedAt: state.fb.fsMod.serverTimestamp()
    };
    try {
      await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "platformSettings", "global"), payload);
      state.platformSettings = payload;
      await writeAudit("SETTINGS_UPDATED", "SETTINGS", "global", payload.platformName);
      toast("Global settings saved!");
    } catch (err) { toast(err.message || "Save failed."); }
  };
}

// ---------- DEDICATED MODAL EDITORS ----------
async function updateMatchDoc(m, patch, auditAction) {
  try {
    await state.fb.fsMod.updateDoc(state.fb.fsMod.doc(state.fb.db, "tournaments", m.tournamentId, "matches", m.matchId), {
      ...patch, updatedAt: state.fb.fsMod.serverTimestamp()
    });
    await writeAudit(auditAction, "MATCH", m.matchId, JSON.stringify(patch).slice(0, 200));
    await loadMatchesForTournaments(state.tournaments.slice(0, 12));
    toast("Match updated!");
    renderAdminPanel(false);
    state.renderFn();
  } catch (err) { toast(err.message || "Match update failed."); }
}

function openScheduleMatchModal() {
  if (!state.tournaments.length) return toast("Create a tournament first.");
  if (state.teams.length < 2) return toast("Add at least 2 teams first.");
  openActionModal("Schedule New Match", `
    <label class="label">Tournament</label><select class="input" id="sm-tourn">${state.tournaments.map((t) => `<option value="${esc(t.id)}">${esc(t.name)}</option>`).join("")}</select>
    <div class="grid-2">
      <div class="col"><label class="label">Home Team</label><select class="input" id="sm-home">${state.teams.map((t) => `<option value="${esc(t.id)}">${esc(t.name)}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Away Team</label><select class="input" id="sm-away">${state.teams.map((t, i) => `<option value="${esc(t.id)}" ${i === 1 ? "selected" : ""}>${esc(t.name)}</option>`).join("")}</select></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Date</label><input type="date" class="input" id="sm-date" value="${new Date().toISOString().slice(0, 10)}" /></div>
      <div class="col"><label class="label">Time</label><input type="time" class="input" id="sm-time" value="16:00" /></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Round</label><input class="input" id="sm-round" value="Matchday 1" /></div>
      <div class="col"><label class="label">Group</label><input class="input" id="sm-group" placeholder="Group A" /></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Venue</label><input class="input" id="sm-venue" placeholder="Stadium Name" /></div>
      <div class="col"><label class="label">Referee</label><input class="input" id="sm-ref" placeholder="Referee Name" /></div>
    </div>
    <button type="button" class="btn-primary full-width" id="btn-sm-save">Schedule Match</button>
  `, (el) => {
    el.querySelector("#btn-sm-save").onclick = async () => {
      const t = state.tournaments.find((x) => x.id === el.querySelector("#sm-tourn").value);
      const h = state.teams.find((x) => x.id === el.querySelector("#sm-home").value);
      const a = state.teams.find((x) => x.id === el.querySelector("#sm-away").value);
      if (!t || !h || !a || h.id === a.id) return toast("Select two different teams.");
      const mid = newId("match");
      try {
        await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "tournaments", t.id, "matches", mid), {
          ownerId: t.ownerId || state.user.uid,
          memberUids: Array.isArray(t.memberUids) && t.memberUids.length ? t.memberUids : [t.ownerId || state.user.uid],
          visibility: t.visibility || "PUBLIC",
          tournamentId: t.id,
          homeTeamId: h.id, homeTeamName: h.name, homeShort: String(h.shortName || h.name).slice(0, 8), homeColorHex: h.primaryColorHex || "#00A8FF",
          awayTeamId: a.id, awayTeamName: a.name, awayShort: String(a.shortName || a.name).slice(0, 8), awayColorHex: a.primaryColorHex || "#FF1493",
          homeScore: 0, awayScore: 0,
          roundName: el.querySelector("#sm-round").value.trim().slice(0, 60) || "Matchday 1",
          roundOrder: 1, matchday: 1,
          groupName: el.querySelector("#sm-group").value.trim().slice(0, 16),
          kickoffDate: el.querySelector("#sm-date").value,
          kickoffTime: el.querySelector("#sm-time").value,
          venue: el.querySelector("#sm-venue").value.trim().slice(0, 100),
          referee: el.querySelector("#sm-ref").value.trim().slice(0, 80),
          status: "SCHEDULED", matchPhase: "NOT_STARTED", minute: 0,
          createdAt: state.fb.fsMod.serverTimestamp(), updatedAt: state.fb.fsMod.serverTimestamp()
        });
        await writeAudit("MATCH_SCHEDULED", "MATCH", mid, `${h.name} vs ${a.name}`);
        closeActionModal();
        await loadMatchesForTournaments(state.tournaments.slice(0, 12));
        toast("Match scheduled!");
        renderAdminPanel(false); state.renderFn();
      } catch (err) { toast(err.message || "Schedule failed."); }
    };
  });
}

function openEditMatchModal(id) {
  const m = state.matches.find((x) => x.id === id);
  if (!m) return;
  openActionModal("Edit Match Details", `
    <div class="grid-2">
      <div class="col"><label class="label">Home Team</label><select class="input" id="em-home">${state.teams.map((t) => `<option value="${esc(t.id)}" ${t.id === m.homeTeamId ? "selected" : ""}>${esc(t.name)}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Away Team</label><select class="input" id="em-away">${state.teams.map((t) => `<option value="${esc(t.id)}" ${t.id === m.awayTeamId ? "selected" : ""}>${esc(t.name)}</option>`).join("")}</select></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Date</label><input type="date" class="input" id="em-date" value="${esc(m.kickoffDate || "")}" /></div>
      <div class="col"><label class="label">Time</label><input type="time" class="input" id="em-time" value="${esc(m.kickoffTime || "")}" /></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Round</label><input class="input" id="em-round" value="${esc(m.roundName || "")}" /></div>
      <div class="col"><label class="label">Matchday</label><input type="number" class="input" id="em-md" min="0" max="100" value="${esc(m.matchday ?? 1)}" /></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Group</label><input class="input" id="em-group" value="${esc(m.groupName || "")}" /></div>
      <div class="col"><label class="label">Venue</label><input class="input" id="em-venue" value="${esc(m.venue || "")}" /></div>
    </div>
    <label class="label">Referee</label><input class="input" id="em-ref" value="${esc(m.referee || "")}" />
    <div class="grid-2">
      <div class="col"><label class="label">Status</label><select class="input" id="em-status">${MATCH_STATUSES.map((s) => `<option value="${s}" ${m.status === s ? "selected" : ""}>${s}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Phase</label><select class="input" id="em-phase">${MATCH_PHASES.map((p) => `<option value="${p}" ${m.matchPhase === p ? "selected" : ""}>${p}</option>`).join("")}</select></div>
    </div>
    <button type="button" class="btn-primary full-width" id="btn-em-save">Save Changes</button>
  `, (el) => {
    el.querySelector("#btn-em-save").onclick = async () => {
      const h = state.teams.find((x) => x.id === el.querySelector("#em-home").value);
      const a = state.teams.find((x) => x.id === el.querySelector("#em-away").value);
      const patch = {
        kickoffDate: el.querySelector("#em-date").value,
        kickoffTime: el.querySelector("#em-time").value,
        roundName: el.querySelector("#em-round").value.trim().slice(0, 60) || "Matchday",
        matchday: Math.max(0, Math.min(100, parseInt(el.querySelector("#em-md").value || "1", 10))),
        groupName: el.querySelector("#em-group").value.trim().slice(0, 16),
        venue: el.querySelector("#em-venue").value.trim().slice(0, 100),
        referee: el.querySelector("#em-ref").value.trim().slice(0, 80),
        status: el.querySelector("#em-status").value,
        matchPhase: el.querySelector("#em-phase").value
      };
      if (h) { patch.homeTeamId = h.id; patch.homeTeamName = h.name; patch.homeShort = String(h.shortName || h.name).slice(0, 8); }
      if (a) { patch.awayTeamId = a.id; patch.awayTeamName = a.name; patch.awayShort = String(a.shortName || a.name).slice(0, 8); }
      closeActionModal();
      await updateMatchDoc(m, patch, "MATCH_EDITED");
    };
  });
}

function openCountryModal(existing = null) {
  openActionModal(existing ? "Edit Country" : "Add Country", `
    <label class="label">Country Name *</label><input class="input" id="c-name" value="${esc(existing?.name || "")}" placeholder="Spain" />
    <div class="grid-2">
      <div class="col"><label class="label">ISO Code (2-4) *</label><input class="input" id="c-code" maxlength="4" value="${esc(existing?.countryCode || "")}" placeholder="ES" /></div>
      <div class="col"><label class="label">FIFA Code</label><input class="input" id="c-fifa" maxlength="4" value="${esc(existing?.fifaCode || "")}" placeholder="ESP" /></div>
    </div>
    <label class="label">Status</label><select class="input" id="c-status"><option value="ACTIVE" ${existing?.status !== "INACTIVE" ? "selected" : ""}>ACTIVE</option><option value="INACTIVE" ${existing?.status === "INACTIVE" ? "selected" : ""}>INACTIVE</option></select>
    ${optUploadField("c-flag-file", "c-flag-url", "Flag Image", existing?.flagUrl || "")}
    ${optUploadField("c-fa-file", "c-fa-url", "FA Logo", existing?.associationLogoUrl || "")}
    <button type="button" class="btn-primary full-width" id="btn-c-save">${existing ? "Save Country" : "Add Country"}</button>
  `, (el) => {
    el.querySelector("#btn-c-save").onclick = async () => {
      const name = el.querySelector("#c-name").value.trim();
      const countryCode = el.querySelector("#c-code").value.trim().toUpperCase();
      if (name.length < 2 || countryCode.length < 2) return toast("Enter valid name & ISO code.");
      const cid = existing?.id || safeId(countryCode, "country");
      try {
        const flagUrl = await resolveImageUrl(el, "c-flag-file", "c-flag-url", "countries", `${cid}_flag`);
        const associationLogoUrl = await resolveImageUrl(el, "c-fa-file", "c-fa-url", "countries", `${cid}_fa`);
        const payload = {
          countryId: cid, name: name.slice(0, 80), countryCode: countryCode.slice(0, 4),
          fifaCode: el.querySelector("#c-fifa").value.trim().toUpperCase().slice(0, 4),
          flagUrl, associationLogoUrl,
          status: el.querySelector("#c-status").value,
          createdBy: existing?.createdBy || state.user.uid,
          createdAt: existing?.createdAt || state.fb.fsMod.serverTimestamp(),
          updatedAt: state.fb.fsMod.serverTimestamp()
        };
        await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "countries", cid), payload);
        await writeAudit(existing ? "COUNTRY_UPDATED" : "COUNTRY_CREATED", "COUNTRY", cid, name);
        closeActionModal(); await loadAllCloudData(); await loadAdminDatasets(); renderAdminPanel(false); toast("Country saved!");
      } catch (err) { toast(err.message || "Save failed."); }
    };
  });
}

function openTeamModal(existing = null) {
  const cs = getAdminCountries();
  openActionModal(existing ? "Edit Team" : "Add Global Team", `
    <label class="label">Team Name *</label><input class="input" id="t-name" value="${esc(existing?.name || "")}" placeholder="FC Barcelona" />
    <div class="grid-2">
      <div class="col"><label class="label">Short Name (2-8) *</label><input class="input" id="t-short" maxlength="8" value="${esc(existing?.shortName || "")}" placeholder="BAR" /></div>
      <div class="col"><label class="label">Founded Year</label><input type="number" class="input" id="t-year" value="${esc(existing?.foundedYear || 1900)}" /></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Type</label><select class="input" id="t-type">${TEAM_TYPES.map((v) => `<option value="${v}" ${existing?.teamType === v ? "selected" : ""}>${v}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Category</label><select class="input" id="t-cat">${TEAM_CATEGORIES.map((v) => `<option value="${v}" ${existing?.category === v ? "selected" : ""}>${v}</option>`).join("")}</select></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Country</label><select class="input" id="t-country"><option value="">Global / None</option>${cs.map((c) => `<option value="${esc(c.id)}" ${existing?.countryId === c.id ? "selected" : ""}>${esc(c.name)}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Status</label><select class="input" id="t-status"><option value="ACTIVE" ${(existing?.status || "ACTIVE") === "ACTIVE" ? "selected" : ""}>ACTIVE</option><option value="INACTIVE" ${existing?.status === "INACTIVE" ? "selected" : ""}>INACTIVE</option><option value="SUSPENDED" ${existing?.status === "SUSPENDED" ? "selected" : ""}>SUSPENDED</option></select></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">City</label><input class="input" id="t-city" value="${esc(existing?.city || "")}" /></div>
      <div class="col"><label class="label">Stadium</label><input class="input" id="t-stadium" value="${esc(existing?.stadium || "")}" /></div>
    </div>
    ${optUploadField("t-logo-file", "t-logo-url", "Team Logo", existing?.logoUrl || "")}
    ${optUploadField("t-cover-file", "t-cover-url", "Cover Image", existing?.coverImageUrl || "")}
    <button type="button" class="btn-primary full-width" id="btn-t-save">${existing ? "Save Team" : "Create Team"}</button>
  `, (el) => {
    el.querySelector("#btn-t-save").onclick = async () => {
      const name = el.querySelector("#t-name").value.trim();
      const shortName = el.querySelector("#t-short").value.trim().toUpperCase();
      if (name.length < 2 || shortName.length < 2) return toast("Enter valid team name & short name.");
      const cId = el.querySelector("#t-country").value;
      const cObj = cs.find((x) => x.id === cId);
      const dup = !existing && state.teams.some((x) => (x.name || "").toLowerCase() === name.toLowerCase() && (x.countryId || "") === cId);
      if (dup) toast("Heads up: team with this name already exists in this country.");
      const tid = existing?.id || newId("team");
      try {
        const logoUrl = await resolveImageUrl(el, "t-logo-file", "t-logo-url", "teams", `${tid}_logo`);
        const coverImageUrl = await resolveImageUrl(el, "t-cover-file", "t-cover-url", "teams", `${tid}_cover`);
        await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "teams", tid), {
          ownerId: existing?.ownerId || state.user.uid,
          managerUid: existing?.managerUid || state.user.uid,
          managerUids: Array.isArray(existing?.managerUids) && existing.managerUids.length ? existing.managerUids : [existing?.ownerId || state.user.uid],
          managerName: existing?.managerName || String(state.user.displayName || state.user.email || "Manager").slice(0, 80),
          name: name.slice(0, 80), shortName: shortName.slice(0, 8),
          teamType: el.querySelector("#t-type").value,
          category: el.querySelector("#t-cat").value,
          status: el.querySelector("#t-status").value,
          countryId: cId, country: cObj?.name || existing?.country || "",
          city: el.querySelector("#t-city").value.trim().slice(0, 80),
          stadium: el.querySelector("#t-stadium").value.trim().slice(0, 120),
          foundedYear: Math.max(0, Math.min(2100, parseInt(el.querySelector("#t-year").value || "0", 10))),
          logoUrl, coverImageUrl,
          primaryColorHex: existing?.primaryColorHex || "#00A8FF",
          secondaryColorHex: existing?.secondaryColorHex || "#161D29",
          followerUids: Array.isArray(existing?.followerUids) ? existing.followerUids : [],
          followerCount: typeof existing?.followerCount === "number" ? existing.followerCount : 0,
          createdBy: existing?.createdBy || state.user.uid,
          createdAt: existing?.createdAt || state.fb.fsMod.serverTimestamp(),
          updatedAt: state.fb.fsMod.serverTimestamp()
        });
        await writeAudit(existing ? "TEAM_UPDATED" : "TEAM_CREATED", "TEAM", tid, name);
        closeActionModal(); await loadAllCloudData(); renderAdminPanel(false); toast("Team saved!");
      } catch (err) { toast(err.message || "Save failed."); }
    };
  });
}

function openPlayerModal(existing = null) {
  const cs = getAdminCountries();
  openActionModal(existing ? "Edit / Transfer Player" : "Add Global Player", `
    <label class="label">Full Name *</label><input class="input" id="p-name" value="${esc(existing?.fullName || "")}" placeholder="Lamine Yamal" />
    <div class="grid-2">
      <div class="col"><label class="label">Position</label><select class="input" id="p-pos">${PLAYER_POSITIONS.map((v) => `<option value="${v}" ${(existing?.primaryPosition || existing?.position || "CM") === v ? "selected" : ""}>${v}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Shirt # (1-99)</label><input type="number" min="1" max="99" class="input" id="p-num" value="${esc(existing?.shirtNumber || 10)}" /></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Nationality</label><select class="input" id="p-nat"><option value="">None</option>${cs.map((c) => `<option value="${esc(c.id)}" ${existing?.nationalityCountryId === c.id ? "selected" : ""}>${esc(c.name)}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Status</label><select class="input" id="p-status">${PLAYER_STATUSES.map((s) => `<option value="${s}" ${(existing?.status || "ACTIVE") === s ? "selected" : ""}>${s}</option>`).join("")}</select></div>
    </div>
    <label class="label">Current Team (Transfer preserves history)</label>
    <select class="input" id="p-team"><option value="">Free Agent / Unassigned</option>${state.teams.map((t) => `<option value="${esc(t.id)}" ${(existing?.currentTeamId || existing?.teamId) === t.id ? "selected" : ""}>${esc(t.name)}</option>`).join("")}</select>
    <div class="grid-2">
      <div class="col"><label class="label">Date of Birth</label><input type="date" class="input" id="p-dob" value="${esc(existing?.dateOfBirth || "")}" /></div>
      <div class="col"><label class="label">Secondary Pos</label><select class="input" id="p-pos2"><option value="">None</option>${PLAYER_POSITIONS.map((v) => `<option value="${v}" ${existing?.secondaryPosition === v ? "selected" : ""}>${v}</option>`).join("")}</select></div>
    </div>
    <label class="label">Biography</label><textarea class="input" id="p-bio">${esc(existing?.biography || existing?.bio || "")}</textarea>
    ${optUploadField("p-photo-file", "p-photo-url", "Player Photo", existing?.photoUrl || "")}
    <button type="button" class="btn-primary full-width" id="btn-p-save">${existing ? "Save Player" : "Create Player"}</button>
  `, (el) => {
    el.querySelector("#btn-p-save").onclick = async () => {
      const fullName = el.querySelector("#p-name").value.trim();
      if (fullName.length < 2) return toast("Enter player full name.");
      const pid = existing?.id || newId("player");
      const newTeamId = el.querySelector("#p-team").value;
      const newTeam = state.teams.find((t) => t.id === newTeamId);
      const oldTeamId = existing?.currentTeamId || existing?.teamId || "";
      const natId = el.querySelector("#p-nat").value;
      const natObj = cs.find((c) => c.id === natId);
      const pos = el.querySelector("#p-pos").value;
      const shirtNumber = Math.max(1, Math.min(99, parseInt(el.querySelector("#p-num").value || "10", 10)));
      try {
        const photoUrl = await resolveImageUrl(el, "p-photo-file", "p-photo-url", "players", `${pid}_photo`);
        const bio = el.querySelector("#p-bio").value.trim().slice(0, 2000);
        await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "players", pid), {
          ownerId: existing?.ownerId || state.user.uid,
          fullName: fullName.slice(0, 80), position: pos, primaryPosition: pos,
          secondaryPosition: el.querySelector("#p-pos2").value,
          shirtNumber,
          teamId: newTeamId, currentTeamId: newTeamId, teamName: newTeam?.name || "",
          nationalityCountryId: natId, nationality: natObj?.name || existing?.nationality || "",
          dateOfBirth: el.querySelector("#p-dob").value,
          photoUrl, bio, biography: bio,
          status: el.querySelector("#p-status").value,
          createdAt: existing?.createdAt || state.fb.fsMod.serverTimestamp(),
          updatedAt: state.fb.fsMod.serverTimestamp()
        });
        // Preserve transfer history in teamPlayers
        if (oldTeamId && oldTeamId !== newTeamId) {
          await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "teamPlayers", `${oldTeamId}_${pid}`), {
            ownerId: existing?.ownerId || state.user.uid, teamId: oldTeamId, playerId: pid,
            active: false, leftDate: new Date().toISOString().slice(0, 10),
            updatedAt: state.fb.fsMod.serverTimestamp()
          }, { merge: true }).catch(() => {});
        }
        if (newTeamId) {
          await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "teamPlayers", `${newTeamId}_${pid}`), {
            ownerId: existing?.ownerId || state.user.uid, teamId: newTeamId, playerId: pid,
            teamName: newTeam?.name || "", playerName: fullName.slice(0, 80),
            photoUrl, nationality: natObj?.name || "", shirtNumber, position: pos,
            active: true, joinedDate: new Date().toISOString().slice(0, 10),
            updatedAt: state.fb.fsMod.serverTimestamp()
          }, { merge: true }).catch(() => {});
        }
        await writeAudit(oldTeamId && oldTeamId !== newTeamId ? "PLAYER_TRANSFERRED" : (existing ? "PLAYER_UPDATED" : "PLAYER_CREATED"), "PLAYER", pid, `${fullName} -> ${newTeam?.name || "Free Agent"}`);
        closeActionModal(); await loadAllCloudData(); renderAdminPanel(false); toast("Player saved!");
      } catch (err) { toast(err.message || "Save failed."); }
    };
  });
}

function openCompetitionModal(existing = null) {
  openActionModal(existing ? "Edit Competition" : "Add Competition", `
    <label class="label">Name *</label><input class="input" id="cm-name" value="${esc(existing?.name || "")}" />
    <div class="grid-2">
      <div class="col"><label class="label">Short Name *</label><input class="input" id="cm-short" maxlength="16" value="${esc(existing?.shortName || "")}" /></div>
      <div class="col"><label class="label">Season</label><input class="input" id="cm-season" value="${esc(existing?.season || "2026")}" /></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Country</label><input class="input" id="cm-country" value="${esc(existing?.country || "")}" /></div>
      <div class="col"><label class="label">Status</label><select class="input" id="cm-status">${["ACTIVE", "UPCOMING", "ARCHIVED"].map((s) => `<option value="${s}" ${(existing?.status || "ACTIVE") === s ? "selected" : ""}>${s}</option>`).join("")}</select></div>
    </div>
    <button type="button" class="btn-primary full-width" id="btn-cm-save">Save Competition</button>
  `, (el) => {
    el.querySelector("#btn-cm-save").onclick = async () => {
      const name = el.querySelector("#cm-name").value.trim();
      const shortName = el.querySelector("#cm-short").value.trim();
      if (name.length < 2 || shortName.length < 2) return toast("Enter valid name & short name.");
      const id = existing?.id || safeId(shortName, "comp");
      await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "competitions", id), {
        name: name.slice(0, 100), shortName: shortName.slice(0, 16),
        country: el.querySelector("#cm-country").value.trim().slice(0, 60),
        season: el.querySelector("#cm-season").value.trim().slice(0, 24),
        status: el.querySelector("#cm-status").value,
        createdAt: existing?.createdAt || state.fb.fsMod.serverTimestamp(),
        updatedAt: state.fb.fsMod.serverTimestamp()
      });
      closeActionModal(); await loadAllCloudData(); renderAdminPanel(false); toast("Competition saved!");
    };
  });
}

function openRefereeModal(existing = null) {
  openActionModal(existing ? "Edit Referee" : "Add Referee", `
    <label class="label">Full Name *</label><input class="input" id="rf-name" value="${esc(existing?.fullName || "")}" />
    <div class="grid-2">
      <div class="col"><label class="label">Nationality</label><input class="input" id="rf-nat" value="${esc(existing?.nationality || "")}" /></div>
      <div class="col"><label class="label">License</label><input class="input" id="rf-lic" value="${esc(existing?.licenseLevel || "FIFA")}" /></div>
    </div>
    <label class="label">Status</label><select class="input" id="rf-status">${["AVAILABLE", "ASSIGNED", "UNAVAILABLE"].map((s) => `<option value="${s}" ${(existing?.status || "AVAILABLE") === s ? "selected" : ""}>${s}</option>`).join("")}</select>
    <button type="button" class="btn-primary full-width" id="btn-rf-save">Save Referee</button>
  `, (el) => {
    el.querySelector("#btn-rf-save").onclick = async () => {
      const fullName = el.querySelector("#rf-name").value.trim();
      if (fullName.length < 2) return toast("Enter referee name.");
      const id = existing?.id || newId("ref");
      await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "referees", id), {
        fullName: fullName.slice(0, 80),
        nationality: el.querySelector("#rf-nat").value.trim().slice(0, 60),
        licenseLevel: el.querySelector("#rf-lic").value.trim().slice(0, 60),
        status: el.querySelector("#rf-status").value,
        createdAt: existing?.createdAt || state.fb.fsMod.serverTimestamp(),
        updatedAt: state.fb.fsMod.serverTimestamp()
      });
      closeActionModal(); await loadAllCloudData(); renderAdminPanel(false); toast("Referee saved!");
    };
  });
}

function openAssignRoleModal(userObj = null) {
  openActionModal("Assign Admin Role", `
    <label class="label">User UID *</label><input class="input" id="ar-uid" value="${esc(userObj?.id || "")}" placeholder="Firebase User UID" />
    <label class="label">Display Name *</label><input class="input" id="ar-name" value="${esc(userObj?.displayName || "")}" placeholder="Full Name" />
    <label class="label">Email</label><input class="input" id="ar-email" value="${esc(userObj?.email || "")}" />
    <label class="label">Role</label><select class="input" id="ar-role">${ADMIN_ROLES.map((r) => `<option value="${r}">${r}</option>`).join("")}</select>
    <button type="button" class="btn-primary full-width" id="btn-ar-save">Assign Role</button>
  `, (el) => {
    el.querySelector("#btn-ar-save").onclick = async () => {
      const uid = el.querySelector("#ar-uid").value.trim();
      const displayName = el.querySelector("#ar-name").value.trim();
      if (!uid || !displayName) return toast("Enter UID & display name.");
      if (uid === state.user?.uid) return toast("Cannot modify your own admin role.");
      const role = el.querySelector("#ar-role").value;
      try {
        await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "adminProfiles", uid), {
          uid, displayName: displayName.slice(0, 80),
          email: el.querySelector("#ar-email").value.trim().slice(0, 160),
          role, status: "ACTIVE",
          permissions: role === "SUPER_ADMIN" ? ["ALL"] : ["MANAGE_TOURNAMENTS", "MANAGE_DATA", "MANAGE_CONTENT"],
          createdAt: state.fb.fsMod.serverTimestamp(), updatedAt: state.fb.fsMod.serverTimestamp()
        });
        await writeAudit("ADMIN_ROLE_ASSIGNED", "ADMIN_PROFILE", uid, role);
        closeActionModal(); await loadAdminDatasets(); renderAdminPanel(false); toast("Role assigned!");
      } catch (err) { toast(err.message || "Assign failed."); }
    };
  });
}

function openNewsModal(existing = null) {
  openActionModal(existing ? "Edit Article" : "Publish News Article", `
    <label class="label">Headline *</label><input class="input" id="nw-title" value="${esc(existing?.title || "")}" />
    <div class="grid-2">
      <div class="col"><label class="label">Category</label><input class="input" id="nw-cat" value="${esc(existing?.category || "NEWS")}" /></div>
      <div class="col"><label class="label">Status</label><select class="input" id="nw-status">${["PUBLISHED", "DRAFT", "ARCHIVED"].map((s) => `<option value="${s}" ${(existing?.status || "PUBLISHED") === s ? "selected" : ""}>${s}</option>`).join("")}</select></div>
    </div>
    <label class="label">Summary</label><input class="input" id="nw-sum" value="${esc(existing?.summary || "")}" />
    <label class="label">Content *</label><textarea class="input" id="nw-content">${esc(existing?.content || "")}</textarea>
    <button type="button" class="btn-primary full-width" id="btn-nw-save">Save Article</button>
  `, (el) => {
    el.querySelector("#btn-nw-save").onclick = async () => {
      const title = el.querySelector("#nw-title").value.trim();
      const content = el.querySelector("#nw-content").value.trim();
      if (title.length < 2 || content.length < 2) return toast("Enter headline & content.");
      const id = existing?.id || newId("news");
      await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "platformNews", id), {
        title: title.slice(0, 140),
        summary: el.querySelector("#nw-sum").value.trim().slice(0, 300),
        content: content.slice(0, 4000),
        category: el.querySelector("#nw-cat").value.trim().slice(0, 40) || "NEWS",
        authorName: String(state.user.displayName || "SG Desk").slice(0, 80),
        status: el.querySelector("#nw-status").value,
        createdAt: existing?.createdAt || state.fb.fsMod.serverTimestamp(),
        updatedAt: state.fb.fsMod.serverTimestamp()
      });
      await writeAudit(existing ? "NEWS_UPDATED" : "NEWS_CREATED", "NEWS", id, title);
      closeActionModal(); await loadAdminDatasets(); renderAdminPanel(false); toast("Article saved!");
    };
  });
}

function openMediaModal() {
  openActionModal("Add Media Item", `
    <label class="label">Title *</label><input class="input" id="md-title" placeholder="Match Highlights" />
    <div class="grid-2">
      <div class="col"><label class="label">Type</label><select class="input" id="md-type"><option value="PHOTO">PHOTO</option><option value="VIDEO">VIDEO</option></select></div>
      <div class="col"><label class="label">Category</label><input class="input" id="md-cat" value="HIGHLIGHTS" /></div>
    </div>
    ${optUploadField("md-file", "md-url", "Media URL (HTTPS required)")}
    <button type="button" class="btn-primary full-width" id="btn-md-save">Save Media</button>
  `, (el) => {
    el.querySelector("#btn-md-save").onclick = async () => {
      const title = el.querySelector("#md-title").value.trim();
      const id = newId("media");
      try {
        const mediaUrl = await resolveImageUrl(el, "md-file", "md-url", "media", id);
        if (!mediaUrl) return toast("Provide an HTTPS URL or upload an image.");
        await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "platformMedia", id), {
          title: title.slice(0, 120),
          mediaType: el.querySelector("#md-type").value,
          category: el.querySelector("#md-cat").value.trim().slice(0, 40) || "GENERAL",
          mediaUrl, status: "APPROVED",
          uploaderName: String(state.user.displayName || "Admin").slice(0, 80),
          createdAt: state.fb.fsMod.serverTimestamp()
        });
        closeActionModal(); await loadAdminDatasets(); renderAdminPanel(false); toast("Media added!");
      } catch (err) { toast(err.message || "Media upload failed."); }
    };
  });
}

function openAdModal(existing = null) {
  openActionModal(existing ? "Edit Platform Ad" : "Create Platform Ad", `
    <label class="label">Campaign Title *</label><input class="input" id="ad-title" value="${esc(existing?.title || "")}" />
    <label class="label">Headline</label><input class="input" id="ad-head" value="${esc(existing?.headline || "")}" />
    <label class="label">Description</label><input class="input" id="ad-desc" value="${esc(existing?.description || "")}" />
    <div class="grid-2">
      <div class="col"><label class="label">Ad Type</label><select class="input" id="ad-type">${AD_TYPES.map((v) => `<option value="${v}" ${existing?.adType === v ? "selected" : ""}>${v}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Banner Size</label><select class="input" id="ad-size">${AD_SIZES.map((v) => `<option value="${v}" ${existing?.bannerSize === v ? "selected" : ""}>${v}</option>`).join("")}</select></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">Placement</label><select class="input" id="ad-place">${AD_PLACEMENTS.map((v) => `<option value="${v}" ${existing?.placement === v ? "selected" : ""}>${v}</option>`).join("")}</select></div>
      <div class="col"><label class="label">Status</label><select class="input" id="ad-status">${["ACTIVE", "PAUSED", "DRAFT", "ARCHIVED"].map((s) => `<option value="${s}" ${(existing?.status || "ACTIVE") === s ? "selected" : ""}>${s}</option>`).join("")}</select></div>
    </div>
    <div class="grid-2">
      <div class="col"><label class="label">CTA Label</label><input class="input" id="ad-cta" value="${esc(existing?.ctaText || "Learn More")}" /></div>
      <div class="col"><label class="label">Target URL (HTTPS)</label><input class="input" id="ad-target" value="${esc(existing?.targetUrl || "")}" placeholder="https://…" /></div>
    </div>
    ${optUploadField("ad-file", "ad-media", "Banner Image", existing?.mediaUrl || "")}
    <button type="button" class="btn-primary full-width" id="btn-ad-save">Save Campaign</button>
  `, (el) => {
    el.querySelector("#btn-ad-save").onclick = async () => {
      const title = el.querySelector("#ad-title").value.trim();
      if (title.length < 2) return toast("Enter ad title.");
      const id = existing?.id || newId("ad");
      try {
        const mediaUrl = await resolveImageUrl(el, "ad-file", "ad-media", "ads", id);
        await state.fb.fsMod.setDoc(state.fb.fsMod.doc(state.fb.db, "platformAds", id), {
          title: title.slice(0, 120),
          headline: el.querySelector("#ad-head").value.trim().slice(0, 120),
          description: el.querySelector("#ad-desc").value.trim().slice(0, 400),
          adType: el.querySelector("#ad-type").value,
          bannerSize: el.querySelector("#ad-size").value,
          mediaType: "IMAGE",
          mediaUrl,
          ctaText: el.querySelector("#ad-cta").value.trim().slice(0, 40),
          targetUrl: safeHttps(el.querySelector("#ad-target").value),
          placement: el.querySelector("#ad-place").value,
          status: el.querySelector("#ad-status").value,
          priority: existing?.priority || 50,
          impressions: existing?.impressions || 0,
          clicks: existing?.clicks || 0,
          createdBy: existing?.createdBy || state.user.uid,
          createdAt: existing?.createdAt || state.fb.fsMod.serverTimestamp(),
          updatedAt: state.fb.fsMod.serverTimestamp()
        });
        await writeAudit(existing ? "AD_UPDATED" : "AD_CREATED", "AD", id, title);
        closeActionModal(); await loadAdminDatasets(); renderAdminPanel(false); toast("Ad saved!");
      } catch (err) { toast(err.message || "Ad save failed."); }
    };
  });
}
