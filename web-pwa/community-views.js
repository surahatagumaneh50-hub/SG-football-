// SG Football iPhone Safari / Web PWA — Community, Identity, Polls, Fantasy, XP & Publisher Modules
import {
  state, esc, initials, safeHttps, toast, openActionModal, closeActionModal, newId, uploadImageToStorage
} from "./core.js";

const FS_BASE = "https://www.gstatic.com/firebasejs/10.14.1/firebase-firestore.js";

async function fs() {
  return await import(FS_BASE);
}

const APPROVED_BGS = [
  { id: "stadium_night", name: "Stadium Night", start: "#0A1424", end: "#062A52", accent: "#00A8FF" },
  { id: "electric_blue", name: "Electric Pitch", start: "#071E3D", end: "#075BCE", accent: "#38BDF8" },
  { id: "champions_gold", name: "Champions Gold", start: "#1A160B", end: "#3B2D08", accent: "#FFC928" },
  { id: "derby_crimson", name: "Derby Crimson", start: "#1F0B12", end: "#471122", accent: "#FF304F" },
  { id: "emerald_turf", name: "Emerald Turf", start: "#071E16", end: "#0D4230", accent: "#00D26A" },
  { id: "midnight_neon", name: "Midnight Neon", start: "#0D0E1A", end: "#251440", accent: "#FF1493" }
];

const XP_LEVELS = [
  { level: 1, title: "Beginner", minXp: 0, color: "#A7B0BE" },
  { level: 2, title: "Football Fan", minXp: 100, color: "#38BDF8" },
  { level: 3, title: "Rising Supporter", minXp: 300, color: "#00A8FF" },
  { level: 4, title: "Pro Supporter", minXp: 650, color: "#00D26A" },
  { level: 5, title: "Football Expert", minXp: 1200, color: "#9B87F5" },
  { level: 6, title: "Elite Fan", minXp: 2000, color: "#FF6B4A" },
  { level: 7, title: "Legend", minXp: 3500, color: "#FFC928" }
];

const QUIZ_PACKS = [
  {
    id: "quiz_laws_of_game",
    title: "Laws of the Game",
    xp: 40,
    questions: [
      { q: "Standard max substitutions in most international matches?", opts: ["3", "5", "6", "7"], ans: 1 },
      { q: "Minimum players required to continue a match?", opts: ["6", "7", "8", "9"], ans: 1 },
      { q: "Distance from penalty spot to goal line?", opts: ["10 yd", "11 yd", "12 yd", "14 yd"], ans: 2 }
    ]
  },
  {
    id: "quiz_world_football",
    title: "World Football Icons",
    xp: 40,
    questions: [
      { q: "Who won the first FIFA World Cup (1930)?", opts: ["Brazil", "Uruguay", "Argentina", "Italy"], ans: 1 },
      { q: "Most UEFA Champions League titles?", opts: ["AC Milan", "Liverpool", "Real Madrid", "Bayern"], ans: 2 },
      { q: "Length of standard extra time (both halves)?", opts: ["20 min", "25 min", "30 min", "40 min"], ans: 2 }
    ]
  }
];

export const communityState = {
  loaded: false,
  publicProfile: null,
  directory: [],
  polls: [],
  myVotes: {},
  pollFilter: "All",
  fantasyComps: [],
  fantasyTeams: [],
  fantasyGameweeks: [],
  fantasyPrices: {},
  fantasyLeagues: [],
  fantasyTransfers: [],
  fantasyTab: "home",
  xpData: null,
  xpLeaderboard: [],
  xpTransactions: [],
  badges: [],
  articles: [],
  myArticles: [],
  bookmarks: new Set(),
  identityTab: "overview",
  pubTab: "overview"
};

function resolveLevel(totalXp = 0) {
  let lv = XP_LEVELS[0];
  for (const item of XP_LEVELS) {
    if (totalXp >= item.minXp) lv = item;
  }
  return lv;
}

