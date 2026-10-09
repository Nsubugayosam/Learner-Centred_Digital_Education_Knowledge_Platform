"use client";
import Link from "next/link";
import { useApi } from "@/lib/api/useApi";
import { Feedback } from "@/components/Feedback";

function FrameworkSubjects({ id }: { id: string }) {
  const subjects = useApi<{ id: string; name: string; levelName: string }[]>(`curriculum/frameworks/${id}/subjects`);
  return <><Feedback loading={subjects.loading} error={subjects.error?.message} /><ul>{subjects.data?.map(subject =>
    <li key={subject.id}><Link href={`/subjects/${subject.id}`}>{subject.name}</Link> <span className="muted">· {subject.levelName}</span></li>)}</ul></>;
}

export function Frameworks() {
  const frameworks = useApi<{ id: string; name: string; authority: string; version: string }[]>("curriculum/frameworks");
  return <section><h2>Curriculum collections</h2><Feedback loading={frameworks.loading} error={frameworks.error?.message} />
    {frameworks.data?.map(item => <article key={item.id} className="panel"><h3>{item.name}</h3><p className="muted">{item.authority} · Version {item.version}</p><FrameworkSubjects id={item.id} /></article>)}</section>;
}
