import React from "react";
import { GoogleSignInButton } from "./GoogleSignInButton.jsx";

export function LoginView({ googleClientId, onGoogleCredential, loading, error }) {
  return (
    <div className="login-shell">
      <div className="login-card">
        <span className="kicker">Academic ERP · Module 6.2</span>
        <h1>Accounts Fee Management Portal</h1>
        <p className="muted" style={{ marginTop: 0, marginBottom: 20 }}>
          Sign in with Google OAuth. Access is strictly governed by database
          Role-Based Access Control (RBAC):
        </p>

        {error && (
          <div className="alert alert-error" role="alert">
            <span>{error}</span>
          </div>
        )}

        <div style={{ margin: "22px 0" }}>
          <GoogleSignInButton
            clientId={googleClientId}
            onCredential={onGoogleCredential}
            disabled={loading}
          />
          {loading && (
            <p className="muted" style={{ fontSize: "0.86rem", marginTop: 8 }}>
              Verifying Google ID token with backend…
            </p>
          )}
        </div>

        <div
          style={{
            borderTop: "1px solid var(--border)",
            paddingTop: 14,
            marginTop: 18,
          }}
        >
          <strong style={{ fontSize: "0.86rem" }}>RBAC Role Mapping</strong>
          <ul className="info-list">
            <li>
              <strong>Admin (Accounts Department):</strong> Employees in the{" "}
              <code>Accounts</code> department (<code>m.ishjot@gmail.com</code>)
              get full Create, Read, Update, and Delete access for individual
              students and entire domains.
            </li>
            <li>
              <strong>Normal User (Student / Other Staff):</strong> Separate
              Google accounts receive read-only access to their own fee status
              and receive <code>403 Forbidden</code> on Accounts CRUD endpoints.
            </li>
          </ul>
        </div>
      </div>
    </div>
  );
}
