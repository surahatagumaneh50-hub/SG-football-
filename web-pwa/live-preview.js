// SG Football — Public Real-Time Tournament Live Preview / Watch Center
// Works for signed-out viewers via direct shareable URL: ?tournament=<id>&live=1 or #/live/<id>
import { state, esc, safeHttps, avatarHtml, toast } from "./core.js";

function computeLiveStandings(teams, matches, winPts = 3, drawPts = 1, lossPts = 0) {
  const table = new Map();
  const ensure = (id, name, shortName = "") => {
    const key = id || name;
    if (!table.has(key)) table.set(key, { id: key, name: name || shortName || "Team", shortName, played: 0, won: 0, drawn: 0, lost: 0, gf: 0, ga: 0, gd: 0, pts: 0 });
    return table.get(key);
  };
  teams.forEach((tm) => {
    if (String(tm.registrationStatus || "").toUpperCase() !== "REMOVED") {
      ensure(tm.id, tm.name, tm.shortName);
    }
  });
  matches.forEach((m) => {
    const st = String(m.status || "").toUpperCase();
    if (!["FINISHED", "FULL_TIME", "LIVE"].includes(st)) return;
    const hs = Number(m.homeScore || 0);
    const as = Number(m.awayScore || 0);
    const h = ensure(m.homeTeamId || m.homeTeamName, m.homeTeamName || m.homeShort || "Home", m.homeShort);
    const a = ensure(m.awayTeamId || m.awayTeamName, m.awayTeamName || m.awayShort || "Away", m.awayShort);
    h.played++; a.played++; h.gf += hs; h.ga += as; a.gf += as; a.ga += hs;
    if (hs > as) { h.won++; a.lost++; h.pts += winPts; a.pts += lossPts; }
    else if (hs < as) { a.won++; h.lost++; a.pts += winPts; h.pts += lossPts; }
    else { h.drawn++; a.drawn++; h.pts += drawPts; a.pts += drawPts; }
  });
  return [...table.values()].map((r) => ({ ...r, gd: r.gf - r.ga }))
    .sort((a, b) => (b.pts - a.pts) || (b.gd - a.gd) || (b.gf - a.gf));
}

const PREVIEW_BASE = () => `${window.location.origin}${window.location.pathname}`;

export function buildTournamentWatchUrl(t) {
  if (!t || !t.id) return PREVIEW_BASE();
  const slug = String(t.shareSlug || "").trim();
  const q = new URLSearchParams({ tournament: t.id, live: "1" });
  if (slug) q.set("slug", slug);
  return `${PREVIEW_BASE()}?${q.toString()}`;
}

