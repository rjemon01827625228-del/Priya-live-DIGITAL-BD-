import { initializeApp } from "https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js";
import {
  getAuth,
  onAuthStateChanged,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signOut
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js";
import {
  get,
  getDatabase,
  onValue,
  ref,
  set,
  update
} from "https://www.gstatic.com/firebasejs/10.14.1/firebase-database.js";

// Fill apiKey, authDomain, databaseURL, projectId, storageBucket, messagingSenderId, and appId from Firebase Console Web App settings:
const firebaseConfig = {
  apiKey: "",
  authDomain: "priya-live-6a824.firebaseapp.com",
  databaseURL: "https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app",
  projectId: "priya-live-6a824",
  storageBucket: "priya-live-6a824.firebasestorage.app",
  messagingSenderId: "149150701186",
  appId: ""
};

const ROLES_17 = [
  "OWNER", "MANAGER", "BD_MANAGER", "COUNTRY_MANAGER", "SUPER_ADMIN", "ADMIN",
  "AGENCY_ADMIN", "ASSISTANT_MANAGER", "OFFICIAL_BD", "OFFICIAL_AGENT",
  "CS", "CS_OFFICIAL_ROOM", "OFFICIAL_ROOM", "DIAMOND_SELLER", "COIN_SELLER",
  "SINGER", "BEST_AGENCY_TOP_ONE"
];

const isFirebaseConfigured = Boolean(
  firebaseConfig.apiKey &&
  firebaseConfig.projectId &&
  firebaseConfig.appId &&
  firebaseConfig.databaseURL
);
const app = isFirebaseConfigured ? initializeApp(firebaseConfig) : null;
const auth = app ? getAuth(app) : null;
const rtdb = app ? getDatabase(app, firebaseConfig.databaseURL) : null;

const state = {
  staff: null,
  activeSection: "DASHBOARD",
  countryFilter: "ALL",
  users: [],
  staffList: [],
  agencies: [],
  hosts: [],
  diamondSellers: [],
  coinSellers: [],
  payments: [],
  hostSalaries: [],
  commissionRecords: [],
  rooms: [],
  tickets: [],
  auditLogs: [],
  unsubs: []
};

const el = (id) => document.getElementById(id);

function showError(msg) {
  const box = el("login-error");
  box.textContent = msg;
  box.classList.remove("hidden");
}

function toast(msg) {
  const t = el("feedback-toast");
  t.textContent = msg;
  t.classList.remove("hidden");
  setTimeout(() => t.classList.add("hidden"), 4000);
}

el("toggle-pwd-btn").addEventListener("click", () => {
  const input = el("login-password");
  const next = input.type === "password" ? "text" : "password";
  input.type = next;
  el("toggle-pwd-btn").textContent = next === "text" ? "Hide" : "Show";
});

if (!isFirebaseConfigured) {
  showError("Add your Web App apiKey & appId for Priya Live (priya-live-6a824) in web-admin/app.js to connect.");
}

el("forgot-pwd-btn").addEventListener("click", async () => {
  if (!auth) return showError("Firebase Web App credentials are not configured in web-admin/app.js yet.");
  const email = el("login-email").value.trim();
  if (!email) return showError("Enter your email first to receive a password reset link.");
  try {
    await sendPasswordResetEmail(auth, email);
    showError("Password reset email sent to " + email);
  } catch (err) {
    showError(err.message);
  }
});

el("login-form").addEventListener("submit", async (e) => {
  e.preventDefault();
  if (!auth) return showError("Firebase Web App credentials are not configured in web-admin/app.js yet.");
  el("login-error").classList.add("hidden");
  const email = el("login-email").value.trim();
  const password = el("login-password").value;
  try {
    await signInWithEmailAndPassword(auth, email, password);
  } catch (err) {
    showError(err.message);
  }
});

el("signout-btn").addEventListener("click", () => { if (auth) signOut(auth); });
el("refresh-btn").addEventListener("click", () => { renderSection(); toast("Synced RTDB real-time data."); });
el("country-filter").addEventListener("change", (e) => {
  state.countryFilter = e.target.value;
  renderSection();
});

if (auth && rtdb) onAuthStateChanged(auth, async (user) => {
  state.unsubs.forEach((u) => {
    try { u(); } catch (_) {}
  });
  state.unsubs = [];
  if (!user) {
    state.staff = null;
    el("login-view").classList.remove("hidden");
    el("panel-view").classList.add("hidden");
    return;
  }

  try {
    const staffRef = ref(rtdb, `admin_staff/${user.uid}`);
    const snap = await get(staffRef);
    const staffData = snap.exists() ? snap.val() : null;

    if (!staffData || staffData.status !== "ACTIVE" || !ROLES_17.includes(staffData.role)) {
      await signOut(auth);
      showError("Unauthorized account. Ask the Owner to assign an active RTDB /admin_staff role for UID: " + user.uid);
      return;
    }

    state.staff = staffData;
    el("login-view").classList.add("hidden");
    el("panel-view").classList.remove("hidden");
    el("staff-name").textContent = staffData.displayName || staffData.email;
    el("staff-role-pill").textContent = staffData.role;
    el("staff-country-pill").textContent = staffData.assignedCountry || "GLOBAL";

    buildSidebar();
    subscribeCollections();
    renderSection();
  } catch (err) {
    showError("Permission check failed: " + err.message);
    await signOut(auth);
  }
});

function subscribeCollections() {
  const watch = (path, key) => {
    const unsub = onValue(ref(rtdb, path), (snap) => {
      const val = snap.val() || {};
      state[key] = Object.entries(val).map(([id, item]) => ({ _id: id, ...(item || {}) }));
      renderSection();
    }, (err) => console.warn(path, err.message));
    state.unsubs.push(unsub);
  };
  watch("users", "users");
  watch("admin_staff", "staffList");
  watch("agencies", "agencies");
  watch("hosts", "hosts");
  watch("diamond_sellers", "diamondSellers");
  watch("coin_sellers", "coinSellers");
  watch("payments", "payments");
  watch("host_salaries", "hostSalaries");
  watch("commission_records", "commissionRecords");
  watch("live_rooms", "rooms");
  watch("support_tickets", "tickets");
  watch("audit_logs", "auditLogs");
}

function sectionsForRole(role) {
  const base = [{ id: "DASHBOARD", label: "Overview & BD" }];
  if (role === "OWNER" || role === "SUPER_ADMIN") base.push({ id: "STAFF", label: "Roles & Staff (17)" });
  if (["OWNER", "SUPER_ADMIN", "MANAGER", "BD_MANAGER", "COUNTRY_MANAGER", "ADMIN", "CS", "DIAMOND_SELLER", "COIN_SELLER"].includes(role)) {
    base.push({ id: "USERS", label: "Users" });
  }
  base.push({ id: "AGENCIES", label: "Agencies & Hosts" });
  if (["OWNER", "SUPER_ADMIN", "MANAGER", "COUNTRY_MANAGER", "ADMIN", "DIAMOND_SELLER", "COIN_SELLER"].includes(role)) {
    base.push({ id: "SELLERS", label: "Diamond & Coin Sellers" });
  }
  base.push({ id: "SALARIES", label: "Salary & Commissions" });
  base.push({ id: "ROOMS", label: "Live / Party / Official Rooms" });
  base.push({ id: "SUPPORT", label: "CS Tickets" });
  base.push({ id: "AUDIT", label: "Audit Logs" });
  return base;
}

function buildSidebar() {
  const nav = el("sidebar-nav");
  nav.innerHTML = "";
  const items = sectionsForRole(state.staff.role);
  state.activeSection = items[0].id;
  items.forEach((item) => {
    const btn = document.createElement("button");
    btn.className = "nav-item" + (item.id === state.activeSection ? " active" : "");
    btn.textContent = item.label;
    btn.onclick = () => {
      state.activeSection = item.id;
      document.querySelectorAll(".nav-item").forEach((n) => n.classList.remove("active"));
      btn.classList.add("active");
      el("section-title").textContent = item.label;
      renderSection();
    };
    nav.appendChild(btn);
  });
}

function scopedList(list) {
  const role = state.staff?.role;
  const assignedCountry = state.staff?.assignedCountry || "GLOBAL";
  const countryScoped = ["MANAGER", "BD_MANAGER", "COUNTRY_MANAGER", "ASSISTANT_MANAGER", "AGENCY_ADMIN", "OFFICIAL_BD", "OFFICIAL_AGENT", "DIAMOND_SELLER", "COIN_SELLER"].includes(role);
  return list.filter((row) => {
    const rowCountry = row.country || row.assignedCountry || "Bangladesh";
    if (countryScoped && assignedCountry !== "GLOBAL" && rowCountry.toLowerCase() !== assignedCountry.toLowerCase()) return false;
    if (state.countryFilter !== "ALL" && rowCountry.toLowerCase() !== state.countryFilter.toLowerCase()) return false;
    if (role === "AGENCY_ADMIN" && state.staff.assignedAgencyId && row.agencyId && row.agencyId !== state.staff.assignedAgencyId) return false;
    return true;
  });
}

function renderSection() {
  if (!state.staff) return;
  const container = el("section-content");
  const users = scopedList(state.users);
  const agencies = scopedList(state.agencies);
  const hosts = scopedList(state.hosts);
  const dSellers = scopedList(state.diamondSellers);
  const cSellers = scopedList(state.coinSellers);

  if (state.activeSection === "DASHBOARD") {
    const online = users.filter((u) => u.isOnline).length;
    const diamondSupply = users.reduce((s, u) => s + Number(u.diamonds || u.diamondBalance || 0), 0);
    const coinSupply = users.reduce((s, u) => s + Number(u.coins || u.coinBalance || 0), 0);
    const sellerBal = [...dSellers, ...cSellers].reduce((s, x) => s + Number(x.remainingBalance || 0), 0);
    const kpis = [
      ["Total Users", users.length],
      ["Online / Offline", `${online} / ${Math.max(0, users.length - online)}`],
      ["Total Agencies", agencies.length],
      ["Total Hosts", hosts.length],
      ["Active Live Rooms", state.rooms.length],
      ["Diamond Supply", diamondSupply.toLocaleString()],
      ["Coin Supply", coinSupply.toLocaleString()],
      ["Seller Balances", sellerBal.toLocaleString()],
      ["Payments Recorded", state.payments.length],
      ["Active Staff", state.staffList.filter((s) => s.status === "ACTIVE").length]
    ];
    container.innerHTML = `<div class="kpi-grid">${kpis.map(([k, v]) =>
      `<div class="kpi-card"><div class="kpi-label">${k}</div><div class="kpi-value">${v}</div></div>`
    ).join("")}</div>`;
    return;
  }

  if (state.activeSection === "STAFF") {
    container.innerHTML = `
      <div class="panel-card">
        <h3>Assign Role (Zero-Trust RTDB + Privilege Escalation Guard)</h3>
        <div class="form-grid">
          <input id="st-uid" placeholder="Firebase UID" />
          <input id="st-email" placeholder="Staff Email" />
          <input id="st-name" placeholder="Display Name" />
          <select id="st-role">${ROLES_17.map((r) => `<option value="${r}">${r}</option>`).join("")}</select>
          <input id="st-country" value="Bangladesh" placeholder="Country or GLOBAL" />
          <button id="st-save" class="btn-gold-sm">Assign Role</button>
        </div>
      </div>
      <div class="panel-card table-wrap">
        <table>
          <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Country</th><th>Status</th></tr></thead>
          <tbody>${state.staffList.map((s) => `<tr><td>${s.displayName || s.adminUid || s._id}</td><td>${s.email || ""}</td><td>${s.role}</td><td>${s.assignedCountry}</td><td>${s.status}</td></tr>`).join("")}</tbody>
        </table>
      </div>`;
    el("st-save").onclick = async () => {
      const uid = el("st-uid").value.trim();
      const role = el("st-role").value;
      if (!uid) return toast("Target UID required.");
      if (state.staff.role !== "OWNER" && ["OWNER", "SUPER_ADMIN"].includes(role)) {
        return toast("Blocked: Only Owner can assign Owner/Super Admin.");
      }
      await set(ref(rtdb, `admin_staff/${uid}`), {
        adminUid: uid,
        uid,
        email: el("st-email").value.trim().toLowerCase(),
        displayName: el("st-name").value.trim() || uid,
        role,
        assignedCountry: el("st-country").value.trim() || "Bangladesh",
        status: "ACTIVE",
        assignedByUid: state.staff.adminUid || "",
        updatedAt: Date.now()
      });
      toast("Assigned " + role + " to " + uid);
    };
    return;
  }

  if (state.activeSection === "USERS") {
    container.innerHTML = `<div class="panel-card table-wrap"><table>
      <thead><tr><th>User ID</th><th>Name</th><th>Country</th><th>Coins</th><th>Diamonds</th><th>Status</th><th>Action</th></tr></thead>
      <tbody>${users.map((u) => `<tr>
        <td>${u.userId || u._id}</td><td>${u.username || ""}</td><td>${u.country || ""}</td>
        <td>${u.coins ?? u.coinBalance ?? 0}</td><td>${u.diamonds ?? u.diamondBalance ?? 0}</td>
        <td>${u.isBanned ? "BANNED" : "ACTIVE"}</td>
        <td><button class="btn-gold-sm" data-ban="${u._id}" data-cur="${!!u.isBanned}">${u.isBanned ? "Unban" : "Ban"}</button></td>
      </tr>`).join("")}</tbody>
    </table></div>`;
    container.querySelectorAll("[data-ban]").forEach((btn) => {
      btn.onclick = async () => {
        const uid = btn.getAttribute("data-ban");
        const cur = btn.getAttribute("data-cur") === "true";
        await update(ref(rtdb, `users/${uid}`), { isBanned: !cur, updatedAt: Date.now() });
        toast("Updated user " + uid);
      };
    });
    return;
  }

  if (state.activeSection === "SELLERS") {
    container.innerHTML = `
      <div class="panel-card">
        <h3>Diamond Sellers (${dSellers.length}) — Strictly Separate</h3>
        <div class="table-wrap"><table><thead><tr><th>Seller ID</th><th>Name</th><th>Country</th><th>Balance</th></tr></thead>
        <tbody>${dSellers.map((s) => `<tr><td>${s.sellerUid || s._id}</td><td>${s.displayName}</td><td>${s.country}</td><td>${s.remainingBalance || 0}</td></tr>`).join("")}</tbody></table></div>
      </div>
      <div class="panel-card">
        <h3>Coin Sellers (${cSellers.length}) — Strictly Separate</h3>
        <div class="table-wrap"><table><thead><tr><th>Seller ID</th><th>Name</th><th>Country</th><th>Balance</th></tr></thead>
        <tbody>${cSellers.map((s) => `<tr><td>${s.sellerUid || s._id}</td><td>${s.displayName}</td><td>${s.country}</td><td>${s.remainingBalance || 0}</td></tr>`).join("")}</tbody></table></div>
      </div>`;
    return;
  }

  const mapBySection = {
    AGENCIES: agencies.concat(hosts),
    SALARIES: state.hostSalaries.concat(state.commissionRecords),
    ROOMS: state.rooms,
    SUPPORT: state.tickets,
    AUDIT: state.auditLogs
  };
  const rows = mapBySection[state.activeSection] || [];
  container.innerHTML = `<div class="panel-card"><h3>${state.activeSection} (${rows.length})</h3><pre style="margin-top:10px;white-space:pre-wrap;font-size:12px;color:#b0a4ce">${JSON.stringify(rows.slice(0, 40), null, 2)}</pre></div>`;
}
