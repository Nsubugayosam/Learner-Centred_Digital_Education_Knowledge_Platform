import Link from "next/link";
export default function Home() {
  return <div className="home"><section className="hero"><p className="eyebrow">A space for independent learning</p>
    <h1>Follow your curiosity.<br /><em>Make knowledge yours.</em></h1>
    <p>Explore ideas, read at your own pace, and keep the notes that help you understand. Your learning belongs to you.</p>
    <div className="actions"><Link className="button" href="/learn">Start learning <span aria-hidden>↗</span></Link>
      <Link className="text-link" href="/library">Explore the library</Link></div>
    <div className="hero-note"><span className="dot" /> No school membership needed</div>
  </section><section className="intro-grid" aria-label="Your learning journey">
    <article><span className="step">01 / EXPLORE</span><h2>Start with a question</h2><p>Move from a subject to the ideas and connections inside it.</p></article>
    <article><span className="step">02 / READ</span><h2>Take your time</h2><p>Read a clear introduction, mark a useful passage and make a note.</p></article>
    <article><span className="step">03 / RETURN</span><h2>Keep your place</h2><p>Your bookmarks, highlights and reading position will be here when you return.</p></article>
  </section></div>;
}
