import { SubjectBrowser } from "@/features/curriculum/KnowledgeBrowser";
export default async function Page({ params }: { params: Promise<{ id: string }> }) {
  return <SubjectBrowser id={(await params).id} />;
}
