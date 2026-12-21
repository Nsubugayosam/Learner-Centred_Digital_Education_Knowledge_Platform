import uuid

import pytest

from app import db
from app.explain import explain
from app.grounding import BASE_SYSTEM_PROMPT, clean_answer
from tests.fakes import FakeProvider

# Observed live with Gemini Flash-Lite: the answer began by echoing the prompt's source block.
ECHO = ("<source>Solving linear equations Use inverse operations while preserving equality."
        "</source> To answer your question simply: we keep both sides equal.")


def test_echoed_source_blocks_and_stray_tags_are_removed():
    assert clean_answer(ECHO) == "To answer your question simply: we keep both sides equal."
    assert clean_answer('<source id="0">x</source>\n\nAnswer') == "Answer"
    assert clean_answer("Step one </source> step two <learner_attempt>") == "Step one step two"
    assert clean_answer("Plain answer with 2x + 3 = 11") == "Plain answer with 2x + 3 = 11"


def test_a_pure_echo_cleans_to_nothing():
    assert clean_answer("<source>only the source</source>") == ""


def test_the_prompt_asks_for_plain_text_maths_and_no_source_talk():
    assert "never LaTeX" in BASE_SYSTEM_PROMPT
    assert "no Markdown" in BASE_SYSTEM_PROMPT
    assert "mention 'sources'" in BASE_SYSTEM_PROMPT


async def _insert(concept_id: str) -> None:
    [vector] = await FakeProvider().embed(["linear equations"])
    pool = await db.pool()
    async with pool.connection() as conn:
        await conn.execute(
            """
            INSERT INTO chunks (source_type, source_id, source_version, chunk_index, concept_id,
                title, access_classification, content, content_hash, embedding_model,
                embedding_version, embedding, embedding_status)
            VALUES ('CONCEPT', %s, 1, 0, %s, 'Linear', 'PUBLIC', 'linear equations', 'h',
                'test-model', 1, %s, 'EMBEDDED')
            """, (concept_id, concept_id, vector))


@pytest.mark.asyncio
async def test_explain_never_shows_echoed_markup(ai_database):
    concept = str(uuid.uuid4())
    await _insert(concept)
    result = await explain(FakeProvider(generated_text=ECHO), "linear equations",
                           concept_id=concept)
    assert result.grounding_status == "GROUNDED" and "<source" not in result.response


@pytest.mark.asyncio
async def test_an_answer_that_is_only_an_echo_degrades(ai_database):
    concept = str(uuid.uuid4())
    await _insert(concept)
    result = await explain(FakeProvider(generated_text="<source>linear equations</source>"),
                           "linear equations", concept_id=concept)
    assert result.grounding_status == "INSUFFICIENT_CONTEXT" and result.sources == []


@pytest.mark.asyncio
async def test_rules_are_the_last_thing_the_model_reads_and_hints_are_capped(ai_database):
    from app.guided import guide
    from app.hint import hint

    concept = str(uuid.uuid4())
    await _insert(concept)
    provider = FakeProvider(generated_text="A nudge.")
    await explain(provider, "linear equations", concept_id=concept)
    await hint(provider, "learner-a", "linear equations", concept_id=concept)
    await guide(provider, "linear equations", attempt="2x = 8", concept_id=concept)

    explain_user, hint_user, guide_user = (call[1] for call in provider.generate_calls)
    assert explain_user.endswith("write mathematics like 2x + 3 = 11.")
    assert "Do NOT solve the problem" in hint_user.rsplit("\n\n", 1)[1]
    assert "Do NOT solve the problem" in guide_user.rsplit("\n\n", 1)[1]
    assert guide_user.index("<learner_attempt>") < guide_user.index("ONE next step")
    assert [kwargs["max_output_tokens"] for kwargs in provider.generate_kwargs] == [None, 100, 120]


def test_markup_from_a_small_local_model_becomes_plain_text():
    # Shape observed live from qwen3:1.7b on 2026-10-30.
    raw = (r"To solve the equation $ 2x + 3 = 11 $, follow these steps: 1. **Subtract 3 from both "
           r"sides**: $$ 2x + 3 - 3 = 11 - 3 $$ $$ 2x = 8 $$ 2. Divide: $$ x = \frac{8}{2} $$")
    cleaned = clean_answer(raw)
    assert "$" not in cleaned and "**" not in cleaned and r"\frac" not in cleaned
    assert "2x + 3 = 11" in cleaned and "x = 8/2" in cleaned
    assert "Subtract 3 from both sides" in cleaned


def test_other_common_markup_is_converted():
    assert clean_answer("### Steps\n" + r"Use \(a \times b\) and \[c \div d\]") == \
        "Steps\nUse a × b and c ÷ d"
    assert clean_answer("`x` is __important__") == "x is important"


def test_a_lone_currency_sign_is_kept():
    assert clean_answer("A pen costs $5 and a book costs 10.") == "A pen costs $5 and a book costs 10."
