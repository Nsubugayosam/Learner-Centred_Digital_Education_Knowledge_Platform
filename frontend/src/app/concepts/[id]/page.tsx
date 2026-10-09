import { ConceptBrowser } from "@/features/curriculum/KnowledgeBrowser";
export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  return <ConceptBrowser id={(await params).id} />;
}
