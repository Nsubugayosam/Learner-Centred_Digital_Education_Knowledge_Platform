"""Paragraph-bounded chunking. docs/platform/11-ai-rag-architecture.md §21-22 is explicit that
chunk size "should be evaluated rather than hardcoded architecturally" -- this is a starting
heuristic, not a tuned final answer: whole paragraphs are kept together up to a soft character
budget, never split mid-sentence, since arbitrary fragmentation destroys educational meaning."""

_MAX_CHUNK_CHARS = 1200


def chunk_text(text: str, max_chars: int = _MAX_CHUNK_CHARS) -> list[str]:
    paragraphs = [p.strip() for p in text.split("\n\n") if p.strip()]
    if not paragraphs:
        return []
    chunks: list[str] = []
    current: list[str] = []
    current_len = 0
    for paragraph in paragraphs:
        if current and current_len + len(paragraph) + 2 > max_chars:
            chunks.append("\n\n".join(current))
            current, current_len = [], 0
        current.append(paragraph)
        current_len += len(paragraph) + 2
    if current:
        chunks.append("\n\n".join(current))
    return chunks
