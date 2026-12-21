"use client";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { api, authenticate } from "@/lib/api/client";

type NavItem = {
  href: string;
  label: string;
  match: readonly string[];
  icon:
    | "learn"
    | "discover"
    | "courses"
    | "library"
    | "lab"
    | "practice"
    | "flashcards"
    | "revision"
    | "assessment"
    | "progress"
    | "groups"
    | "messages"
    | "calendar"
    | "educator"
    | "tutors"
    | "orgs"
    | "bell"
    | "profile"
    | "admin";
};

const CORE_LINKS: readonly NavItem[] = [
  { href: "/learn", label: "My learning", match: ["/learn", "/subjects", "/topics", "/concepts"], icon: "learn" },
  { href: "/discover", label: "Discover", match: ["/discover"], icon: "discover" },
  { href: "/my-learning", label: "My courses", match: ["/my-learning"], icon: "courses" },
  { href: "/library", label: "Library", match: ["/library", "/reader"], icon: "library" },
  { href: "/laboratory", label: "Laboratory", match: ["/laboratory"], icon: "lab" },
];

const STUDY_TOOL_LINKS: readonly NavItem[] = [
  { href: "/practice", label: "Practice hub", match: ["/practice"], icon: "practice" },
  { href: "/flashcards", label: "Flashcards", match: ["/flashcards"], icon: "flashcards" },
  { href: "/revision", label: "Revision planner", match: ["/revision"], icon: "revision" },
  { href: "/assessments", label: "Assessment hub", match: ["/assessments"], icon: "assessment" },
  { href: "/progress", label: "Progress tracker", match: ["/progress"], icon: "progress" },
];

const COLLAB_LINKS: readonly NavItem[] = [
  { href: "/study-groups", label: "Study groups", match: ["/study-groups"], icon: "groups" },
  { href: "/messages", label: "Messages", match: ["/messages"], icon: "messages" },
  { href: "/calendar", label: "Calendar", match: ["/calendar"], icon: "calendar" },
];

const WORKSPACE_LINKS: readonly NavItem[] = [
  { href: "/educator", label: "Educator hub", match: ["/educator"], icon: "educator" },
  { href: "/coaching", label: "Tutors", match: ["/coaching"], icon: "tutors" },
  { href: "/organisations", label: "Organisations", match: ["/organisations"], icon: "orgs" },
  { href: "/notifications", label: "Notifications", match: ["/notifications"], icon: "bell" },
  { href: "/profile", label: "Profile", match: ["/profile"], icon: "profile" },
];

function NavIcon({ name }: { name: NavItem["icon"] }) {
  switch (name) {
    case "learn":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M3 9.5L10 4l7 5.5V16a1 1 0 0 1-1 1h-4v-4H8v4H4a1 1 0 0 1-1-1V9.5z" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "discover":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><circle cx="9" cy="9" r="5.5"/><path d="M13.2 13.2L17 17" strokeLinecap="round"/></svg>;
    case "courses":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M3.5 5.5h13v10h-13zM7 3v2.5M13 3v2.5M6.5 9.5h7M6.5 12.5h4.5" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "library":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M4 4.5A2.5 2.5 0 0 1 6.5 2H16v14H6.5A2.5 2.5 0 0 0 4 18.5v-14zM4 16.5A2.5 2.5 0 0 1 6.5 14H16" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "lab":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M7.5 3h5M8.5 3v4.5L4.3 15a1.5 1.5 0 0 0 1.3 2.2h8.8a1.5 1.5 0 0 0 1.3-2.2L11.5 7.5V3M6.5 12h7" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "practice":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M11 2L4.5 11H10l-1 7 6.5-9H10l1-7z" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "flashcards":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><rect x="3" y="5" width="11" height="11" rx="2"/><path d="M7 5V3.5A1.5 1.5 0 0 1 8.5 2h7A1.5 1.5 0 0 1 17 3.5v8a1.5 1.5 0 0 1-1.5 1.5H14" strokeLinecap="round"/></svg>;
    case "revision":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M4 10a6 6 0 0 1 10.2-4.2L16 7.5M16 4v3.5h-3.5M16 10a6 6 0 0 1-10.2 4.2L4 12.5M4 16v-3.5h3.5" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "assessment":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M7 3.5h6M6 5H5a1.5 1.5 0 0 0-1.5 1.5v10A1.5 1.5 0 0 0 5 18h10a1.5 1.5 0 0 0 1.5-1.5v-10A1.5 1.5 0 0 0 15 5h-1M7.5 11.5l2 2 3.5-4" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "progress":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M4 16V10M10 16V4M16 16v-7" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "groups":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><circle cx="7" cy="7" r="2.5"/><circle cx="13.5" cy="7.5" r="2"/><path d="M2.5 16a4.5 4.5 0 0 1 9 0M11.5 16a3.5 3.5 0 0 1 6 0" strokeLinecap="round"/></svg>;
    case "messages":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M3.5 4.5h13a1 1 0 0 1 1 1v8a1 1 0 0 1-1 1H7l-3.5 3v-3a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1z" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "calendar":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><rect x="3" y="4.5" width="14" height="12.5" rx="1.5"/><path d="M3 8.5h14M6.5 3v3M13.5 3v3" strokeLinecap="round"/></svg>;
    case "educator":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M2.5 7.5L10 3.5l7.5 4L10 11.5 2.5 7.5z"/><path d="M5.5 9.5v4c0 1.4 2 2.5 4.5 2.5s4.5-1.1 4.5-2.5v-4" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "tutors":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M7.5 9a3 3 0 1 0 0-6 3 3 0 0 0 0 6zM2.5 16.5a5 5 0 0 1 10 0M13.5 6.5a2.5 2.5 0 1 1 0 5M14.5 16.5a4 4 0 0 1 3-3.8" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "orgs":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M3 17h14M4.5 17V5a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v12M12.5 9h2a1 1 0 0 1 1 1v7M7 7.5h3M7 10.5h3M7 13.5h3" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "bell":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M10 3a4.5 4.5 0 0 0-4.5 4.5c0 4.5-2 5.5-2 5.5h13s-2-1-2-5.5A4.5 4.5 0 0 0 10 3zM8.5 16a1.5 1.5 0 0 0 3 0" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "profile":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M10 10a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7zM4 17a6 6 0 0 1 12 0" strokeLinecap="round" strokeLinejoin="round"/></svg>;
    case "admin":
      return <svg className="nav-icon" viewBox="0 0 20 20" fill="none" stroke="currentColor" strokeWidth="1.75" aria-hidden="true"><path d="M10 2.5 16 5v5.5c0 3.4-2.1 5.9-6 7-3.9-1.1-6-3.6-6-7V5l6-2.5Z M7.5 10l1.8 1.8L13 8" strokeLinecap="round" strokeLinejoin="round"/></svg>;
  }
}