export async function loadCommunityData() {
  if (!state.db) return;
  try {
    const { collection, getDocs, getDoc, doc, query, where, limit } = await fs();
    const tasks = [
      getDocs(query(collection(state.db, "polls"), where("status", "in", ["PUBLISHED", "CLOSED"]), limit(60)))
        .then((s) => { communityState.polls = s.docs.map((d) => ({ id: d.id, ...d.data() })); })
        .catch(() => {}),
      getDocs(query(collection(state.db, "fantasyCompetitions"), limit(20)))
        .then((s) => { communityState.fantasyComps = s.docs.map((d) => ({ id: d.id, ...d.data() })); })
        .catch(() => {}),
      getDocs(query(collection(state.db, "fantasyTeams"), limit(80)))
        .then((s) => {
          communityState.fantasyTeams = s.docs.map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => Number(b.totalPoints || 0) - Number(a.totalPoints || 0));
        })
        .catch(() => {}),
      getDocs(query(collection(state.db, "fantasyGameweeks"), limit(40)))
        .then((s) => { communityState.fantasyGameweeks = s.docs.map((d) => ({ id: d.id, ...d.data() })); })
        .catch(() => {}),
      getDocs(query(collection(state.db, "fantasyPlayerPrices"), limit(200)))
        .then((s) => {
          const map = {};
          s.docs.forEach((d) => { map[d.id] = { id: d.id, ...d.data() }; });
          communityState.fantasyPrices = map;
        })
        .catch(() => {}),
      getDocs(query(collection(state.db, "fantasyPrivateLeagues"), limit(50)))
        .then((s) => { communityState.fantasyLeagues = s.docs.map((d) => ({ id: d.id, ...d.data() })); })
        .catch(() => {}),
      getDocs(query(collection(state.db, "newsArticles"), where("status", "==", "PUBLISHED"), limit(60)))
        .then((s) => { communityState.articles = s.docs.map((d) => ({ id: d.id, ...d.data() })); })
        .catch(() => {}),
      getDocs(query(collection(state.db, "userXP"), limit(50)))
        .then((s) => {
          communityState.xpLeaderboard = s.docs.map((d) => ({ id: d.id, ...d.data() }))
            .sort((a, b) => Number(b.totalXp || 0) - Number(a.totalXp || 0));
        })
        .catch(() => {}),
      getDocs(query(collection(state.db, "publicProfiles"), limit(50)))
        .then((s) => { communityState.directory = s.docs.map((d) => ({ id: d.id, ...d.data() })); })
        .catch(() => {})
    ];
    if (state.user) {
      const uid = state.user.uid;
      tasks.push(
        getDoc(doc(state.db, "publicProfiles", uid)).then((d) => {
          communityState.publicProfile = d.exists() ? { id: d.id, ...d.data() } : null;
        }).catch(() => {}),
        getDoc(doc(state.db, "userXP", uid)).then((d) => {
          communityState.xpData = d.exists() ? { id: d.id, ...d.data() } : null;
        }).catch(() => {}),
        getDocs(query(collection(state.db, "pollVotes"), where("userId", "==", uid), limit(100))).then((s) => {
          const map = {};
          s.docs.forEach((d) => { const data = d.data(); map[data.pollId] = data; });
          communityState.myVotes = map;
        }).catch(() => {}),
        getDocs(query(collection(state.db, "newsBookmarks"), where("userId", "==", uid), limit(100))).then((s) => {
          communityState.bookmarks = new Set(s.docs.map((d) => d.data().articleId));
        }).catch(() => {}),
        getDocs(query(collection(state.db, "newsArticles"), where("authorId", "==", uid), limit(60))).then((s) => {
          communityState.myArticles = s.docs.map((d) => ({ id: d.id, ...d.data() }));
        }).catch(() => {})
      );
    }
    await Promise.all(tasks);
    communityState.loaded = true;
  } catch (err) {
    console.warn("Community load warning:", err);
  }
}

async function awardXpOnce(eventType, entityId, amount, desc) {
  if (!state.db || !state.user) return false;
  const uid = state.user.uid;
  const safeEnt = String(entityId || "default").replace(/[^a-zA-Z0-9_-]/g, "_").slice(0, 48);
  const txId = `${uid}_${eventType}_${safeEnt}`.slice(0, 128);
  try {
    const { doc, runTransaction, serverTimestamp, Timestamp } = await fs();
    let awarded = false;
    await runTransaction(state.db, async (tx) => {
      const txRef = doc(state.db, "xpTransactions", txId);
      const xpRef = doc(state.db, "userXP", uid);
      if ((await tx.get(txRef)).exists()) return;
      const xpSnap = await tx.get(xpRef);
      const cur = xpSnap.exists() ? xpSnap.data() : {};
      const nextTotal = Number(cur.totalXp || 0) + amount;
      const lv = resolveLevel(nextTotal);
      tx.set(txRef, {
        userId: uid, eventType, entityId: safeEnt, xpAmount: amount, description: desc, createdAt: Timestamp.now()
      });
      tx.set(xpRef, {
        userId: uid,
        displayName: state.user.displayName || state.user.email || "SG Fan",
        totalXp: nextTotal,
        weeklyXp: Number(cur.weeklyXp || 0) + amount,
        monthlyXp: Number(cur.monthlyXp || 0) + amount,
        pollsVotedCount: Number(cur.pollsVotedCount || 0) + (eventType === "POLL_VOTE" ? 1 : 0),
        quizzesCompletedCount: Number(cur.quizzesCompletedCount || 0) + (eventType === "QUIZ_COMPLETE" ? 1 : 0),
        level: lv.level,
        levelTitle: lv.title,
        updatedAt: serverTimestamp()
      }, { merge: true });
      awarded = true;
    });
    if (awarded) await loadCommunityData();
    return awarded;
  } catch {
    return false;
  }
}

export function renderCommunityTab(tab) {
  if (tab === "polls") return renderPollsView();
  if (tab === "fantasy") return renderFantasyView();
  if (tab === "identity") return renderIdentityView();
  if (tab === "publisher") return renderPublisherView();
  return null;
}

