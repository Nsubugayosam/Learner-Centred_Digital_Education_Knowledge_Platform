import { Flashcards } from "@/features/learning/Flashcards";

export default async function FlashcardsPage({
  searchParams,
}: {
  searchParams: Promise<{ deckId?: string }>;
}) {
  const params = await searchParams;
  return <Flashcards initialDeckId={params.deckId ?? ""} />;
}
