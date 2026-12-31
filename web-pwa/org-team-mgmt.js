/* ==========================================================================
   SG Football Web PWA — Team, Organisation & Tournament Governance Module
   Uses modular Firebase v10 SDK via state.fb ({ db, fsMod }) and Web Crypto
   CSPRNG + salted SHA-256 hashing (plaintext codes are NEVER stored).
   All dynamic HTML is escaped via esc() and URLs verified via safeHttps().
   ========================================================================== */

import { state, esc, safeHttps, toast } from "./core.js";

export const TEAM_ROLES = [
  { id: "TEAM_ADMIN", label: "Team Admin" },
  { id: "SQUAD_MANAGER", label: "Squad Manager" },
  { id: "LINEUP_MANAGER", label: "Lineup Manager" },
  { id: "TEAM_MEDIA_MANAGER", label: "Team Media Manager" },
  { id: "TEAM_NEWS_EDITOR", label: "Team News Editor" },
  { id: "TEAM_STATISTICIAN", label: "Team Statistician" },
  { id: "TEAM_VIEWER", label: "Team Viewer" }
];

export const ORG_SCOPES = [
  { id: "ENTIRE_ORG", label: "Entire Organization" },
  { id: "SELECTED_TEAMS", label: "Selected Teams" },
  { id: "SELECTED_TOURNAMENTS", label: "Selected Tournaments" },
  { id: "SELECTED_DEPARTMENTS", label: "Selected Departments" },
  { id: "READ_ONLY", label: "Read-Only" }
];

function randomChars(alphabet, len) {
  const arr = new Uint32Array(len);
  crypto.getRandomValues(arr);
  let out = "";
  for (let i = 0; i < len; i++) out += alphabet[arr[i] % alphabet.length];
  return out;
}

export function generateTeamCode() {
  const alpha = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  return `SG-${randomChars(alpha, 4)}-${randomChars(alpha, 4)}-${randomChars(alpha, 4)}`;
}

export function generateSaltHex() {
  const b = new Uint8Array(16);
  crypto.getRandomValues(b);
  return Array.from(b).map((x) => x.toString(16).padStart(2, "0")).join("");
}

export async function sha256Hex(rawCode, saltHex) {
  const normalized = String(rawCode || "").trim().toUpperCase().replace(/[^A-Z0-9]/g, "");
  const enc = new TextEncoder().encode(`${saltHex}:${normalized}`);
  const buf = await crypto.subtle.digest("SHA-256", enc);
  return Array.from(new Uint8Array(buf)).map((x) => x.toString(16).padStart(2, "0")).join("");
}

async function appendActivityLog(entry) {
  if (!state.fb || !state.user) return;
  const { db, fsMod } = state.fb;
  try {
    await fsMod.addDoc(fsMod.collection(db, "activityLogs"), {
      scopeType: entry.scopeType || "PLATFORM",
      scopeId: entry.scopeId || "",
      teamId: entry.teamId || "",
      organizationId: entry.organizationId || "",
      tournamentId: entry.tournamentId || "",
      actorUid: state.user.uid,
      actorName: (state.user.displayName || state.user.email || "Admin").slice(0, 80),
      action: String(entry.action || "ACTION").slice(0, 80),
      targetType: String(entry.targetType || "").slice(0, 40),
      targetId: String(entry.targetId || "").slice(0, 128),
      summary: String(entry.summary || "").slice(0, 500),
      outcome: entry.outcome || "SUCCESS",
      createdAt: fsMod.serverTimestamp()
    });
  } catch {
    // Non-fatal audit fallback
  }
}

