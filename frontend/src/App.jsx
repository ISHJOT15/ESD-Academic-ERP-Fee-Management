import React, { useEffect, useState } from "react";
import { api } from "./api/client.js";
import { AdminDashboard } from "./components/AdminDashboard.jsx";
import { LoginView } from "./components/LoginView.jsx";
import { NormalUserView } from "./components/NormalUserView.jsx";

const TOKEN_STORAGE_KEY = "academic_erp_auth_token";

export function App() {
  const [token, setToken] = useState(() => localStorage.getItem(TOKEN_STORAGE_KEY) || "");
  const [user, setUser] = useState(null);
  const [googleClientId, setGoogleClientId] = useState(
    () => import.meta.env.VITE_GOOGLE_CLIENT_ID || ""
  );
  const [booting, setBooting] = useState(true);
  const [authLoading, setAuthLoading] = useState(false);
  const [authError, setAuthError] = useState(null);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const cfg = await api.getAuthConfig();
        if (active && cfg?.googleClientId && !import.meta.env.VITE_GOOGLE_CLIENT_ID) {
          setGoogleClientId(cfg.googleClientId);
        }
      } catch {
        // Backend config optional if VITE_GOOGLE_CLIENT_ID is provided
      }

      if (token) {
        try {
          const me = await api.getMe(token);
          if (active) setUser(me);
        } catch {
          localStorage.removeItem(TOKEN_STORAGE_KEY);
          if (active) {
            setToken("");
            setUser(null);
          }
        }
      }
      if (active) setBooting(false);
    })();
    return () => {
      active = false;
    };
  }, [token]);

  const handleGoogleCredential = async (idToken) => {
    setAuthLoading(true);
    setAuthError(null);
    try {
      const res = await api.loginWithGoogle(idToken);
      localStorage.setItem(TOKEN_STORAGE_KEY, res.token);
      setToken(res.token);
      setUser(res.user);
    } catch (err) {
      setAuthError(err.message || "Google sign-in failed.");
    } finally {
      setAuthLoading(false);
    }
  };

  const handleLogout = () => {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    if (window.google?.accounts?.id) {
      window.google.accounts.id.disableAutoSelect();
    }
    setToken("");
    setUser(null);
    setAuthError(null);
  };

  return (
    <div>
      <header className="topbar">
        <div className="topbar-inner">
          <div className="brand">
            <div className="brand-mark">ERP</div>
            <div>
              <p className="brand-title">Academic ERP · Accounts Fee CRUD</p>
              <p className="brand-sub">
                Module 6.2 · Individual &amp; Domain Fee Management
              </p>
            </div>
          </div>

          {user && (
            <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
              <div className="user-pill">
                {user.picture && (
                  <img
                    src={user.picture}
                    alt={user.name}
                    className="user-avatar"
                    referrerPolicy="no-referrer"
                  />
                )}
                <div className="user-meta">
                  <strong>{user.name}</strong>
                  <small>{user.email}</small>
                </div>
                <span
                  className={`role-badge ${
                    user.role === "ADMIN" ? "role-badge--admin" : "role-badge--user"
                  }`}
                >
                  {user.role === "ADMIN"
                    ? `ADMIN · ${user.department || "Accounts"}`
                    : "NORMAL USER"}
                </span>
              </div>
              <button
                type="button"
                className="btn btn-outline-light btn-sm"
                onClick={handleLogout}
              >
                Sign out
              </button>
            </div>
          )}
        </div>
      </header>

      {booting ? (
        <div className="container">
          <div className="panel">
            <p className="muted">Initializing session…</p>
          </div>
        </div>
      ) : !user ? (
        <LoginView
          googleClientId={googleClientId}
          onGoogleCredential={handleGoogleCredential}
          loading={authLoading}
          error={authError}
        />
      ) : (
        <main className="container">
          {user.role === "ADMIN" ? (
            <AdminDashboard token={token} />
          ) : (
            <NormalUserView token={token} />
          )}
        </main>
      )}
    </div>
  );
}

export default App;