function resolveSectionTitle(pathname: string): { category: string; title: string } {
  if (pathname.startsWith("/discover")) return { category: "Explore Catalogue", title: "Discover Subjects, Courses & Resources" };
  if (pathname.startsWith("/my-learning")) return { category: "Personal Learning Catalogue", title: "My Courses, Saved Content & Deadlines" };
  if (pathname.startsWith("/library") || pathname.startsWith("/reader")) {
    return { category: "Knowledge & Library", title: pathname.startsWith("/reader") ? "Unified Lesson Reader & Notebook" : "Resource Library" };
  }
  if (pathname.startsWith("/flashcards")) return { category: "Active Recall", title: "Flashcard Study Decks" };
  if (pathname.startsWith("/practice")) return { category: "Exploratory Learning", title: "Practice & Immediate Feedback" };
  if (pathname.startsWith("/revision")) return { category: "Retention & Planning", title: "Revision Planner" };
  if (pathname.startsWith("/assessments")) return { category: "Official Evaluation", title: "Assessment Centre" };
  if (pathname.startsWith("/progress")) return { category: "Evidence & Transparency", title: "Explainable Learner Progress" };
  if (pathname.startsWith("/study-groups")) return { category: "Collaborative Learning", title: "Peer Study Groups" };
  if (pathname.startsWith("/messages")) return { category: "Learning Communication", title: "Messages & Study Threads" };
  if (pathname.startsWith("/calendar")) return { category: "Schedule & Deadlines", title: "Study & Teaching Calendar" };
  if (pathname.startsWith("/educator")) return { category: "Teaching & Authoring", title: "Educator & Tutor Workspace" };
  if (pathname.startsWith("/laboratory")) return { category: "Practical Science", title: "2D Virtual Laboratory" };
  if (pathname.startsWith("/coaching")) return { category: "Scoped Support", title: "Tutors & Coaching" };
  if (pathname.startsWith("/organisations")) return { category: "Institutional Contexts", title: "Schools, Centres & Programmes" };
  if (pathname.startsWith("/notifications")) return { category: "Activity Updates", title: "Notifications & Preferences" };
  if (pathname.startsWith("/admin")) return { category: "Platform administration", title: "Users and access" };
  if (pathname.startsWith("/profile")) return { category: "Personal Settings", title: "Learner Profile & Reader Preferences" };
  if (pathname.startsWith("/subjects") || pathname.startsWith("/concepts")) return { category: "Curriculum Explorer", title: "Subjects, Topics & Concepts" };
  if (pathname.startsWith("/login")) return { category: "Account Security", title: "Sign In & Verification" };
  return { category: "Personal Learning Space", title: "Learner Home Dashboard" };
}