export async function renderAdminTeamOwnershipSection(container) {
  if (!state.fb) {
    container.innerHTML = `<div class="card muted">Connect Firebase to manage team ownership.</div>`;
    return;
  }
  const { db, fsMod } = state.fb;
  container.innerHTML = `<div class="card muted">Loading team ownership &amp; disputes…</div>`;
  try {
    const [teamsSnap, ownSnap] = await Promise.all([
      fsMod.getDocs(fsMod.collection(db, "teams")),
      fsMod.getDocs(fsMod.collection(db, "teamOwnerships")).catch(() => ({ docs: [] }))
    ]);
    const ownerships = ownSnap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
    const ownByTeam = new Map(ownerships.map((o) => [o.teamId || o.id, o]));
    const teams = teamsSnap.docs
      .map((doc) => ({ id: doc.id, ...doc.data() }))
      .sort((a, b) => String(a.name || "").localeCompare(String(b.name || "")));
    state.teams = teams;
    container.innerHTML = `
      <div class="card" style="margin-bottom:12px;">
        <h3 style="margin:0 0 4px;">Team Ownership &amp; Disputes</h3>
        <div class="muted" style="font-size:12px;">${teams.length} global teams synced · ${ownerships.length} ownership audit records</div>
      </div>
      ${teams.length ? teams.map((t) => {
        const o = ownByTeam.get(t.id);
        const disputeStatus = o?.disputeStatus || "NONE";
        const ownerLabel = o?.ownerName || t.managerName || String(t.ownerId || "").slice(0, 10) || "—";
        const mgrCount = Array.isArray(t.managerUids) ? Math.max(1, t.managerUids.length) : 1;
        return `
        <div class="card" style="margin-bottom:8px;">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <div>
              <strong>${esc(t.name || t.id)} (${esc(t.shortName || "TFC")})</strong>
              <div class="muted" style="font-size:12px;">Owner: ${esc(ownerLabel)} · ${mgrCount} managers · ${esc(t.status || "ACTIVE")}</div>
              <div class="muted" style="font-size:11px;">${esc(t.country || "Global")} · Policy: ${esc(t.registrationPolicy || "APPROVAL_REQUIRED")}</div>
              ${o?.disputeNotes ? `<div style="font-size:12px;color:#fbbf24;margin-top:4px;">${esc(o.disputeNotes)}</div>` : ""}
            </div>
            <span class="pill">${esc(disputeStatus)}</span>
          </div>
          <div style="display:flex;gap:8px;margin-top:8px;">
            <button type="button" class="btn-small-outline" data-dispute-id="${esc(t.id)}" data-dispute-name="${esc(t.name || t.id)}" data-dispute-owner="${esc(t.ownerId || "")}" data-dispute-next="${disputeStatus === "UNDER_REVIEW" ? "RESOLVED" : "UNDER_REVIEW"}">
              ${disputeStatus === "UNDER_REVIEW" ? "Mark Resolved" : "Flag Dispute"}
            </button>
          </div>
        </div>
      `;
      }).join("") : `<div class="card muted">No global teams registered yet. Add a team in Global Teams and it will appear here automatically.</div>`}
    `;
    container.querySelectorAll("[data-dispute-id]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const id = btn.getAttribute("data-dispute-id");
        const teamName = btn.getAttribute("data-dispute-name") || id;
        const ownerUid = btn.getAttribute("data-dispute-owner") || state.user.uid;
        const next = btn.getAttribute("data-dispute-next");
        await fsMod.setDoc(fsMod.doc(db, "teamOwnerships", id), {
          teamId: id,
          teamName: teamName.slice(0, 80),
          ownerUid,
          disputeStatus: next,
          disputeNotes: next === "RESOLVED" ? "Resolved by Super Admin" : "Flagged for ownership review",
          updatedAt: fsMod.serverTimestamp()
        }, { merge: true });
        await appendActivityLog({ action: "TEAM_DISPUTE_UPDATED", targetType: "TEAM", targetId: id, teamId: id, summary: `Set dispute status to ${next}` });
        toast(`Ownership dispute marked ${next}`);
        renderAdminTeamOwnershipSection(container);
      });
    });
  } catch (e) {
    container.innerHTML = `<div class="card" style="color:#ff7b90;">Error: ${esc(e.message)}</div>`;
  }
}

