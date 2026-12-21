import { DiscoverDetail } from "@/features/curriculum/Discover";

export default async function DiscoverDetailPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  return <DiscoverDetail id={id} />;
}
