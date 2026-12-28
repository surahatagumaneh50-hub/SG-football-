// SG Football iPhone Safari PWA — App Shell Bootstrap
import { state, esc, initials, initFirebase } from "./core.js";
import { openOnboarding } from "./onboarding.js";
import { renderPublicView, bindPublicEvents, openCreateTournamentModal, openAuthModal } from "./views-public.js";
import { openAdminPanel, renderAdminPanel } from "./admin-panel.js";
import { loadCommunityData, renderCommunityTab, bindCommunityEvents } from "./community-views.js";
import { detectLivePreviewTournamentId, mountLivePreview, renderLivePreview } from "./live-preview.js";
import { detectLivePreviewTournamentId, mountLivePreview, renderLivePreview } from "./live-preview.js";

function spawnSplashParticles() {
  const wrap = document.getElementById("splash-particles");
  if (!wrap) return;
  for (let i = 0; i < 16; i++) {
    const p = document.createElement("span");
    p.className = "particle";
    p.style.left = `${8 + Math.random() * 84}%`;
    p.style.top = `${12 + Math.random() * 76}%`;
    p.style.animationDelay = `${Math.random() * 3.5}s`;
    if (i % 3 === 0) {
      p.style.background = "#FF1493";
      p.style.boxShadow = "0 0 10px #FF1493";
    }
    wrap.appendChild(p);
  }
}

function setSplashProgress(pct, label) {
  const fill = document.getElementById("splash-fill");
  const runner = document.getElementById("splash-runner");
  const status = document.getElementById("splash-status");
  if (fill) fill.style.width = `${pct}%`;
  if (runner) runner.style.left = `${pct}%`;
  if (status && label) status.textContent = label;
}

function hideSplash() {
  setSplashProgress(100, "Kickoff ready!");
  setTimeout(() => {
    const s = document.getElementById("splash-screen");
    if (s) s.classList.add("fade-out");
    setTimeout(() => s?.remove(), 480);
  }, 260);
}

function registerServiceWorker() {
  if ("serviceWorker" in navigator) {
    navigator.serviceWorker.register("./sw.js").catch(() => {});
  }
}

function checkIosInstallBanner() {
  const isIos = /iPad|iPhone|iPod/.test(navigator.userAgent) && !window.MSStream;
  const isStandalone = window.matchMedia("(display-mode: standalone)").matches || window.navigator.standalone === true;
  if (isIos && !isStandalone && !localStorage.getItem("sg_ios_banner_dismissed")) {
    document.getElementById("ios-install-banner")?.classList.remove("hidden");
  }
}

function renderDrawer() {
  const panel = document.getElementById("drawer-content");
  if (!panel) return;
  const item = (label, action, active = false) =>
    `<button type="button" class="drawer-item ${active ? "active" : ""}" data-drawer-act="${esc(action)}">${label}</button>`;

  panel.innerHTML = `
    <div class="row-between" style="padding:0 4px 10px;border-bottom:1px solid var(--border);margin-bottom:6px;">
      <div class="row"><img src="./assets/sg_football_logo.png" alt="SG Football" style="width:30px;height:30px;" /><div><strong style="font-size:15px;">SG FOOTBALL</strong><div class="tiny" style="color:var(--secondary);">${state.user ? esc(state.user.displayName || state.user.email || "Signed In") : "Guest Preview"}</div></div></div>
      <button type="button" class="icon-btn ghost" id="btn-close-drawer" aria-label="Close">&times;</button>
    </div>
    <div class="drawer-group">Explore</div>
    ${item("🏠 Home", "tab:home", state.tab === "home")}
    ${item("🔴 Live Match Center", "tab:matches", state.tab === "matches")}
    ${item("📊 Daily Polls", "tab:polls", state.tab === "polls")}
    ${item("⚽ SG Fantasy Football", "tab:fantasy", state.tab === "fantasy")}
    ${item("🏆 Tournaments & Cups", "tab:tournaments", state.tab === "tournaments")}
    ${item("🎯 Predictions", "tab:predictions", state.tab === "predictions")}
    ${item("📰 News", "tab:news", state.tab === "news")}
    ${item("🔍 Global Search", "tab:search", state.tab === "search")}
    <div class="drawer-group">My Football</div>
    ${item("🪪 Football Identity & XP", "tab:identity", state.tab === "identity")}
    ${item("✍️ Publisher Studio", "tab:publisher", state.tab === "publisher")}
    ${item("⭐ Edit Favourites", "onboarding")}
    ${item("➕ Create Tournament", "create_tourn")}
    ${item("👤 Profile & Account", "tab:profile", state.tab === "profile")}
    ${item("📲 Add to Home Screen", "install")}
    ${state.adminAccess.authorized ? `
      <div class="drawer-group">Administration</div>
      ${item("🛡 SG Control Center (/admin)", "admin:dashboard")}
      ${item("📡 Live Preview URLs", "admin:live_preview")}
      ${item("🔴 Live Score Operator", "admin:live_control")}
      ${item("📅 Manage Scheduled Matches", "admin:matches")}
      ${item("🌍 Countries, Teams & Players", "admin:db_overview")}
      ${item("⚡ Fixture Generator", "admin:fixtures")}
      ${item("📢 Ads & Sponsors", "admin:ads")}
      ${item("📰 News & Media", "admin:news")}
      ${item("🤖 AI Studio", "admin:ai_studio")}
      ${item("⚙️ Global Settings", "admin:settings")}
    ` : ""}
    ${!state.user ? `<div style="margin-top:auto;padding-top:12px;"><button type="button" class="btn-primary full-width" data-drawer-act="auth">Sign In</button></div>` : ""}
  `;

  panel.querySelector("#btn-close-drawer").onclick = closeDrawer;
  panel.querySelectorAll("[data-drawer-act]").forEach((btn) => btn.onclick = () => {
    const act = btn.dataset.drawerAct;
    closeDrawer();
    if (act.startsWith("tab:")) {
      state.selectedTournamentId = null;
      state.tab = act.slice(4);
      renderApp();
    } else if (act.startsWith("admin:")) {
      openAdminPanel(act.slice(6));
    } else if (act === "onboarding") {
      openOnboarding(0, true);
    } else if (act === "create_tourn") {
      openCreateTournamentModal();
    } else if (act === "install") {
      document.getElementById("install-modal")?.classList.remove("hidden");
    } else if (act === "auth") {
      openAuthModal();
    }
  });
}

