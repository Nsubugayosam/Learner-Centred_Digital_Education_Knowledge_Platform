from app.chunking import chunk_text


def test_empty_text_produces_no_chunks():
    assert chunk_text("") == []
    assert chunk_text("   \n\n  ") == []


def test_short_text_is_a_single_chunk():
    assert chunk_text("One short paragraph.") == ["One short paragraph."]


def test_paragraphs_are_kept_whole_and_grouped_up_to_the_budget():
    paragraphs = ["A" * 500, "B" * 500, "C" * 500]
    text = "\n\n".join(paragraphs)
    chunks = chunk_text(text, max_chars=1200)
    assert len(chunks) == 2
    assert chunks[0] == "A" * 500 + "\n\n" + "B" * 500
    assert chunks[1] == "C" * 500


def test_a_single_paragraph_larger_than_the_budget_is_never_split():
    huge = "X" * 5000
    assert chunk_text(huge, max_chars=1200) == [huge]


def test_blank_paragraphs_are_dropped():
    text = "First.\n\n\n\n   \n\nSecond."
    assert chunk_text(text) == ["First.\n\nSecond."]
