import Link from "next/link";
export function Feedback({ error, loading }: { error?: string; loading?: boolean }) {
  if (error) return <div className="notice" role="alert">{error} <Link href="/login">Sign in</Link></div>;
  return loading ? <p role="status" className="muted">Loading your learning space…</p> : null;
}
