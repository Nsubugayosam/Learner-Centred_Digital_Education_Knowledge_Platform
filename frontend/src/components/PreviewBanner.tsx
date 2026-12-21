"use client";
import { useState } from "react";
import { resetPreviewStore } from "@/lib/preview/store";

export function PreviewBanner({
  title = "Preview mode · Local demonstration, not synced with the server",
  detail = "Example data and preview actions stay in this browser only and never alter real learner or school records.",
  showReset = true,
  onReset,
}: {
  title?: string;
  detail?: string;
  showReset?: boolean;
  onReset?: () => void;
}) {
  const [resetMsg, setResetMsg] = useState("");
  function handleReset() {
    resetPreviewStore();
    onReset?.();
    setResetMsg("Preview data reset to baseline.");
    setTimeout(() => setResetMsg(""), 3500);
  }
  return (
    <div className="preview-banner" role="region" aria-label="Preview mode notice">
      <div className="preview-banner-body">
        <span className="badge status-preview">Preview — not synced</span>
        <div>
          <strong>{title}</strong>
          <p className="muted small" style={{ margin: "0.15rem 0 0" }}>{detail}</p>
        </div>
      </div>
      <div className="preview-banner-actions">
        {resetMsg && <span role="status" className="small" style={{ color: "var(--accent)", fontWeight: 600 }}>{resetMsg}</span>}
        {showReset && (
          <button type="button" className="secondary small-btn" onClick={handleReset}>
            Reset preview data
          </button>
        )}
      </div>
    </div>
  );
}

export function OriginBadge({
  origin,
  label,
}: {
  origin: "server" | "local-preview";
  label?: string;
}) {
  if (origin === "server") {
    return <span className="badge status-secure">{label ?? "Live server"}</span>;
  }
  return <span className="badge status-preview">{label ?? "Preview — not synced"}</span>;
}
