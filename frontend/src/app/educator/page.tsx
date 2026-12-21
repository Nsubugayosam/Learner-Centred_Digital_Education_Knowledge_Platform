import { EducatorWorkspace } from "@/features/educator/EducatorWorkspace";

export default async function EducatorPage({
  searchParams,
}: {
  searchParams: Promise<{ tab?: string; learnerId?: string }>;
}) {
  const params = await searchParams;
  return <EducatorWorkspace initialTab={params.tab ?? "dashboard"} initialLearnerId={params.learnerId ?? ""} />;
}
