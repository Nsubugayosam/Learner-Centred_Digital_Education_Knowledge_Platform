import { RevisionPlanner } from "@/features/learning/Revision";

export default async function Page({ searchParams }: { searchParams: Promise<{ conceptId?: string }> }) {
  const { conceptId } = await searchParams;
  return <RevisionPlanner conceptId={conceptId} />;
}
