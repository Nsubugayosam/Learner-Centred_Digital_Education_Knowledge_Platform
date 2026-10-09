import { Reader } from "@/features/library/Reader";
export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  return <Reader id={(await params).id} />;
}
