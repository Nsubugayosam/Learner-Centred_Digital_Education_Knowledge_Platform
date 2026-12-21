"use client";
import Link from "next/link";
import { useApi } from "@/lib/api/useApi";
import type { Concept, LearningResource } from "@/lib/api/types";
import { Feedback } from "@/components/Feedback";
import { ExplainPanel } from "@/features/ai/Explain";
import { ExplainInYourWords } from "@/features/ai/ExplainInYourWords";
import { PracticeIdeas } from "@/features/ai/PracticeIdeas";

export function ResourceCards({ resources }: { resources: LearningResource[] }) {
  return <div className="card-grid">{resources.map(resource => <article className="resource-card" key={resource.id}>
    <div>
      <span className="resource-type">{resource.resourceType.toLowerCase().replace("_", " ")}</span>
      <h3><Link href={`/reader/${resource.id}`}>{resource.title}</Link></h3>
      <p>{resource.description}</p>
      {resource.author && <p className="muted">{resource.author}</p>}
    </div>
    <Link className="text-link" href={`/reader/${resource.id}`}>Open reading →</Link>
  </article>)}</div>;
}

export function SubjectBrowser({ id }: { id: string }) {
  const topics = useApi<Concept[]>(`curriculum/subjects/${id}/concepts`);
  return <div className="page-shell">
    <Link className="back" href="/learn">← All subjects</Link>
    <p className="eyebrow">Find your starting point</p>
    <h1>Explore the topics</h1>
    <p className="muted">Select a topic below to explore its concepts, learning outcomes, reading passages, and practice.</p>
    <Feedback loading={topics.loading} error={topics.error?.message} />
    <div className="card-grid">{topics.data?.map((topic, index) => <Link className="subject-card" href={`/concepts/${topic.id}`} key={topic.id}>
      <div>
        <span className="card-number">Topic {String(index + 1).padStart(2, "0")}</span>
        <h2>{topic.name}</h2>
        <p className="muted">{topic.description}</p>
      </div>
      <span className="text-link">Explore concepts →</span>
    </Link>)}</div>
    {topics.data?.length === 0 && <p>No topics are available yet.</p>}
  </div>;
}

export function ConceptBrowser({ id }: { id: string }) {
  const concept = useApi<Concept>(`curriculum/concepts/${id}`);
  const children = useApi<Concept[]>(`curriculum/concepts/${id}/children`);
  const outcomes = useApi<{ id: string; description: string }[]>(`curriculum/concepts/${id}/outcomes`);
  const relationships = useApi<{ id: string; sourceConceptId: string; targetConceptId: string; sourceName: string; targetName: string; relationshipType: string }[]>(`curriculum/concepts/${id}/relationships`);
  const resources = useApi<LearningResource[]>(`library/resources/search?conceptId=${id}`);
  return <div className="page-shell">
    <Link className="back" href={concept.data?.parentConceptId ? `/concepts/${concept.data.parentConceptId}` : "/learn"}>← Back to topics</Link>
    <Feedback loading={concept.loading} error={concept.error?.message} />
    {concept.data && <header className="panel-accent">
      <p className="eyebrow">Explore an idea</p>
      <h1>{concept.data.name}</h1>
      <p className="lede">{concept.data.description}</p>
      <div className="reader-actions">
        <Link className="primary" href={`/practice?conceptId=${id}`}>Practice this concept</Link>
        <Link className="secondary" href={`/revision?conceptId=${id}`}>Schedule revision</Link>
        <Link className="secondary" href={`/laboratory?conceptId=${id}`}>Virtual laboratory</Link>
      </div>
    </header>}
    <Feedback error={children.error?.message || outcomes.error?.message || relationships.error?.message || resources.error?.message} />

    {!!children.data?.length && <section>
      <h2>Concepts to explore</h2>
      <div className="card-grid">{children.data.map(child => <Link className="subject-card" key={child.id} href={`/concepts/${child.id}`}>
        <div>
          <h3>{child.name} ↗</h3>
          <p className="muted">{child.description}</p>
        </div>
        <span className="text-link">Open concept →</span>
      </Link>)}</div>
    </section>}

    {!!outcomes.data?.length && <section className="outcomes panel">
      <p className="eyebrow">Learning goals</p>
      <h2>What you can work towards</h2>
      <ul>{outcomes.data.map(outcome => <li key={outcome.id}>{outcome.description}</li>)}</ul>
    </section>}

    {!!relationships.data?.length && <section>
      <h2>Connect the ideas</h2>
      <div className="relationships">{relationships.data.map(relation => <div className="panel" key={relation.id}>
        <Link href={`/concepts/${relation.sourceConceptId}`}>{relation.sourceName}</Link>
        <span> {relation.relationshipType === "PREREQUISITE_OF" ? "prepares you for" : "connects to"} </span>
        <Link href={`/concepts/${relation.targetConceptId}`}>{relation.targetName}</Link>
      </div>)}</div>
    </section>}

    <section>
      <div className="section-heading"><h2>Read and discover</h2><Link href="/library">Search library ↗</Link></div>
      <ResourceCards resources={resources.data ?? []} />
      {resources.data?.length === 0 && <p className="muted">Open a concept above to find its reading, or explore the library.</p>}
    </section>

    {concept.data && <ExplainPanel conceptId={id} />}
    {concept.data && <ExplainInYourWords conceptId={id} />}
    {concept.data && <PracticeIdeas conceptId={id} />}
  </div>;
}
