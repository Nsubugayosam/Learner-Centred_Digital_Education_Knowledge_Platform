import Link from "next/link";

const SUBJECT_COLLECTIONS = [
  {
    name: "Biology & Life Sciences",
    category: "Science",
    summary: "Cell structure, organelles, membrane transport, plant vs animal cells, and biological systems.",
    href: "/discover?subject=Biology",
    tone: "biology",
  },
  {
    name: "Chemistry Foundations",
    category: "Science & 2D Lab",
    summary: "Atomic structure, stoichiometry, acids and bases, volumetric titration, and flame tests.",
    href: "/discover?subject=Chemistry",
    tone: "chemistry",
  },
  {
    name: "Mathematics Foundations",
    category: "Quantitative Reasoning",
    summary: "Algebra foundations, solving one-variable linear equations, and checking solutions by substitution.",
    href: "/discover?subject=Mathematics",
    tone: "mathematics",
  },
] as const;

export default function HomePage() {
  return <section className="page-shell home">
    <div className="hero-card">
      <p className="eyebrow">Learn · Practise · Grow · Anywhere — NileLearn</p>
      <h1>A brighter future through learning.<br />Learn at your own pace.</h1>
      <p className="lead">Explore curriculum-aligned subjects, concepts, interactive books, flashcards, formative practice, and 2D virtual science practicals in one calm study space — whether you learn independently, with a tutor, or through a school.</p>
      <div className="actions">
        <Link className="primary" href="/learn">Start learning</Link>
        <Link className="secondary" href="/discover">Explore subjects</Link>
        <Link className="secondary" href="/library">Browse library</Link>
        <Link className="secondary" href="/login">Sign in</Link>
      </div>
      <p className="hero-note">No school or class code is required. Your reading position, bookmarks, highlights, private notes, practice feedback, and progress stay yours.</p>
    </div>

    <div className="intro-grid" aria-label="How it works">
      <article className="panel">
        <span className="step">1. Discover</span>
        <h2>Browse by subject, topic, and concept</h2>
        <p className="muted">See clear learning outcomes, prerequisites, and how each concept prepares you for what comes next.</p>
      </article>
      <article className="panel">
        <span className="step">2. Read &amp; Annotate</span>
        <h2>Keep your own study notebook</h2>
        <p className="muted">Bookmark passages, highlight key ideas, write private notes, review flashcards, and ask grounded AI to explain difficult passages.</p>
      </article>
      <article className="panel">
        <span className="step">3. Practise &amp; Experiment</span>
        <h2>Learn by trying, with honest feedback</h2>
        <p className="muted">Use hints and retries in exploratory practice, run 2D virtual chemistry practicals, and take formal assessments when ready.</p>
      </article>
      <article className="panel">
        <span className="step">4. Progress</span>
        <h2>Track real evidence</h2>
        <p className="muted">Reading never inflates mastery. Your concept progress is explained transparently from your actual practice, assessment, and lab evidence.</p>
      </article>
    </div>

    <section aria-labelledby="discover-subjects-heading">
      <div className="section-heading">
        <div>
          <p className="eyebrow">Explore the catalogue</p>
          <h2 id="discover-subjects-heading">Discover what you want to learn</h2>
        </div>
        <Link className="secondary" href="/discover">View all subjects &amp; courses →</Link>
      </div>
      <div className="card-grid">
        {SUBJECT_COLLECTIONS.map(item => (
          <article className="panel" key={item.name}>
            <div className={`cover-band ${item.tone}`}>
              <span>{item.category}</span>
              <span>Independent-ready</span>
            </div>
            <h3>{item.name}</h3>
            <p className="muted">{item.summary}</p>
            <div className="reader-actions">
              <Link className="secondary" href={item.href}>Explore {item.name.split(" ")[0]} →</Link>
            </div>
          </article>
        ))}
      </div>
    </section>
  </section>;
}
