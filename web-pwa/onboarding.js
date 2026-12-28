// SG Football iPhone Web App — 4-Step First-Time Onboarding & Edit Favourites Wizard
import { MAX_FAV_COUNTRIES, state, esc, countryFlag, avatarHtml, toast, saveUserPreferences } from "./core.js";

let ob = { step: 0, countryIds: [], teamIds: [], playerIds: [], search: "", countryFilter: "ALL", typeFilter: "ALL", posFilter: "ALL", editMode: false };

export function openOnboarding(initialStep = 0, editMode = false) {
  ob = {
    step: Math.max(0, Math.min(3, Number(initialStep || 0))),
    countryIds: [...(state.prefs?.favoriteCountryIds || [])].slice(0, MAX_FAV_COUNTRIES),
    teamIds: [...(state.prefs?.favoriteTeamIds || [])],
    playerIds: [...(state.prefs?.favoritePlayerIds || [])],
    search: "",
    countryFilter: "ALL",
    typeFilter: "ALL",
    posFilter: "ALL",
    editMode
  };
  document.getElementById("onboarding-modal").classList.remove("hidden");
  renderOnboarding();
}

export function closeOnboarding() {
  document.getElementById("onboarding-modal").classList.add("hidden");
}

function macroPos(raw) {
  const p = String(raw || "CM").toUpperCase();
  if (p === "GK") return "GK";
  if (["CB", "RB", "LB", "RWB", "LWB", "DEF"].includes(p)) return "DEF";
  if (["ST", "CF", "SS", "RW", "LW", "FWD"].includes(p)) return "FWD";
  return "MID";
}

