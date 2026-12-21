import { PracticeCatalogue } from "@/features/learning/Practice";

export default async function Page({ searchParams }: { searchParams: Promise<{ conceptId?: string }> }) {
  const { conceptId } = await searchParams;
  return <PracticeCatalogue conceptId={conceptId} />;
}
