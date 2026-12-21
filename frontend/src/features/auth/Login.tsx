"use client";
import { useState } from "react";
import { useRouter } from "next/navigation";
import { ApiError, authenticate } from "@/lib/api/client";

type Mode = "signin" | "signup" | "otp" | "reset-email" | "reset-code" | "reset-password";

export function Login() {
  const router = useRouter();
  const [mode, setMode] = useState<Mode>("signin");
  const [sessionId, setSessionId] = useState("");
  const [resetEmail, setResetEmail] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [showSecret, setShowSecret] = useState(false);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true); setError(""); setMessage("");
    const values = Object.fromEntries(new FormData(event.currentTarget).entries());
    try {
      if (mode === "signup") {
        const rawPhone = String(values.mobileNumber ?? "").trim().replace(/\s+/g, "");
        const mobileNumber = /^0\d{9}$/.test(rawPhone) ? `+256${rawPhone.slice(1)}` : rawPhone;
        await authenticate("signup", { ...values, mobileNumber });
        setMode("signin");
        setMessage("Your account is ready. Sign in to start learning.");
      } else if (mode === "reset-email") {
        const email = String(values.email ?? "").trim().toLowerCase();
        await authenticate("send-forgot-password-code", { email });
        setResetEmail(email);
        setMode("reset-code");
        setMessage("If this email is registered, we sent a reset code. Check your inbox.");
      } else if (mode === "reset-code") {
        await authenticate("verify-forgot-password-code", { email: resetEmail, code: values.code });
        setMode("reset-password");
        setMessage("Code verified. Choose a new password.");
      } else if (mode === "reset-password") {
        if (values.password !== values.confirmPassword) {
          setError("Passwords do not match.");
          return;
        }
        await authenticate("reset-password", { email: resetEmail, password: values.password });
        setMode("signin");
        setMessage("Password set. Sign in with your new password.");
      } else if (mode === "signin") {
        const result = await authenticate("login", values);
        if (result.sessionId) {
          setSessionId(result.sessionId);
          setMode("otp");
          setMessage("Enter the six-digit code from your notification channel.");
        } else {
          router.push("/learn");
          router.refresh();
        }
      } else {
        await authenticate("verify-otp", { sessionId, otp: values.otp });
        router.push("/learn");
        router.refresh();
      }
    } catch (cause) {
      setError(cause instanceof ApiError ? cause.message : "Unable to complete sign in.");
    } finally { setBusy(false); }
  }

  return <section className="page-shell">
    <div className="auth-grid">
      <aside className="auth-showcase" aria-label="Platform highlights">
        <p className="eyebrow">Open Learning · NileLearn</p>
        <h2>Learn. Practise. Grow. Anywhere.</h2>
        <p className="muted">Access curriculum-aligned learning resources, practise with immediate feedback, run virtual laboratory practicals, and track explainable progress — independently or alongside a tutor or school.</p>
        <div className="auth-pillars">
          <div className="auth-pillar">
            <strong>Independent-first learning</strong>
            <span className="muted">Start learning immediately without needing a school, class, or organisation code.</span>
          </div>
          <div className="auth-pillar">
            <strong>Reader &amp; private study notebook</strong>
            <span className="muted">Your reading position, bookmarks, highlights, and notes stay private to you.</span>
          </div>
          <div className="auth-pillar">
            <strong>Evidence-based progress</strong>
            <span className="muted">See how practice, assessments, and laboratory work build your understanding over time.</span>
          </div>
        </div>
      </aside>

      <div className="panel">
        <p className="eyebrow">Account access</p>
        <h1>{mode === "signup" ? "Create your account" : mode === "otp" ? "Check your code" : mode === "reset-email" ? "Reset your password" : mode === "reset-code" ? "Check your reset code" : mode === "reset-password" ? "Choose a new password" : "Sign in"}</h1>
        <p className="muted">Your account signs you in securely; your learner profile and study records remain yours across personal learning, coaching, and school contexts.</p>
        {message && <p role="status" className="feedback-banner">{message}</p>}
        {error && <p role="alert" className="notice">{error}</p>}
        <form key={mode} onSubmit={submit} className="form">
          {mode === "signup" && <>
            <label>First name<input name="firstName" required autoComplete="given-name" /></label>
            <label>Last name<input name="lastName" required autoComplete="family-name" /></label>
            <label>Mobile number<input name="mobileNumber" required placeholder="+256700000000" autoComplete="tel" /></label>
          </>}
          {(mode === "signin" || mode === "signup" || mode === "reset-email") &&
            <label>Email<input name="email" type="email" required autoComplete="email" defaultValue={mode === "signin" ? resetEmail : undefined} /></label>}
          {(mode === "signin" || mode === "signup" || mode === "reset-password") && <>
            <label>Password<input name="password" type={showSecret ? "text" : "password"} required minLength={8} autoComplete={mode === "signin" ? "current-password" : "new-password"} /></label>
            <div>
              <button type="button" className="quiet small-btn" aria-label="Toggle secret visibility" onClick={() => setShowSecret(v => !v)}>
                {showSecret ? "Hide characters" : "Show characters"}
              </button>
            </div>
          </>}
          {(mode === "signup" || mode === "reset-password") && <label>Confirm password<input name="confirmPassword" type={showSecret ? "text" : "password"} required minLength={8} autoComplete="new-password" /></label>}
          {mode === "otp" && <label>Verification code<input name="otp" inputMode="numeric" pattern="[0-9]{6}" maxLength={6} required autoComplete="one-time-code" /></label>}
          {mode === "reset-code" && <label>Reset code<input name="code" inputMode="numeric" pattern="[0-9]{6}" maxLength={6} required autoComplete="one-time-code" /></label>}
          <button disabled={busy} type="submit">{busy ? "Please wait…" : mode === "signup" ? "Create account" : mode === "otp" ? "Verify code" : mode === "reset-email" ? "Send reset code" : mode === "reset-code" ? "Verify reset code" : mode === "reset-password" ? "Set new password" : "Sign in"}</button>
        </form>
        <div className="reader-actions">
          {mode === "otp" && <button type="button" className="secondary" onClick={() => setMode("signin")}>Start again</button>}
          {mode === "signin" && <button type="button" className="secondary" onClick={() => { setError(""); setMessage(""); setMode("reset-email"); }}>Forgot password?</button>}
          {(mode === "reset-email" || mode === "reset-code" || mode === "reset-password") && <button type="button" className="secondary" onClick={() => { setError(""); setMessage(""); setMode("signin"); }}>Back to sign in</button>}
          <button type="button" className="secondary" onClick={() => { setError(""); setMessage(""); setMode(mode === "signup" ? "signin" : "signup"); }}>
            {mode === "signup" ? "Already have an account? Sign in" : "New here? Create an account"}
          </button>
          <button type="button" className="secondary" onClick={() => authenticate("logout").then(() => setMessage("Signed out.")).catch(() => setMessage("Signed out."))}>Sign out</button>
        </div>
      </div>
    </div>
  </section>;
}