function renderOnboarding() {
  const host = document.getElementById("onboarding-content");
  const titles = [
    ["Which countries do you follow?", `Choose up to ${MAX_FAV_COUNTRIES} countries to personalise SG Football (${ob.countryIds.length}/${MAX_FAV_COUNTRIES}).`],
    ["Choose your favourite teams", `Follow clubs & national teams (${ob.teamIds.length} selected).`],
    ["Follow your favourite players", `Pick stars to track goals, assists & matches (${ob.playerIds.length} selected).`],
    ["You're all set!", "Review your selections before exploring SG Football."]
  ];
  const q = ob.search.trim().toLowerCase();
  const activeCountries = state.countries.filter((c) => String(c.status || "ACTIVE").toUpperCase() === "ACTIVE");
  const activeTeams = state.teams.filter((t) => String(t.status || "ACTIVE").toUpperCase() === "ACTIVE");
  const activePlayers = state.players.filter((p) => !["INACTIVE", "PENDING", "RETIRED"].includes(String(p.status || "ACTIVE").toUpperCase()));

  let filtersHtml = "";
  let bodyHtml = "";

  if (ob.step === 0) {
    const list = activeCountries.filter((c) => !q || (c.name || "").toLowerCase().includes(q) || (c.countryCode || "").toLowerCase().includes(q));
    bodyHtml = list.length ? `<div class="grid-2">${list.map((c) => {
      const sel = ob.countryIds.includes(c.id);
      return `<div class="select-card ${sel ? "selected" : ""}" data-ob-country="${esc(c.id)}">
        ${sel ? `<span class="select-check">✓</span>` : ""}
        <span style="font-size:30px;">${esc(countryFlag(c.countryCode, c.name))}</span>
        <strong class="small">${esc(c.name)}</strong>
        <span class="tiny muted">${esc(c.fifaCode || c.countryCode || "")}</span>
      </div>`;
    }).join("")}</div>` : `<div class="empty-state">No active countries configured yet. Super Admin can add them under Control Center → Football Database → Countries.</div>`;
  } else if (ob.step === 1) {
    const favCNames = ob.countryIds.map((id) => (activeCountries.find((c) => c.id === id)?.name || "").toLowerCase()).filter(Boolean);
    filtersHtml = `
      <div class="chip-row">
        <button type="button" class="chip ${ob.typeFilter === "ALL" ? "active" : ""}" data-ob-type="ALL">All Types</button>
        <button type="button" class="chip ${ob.typeFilter === "CLUB" ? "active" : ""}" data-ob-type="CLUB">Clubs</button>
        <button type="button" class="chip ${ob.typeFilter === "NATIONAL_TEAM" ? "active" : ""}" data-ob-type="NATIONAL_TEAM">National Teams</button>
      </div>
      ${ob.countryIds.length ? `<div class="chip-row">
        <button type="button" class="chip ${ob.countryFilter === "ALL" ? "active" : ""}" data-ob-cf="ALL">All Countries</button>
        <button type="button" class="chip ${ob.countryFilter === "MINE" ? "active" : ""}" data-ob-cf="MINE">My Countries</button>
        ${ob.countryIds.map((id) => {
          const c = activeCountries.find((x) => x.id === id);
          return c ? `<button type="button" class="chip ${ob.countryFilter === id ? "active" : ""}" data-ob-cf="${esc(id)}">${esc(c.name)}</button>` : "";
        }).join("")}
      </div>` : ""}
    `;
    const list = activeTeams.filter((t) => {
      const mQ = !q || (t.name || "").toLowerCase().includes(q) || (t.country || "").toLowerCase().includes(q);
      const mType = ob.typeFilter === "ALL" || String(t.teamType || "CLUB").toUpperCase() === ob.typeFilter;
      let mC = true;
      if (ob.countryFilter === "MINE") {
        mC = ob.countryIds.includes(t.countryId) || favCNames.includes(String(t.country || "").toLowerCase());
      } else if (ob.countryFilter !== "ALL") {
        const cName = String(activeCountries.find((c) => c.id === ob.countryFilter)?.name || "").toLowerCase();
        mC = t.countryId === ob.countryFilter || String(t.country || "").toLowerCase() === cName;
      }
      return mQ && mType && mC;
    });
    bodyHtml = list.length ? `<div class="grid-2">${list.map((t) => {
      const sel = ob.teamIds.includes(t.id);
      return `<div class="select-card ${sel ? "selected" : ""}" data-ob-team="${esc(t.id)}">
        ${sel ? `<span class="select-check">✓</span>` : ""}
        ${avatarHtml(t.logoUrl, t.shortName || t.name)}
        <strong class="small truncate" style="max-width:100%;">${esc(t.name)}</strong>
        <span class="tiny muted">${esc(t.country || "Global")} · ${t.teamType === "NATIONAL_TEAM" ? "National" : "Club"}</span>
      </div>`;
    }).join("")}</div>` : `<div class="empty-state">No teams match your filter yet. Add teams from Control Center → Football Database → Teams.</div>`;
  } else if (ob.step === 2) {
    filtersHtml = `
      <div class="chip-row">
        ${["ALL", "GK", "DEF", "MID", "FWD"].map((p) => `<button type="button" class="chip ${ob.posFilter === p ? "active" : ""}" data-ob-pos="${p}">${p === "ALL" ? "All Positions" : p}</button>`).join("")}
      </div>
    `;
    const list = activePlayers.filter((p) => {
      const mQ = !q || (p.fullName || "").toLowerCase().includes(q) || (p.teamName || "").toLowerCase().includes(q) || (p.nationality || "").toLowerCase().includes(q);
      const mPos = ob.posFilter === "ALL" || macroPos(p.primaryPosition || p.position) === ob.posFilter;
      return mQ && mPos;
    });
    bodyHtml = list.length ? `<div class="grid-2">${list.map((p) => {
      const sel = ob.playerIds.includes(p.id);
      return `<div class="select-card ${sel ? "selected" : ""}" data-ob-player="${esc(p.id)}">
        ${sel ? `<span class="select-check">✓</span>` : ""}
        ${avatarHtml(p.photoUrl, p.fullName)}
        <strong class="small truncate" style="max-width:100%;">${esc(p.fullName)}</strong>
        <span class="tiny muted">${esc(p.primaryPosition || p.position || "CM")} · ${esc(p.teamName || "Free Agent")}</span>
      </div>`;
    }).join("")}</div>` : `<div class="empty-state">No players match your filter yet. Register players in Control Center → Football Database → Players.</div>`;
  } else {
    const cNames = ob.countryIds.map((id) => activeCountries.find((c) => c.id === id)?.name).filter(Boolean);
    const tNames = ob.teamIds.map((id) => activeTeams.find((t) => t.id === id)?.name).filter(Boolean);
    const pNames = ob.playerIds.map((id) => activePlayers.find((p) => p.id === id)?.fullName).filter(Boolean);
    bodyHtml = `
      <div class="card blue-glow">
        <div class="row-between"><strong>Countries (${cNames.length}/${MAX_FAV_COUNTRIES})</strong><button type="button" class="link-btn" data-ob-jump="0">Edit</button></div>
        <span class="small muted">${cNames.length ? esc(cNames.join(", ")) : "None selected"}</span>
      </div>
      <div class="card">
        <div class="row-between"><strong>Teams (${tNames.length})</strong><button type="button" class="link-btn" data-ob-jump="1">Edit</button></div>
        <span class="small muted">${tNames.length ? esc(tNames.join(", ")) : "None selected"}</span>
      </div>
      <div class="card">
        <div class="row-between"><strong>Players (${pNames.length})</strong><button type="button" class="link-btn" data-ob-jump="2">Edit</button></div>
        <span class="small muted">${pNames.length ? esc(pNames.join(", ")) : "None selected"}</span>
      </div>
    `;
  }

  host.innerHTML = `
    <div class="modal-header">
      <div class="col" style="gap:2px;">
        <span class="tiny muted" style="font-weight:800;letter-spacing:0.08em;">WELCOME TO SG FOOTBALL</span>
        <h2>Step ${ob.step + 1} of 4</h2>
      </div>
      <button type="button" class="link-btn" id="ob-skip">${ob.editMode ? "Cancel" : "Skip"}</button>
    </div>
    <div style="height:6px;border-radius:999px;background:var(--border);overflow:hidden;">
      <div style="height:100%;width:${(ob.step + 1) * 25}%;background:linear-gradient(90deg,var(--primary),var(--secondary));transition:width 0.3s ease;"></div>
    </div>
    <div>
      <h3 style="margin:2px 0 4px;font-size:21px;font-weight:900;">${titles[ob.step][0]}</h3>
      <p class="small muted" style="margin:0;">${titles[ob.step][1]}</p>
    </div>
    ${ob.step < 3 ? `<input class="input" id="ob-search" placeholder="Search…" value="${esc(ob.search)}" />` : ""}
    ${filtersHtml}
    <div style="flex:1;overflow-y:auto;padding-bottom:8px;">${bodyHtml}</div>
    <div class="row">
      ${ob.step > 0 ? `<button type="button" class="btn-outline" id="ob-back">Back</button>` : ""}
      <button type="button" class="btn-primary flex-1" id="ob-next">
        ${ob.step === 3 ? "START EXPLORING SG FOOTBALL" : "Continue"}
      </button>
    </div>
  `;

  host.querySelector("#ob-skip").onclick = async () => {
    closeOnboarding();
    if (!ob.editMode) {
      try { await saveUserPreferences({ countryIds: ob.countryIds, teamIds: ob.teamIds, playerIds: ob.playerIds, completed: false, skipped: true, step: ob.step }); } catch {}
      state.renderFn();
    }
  };
  const back = host.querySelector("#ob-back");
  if (back) back.onclick = () => { ob.step--; ob.search = ""; renderOnboarding(); };
  host.querySelector("#ob-next").onclick = async () => {
    if (ob.step < 3) { ob.step++; ob.search = ""; renderOnboarding(); return; }
    closeOnboarding();
    try {
      await saveUserPreferences({ countryIds: ob.countryIds, teamIds: ob.teamIds, playerIds: ob.playerIds, completed: true, skipped: false, step: 4 });
    } catch (err) {
      toast(err.message || "Could not save preferences.");
    }
    state.renderFn();
  };
  const sEl = host.querySelector("#ob-search");
  if (sEl) {
    sEl.oninput = (e) => {
      ob.search = e.target.value;
      const pos = e.target.selectionStart;
      renderOnboarding();
      const nextEl = host.querySelector("#ob-search");
      if (nextEl) { nextEl.focus(); nextEl.setSelectionRange(pos, pos); }
    };
  }
  host.querySelectorAll("[data-ob-country]").forEach((el) => el.onclick = () => {
    const id = el.dataset.obCountry;
    if (ob.countryIds.includes(id)) ob.countryIds = ob.countryIds.filter((x) => x !== id);
    else if (ob.countryIds.length >= MAX_FAV_COUNTRIES) toast(`Maximum ${MAX_FAV_COUNTRIES} countries allowed.`);
    else ob.countryIds = [...ob.countryIds, id];
    renderOnboarding();
  });
  host.querySelectorAll("[data-ob-team]").forEach((el) => el.onclick = () => {
    const id = el.dataset.obTeam;
    ob.teamIds = ob.teamIds.includes(id) ? ob.teamIds.filter((x) => x !== id) : [...ob.teamIds, id];
    renderOnboarding();
  });
  host.querySelectorAll("[data-ob-player]").forEach((el) => el.onclick = () => {
    const id = el.dataset.obPlayer;
    ob.playerIds = ob.playerIds.includes(id) ? ob.playerIds.filter((x) => x !== id) : [...ob.playerIds, id];
    renderOnboarding();
  });
  host.querySelectorAll("[data-ob-type]").forEach((el) => el.onclick = () => { ob.typeFilter = el.dataset.obType; renderOnboarding(); });
  host.querySelectorAll("[data-ob-cf]").forEach((el) => el.onclick = () => { ob.countryFilter = el.dataset.obCf; renderOnboarding(); });
  host.querySelectorAll("[data-ob-pos]").forEach((el) => el.onclick = () => { ob.posFilter = el.dataset.obPos; renderOnboarding(); });
  host.querySelectorAll("[data-ob-jump]").forEach((el) => el.onclick = () => { ob.step = Number(el.dataset.obJump); renderOnboarding(); });
}
