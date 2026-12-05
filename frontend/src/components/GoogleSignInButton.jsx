import React, { useEffect, useRef, useState } from "react";

export function GoogleSignInButton({ clientId, onCredential, disabled }) {
  const containerRef = useRef(null);
  const onCredentialRef = useRef(onCredential);
  onCredentialRef.current = onCredential;

  const [sdkReady, setSdkReady] = useState(
    () => typeof window !== "undefined" && Boolean(window.google?.accounts?.id)
  );

  useEffect(() => {
    if (sdkReady) return undefined;
    const interval = setInterval(() => {
      if (window.google?.accounts?.id) {
        setSdkReady(true);
        clearInterval(interval);
      }
    }, 150);
    return () => clearInterval(interval);
  }, [sdkReady]);

  useEffect(() => {
    if (!sdkReady || !clientId || !containerRef.current) return undefined;
    const container = containerRef.current;
    container.innerHTML = "";

    window.google.accounts.id.initialize({
      client_id: clientId,
      callback: (response) => {
        if (response?.credential) {
          onCredentialRef.current(response.credential);
        }
      },
      ux_mode: "popup",
    });

    window.google.accounts.id.renderButton(container, {
      theme: "outline",
      size: "large",
      type: "standard",
      text: "signin_with",
      shape: "rectangular",
      width: 320,
    });

    return () => {
      container.innerHTML = "";
    };
  }, [sdkReady, clientId]);

  if (!clientId) {
    return (
      <div className="alert alert-info">
        <div>
          <strong>Google OAuth Client ID not configured yet.</strong>
          <div style={{ marginTop: 4 }}>
            Set <code>GOOGLE_CLIENT_ID</code> on the backend or{" "}
            <code>VITE_GOOGLE_CLIENT_ID</code> in <code>frontend/.env</code>, then
            reload.
          </div>
        </div>
      </div>
    );
  }

  return (
    <div style={{ opacity: disabled ? 0.6 : 1, pointerEvents: disabled ? "none" : "auto" }}>
      <div ref={containerRef} data-testid="google-signin-button" />
      {!sdkReady && (
        <p className="muted" style={{ fontSize: "0.84rem", marginTop: 8 }}>
          Loading Google Sign-In SDK…
        </p>
      )}
    </div>
  );
}
