import { AssessmentAttempt } from "@/features/learning/Assessment";

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <AssessmentAttempt id={id} />;
}