export function detectLivePreviewTournamentId() {
  const params = new URLSearchParams(window.location.search);
  const fromQuery = params.get("tournament") || params.get("t");
  if (fromQuery) return fromQuery.trim();
  const hash = window.location.hash || "";
  const m = hash.match(/^#\/?live\/([a-zA-Z0-9_-]+)/i);
  return m ? m[1] : "";
}

function getYouTubeEmbedUrl(url) {
  const safe = safeHttps(url);
  if (!safe) return "";
  try {
    const u = new URL(safe);
    const host = u.hostname.replace(/^www\./, "").toLowerCase();
    if (host === "youtu.be") {
      const id = u.pathname.replace(/^\//, "").split("/")[0];
      return id ? `https://www.youtube.com/embed/${encodeURIComponent(id)}?rel=0` : "";
    }
    if (host === "youtube.com" || host === "m.youtube.com") {
      if (u.pathname.startsWith("/embed/")) {
        const id = u.pathname.split("/embed/")[1]?.split("/")[0];
        return id && /^[a-zA-Z0-9_-]{6,20}$/.test(id) ? `https://www.youtube.com/embed/${encodeURIComponent(id)}?rel=0` : "";
      }
      if (u.pathname.startsWith("/live/")) {
        const id = u.pathname.split("/live/")[1]?.split("/")[0];
        return id ? `https://www.youtube.com/embed/${encodeURIComponent(id)}?rel=0` : "";
      }
      const v = u.searchParams.get("v");
      if (v) return `https://www.youtube.com/embed/${encodeURIComponent(v)}?rel=0`;
    }
  } catch {
    return "";
  }
  return "";
}

function copyText(text, label = "Live URL copied!") {
  if (navigator.clipboard?.writeText) {
    navigator.clipboard.writeText(text).then(() => toast(label)).catch(() => fallbackCopy(text, label));
  } else {
    fallbackCopy(text, label);
  }
}

function fallbackCopy(text, label) {
  const ta = document.createElement("textarea");
  ta.value = text;
  document.body.appendChild(ta);
  ta.select();
  try { document.execCommand("copy"); toast(label); } catch { toast("Copy failed — hold URL to copy"); }
  ta.remove();
}

export async function shareLiveUrl(tournament) {
  const url = buildTournamentWatchUrl(tournament);
  if (navigator.share) {
    try {
      await navigator.share({
        title: `${tournament.name} — Live on SG Football`,
        text: tournament.livePreviewMessage || `Watch ${tournament.name} live scores, standings & fixtures!`,
        url
      });
      return;
    } catch { /* fall through to copy */ }
  }
  copyText(url, "Live watch URL copied!");
}

const liveState = {
  tournamentId: "",
  tournament: null,
  matches: [],
  teams: [],
  players: [],
  news: [],
  subTab: "live", // live | standings | fixtures | scorers | news
  loading: true,
  error: "",
  unsubs: []
};

export function stopLivePreviewListeners() {
  liveState.unsubs.forEach((fn) => { try { fn(); } catch {} });
  liveState.unsubs = [];
}

export function openLivePreviewMode(tournamentId) {
  if (!tournamentId) return;
  const cleanUrl = `${PREVIEW_BASE()}?tournament=${encodeURIComponent(tournamentId)}&live=1`;
  try { window.history.pushState({}, "", cleanUrl); } catch {}
  mountLivePreview(tournamentId);
}

export function exitLivePreviewMode() {
  stopLivePreviewListeners();
  try { window.history.pushState({}, "", PREVIEW_BASE()); } catch {}
  const host = document.getElementById("main-content");
  if (host) state.renderFn?.();
  document.querySelector(".bottom-nav")?.classList.remove("hidden");
}

export function mountLivePreview(tournamentId) {
  stopLivePreviewListeners();
  liveState.tournamentId = tournamentId;
  liveState.tournament = null;
  liveState.matches = [];
  liveState.teams = [];
  liveState.players = [];
  liveState.news = [];
  liveState.loading = true;
  liveState.error = "";
  liveState.subTab = "live";

  document.querySelector(".bottom-nav")?.classList.add("hidden");
  renderLivePreview();

  if (!state.fb) {
    liveState.loading = false;
    liveState.error = "Cloud connection unavailable right now. Please try again shortly.";
    renderLivePreview();
    return;
  }

  const { db, fsMod } = state.fb;
  const tRef = fsMod.doc(db, "tournaments", tournamentId);

  liveState.unsubs.push(
    fsMod.onSnapshot(
      tRef,
      (snap) => {
        liveState.loading = false;
        if (!snap.exists()) {
          liveState.tournament = null;
          liveState.error = "Tournament not found or link is no longer active.";
        } else {
          const data = { id: snap.id, ...snap.data() };
          if (data.livePreviewEnabled === false && !state.adminAccess?.authorized) {
            liveState.tournament = null;
            liveState.error = "This tournament's public live preview has been paused by the organizer.";
          } else {
            liveState.tournament = data;
            liveState.error = "";
          }
        }
        renderLivePreview();
      },
      () => {
        liveState.loading = false;
        liveState.error = "This tournament is private or public live preview is currently turned off.";
        renderLivePreview();
      }
    )
  );

  const bindSub = (name, key) => {
    const q = fsMod.query(
      fsMod.collection(db, "tournaments", tournamentId, name),
      fsMod.where("visibility", "==", "PUBLIC")
    );
    liveState.unsubs.push(
      fsMod.onSnapshot(
        q,
        (snap) => {
          liveState[key] = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
          renderLivePreview();
        },
        () => {}
      )
    );
  };

  bindSub("matches", "matches");
  bindSub("teams", "teams");
  bindSub("players", "players");
  bindSub("news", "news");
}

function renderVideoBlock(url) {
  const safe = safeHttps(url);
  if (!safe) return "";
  const ytEmbed = getYouTubeEmbedUrl(safe);
  if (ytEmbed) {
    return `
      <div class="card" style="padding:0;overflow:hidden;border-color:rgba(0,168,255,0.5);">
        <div style="position:relative;padding-bottom:56.25%;height:0;background:#000;">
          <iframe src="${esc(ytEmbed)}" title="Live Stream" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen" allowfullscreen style="position:absolute;top:0;left:0;width:100%;height:100%;border:0;"></iframe>
        </div>
      </div>`;
  }
  if (/\.(mp4|webm|m3u8)(\?|$)/i.test(safe)) {
    return `
      <div class="card" style="padding:0;overflow:hidden;border-color:rgba(0,168,255,0.5);">
        <video controls playsinline style="width:100%;display:block;background:#000;max-height:280px;" src="${esc(safe)}"></video>
      </div>`;
  }
  return `
    <div class="card blue-glow">
      <div class="row-between">
        <div>
          <strong class="small">▶ External Live Broadcast</strong>
          <div class="tiny muted truncate" style="max-width:210px;">${esc(safe)}</div>
        </div>
        <a href="${esc(safe)}" target="_blank" rel="noopener noreferrer" class="btn-small-primary" style="text-decoration:none;">Watch Stream</a>
      </div>
    </div>`;
}

function renderMatchRow(m) {
  const st = String(m.status || "SCHEDULED").toUpperCase();
  const isLive = st === "LIVE";
  const pillCls = isLive ? "live" : st === "FINISHED" ? "green" : "blue";
  return `
    <div class="card ${isLive ? "live-glow" : ""}" style="gap:6px;">
      <div class="match-meta">
        <span>${esc(m.roundName || "Fixture")}${m.groupName ? ` · Grp ${esc(m.groupName)}` : ""}</span>
        <span class="pill ${pillCls}">${isLive ? `LIVE ${esc(m.minute ?? 0)}'` : esc(st)}</span>
      </div>
      <div class="row-between" style="gap:8px;">
        <div class="row" style="flex:1;min-width:0;gap:6px;">
          ${avatarHtml(m.homeTeamLogo, m.homeShort || m.homeTeamName, "sm")}
          <strong class="small truncate">${esc(m.homeTeamName || m.homeShort)}</strong>
        </div>
        <div style="font-size:20px;font-weight:900;min-width:60px;text-align:center;color:${isLive ? "var(--live)" : "#fff"};">
          ${esc(m.homeScore ?? 0)} - ${esc(m.awayScore ?? 0)}
        </div>
        <div class="row" style="flex:1;min-width:0;justify-content:flex-end;gap:6px;">
          <strong class="small truncate">${esc(m.awayTeamName || m.awayShort)}</strong>
          ${avatarHtml(m.awayTeamLogo, m.awayShort || m.awayTeamName, "sm")}
        </div>
      </div>
      <div class="tiny muted row-between">
        <span>${esc(m.kickoffDate || "")} ${esc(m.kickoffTime || "")}</span>
        <span class="truncate" style="max-width:160px;">${esc(m.venue || "")}</span>
      </div>
    </div>`;
}

export function renderLivePreview() {
  const host = document.getElementById("main-content");
  if (!host) return;

  if (liveState.loading) {
    host.innerHTML = `<div class="empty-state"><strong>Connecting to Live Broadcast…</strong><span class="small muted">Syncing real-time scores, standings &amp; fixtures.</span></div>`;
    return;
  }

  if (liveState.error || !liveState.tournament) {
    host.innerHTML = `
      <div class="empty-state" style="gap:10px;">
        <strong style="font-size:17px;">Live Preview Unavailable</strong>
        <span class="small muted">${esc(liveState.error || "Unable to load this tournament.")}</span>
        <button type="button" class="btn-primary" id="btn-lp-exit">Open SG Football</button>
      </div>`;
    host.querySelector("#btn-lp-exit")?.addEventListener("click", exitLivePreviewMode);
    return;
  }

  const t = liveState.tournament;
  const watchUrl = buildTournamentWatchUrl(t);
  const sortedMatches = liveState.matches.slice().sort((a, b) => {
    const rank = (s) => (s === "LIVE" ? 0 : s === "SCHEDULED" ? 1 : 2);
    return rank(String(a.status).toUpperCase()) - rank(String(b.status).toUpperCase()) || (a.matchday || 0) - (b.matchday || 0);
  });
  const liveMatches = sortedMatches.filter((m) => String(m.status).toUpperCase() === "LIVE");
  const standings = computeLiveStandings(liveState.teams, liveState.matches, Number(t.winPoints ?? 3), Number(t.drawPoints ?? 1), Number(t.lossPoints ?? 0));
  const scorers = liveState.players.filter((p) => Number(p.goals || 0) > 0 || Number(p.assists || 0) > 0)
    .sort((a, b) => Number(b.goals || 0) - Number(a.goals || 0) || Number(b.assists || 0) - Number(a.assists || 0));

  let tabHtml = "";
  if (liveState.subTab === "live") {
    tabHtml = `
      ${liveMatches.length ? `<div class="section-head"><h3 style="color:var(--live);">● LIVE NOW (${liveMatches.length})</h3></div>${liveMatches.map(renderMatchRow).join("")}` : `<div class="card"><span class="small muted">No matches are live at this moment. Scores appear here instantly when a match kicks off!</span></div>`}
      <div class="section-head"><h3>Latest &amp; Upcoming Fixtures</h3></div>
      ${sortedMatches.filter((m) => String(m.status).toUpperCase() !== "LIVE").slice(0, 12).map(renderMatchRow).join("") || `<div class="empty-state">Fixtures coming soon.</div>`}
    `;
  } else if (liveState.subTab === "standings") {
    tabHtml = standings.length ? `
      <div class="card" style="overflow-x:auto;">
        <table class="standings-table" style="width:100%;border-collapse:collapse;font-size:12px;">
          <thead><tr style="color:var(--secondary);text-align:left;border-bottom:1px solid var(--border);">
            <th style="padding:6px 4px;">#</th><th style="padding:6px 4px;">Team</th><th>P</th><th>W</th><th>D</th><th>L</th><th>GD</th><th>PTS</th>
          </tr></thead>
          <tbody>
            ${standings.map((r, i) => `
              <tr style="border-bottom:1px solid rgba(255,255,255,0.06);">
                <td style="padding:7px 4px;font-weight:800;color:${i < 2 ? "var(--success)" : "var(--text-muted)"};">${i + 1}</td>
                <td style="padding:7px 4px;font-weight:700;">${esc(r.name || r.shortName)}</td>
                <td>${r.played}</td><td>${r.won}</td><td>${r.drawn}</td><td>${r.lost}</td><td>${r.gd >= 0 ? "+" + r.gd : r.gd}</td>
                <td style="font-weight:900;color:var(--primary);">${r.pts}</td>
              </tr>`).join("")}
          </tbody>
        </table>
      </div>` : `<div class="empty-state">Standings will appear once teams and results are added.</div>`;
  } else if (liveState.subTab === "fixtures") {
    tabHtml = sortedMatches.length ? sortedMatches.map(renderMatchRow).join("") : `<div class="empty-state">No fixtures scheduled yet.</div>`;
  } else if (liveState.subTab === "scorers") {
    tabHtml = scorers.length ? `
      <div class="card">
        ${scorers.slice(0, 20).map((p, i) => `
          <div class="row-between" style="padding:6px 0;border-bottom:1px solid rgba(255,255,255,0.06);">
            <div class="row" style="gap:8px;min-width:0;">
              <strong style="width:20px;color:${i === 0 ? "var(--warning)" : "var(--text-muted)"};">${i + 1}</strong>
              <div class="col" style="gap:1px;min-width:0;">
                <strong class="small truncate">${esc(p.fullName)}</strong>
                <span class="tiny muted truncate">${esc(p.teamName || "")} · ${esc(p.position || "")}</span>
              </div>
            </div>
            <div class="row" style="gap:8px;">
              <span class="pill green">${esc(p.goals ?? 0)} G</span>
              <span class="pill blue">${esc(p.assists ?? 0)} A</span>
            </div>
          </div>`).join("")}
      </div>` : `<div class="empty-state">No goal or assist statistics recorded yet.</div>`;
  } else if (liveState.subTab === "news") {
    tabHtml = liveState.news.length ? liveState.news.map((n) => `
      <div class="card">
        <div class="row-between"><strong class="small">${esc(n.title)}</strong><span class="pill blue">${esc(n.category || "Update")}</span></div>
        <p class="small muted" style="margin:4px 0 0;line-height:1.45;">${esc(n.summary || n.content)}</p>
      </div>`).join("") : `<div class="empty-state">No tournament announcements yet.</div>`;
  }

  host.innerHTML = `
    <div style="display:flex;flex-direction:column;gap:12px;padding-bottom:24px;">
      <div class="card" style="background:linear-gradient(135deg,#0A1D3B,#071226);border-color:rgba(0,168,255,0.6);gap:8px;">
        <div class="row-between">
          <div class="row" style="gap:6px;">
            <span class="pill ${liveMatches.length ? "live" : "green"}">${liveMatches.length ? `● ${liveMatches.length} LIVE` : "● LIVE PREVIEW"}</span>
            <span class="pill blue">${esc(t.season || "2026/27")}</span>
          </div>
          <button type="button" class="link-btn" id="btn-lp-exit">Full App ↗</button>
        </div>
        <div>
          <h2 style="margin:0;font-size:20px;font-weight:900;color:#fff;">${esc(t.name)}</h2>
          <span class="tiny" style="color:var(--secondary);">${esc(t.format || "LEAGUE")}${t.country ? ` · ${esc(t.country)}` : ""}${t.sponsorName ? ` · Presented by ${esc(t.sponsorName)}` : ""}</span>
        </div>
        ${t.livePreviewMessage ? `<div style="padding:8px 10px;border-radius:10px;background:rgba(255,201,40,0.14);border:1px solid rgba(255,201,40,0.35);font-size:12px;color:var(--warning);font-weight:700;">📣 ${esc(t.livePreviewMessage)}</div>` : ""}
        <div class="row" style="gap:6px;">
          <button type="button" class="btn-small-primary flex-1" id="btn-lp-share">Share Watch URL</button>
          <button type="button" class="btn-small-outline flex-1" id="btn-lp-copy">Copy Link</button>
        </div>
      </div>

      ${renderVideoBlock(t.liveStreamUrl)}

      <div class="chip-row">
        ${[["live", "🔴 Live & Scores"], ["standings", "📈 Standings"], ["fixtures", "📅 Fixtures"], ["scorers", "⚽ Scorers"], ["news", "📰 Updates"]].map(([id, label]) => `
          <button type="button" class="chip ${liveState.subTab === id ? "active" : ""}" data-lp-tab="${id}">${label}</button>
        `).join("")}
      </div>

      ${tabHtml}
    </div>
  `;

  host.querySelector("#btn-lp-exit")?.addEventListener("click", exitLivePreviewMode);
  host.querySelector("#btn-lp-share")?.addEventListener("click", () => shareLiveUrl(t));
  host.querySelector("#btn-lp-copy")?.addEventListener("click", () => copyText(watchUrl, "Live watch URL copied!"));
  host.querySelectorAll("[data-lp-tab]").forEach((btn) => btn.addEventListener("click", () => {
    liveState.subTab = btn.dataset.lpTab;
    renderLivePreview();
  }));
}