function renderPollsView() {
  const filters = ["All", "Daily", "Trending", "Completed"];
  const list = communityState.polls.filter((p) => {
    if (communityState.pollFilter === "Daily") return p.isDaily && p.status === "PUBLISHED";
    if (communityState.pollFilter === "Completed") return p.status === "CLOSED";
    return true;
  }).sort((a, b) => communityState.pollFilter === "Trending" ? Number(b.totalVotes || 0) - Number(a.totalVotes || 0) : 0);

  return `
    <div class="card">
      <div class="row-between">
        <div>
          <h2 style="margin:0;">Daily Football Polls</h2>
          <div class="muted tiny">Vote once per poll · Earn +10 XP</div>
        </div>
        ${state.adminAccess?.authorized ? `<button type="button" class="btn-secondary btn-sm" id="btn-create-poll-web">+ Poll</button>` : ""}
      </div>
      <div class="chip-row" style="margin-top:10px;">
        ${filters.map((f) => `<button type="button" class="chip ${communityState.pollFilter === f ? "active" : ""}" data-poll-filter="${f}">${f}</button>`).join("")}
      </div>
    </div>
    ${list.length === 0 ? `<div class="card"><div class="muted">No polls available yet. Check back soon!</div></div>` : list.map((p) => {
      const myVote = communityState.myVotes[p.id];
      const showRes = !!myVote || p.status !== "PUBLISHED";
      const total = Number(p.totalVotes || 0);
      return `
        <div class="card">
          <div class="row-between">
            <span class="badge">${esc(p.pollType || "POLL")}</span>
            <span class="tiny muted">${p.status === "PUBLISHED" ? "🟢 OPEN" : "CLOSED"} · ${total} votes</span>
          </div>
          <h3 style="margin:8px 0 10px;">${esc(p.question)}</h3>
          <div class="stack" style="gap:8px;">
            ${(p.options || []).map((opt) => {
              const votes = Number((p.optionVotes || {})[opt.optionId] || 0);
              const pct = total > 0 ? Math.round((votes * 100) / total) : 0;
              const picked = myVote?.optionId === opt.optionId;
              return `
                <button type="button" class="poll-opt-btn ${picked ? "picked" : ""}" data-vote-poll="${esc(p.id)}" data-vote-opt="${esc(opt.optionId)}" data-vote-lbl="${esc(opt.label)}" ${myVote || p.status !== "PUBLISHED" ? "disabled" : ""}>
                  ${showRes ? `<span class="poll-bar" style="width:${pct}%"></span>` : ""}
                  <span class="poll-opt-label">${picked ? "✓ " : ""}${esc(opt.label)}</span>
                  ${showRes ? `<span class="poll-opt-pct">${pct}% (${votes})</span>` : ""}
                </button>`;
            }).join("")}
          </div>
          <div class="row-between" style="margin-top:8px;">
            <button type="button" class="btn-secondary btn-sm" data-share-poll="${esc(p.question)}">Share</button>
            <button type="button" class="btn-secondary btn-sm" data-report-target="POLL:${esc(p.id)}">Report</button>
          </div>
        </div>`;
    }).join("")}
  `;
}

