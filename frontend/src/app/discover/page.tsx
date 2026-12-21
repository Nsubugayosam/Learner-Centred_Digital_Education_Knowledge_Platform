import { DiscoverCatalogue } from "@/features/curriculum/Discover";

export default async function DiscoverPage({
  searchParams,
}: {
  searchParams: Promise<{ subject?: string; q?: string }>;
}) {
  const params = await searchParams;
  return <DiscoverCatalogue initialSubject={params.subject ?? ""} initialQuery={params.q ?? ""} />;
}