function openDrawer() {
  renderDrawer();
  document.getElementById("drawer-modal")?.classList.remove("hidden");
}

function closeDrawer() {
  document.getElementById("drawer-modal")?.classList.add("hidden");
}

function renderApp() {
  const avatar = document.getElementById("header-avatar");
  if (avatar) avatar.textContent = state.user ? initials(state.user.displayName || state.user.email) : "SG";

  const conn = document.getElementById("connection-badge");
  if (conn) {
    if (!state.firebaseConfigured) conn.textContent = "Config Needed";
    else if (!state.user) conn.textContent = "Guest Mode";
    else if (state.adminAccess.authorized) conn.textContent = state.adminAccess.isSuperAdmin ? "Super Admin Connected" : "Admin Connected";
    else conn.textContent = "Live Cloud Synced";
  }

  const adminBtn = document.getElementById("btn-header-admin");
  if (adminBtn) adminBtn.classList.toggle("hidden", !state.adminAccess.authorized);

  document.querySelectorAll(".nav-tab").forEach((t) => {
    t.classList.toggle("active", t.dataset.tab === state.tab);
  });

  const main = document.getElementById("main-content");
  if (main) {
    if (detectLivePreviewTournamentId()) {
      renderLivePreview();
      return;
    }
    const communityHtml = renderCommunityTab(state.tab);
    if (communityHtml !== null) {
      main.innerHTML = communityHtml;
      bindCommunityEvents(renderApp);
    } else {
      main.innerHTML = renderPublicView();
      bindPublicEvents(openAdminPanel);
    }
  }
}

function bindShellEvents() {
  document.getElementById("btn-open-drawer")?.addEventListener("click", openDrawer);
  document.getElementById("drawer-modal")?.addEventListener("click", (e) => {
    if (e.target.id === "drawer-modal") closeDrawer();
  });
  document.getElementById("btn-header-search")?.addEventListener("click", () => {
    state.tab = "search";
    renderApp();
  });
  document.getElementById("btn-header-admin")?.addEventListener("click", () => openAdminPanel("dashboard"));
  document.getElementById("btn-header-profile")?.addEventListener("click", () => {
    state.tab = "profile";
    renderApp();
  });

  document.querySelectorAll(".nav-tab").forEach((btn) => {
    btn.addEventListener("click", () => {
      state.selectedTournamentId = null;
      state.tab = btn.dataset.tab;
      renderApp();
      document.getElementById("main-content")?.scrollTo({ top: 0, behavior: "smooth" });
    });
  });

  document.getElementById("btn-banner-how")?.addEventListener("click", () => document.getElementById("install-modal")?.classList.remove("hidden"));
  document.getElementById("btn-banner-dismiss")?.addEventListener("click", () => {
    localStorage.setItem("sg_ios_banner_dismissed", "1");
    document.getElementById("ios-install-banner")?.classList.add("hidden");
  });
  document.getElementById("btn-close-install")?.addEventListener("click", () => document.getElementById("install-modal")?.classList.add("hidden"));
  document.getElementById("btn-got-it-install")?.addEventListener("click", () => document.getElementById("install-modal")?.classList.add("hidden"));

  // Allow backdrop taps to close lightweight modals
  ["install-modal", "auth-modal", "action-modal"].forEach((id) => {
    document.getElementById(id)?.addEventListener("click", (e) => {
      if (e.target.id === id) e.target.classList.add("hidden");
    });
  });
}

async function boot() {
  spawnSplashParticles();
  registerServiceWorker();
  checkIosInstallBanner();
  bindShellEvents();

  state.renderFn = renderApp;
  state.renderAdminFn = renderAdminPanel;

  setSplashProgress(20, "Preparing the pitch…");
  let onboardingShownForSession = false;

  try {
    await initFirebase((pct, label) => setSplashProgress(pct, label));
  } catch (err) {
    console.warn("SG Football boot warning:", err);
  }

  await loadCommunityData().catch(() => {});
  setSplashProgress(88, "Getting everything ready…");

  const sharedLiveId = detectLivePreviewTournamentId();
  if (sharedLiveId) {
    mountLivePreview(sharedLiveId);
  } else {
    renderApp();
  }
  hideSplash();

  // First-time onboarding auto-trigger after login (synced across iPhone & Android)
  const checkFirstTime = () => {
    if (onboardingShownForSession || sharedLiveId) return;
    if (state.user && state.prefs && !state.prefs.onboardingCompleted && !state.prefs.onboardingSkipped) {
      onboardingShownForSession = true;
      setTimeout(() => openOnboarding(Number(state.prefs?.onboardingStep || 0), false), 450);
    }
  };
  checkFirstTime();
  const prevRender = state.renderFn;
  state.renderFn = () => {
    prevRender();
    checkFirstTime();
  };
}

boot();