function renderFantasyView() {
  const myTeam = state.user ? communityState.fantasyTeams.find((t) => t.userId === state.user.uid) : null;
  const tab = communityState.fantasyTab;
  const activeComp = communityState.fantasyComps.find((c) => c.status === "ACTIVE") || communityState.fantasyComps[0] || { id: "global", name: "SG Global Fantasy 2026/27", budget: 100 };
  const tabs = [
    ["home", "Home"], ["team", "My Team"], ["gameweeks", "Gameweeks"],
    ["leagues", "Leagues"], ["leaderboard", "Leaderboard"], ["rules", "Rules"]
  ];
  const formations = ["4-3-3", "4-4-2", "4-2-3-1", "3-4-3", "3-5-2", "4-1-4-1", "5-3-2", "5-4-1"];
  const priceFor = (p) => {
    const ov = communityState.fantasyPrices[p.id];
    if (ov && Number(ov.price) >= 3) return Number(ov.price);
    const pos = String(p.position || "MID").toUpperCase();
    if (pos === "GK") return 4.5;
    if (["DEF", "RB", "LB", "CB", "RWB", "LWB"].includes(pos)) return 5.0;
    if (["FWD", "RW", "LW", "ST", "CF", "SS"].includes(pos)) return 7.5;
    return 6.5;
  };
  return `
    <div class="card" style="background:linear-gradient(135deg,#08221B,#0A3248);border-color:rgba(0,210,106,0.45);">
      <h2 style="margin:0;">SG Fantasy Football</h2>
      <div class="tiny" style="color:#00D26A;margin-top:4px;">Virtual credits only · XP &amp; digital badges (no gambling or cash prizes)</div>
      <div class="chip-row" style="margin-top:10px;flex-wrap:wrap;">
        ${tabs.map(([k, lbl]) => `<button type="button" class="chip ${tab === k ? "active" : ""}" data-fan-tab="${k}">${lbl}</button>`).join("")}
      </div>
    </div>
    ${tab === "home" || tab === "dashboard" ? `
      <div class="card">
        <div class="row-between">
          <div><div class="tiny muted">${esc(activeComp.name)}</div><strong>${esc(myTeam?.teamName || "Not created yet")}</strong></div>
          <div style="text-align:right;"><div class="tiny muted">Points</div><strong style="color:#00D26A;font-size:20px;">${Number(myTeam?.totalPoints || 0)}</strong></div>
        </div>
        <div class="tiny muted" style="margin-top:6px;">Last GW: ${Number(myTeam?.weeklyPoints || 0)} pts · Formation: ${esc(myTeam?.formation || "4-3-3")} · Squad: ${(myTeam?.playerIds || []).length}/15</div>
        <button type="button" class="btn-primary full-width" style="margin-top:12px;" data-fan-tab="team">${myTeam ? "Manage My Squad" : "Build My Fantasy XI"}</button>
      </div>
    ` : tab === "team" ? `
      <div class="card">
        <h3>Squad Builder (${esc(myTeam?.formation || "4-3-3")})</h3>
        <input id="fan-team-name" class="input" placeholder="Fantasy Team Name" value="${esc(myTeam?.teamName || "My SG XI")}" />
        <select id="fan-formation" class="input" style="margin-top:8px;">
          ${formations.map((f) => `<option ${myTeam?.formation === f ? "selected" : ""}>${f}</option>`).join("")}
        </select>
        <div class="tiny muted" style="margin:10px 0 6px;">Pick up to 15 real SG Football players (Budget: ${Number(activeComp.budget || 100)} cr):</div>
        <div class="stack" style="max-height:280px;overflow:auto;gap:6px;">
          ${(state.players || []).slice(0, 60).map((p) => {
            const checked = (myTeam?.playerIds || []).includes(p.id);
            const pr = priceFor(p);
            return `<label class="row" style="gap:8px;padding:6px 8px;background:rgba(255,255,255,0.03);border-radius:10px;">
              <input type="checkbox" class="fan-player-cb" value="${esc(p.id)}" data-pname="${esc(p.fullName)}" data-ppos="${esc(p.position || "MID")}" data-pprice="${pr}" ${checked ? "checked" : ""} />
              <span style="flex:1;">${esc(p.fullName)} <span class="tiny muted">(${esc(p.position || "MID")} · ${esc(p.teamName || "")})</span></span>
              <span class="tiny" style="color:#FFC928;">${pr} cr</span>
            </label>`;
          }).join("")}
        </div>
        <button type="button" class="btn-primary full-width" style="margin-top:12px;" id="btn-save-fantasy-team">Save Fantasy Team (+25 XP)</button>
      </div>
    ` : tab === "gameweeks" ? `
      <div class="card">
        <h3>Gameweeks (${communityState.fantasyGameweeks.length})</h3>
        ${communityState.fantasyGameweeks.length === 0 ? `<div class="muted">No Gameweeks scheduled yet.</div>` : communityState.fantasyGameweeks.map((gw) => `
          <div class="row-between" style="padding:8px 0;border-bottom:1px solid var(--border);">
            <div><strong>GW ${Number(gw.gameweekNumber || 1)} · ${esc(gw.label || "")}</strong><div class="tiny muted">${esc(gw.deadlineLabel || "Admin deadline")}</div></div>
            <span class="badge">${esc(gw.status || "OPEN")}</span>
          </div>
        `).join("")}
      </div>
    ` : tab === "leagues" ? `
      <div class="card">
        <h3>Private Fantasy Leagues (${communityState.fantasyLeagues.length})</h3>
        <div class="tiny muted" style="margin-bottom:8px;">Create or join private leagues with secure invite codes inside the Android app or browse active leagues below.</div>
        ${communityState.fantasyLeagues.length === 0 ? `<div class="muted">No private leagues created yet.</div>` : communityState.fantasyLeagues.map((lg) => `
          <div class="row-between" style="padding:8px 0;border-bottom:1px solid var(--border);">
            <div><strong>${esc(lg.name)}</strong><div class="tiny muted">Owner: ${esc(lg.ownerName || "Manager")} · ${(lg.memberUids || []).length} members</div></div>
            <span class="badge">${lg.inviteRevoked ? "CLOSED" : "ACTIVE"}</span>
          </div>
        `).join("")}
      </div>
    ` : tab === "rules" ? `
      <div class="card">
        <h3>Scoring &amp; Fair Play Rules</h3>
        <div class="tiny" style="color:#00D26A;margin-bottom:8px;">Entertainment-only game using virtual credits. No gambling, betting, deposits, or cash prizes.</div>
        <div class="tiny muted">• Appearance (&lt;60m): +1 · (60+m): +2</div>
        <div class="tiny muted">• Goal: GK +10 · DEF +6 · MID +5 · FWD +4</div>
        <div class="tiny muted">• Assist: +3 · Clean Sheet (GK/DEF): +4 · (MID): +1</div>
        <div class="tiny muted">• Pen Save: +5 · 3 Saves: +1 · YC: -1 · RC: -3 · OG: -2 · Pen Miss: -2</div>
        <div class="tiny muted">• Captain earns x2 (Vice-Captain fallback if Captain doesn't play)</div>
        <div class="tiny muted">• Supported formations: ${formations.join(", ")}</div>
      </div>
    ` : `
      <div class="card">
        <h3>Global Fantasy Leaderboard</h3>
        ${communityState.fantasyTeams.length === 0 ? `<div class="muted">No squads ranked yet.</div>` : communityState.fantasyTeams.slice(0, 40).map((t, i) => `
          <div class="row-between" style="padding:8px 0;border-bottom:1px solid var(--border);">
            <div><strong>#${i + 1} ${esc(t.teamName)}</strong><div class="tiny muted">${esc(t.ownerDisplayName || "Manager")} · ${esc(t.formation || "4-3-3")}</div></div>
            <strong style="color:#00D26A;">${Number(t.totalPoints || 0)} pts</strong>
          </div>
        `).join("")}
      </div>
    `}
  `;
}

function renderIdentityView() {
  const p = communityState.publicProfile || {};
  const xp = communityState.xpData || {};
  const bg = APPROVED_BGS.find((b) => b.id === p.profileBgId) || APPROVED_BGS[0];
  const lv = resolveLevel(Number(xp.totalXp || p.xp || 0));
  const tabs = ["overview", "badges", "quizzes", "fans", "leaderboard"];
  return `
    <div class="card" style="background:linear-gradient(135deg,${bg.start},${bg.end});border-color:${bg.accent};">
      <div class="row" style="gap:12px;">
        <div class="avatar-circle" style="width:54px;height:54px;border:2px solid ${bg.accent};">${esc(initials(p.displayName || state.user?.displayName || "SG"))}</div>
        <div style="flex:1;">
          <h2 style="margin:0;">${esc(p.displayName || state.user?.displayName || "SG Supporter")}</h2>
          <div class="tiny" style="color:${lv.color};">Lv ${lv.level} ${esc(lv.title)} · ${Number(xp.totalXp || 0)} XP</div>
          ${p.mainTeamName ? `<div class="tiny muted">Main Club: ${esc(p.mainTeamName)}</div>` : ""}
        </div>
      </div>
      ${p.bio ? `<p class="tiny" style="margin:10px 0 0;">${esc(p.bio)}</p>` : ""}
      <div class="row" style="gap:8px;margin-top:12px;">
        <button type="button" class="btn-primary btn-sm" id="btn-edit-identity">Customize Identity</button>
        <button type="button" class="btn-secondary btn-sm" id="btn-open-publisher">Publisher Studio</button>
      </div>
    </div>
    <div class="chip-row" style="margin-bottom:10px;">
      ${tabs.map((t) => `<button type="button" class="chip ${communityState.identityTab === t ? "active" : ""}" data-id-tab="${t}">${t.toUpperCase()}</button>`).join("")}
    </div>
    ${communityState.identityTab === "quizzes" ? QUIZ_PACKS.map((q) => `
      <div class="card">
        <div class="row-between"><strong>${esc(q.title)}</strong><span class="badge">+${q.xp} XP</span></div>
        <button type="button" class="btn-primary full-width" style="margin-top:10px;" data-start-quiz="${esc(q.id)}">Start Quiz</button>
      </div>
    `).join("") : communityState.identityTab === "leaderboard" ? `
      <div class="card">
        <h3>Global XP Leaderboard</h3>
        ${communityState.xpLeaderboard.slice(0, 25).map((r, i) => `
          <div class="row-between" style="padding:7px 0;border-bottom:1px solid var(--border);">
            <span>#${i + 1} ${esc(r.displayName || "Fan")} <span class="tiny muted">Lv ${Number(r.level || 1)}</span></span>
            <strong style="color:#00D26A;">${Number(r.totalXp || 0)} XP</strong>
          </div>
        `).join("")}
      </div>
    ` : communityState.identityTab === "fans" ? `
      <div class="card">
        <h3>Community Fans</h3>
        ${communityState.directory.filter((u) => u.id !== state.user?.uid).slice(0, 25).map((u) => `
          <div class="row-between" style="padding:8px 0;border-bottom:1px solid var(--border);">
            <div><strong>${esc(u.displayName || u.username || "Fan")}</strong><div class="tiny muted">Lv ${Number(u.level || 1)} · ${Number(u.xp || 0)} XP</div></div>
            <div class="row" style="gap:6px;">
              <button type="button" class="btn-secondary btn-sm" data-follow-uid="${esc(u.id)}" data-follow-name="${esc(u.displayName || "Fan")}">Follow</button>
              <button type="button" class="btn-secondary btn-sm" data-report-target="USER:${esc(u.id)}">Report</button>
            </div>
          </div>
        `).join("") || `<div class="muted">No other public profiles yet.</div>`}
      </div>
    ` : `
      <div class="card">
        <div class="row-between"><span>Polls Voted</span><strong>${Number(xp.pollsVotedCount || 0)}</strong></div>
        <div class="row-between" style="margin-top:6px;"><span>Quizzes Passed</span><strong>${Number(xp.quizzesCompletedCount || 0)}</strong></div>
        <div class="row-between" style="margin-top:6px;"><span>Approved Articles</span><strong>${Number(xp.approvedPostsCount || 0)}</strong></div>
      </div>
    `}
  `;
}

function renderPublisherView() {
  const isAuth = state.adminAccess?.authorized;
  return `
    <div class="card" style="border-color:#FF1493;">
      <h2 style="margin:0;">Publisher Studio</h2>
      <div class="tiny" style="color:#FF1493;">Create drafts, upload cover images, submit for review or publish live.</div>
    </div>
    ${!isAuth ? `<div class="card"><div class="muted">Publisher role required. Contact a Super Admin to assign the Publisher role to your account.</div></div>` : `
      <div class="card">
        <h3>Write Article</h3>
        <input id="pub-title" class="input" placeholder="Headline *" />
        <input id="pub-sub" class="input" style="margin-top:8px;" placeholder="Subtitle / Summary" />
        <select id="pub-cat" class="input" style="margin-top:8px;">
          ${["Breaking News", "Match Reports", "Transfers", "Tournaments", "Player Focus", "Tactics"].map((c) => `<option>${c}</option>`).join("")}
        </select>
        <textarea id="pub-content" class="input" rows="5" style="margin-top:8px;" placeholder="Full article content *"></textarea>
        <input id="pub-cover" class="input" style="margin-top:8px;" placeholder="Cover Image HTTPS URL (optional)" />
        <input id="pub-video" class="input" style="margin-top:8px;" placeholder="Highlight Video HTTPS URL (optional)" />
        <div class="row" style="gap:8px;margin-top:10px;">
          <button type="button" class="btn-secondary" style="flex:1;" id="btn-pub-draft">Save Draft</button>
          <button type="button" class="btn-primary" style="flex:1;" id="btn-pub-send">${state.adminAccess?.isSuperAdmin ? "Publish Live" : "Submit Review"}</button>
        </div>
      </div>
      <div class="card">
        <h3>My Articles (${communityState.myArticles.length})</h3>
        ${communityState.myArticles.map((a) => `
          <div class="row-between" style="padding:8px 0;border-bottom:1px solid var(--border);">
            <div><strong>${esc(a.title)}</strong><div class="tiny muted">${esc(a.status)} · ${Number(a.viewsCount || 0)} views</div></div>
          </div>
        `).join("") || `<div class="muted">No articles yet.</div>`}
      </div>
    `}
  `;
}

export function bindCommunityEvents(rerender) {
  document.querySelectorAll("[data-poll-filter]").forEach((b) => b.onclick = () => {
    communityState.pollFilter = b.dataset.pollFilter;
    rerender();
  });

  document.querySelectorAll("[data-vote-poll]").forEach((b) => b.onclick = async () => {
    if (!state.user) return toast("Please sign in to vote.");
    const pollId = b.dataset.votePoll;
    const optionId = b.dataset.voteOpt;
    const optionLabel = b.dataset.voteLbl;
    try {
      const { doc, runTransaction, serverTimestamp, Timestamp } = await fs();
      await runTransaction(state.db, async (tx) => {
        const voteRef = doc(state.db, "pollVotes", `${pollId}_${state.user.uid}`);
        const pollRef = doc(state.db, "polls", pollId);
        if ((await tx.get(voteRef)).exists()) throw new Error("Already voted");
        const pSnap = await tx.get(pollRef);
        const cur = pSnap.data() || {};
        const map = { ...(cur.optionVotes || {}) };
        map[optionId] = Number(map[optionId] || 0) + 1;
        tx.set(voteRef, { pollId, userId: state.user.uid, optionId, optionLabel, createdAt: Timestamp.now() });
        tx.update(pollRef, { totalVotes: Number(cur.totalVotes || 0) + 1, optionVotes: map, updatedAt: serverTimestamp() });
      });
      await awardXpOnce("POLL_VOTE", pollId, 10, `Voted in poll`);
      await loadCommunityData();
      toast("Vote recorded! +10 XP");
      rerender();
    } catch (err) {
      toast(err.message || "Could not vote.");
    }
  });

  document.querySelectorAll("[data-share-poll]").forEach((b) => b.onclick = () => {
    const txt = `Vote on SG Football: ${b.dataset.sharePoll}`;
    if (navigator.share) navigator.share({ text: txt }).catch(() => {});
    else navigator.clipboard?.writeText(txt).then(() => toast("Poll link copied!"));
  });

  document.querySelectorAll("[data-report-target]").forEach((b) => b.onclick = () => {
    if (!state.user) return toast("Sign in to report.");
    const [targetType, targetId] = b.dataset.reportTarget.split(":");
    openActionModal("Submit Report", `<textarea id="rep-reason" class="input" rows="3" placeholder="Describe the issue..."></textarea><button type="button" class="btn-primary full-width" style="margin-top:10px;" id="btn-rep-send">Submit</button>`, () => {
      document.getElementById("btn-rep-send").onclick = async () => {
        const reason = document.getElementById("rep-reason").value.trim();
        if (reason.length < 3) return toast("Please enter a short reason.");
        const { addDoc, collection, Timestamp } = await fs();
        await addDoc(collection(state.db, "contentReports"), {
          reporterUid: state.user.uid, targetType, targetId, reason, status: "OPEN", createdAt: Timestamp.now(), updatedAt: Timestamp.now()
        });
        closeActionModal();
        toast("Report submitted.");
      };
    });
  });

  document.getElementById("btn-create-poll-web")?.addEventListener("click", () => {
    openActionModal("Create Daily Poll", `
      <input id="np-q" class="input" placeholder="Poll question *" />
      <input id="np-a" class="input" style="margin-top:8px;" placeholder="Option 1 *" />
      <input id="np-b" class="input" style="margin-top:8px;" placeholder="Option 2 *" />
      <input id="np-c" class="input" style="margin-top:8px;" placeholder="Option 3 (optional)" />
      <button type="button" class="btn-primary full-width" style="margin-top:10px;" id="btn-np-save">Publish Poll</button>
    `, () => {
      document.getElementById("btn-np-save").onclick = async () => {
        const q = document.getElementById("np-q").value.trim();
        const opts = [document.getElementById("np-a").value, document.getElementById("np-b").value, document.getElementById("np-c").value]
          .map((x) => x.trim()).filter(Boolean).map((lbl, i) => ({ optionId: `opt_${i + 1}`, label: lbl }));
        if (q.length < 5 || opts.length < 2) return toast("Enter a question and at least 2 options.");
        const { addDoc, collection, Timestamp } = await fs();
        await addDoc(collection(state.db, "polls"), {
          question: q, pollType: opts.length === 2 ? "TWO_OPTION" : "MULTIPLE_CHOICE", status: "PUBLISHED",
          options: opts, optionVotes: {}, totalVotes: 0, isFeatured: true, isDaily: true,
          createdBy: state.user.uid, createdByName: state.user.displayName || "Admin",
          createdAt: Timestamp.now(), updatedAt: Timestamp.now()
        });
        closeActionModal();
        await loadCommunityData();
        toast("Poll published!");
        rerender();
      };
    });
  });

  document.querySelectorAll("[data-fan-tab]").forEach((b) => b.onclick = () => {
    communityState.fantasyTab = b.dataset.fanTab;
    rerender();
  });

  document.getElementById("btn-save-fantasy-team")?.addEventListener("click", async () => {
    if (!state.user) return toast("Sign in to save your Fantasy squad.");
    const picked = Array.from(document.querySelectorAll(".fan-player-cb:checked")).slice(0, 15);
    if (picked.length === 0) return toast("Select at least 1 player.");
    const teamName = document.getElementById("fan-team-name").value.trim() || "My SG XI";
    const formation = document.getElementById("fan-formation").value;
    const playerIds = picked.map((el) => el.value);
    const playerNames = {};
    const playerPositions = {};
    let budgetUsed = 0;
    picked.forEach((el) => {
      playerNames[el.value] = el.dataset.pname || el.value;
      playerPositions[el.value] = el.dataset.ppos || "MID";
      budgetUsed += Number(el.dataset.pprice || 6);
    });
    budgetUsed = Math.round(budgetUsed * 10) / 10;
    if (budgetUsed > 100) return toast(`Over budget: ${budgetUsed}/100 credits.`);
    const { doc, setDoc, getDoc, serverTimestamp } = await fs();
    const docId = `${state.user.uid}_global`;
    const ref = doc(state.db, "fantasyTeams", docId);
    const existing = await getDoc(ref);
    const payload = {
      userId: state.user.uid,
      ownerDisplayName: state.user.displayName || "Manager",
      competitionId: "global",
      teamName,
      formation,
      playerIds,
      startingXiIds: playerIds.slice(0, 11),
      benchOrderIds: playerIds.slice(11),
      playerNames,
      playerPositions,
      budgetUsed,
      budgetRemaining: Math.round((100 - budgetUsed) * 10) / 10,
      captainPlayerId: playerIds[0],
      viceCaptainPlayerId: playerIds[1] || "",
      updatedAt: serverTimestamp()
    };
    if (!existing.exists()) {
      payload.totalPoints = 0;
      payload.weeklyPoints = 0;
      payload.createdAt = serverTimestamp();
    }
    await setDoc(ref, payload, { merge: true });
    await awardXpOnce("FANTASY_TEAM_SAVE", "global", 25, `Saved Fantasy squad ${teamName}`);
    await loadCommunityData();
    toast("Fantasy squad saved! +25 XP");
    rerender();
  });

  document.querySelectorAll("[data-id-tab]").forEach((b) => b.onclick = () => {
    communityState.identityTab = b.dataset.idTab;
    rerender();
  });

  document.getElementById("btn-open-publisher")?.addEventListener("click", () => {
    state.tab = "publisher";
    rerender();
  });

  document.getElementById("btn-edit-identity")?.addEventListener("click", () => {
    if (!state.user) return toast("Please sign in first.");
    const p = communityState.publicProfile || {};
    openActionModal("Customize Football Identity", `
      <input id="id-name" class="input" placeholder="Display Name" value="${esc(p.displayName || state.user.displayName || "")}" />
      <input id="id-bio" class="input" style="margin-top:8px;" placeholder="Football Bio" value="${esc(p.bio || "")}" />
      <select id="id-bg" class="input" style="margin-top:8px;">
        ${APPROVED_BGS.map((b) => `<option value="${b.id}" ${p.profileBgId === b.id ? "selected" : ""}>${b.name}</option>`).join("")}
      </select>
      <label class="row" style="gap:8px;margin-top:8px;"><input type="checkbox" id="id-public" ${p.isPublicProfile !== false ? "checked" : ""} /> Public Profile</label>
      <button type="button" class="btn-primary full-width" style="margin-top:10px;" id="btn-id-save">Save Identity</button>
    `, () => {
      document.getElementById("btn-id-save").onclick = async () => {
        const { doc, setDoc, serverTimestamp } = await fs();
        await setDoc(doc(state.db, "publicProfiles", state.user.uid), {
          userId: state.user.uid,
          displayName: document.getElementById("id-name").value.trim(),
          bio: document.getElementById("id-bio").value.trim(),
          profileBgId: document.getElementById("id-bg").value,
          isPublicProfile: document.getElementById("id-public").checked,
          updatedAt: serverTimestamp()
        }, { merge: true });
        closeActionModal();
        await loadCommunityData();
        toast("Identity saved!");
        rerender();
      };
    });
  });

  document.querySelectorAll("[data-start-quiz]").forEach((b) => b.onclick = () => {
    const pack = QUIZ_PACKS.find((q) => q.id === b.dataset.startQuiz);
    if (!pack) return;
    let idx = 0, correct = 0;
    const renderQ = () => {
      const q = pack.questions[idx];
      openActionModal(`${pack.title} (${idx + 1}/${pack.questions.length})`, `
        <p style="font-weight:700;">${esc(q.q)}</p>
        <div class="stack" style="gap:8px;">${q.opts.map((o, i) => `<button type="button" class="btn-secondary full-width" data-qans="${i}">${esc(o)}</button>`).join("")}</div>
      `, () => {
        document.querySelectorAll("[data-qans]").forEach((ansBtn) => ansBtn.onclick = async () => {
          if (Number(ansBtn.dataset.qans) === q.ans) correct++;
          idx++;
          if (idx < pack.questions.length) renderQ();
          else {
            closeActionModal();
            if (correct >= 2) {
              const ok = await awardXpOnce("QUIZ_COMPLETE", pack.id, pack.xp, `Passed ${pack.title}`);
              toast(ok ? `Passed ${correct}/${pack.questions.length}! +${pack.xp} XP` : `Passed ${correct}/${pack.questions.length}!`);
              rerender();
            } else {
              toast(`Scored ${correct}/${pack.questions.length}. Try again!`);
            }
          }
        });
      });
    };
    renderQ();
  });

  document.querySelectorAll("[data-follow-uid]").forEach((b) => b.onclick = async () => {
    if (!state.user) return toast("Sign in to follow fans.");
    const { doc, setDoc, Timestamp } = await fs();
    const targetUid = b.dataset.followUid;
    await setDoc(doc(state.db, "userFollows", `${state.user.uid}_${targetUid}`), {
      followerUserId: state.user.uid, targetUserId: targetUid, targetDisplayName: b.dataset.followName, createdAt: Timestamp.now()
    });
    toast(`Following ${b.dataset.followName}`);
  });

  const savePub = async (status) => {
    const title = document.getElementById("pub-title")?.value.trim() || "";
    const content = document.getElementById("pub-content")?.value.trim() || "";
    if (title.length < 3 || content.length < 10) return toast("Enter headline & content.");
    const { addDoc, collection, Timestamp } = await fs();
    await addDoc(collection(state.db, "newsArticles"), {
      title, subtitle: document.getElementById("pub-sub")?.value.trim() || "",
      summary: (document.getElementById("pub-sub")?.value.trim() || content).slice(0, 180),
      content, category: document.getElementById("pub-cat")?.value || "Breaking News",
      coverImageUrl: safeHttps(document.getElementById("pub-cover")?.value.trim() || ""),
      videoUrl: safeHttps(document.getElementById("pub-video")?.value.trim() || ""),
      authorId: state.user.uid, authorName: state.user.displayName || "SG Publisher",
      status, viewsCount: 0, bookmarksCount: 0, createdAt: Timestamp.now(), updatedAt: Timestamp.now()
    });
    await loadCommunityData();
    toast(status === "PUBLISHED" ? "Article published live!" : status === "PENDING_REVIEW" ? "Submitted for approval!" : "Draft saved!");
    rerender();
  };
  document.getElementById("btn-pub-draft")?.addEventListener("click", () => savePub("DRAFT"));
  document.getElementById("btn-pub-send")?.addEventListener("click", () => savePub(state.adminAccess?.isSuperAdmin ? "PUBLISHED" : "PENDING_REVIEW"));
}
