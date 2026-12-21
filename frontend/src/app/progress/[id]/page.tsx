import { ConceptProgressDetail } from "@/features/learner/Progress";
export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  return <ConceptProgressDetail conceptId={(await params).id} />;
}
