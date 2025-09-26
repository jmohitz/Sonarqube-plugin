import React, { useState } from "react";
import sonarRequest from "sonar-request";

export default function CodeGen() {
  const [prompt, setPrompt] = useState("");
  const [result, setResult] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const run = () => {
    if (!prompt.trim()) return;
    setLoading(true);
    setError("");
    setResult("");

    sonarRequest
      .postJSON("/api/secai/runCodeGeneration", { prompt })
      .then(({ code }) => setResult(code))
      .catch((e) => setError(e.message || "Unexpected error"))
      .finally(() => setLoading(false));
  };

  const copyToClipboard = () => {
    navigator.clipboard.writeText(result);
  };

  return (
    <div
      style={{
        display: "flex",
        justifyContent: "center",
        marginTop: "5vh",
        padding: 24
      }}
    >
      <div
        style={{
          width: "100%",
          maxWidth: 720,
          background: "#fff",
          padding: "32px",
          borderRadius: "16px",
          boxShadow: "0 12px 30px rgba(0,0,0,0.06)",
          fontFamily: "'Segoe UI', sans-serif"
        }}
      >
        <h2
          style={{
            marginBottom: 20,
            fontSize: "1.8rem",
            fontWeight: "600",
            color: "#2b2b2b",
            display: "flex",
            alignItems: "center",
            gap: "10px"
          }}
        >
          <span>🛠️</span> SecAI Code Generator
        </h2>

        <textarea
          placeholder="Describe the code you need (e.g. AES encryption in Java)…"
          value={prompt}
          onChange={(e) => setPrompt(e.target.value)}
          id="textarea"
          style={{
            width: "95%",
            height: 120,
            fontSize: "1rem",
            fontFamily: "monospace",
            padding: "14px",
            borderRadius: "8px",
            border: "1px solid #ccc",
            background: "#f9f9f9",
            marginBottom: "20px"
          }}
        />

        <button
          onClick={run}
          disabled={loading}
          style={{
            backgroundColor: "#007bff",
            color: "#fff",
            padding: "10px 24px",
            fontSize: "1rem",
            fontWeight: 500,
            border: "none",
            borderRadius: "8px",
            cursor: loading ? "not-allowed" : "pointer",
            transition: "background 0.2s ease-in-out"
          }}
        >
          {loading ? "Generating…" : "Generate Code"}
        </button>

        {error && (
          <p style={{ color: "red", marginTop: 16, fontWeight: 500 }}>
            ❌ {error}
          </p>
        )}

        {result && (
          <div
            style={{
              marginTop: "32px",
              background: "#0f172a",
              color: "#e2e8f0",
              padding: "16px",
              borderRadius: "8px",
              position: "relative",
              fontSize: "0.95rem",
              fontFamily: "monospace",
              maxHeight: "400px",
              overflowY: "auto"
            }}
          >
            <button
              onClick={copyToClipboard}
              title="Copy to clipboard"
              style={{
                position: "absolute",
                top: 8,
                right: 8,
                background: "#1e293b",
                color: "#94a3b8",
                border: "none",
                padding: "6px 12px",
                borderRadius: "6px",
                fontSize: "0.8rem",
                cursor: "pointer"
              }}
            >
              📋 Copy
            </button>
            {result}
          </div>
        )}
      </div>
    </div>
  );
}
