"use client";
import { useState } from "react";
import { useRouter } from "next/navigation";
import { authenticate } from "@/lib/api/client";

export function Login() {
  const router = useRouter();
  const [signup, setSignup] = useState(false);
  const [session, setSession] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);
  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault(); setBusy(true); setError(""); setNotice("");
    const form = new FormData(event.currentTarget);
    const body = Object.fromEntries(form.entries());
    try {
      if (session) {
        await authenticate("verify-otp", { sessionId: session, otp: body.otp });
        router.push("/learn"); router.refresh();
      } else if (signup) {
        await authenticate("signup", body); setSignup(false); setNotice("Your account is ready. Sign in to start learning.");
      } else {
        const result = await authenticate("login", body);
        if (result.sessionId) setSession(result.sessionId);
        else { router.push("/learn"); router.refresh(); }
      }
    } catch (cause) { setError(cause instanceof Error ? cause.message : "Please try again."); }
    finally { setBusy(false); }
  }
  return <section className="auth-shell"><div><p className="eyebrow">Your personal learning space</p>
    <h1>{session ? "Check your code" : signup ? "Begin your journey" : "Welcome back"}</h1>
    <p className="muted">{session ? "Enter the six-digit code from your notification channel." : "Your profile and reading history stay with you. No organisation is required."}</p>
  </div><form className="panel form" onSubmit={submit}>
    {error && <p className="notice" role="alert">{error}</p>}{notice && <p role="status">{notice}</p>}
    {session ? <label>Verification code<input name="otp" inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" required maxLength={6} /></label> : <>
      {signup && <><label>First name<input name="firstName" autoComplete="given-name" required maxLength={100} /></label>
        <label>Last name<input name="lastName" autoComplete="family-name" required maxLength={100} /></label>
        <label>Mobile number<input name="mobileNumber" type="tel" autoComplete="tel" required /></label></>}
      <label>Email<input name="email" type="email" autoComplete="email" required /></label>
      <label>Password<input name="password" type="password" autoComplete={signup ? "new-password" : "current-password"} required minLength={8} /></label>
      {signup && <label>Confirm password<input name="confirmPassword" type="password" autoComplete="new-password" required minLength={8} /></label>}
    </>}
    <button disabled={busy} type="submit">{busy ? "Please wait…" : session ? "Verify code" : signup ? "Create account" : "Sign in"}</button>
    <button className="quiet" type="button" disabled={busy} onClick={() => { setSession(""); setSignup(!signup); setError(""); }}>
      {session ? "Start again" : signup ? "Already have an account? Sign in" : "New here? Create an account"}</button>
  </form></section>;
}
