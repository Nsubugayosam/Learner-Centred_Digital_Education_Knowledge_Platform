import { PracticeAttempt } from "@/features/learning/Practice";

export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  return <PracticeAttempt id={id} />;
}