export function Navigation() {
  const router = useRouter();
  const pathname = usePathname() ?? "/";
  const [quickQuery, setQuickQuery] = useState("");
  const [canViewUsers, setCanViewUsers] = useState(false);

  useEffect(() => {
    let active = true;
    api<Record<string, number>>("users/stats").then(() => {
      if (active) setCanViewUsers(true);
    }).catch(() => { if (active) setCanViewUsers(false); });
    return () => { active = false; };
  }, [pathname]);

  async function logout() {
    await authenticate("logout").catch(() => undefined);
    router.push("/login");
    router.refresh();
  }

  function handleQuickJump(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmed = quickQuery.trim();
    router.push(trimmed ? `/discover?q=${encodeURIComponent(trimmed)}` : "/discover");
  }

  const isActive = (prefixes: readonly string[]) =>
    prefixes.some(prefix => pathname === prefix || pathname.startsWith(`${prefix}/`));

  const currentSection = resolveSectionTitle(pathname);

  return <>
    <aside className="sidebar" aria-label="Application sidebar">
      <div className="sidebar-brand">
        <Link href="/" className="brand">
          <span className="brand-mark" aria-hidden="true">NL</span>
          <span className="brand-text">
            <strong>Open Learning</strong>
            <small className="brand-tag" aria-hidden="true">NileLearn Platform</small>
          </span>
        </Link>
      </div>

      <nav aria-label="Main navigation" className="sidebar-nav">
        <div className="sidebar-section">
          <span className="sidebar-heading">Core learning</span>
          <div className="sidebar-list">
            {CORE_LINKS.map(item => {
              const active = isActive(item.match);
              return <Link key={item.href} href={item.href}
                aria-current={active ? "page" : undefined}
                className={active ? "nav-link active" : "nav-link"}>
                <NavIcon name={item.icon} />
                <span>{item.label}</span>
              </Link>;
            })}
          </div>
        </div>

        <div className="sidebar-section">
          <span className="sidebar-heading">Study &amp; progress</span>
          <div className="sidebar-list">
            {STUDY_TOOL_LINKS.map(item => {
              const active = isActive(item.match);
              return <Link key={item.href} href={item.href}
                aria-current={active ? "page" : undefined}
                className={active ? "nav-link active" : "nav-link"}>
                <NavIcon name={item.icon} />
                <span>{item.label}</span>
              </Link>;
            })}
          </div>
        </div>

        <div className="sidebar-section">
          <span className="sidebar-heading">Collaboration &amp; schedule</span>
          <div className="sidebar-list">
            {COLLAB_LINKS.map(item => {
              const active = isActive(item.match);
              return <Link key={item.href} href={item.href}
                aria-current={active ? "page" : undefined}
                className={active ? "nav-link active" : "nav-link"}>
                <NavIcon name={item.icon} />
                <span>{item.label}</span>
              </Link>;
            })}
          </div>
        </div>

        <div className="sidebar-section">
          <span className="sidebar-heading">Workspaces &amp; account</span>
          <div className="sidebar-list">
            {canViewUsers && <Link href="/admin" aria-current={pathname === "/admin" ? "page" : undefined}
              className={pathname === "/admin" ? "nav-link active" : "nav-link"}>
              <NavIcon name="admin" /><span>Platform administration</span>
            </Link>}
            {WORKSPACE_LINKS.map(item => {
              const active = isActive(item.match);
              return <Link key={item.href} href={item.href}
                aria-current={active ? "page" : undefined}
                className={active ? "nav-link active" : "nav-link"}>
                <NavIcon name={item.icon} />
                <span>{item.label}</span>
              </Link>;
            })}
          </div>
        </div>

        <div className="sidebar-footer">
          <div className="sidebar-context-card">
            <span className="dot" aria-hidden="true" />
            <div>
              <strong>Independent-first</strong>
              <small>Personal learning, tutor &amp; school ready</small>
            </div>
          </div>
          <div className="sidebar-auth-actions">
            <Link href="/login" aria-current={pathname === "/login" ? "page" : undefined}
              className={pathname === "/login" ? "nav-link active" : "nav-link"}>Sign in</Link>
            <button type="button" className="quiet" onClick={logout}>Sign out</button>
          </div>
        </div>
      </nav>
    </aside>

    <header className="utility-bar" aria-label="Workspace utility bar">
      <div className="utility-title">
        <span className="eyebrow">{currentSection.category}</span>
        <strong>{currentSection.title}</strong>
      </div>
      <div className="utility-actions">
        <form className="utility-search" onSubmit={handleQuickJump}>
          <input
            type="search"
            value={quickQuery}
            onChange={event => setQuickQuery(event.target.value)}
            placeholder="Search courses, topics, or library…"
            aria-label="Quick library jump"
          />
        </form>
        <div className="utility-pills" aria-hidden="true">
          <span className="badge status-secure">Personal Space</span>
          <span className="badge status-neutral">2D Lab</span>
          <span className="badge status-active">Grounded AI</span>
        </div>
      </div>
    </header>
  </>;
}
