"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { authenticate } from "@/lib/api/client";
import { useState } from "react";

export function Navigation() {
  const router = useRouter();
  const [error, setError] = useState("");
  async function logout() {
    try { await authenticate("logout"); router.push("/login"); router.refresh(); }
    catch { setError("Sign-out could not finish. Please try again."); }
  }
  return <>
    <header className="site-header"><Link className="brand" href="/">Open<span>Learning</span></Link>
      <nav aria-label="Main navigation"><Link href="/learn">My learning</Link><Link href="/library">Library</Link>
        <Link href="/profile">Profile</Link><Link href="/login">Sign in</Link>
        <button className="quiet" onClick={logout}>Sign out</button></nav></header>
    {error && <p role="alert" className="notice">{error}</p>}
  </>;
}