export async function renderAdminRegistrationRequestsSection(container) {
  if (!state.fb) {
    container.innerHTML = `<div class="card muted">Connect Firebase to manage registration requests.</div>`;
    return;
  }
  const { db, fsMod } = state.fb;
  container.innerHTML = `<div class="card muted">Loading tournament registration requests…</div>`;
  try {
    const snap = await fsMod.getDocs(fsMod.query(fsMod.collection(db, "teamRegistrationRequests"), fsMod.limit(60)));
    const reqs = snap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
    container.innerHTML = `
      <div class="card" style="margin-bottom:12px;">
        <h3 style="margin:0 0 4px;">Tournament Registration Requests</h3>
        <div class="muted" style="font-size:12px;">Explicit owner approval prevents unauthorized tournament registrations.</div>
      </div>
      ${reqs.length ? reqs.map((r) => `
        <div class="card" style="margin-bottom:8px;">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <div>
              <strong>${esc(r.teamName)} → ${esc(r.tournamentName)}</strong>
              <div class="muted" style="font-size:12px;">By ${esc(r.requestedByName || "Organizer")} · ${esc(r.organizationName || "")}</div>
              ${r.codeVerified ? `<div style="font-size:11px;color:#00D26A;">✓ Security code verified</div>` : ""}
            </div>
            <span class="pill">${esc(r.status)}</span>
          </div>
          ${(r.status === "PENDING_APPROVAL" || r.status === "AUTHORIZATION_REQUIRED") ? `
            <div style="display:flex;gap:8px;margin-top:8px;">
              <button type="button" class="btn-primary" style="flex:1;min-height:44px;" data-req-approve="${esc(r.id)}">Approve</button>
              <button type="button" class="btn-small-outline" style="flex:1;min-height:44px;color:#ff6b81;" data-req-reject="${esc(r.id)}">Reject</button>
            </div>
          ` : ""}
        </div>
      `).join("") : `<div class="card muted">No registration requests pending.</div>`}
    `;
    container.querySelectorAll("[data-req-approve]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const id = btn.getAttribute("data-req-approve");
        const req = reqs.find((x) => x.id === id);
        if (!req) return;
        await fsMod.runTransaction(db, async (tx) => {
          const reqRef = fsMod.doc(db, "teamRegistrationRequests", id);
          const teamRef = fsMod.doc(db, "teams", req.teamId);
          const tTeamRef = fsMod.doc(db, "tournaments", req.tournamentId, "teams", req.teamId);
          const ts = await tx.get(teamRef);
          const td = ts.data() || {};
          tx.update(reqRef, {
            status: "APPROVED",
            decidedByUid: state.user?.uid || "",
            decidedAt: fsMod.serverTimestamp(),
            updatedAt: fsMod.serverTimestamp()
          });
          tx.set(tTeamRef, {
            globalTeamId: req.teamId,
            tournamentId: req.tournamentId,
            ownerId: td.ownerId || req.teamOwnerUid || "",
            name: td.name || req.teamName,
            shortName: td.shortName || String(req.teamName || "TM").slice(0, 3).toUpperCase(),
            logoUrl: safeHttps(td.logoUrl) || "",
            country: td.country || "",
            primaryColorHex: td.primaryColorHex || "#00A8FF",
            registrationStatus: "APPROVED",
            visibility: "PUBLIC",
            group: "A",
            updatedAt: fsMod.serverTimestamp()
          });
        });
        await appendActivityLog({ action: "TEAM_REGISTRATION_APPROVED", teamId: req.teamId, tournamentId: req.tournamentId, summary: `Approved ${req.teamName} for ${req.tournamentName}` });
        toast(`Approved ${req.teamName}`);
        renderAdminRegistrationRequestsSection(container);
      });
    });
    container.querySelectorAll("[data-req-reject]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const id = btn.getAttribute("data-req-reject");
        const req = reqs.find((x) => x.id === id);
        if (!req) return;
        await fsMod.updateDoc(fsMod.doc(db, "teamRegistrationRequests", id), {
          status: "REJECTED",
          updatedAt: fsMod.serverTimestamp()
        });
        await appendActivityLog({ action: "TEAM_REGISTRATION_REJECTED", teamId: req.teamId, tournamentId: req.tournamentId, summary: `Rejected ${req.teamName} for ${req.tournamentName}` });
        toast(`Rejected ${req.teamName}`);
        renderAdminRegistrationRequestsSection(container);
      });
    });
  } catch (e) {
    container.innerHTML = `<div class="card" style="color:#ff7b90;">Error: ${esc(e.message)}</div>`;
  }
}

export async function renderAdminSecurityCodesSection(container) {
  if (!state.fb) {
    container.innerHTML = `<div class="card muted">Connect Firebase to manage security codes.</div>`;
    return;
  }
  const { db, fsMod } = state.fb;
  container.innerHTML = `<div class="card muted">Loading hashed security codes &amp; audit trail…</div>`;
  try {
    const [codesSnap, logsSnap] = await Promise.all([
      fsMod.getDocs(fsMod.query(fsMod.collection(db, "teamSecurityCodes"), fsMod.limit(50))),
      fsMod.getDocs(fsMod.query(fsMod.collection(db, "activityLogs"), fsMod.limit(25))).catch(() => ({ docs: [] }))
    ]);
    const codes = codesSnap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
    const logs = logsSnap.docs.map((doc) => ({ id: doc.id, ...doc.data() }));
    container.innerHTML = `
      <div class="card" style="margin-bottom:12px;">
        <h3 style="margin:0 0 4px;">Hashed Team Security Codes</h3>
        <div class="muted" style="font-size:12px;">Plaintext codes are never stored in Firestore. Only salted SHA-256 digests and last-4 hints are retained.</div>
      </div>
      ${codes.length ? codes.map((c) => `
        <div class="card" style="margin-bottom:8px;">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
            <div>
              <strong>${esc(c.teamName || c.teamId)} · ****${esc(c.codeHintLast4 || "????")}</strong>
              <div class="muted" style="font-size:12px;">${esc(c.label || "Registration Code")} · Uses ${Number(c.usesCount || 0)}/${Number(c.maxUses || 1)} · Failed ${Number(c.failedAttempts || 0)}</div>
            </div>
            <span class="pill">${esc(c.status)}</span>
          </div>
          ${c.status === "ACTIVE" ? `
            <button type="button" class="btn-small-outline" style="margin-top:8px;color:#ff6b81;" data-revoke-code="${esc(c.id)}">Revoke Compromised Code</button>
          ` : ""}
        </div>
      `).join("") : `<div class="card muted">No team security codes generated yet.</div>`}
      ${logs.length ? `
        <div class="card" style="margin-top:12px;">
          <h4 style="margin:0 0 8px;">Recent Immutable Activity Logs</h4>
          ${logs.map((l) => `
            <div style="border-bottom:1px solid rgba(255,255,255,0.06);padding:6px 0;font-size:12px;">
              <strong style="color:#38BDF8;">${esc(l.action)}</strong> · <span>${esc(l.outcome || "SUCCESS")}</span>
              <div>${esc(l.summary || "")}</div>
            </div>
          `).join("")}
        </div>
      ` : ""}
    `;
    container.querySelectorAll("[data-revoke-code]").forEach((btn) => {
      btn.addEventListener("click", async () => {
        const id = btn.getAttribute("data-revoke-code");
        const code = codes.find((x) => x.id === id);
        if (!code) return;
        await fsMod.updateDoc(fsMod.doc(db, "teamSecurityCodes", id), {
          status: "REVOKED",
          revokedReason: "Revoked by Super Admin",
          updatedAt: fsMod.serverTimestamp()
        });
        await appendActivityLog({ action: "SECURITY_CODE_REVOKED", teamId: code.teamId, targetId: id, outcome: "WARNING", summary: `Revoked code ****${code.codeHintLast4}` });
        toast(`Revoked ****${code.codeHintLast4}`);
        renderAdminSecurityCodesSection(container);
      });
    });
  } catch (e) {
    container.innerHTML = `<div class="card" style="color:#ff7b90;">Error: ${esc(e.message)}</div>`;
  }
}
