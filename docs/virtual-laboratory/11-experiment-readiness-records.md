# Experiment Readiness Records

**For:** the chemistry teacher or scientist reviewing these experiments, and the educator reviewing how
they teach. You do not need to read any code.

**Why you are needed:** the three experiments below were drafted by the software team from general school
chemistry. Nobody qualified has checked them. Automated tests only prove the software does what it was
written to do; they cannot prove that what it was written to do is right. No learner can see an experiment
until a person has validated it, and the software will not let that step be skipped.

**What to do:** sign in with a reviewer account, open **Laboratory**, and choose **Try this as a reviewer** on
each experiment. Trial runs are never recorded as learning. Then answer the questions under each experiment,
and record your decision and reasons on the same page.

**Your decision:** approve, or send it back. Either is useful. A wrong value caught here is the system working.

**Supporting evidence:** [Source-based pre-review audit](12-source-based-pre-review-audit.md)
records external references, arithmetic checks and specific questions raised before a qualified
review. It is not a validation or publication decision.

---

## Summary

| Experiment | Software | Scientific | Educational | Publication |
|---|---|---|---|---|
| Find the concentration of an acid by titration | IMPLEMENTED | NOT REVIEWED | NOT REVIEWED | DRAFT |
| Identify metal ions with a flame test | IMPLEMENTED | NOT REVIEWED | NOT REVIEWED | DRAFT |
| Follow the temperature change in a neutralisation | IMPLEMENTED | NOT REVIEWED | NOT REVIEWED | DRAFT |

Reviews to date: none. Reviewer: not yet named (RISK-027).

---

## 1. Find the concentration of an acid by titration

**Model:** `strong-acid-strong-base-titration`, version 1.

**What happens:** the learner titrates 25.00 mL of hydrochloric acid, of hidden concentration 0.100 mol/L,
with 0.100 mol/L sodium hydroxide, using phenolphthalein. They record a titre and work out the concentration.

**How it calculates:** pH comes from the excess acid or base after mixing, including the self-ionisation of
water so that the curve is continuous through the equivalence point.

**What it assumes:**

- 25 °C, with Kw = 1.0 × 10⁻¹⁴
- Complete dissociation, and concentrations used in place of activities
- Volumes add together, and mixing is instant
- The indicator adds no volume and does not change the pH
- This simulation accepts additions in 0.05 mL steps, with no reading error; a real burette does not deliver fixed-size drops

**Values it produces:**

| Base added (mL) | pH | Colour with indicator |
|---|---|---|
| 0.00 | 1.00 | colourless |
| 12.50 | 1.48 | colourless |
| 24.90 | 3.70 | colourless |
| 25.00 | 7.00 | colourless |
| 25.05 | 10.00 | pale pink |
| 25.10 | 10.30 | pink |
| 50.00 | 12.52 | pink |

**Please check:**

1. Are the pH values right?
2. Colour thresholds are colourless below pH 8.2, pale pink from 8.2 to 10.0, pink above. Are they acceptable?
3. At 25.05 mL the pH reads 10.00 and the colour is pale pink, because the unrounded pH is just under 10. A
   single 0.05 mL step jumps from pH 7.00 to 10.00, so a learner never sees a value in between. Is this
   realistic enough to teach from?
4. Fading of phenolphthalein at very high pH is not modelled. Does that matter here?
5. Is the safety note right for these concentrations?

---

## 2. Identify metal ions with a flame test

**Model:** `metal-ion-flame-test`, version 1.

**What happens:** four unlabelled salts (A to D). The learner cleans a wire loop, tests each sample in a
flame, and names the metal ions. The samples are potassium, copper, sodium and calcium.

**How it decides:** each ion has one fixed colour. Testing on an unclean loop shows "mixed colours" and does
not count, so the learner sees a consequence of poor technique. The loop starts unclean.

| Ion | Colour shown |
|---|---|
| Lithium | crimson |
| Sodium | yellow |
| Potassium | lilac |
| Calcium | orange-red |
| Copper | green |

**What it assumes:**

- One metal ion per sample, and the anion has no effect
- Each colour is a single fixed category
- Every kind of contamination looks the same
- Viewing through cobalt glass is not included

**Please check:**

1. Are these the colours your curriculum teaches? Some sources say "brick red" for calcium or "blue-green" for
   copper.
2. In reality sodium's yellow tends to mask other colours. The model gives one "mixed" result instead. Is that
   an acceptable simplification?
3. Should the loop start unclean?
4. Is the reference table learners compare against provided by the course, or should the experiment show one?
5. Is the safety note complete? The real procedure uses hydrochloric acid and an open flame.

---

## 3. Follow the temperature change in a neutralisation

**Model:** `neutralisation-temperature-change`, version 1.

**What happens:** 25.00 mL of hydrochloric acid, of hidden concentration 1.000 mol/L, sits in an insulated cup
at 21.0 °C. The learner adds 1.000 mol/L sodium hydroxide in whole millilitres, reads the thermometer, finds
the highest temperature and works out the concentration from the volume at that point.

**How it calculates:** T = T₀ + n × H ÷ (m × c), where n is the moles of water formed, H = 57,100 J/mol,
m is the total mass in grams and c = 4.18 J/g/K.

**What it assumes:**

- A perfectly insulated cup that absorbs no heat, so nothing is lost
- Both solutions start at the same temperature
- Density 1.00 g/mL, and the heat capacity of water for every solution
- Volumes add together, mixing is instant, and the thermometer has no lag

**Values it produces:**

| Base added (mL) | Temperature (°C) |
|---|---|
| 0 | 21.0 |
| 5 | 23.3 |
| 25 | 27.8 |
| 30 | 27.2 |
| 50 | 25.6 |

**Please check:**

1. Is 57,100 J/mol the value you want? Sources quote slightly different figures.
2. The peak is sharp and exact. Real results peak lower with a rounded top, because heat is lost. Does this
   mislead learners, or should heat loss be modelled?
3. Is whole-millilitre addition suitable?
4. Is the safety note right for 1.0 mol/L sodium hydroxide?

---

## For the educational reviewer, on all three

1. Is the objective clear, and are the procedure steps in a sensible order and at the right level?
2. Each experiment version is linked (`CHG-071`) to a starter concept under **Chemistry Foundations** (`CHEM-FOUNDATIONS`, topic `Acids, bases and quantitative analysis`):
   - **Find the concentration of an acid by titration** → `Acid-base titration` (`30000000-0000-0000-0000-000000000102`)
   - **Identify metal ions with a flame test** → `Flame tests for metal ions` (`30000000-0000-0000-0000-000000000103`)
   - **Follow the temperature change in a neutralisation** → `Temperature change in neutralisation` (`30000000-0000-0000-0000-000000000104`)
   Please confirm whether these concept descriptions, learning outcomes, and mappings match your curriculum before publication.
3. Should a finished experiment ever count towards progress? Today it is recorded and shown against its linked concept, but it cannot
   change a concept's status, because no one qualified has decided how practical work should be judged.
4. Are there misconceptions these simulations could reinforce?

---

## One more question for the educational reviewer

The bench now has an "Ask about this experiment" assistant. It never decides anything scientific: it is
given the model's result and asked to put it into words. If it is unavailable the experiment is unaffected.

1. **Please ask it questions and judge the answers.** The current small local model has made real chemistry
   mistakes in testing. It said phenolphthalein goes "from pink to colorless" here, and called the
   calculation a "dilution formula". Software removes invented numbers but cannot check the wording. Should
   learners see this assistant at first publication, or should it stay off until a stronger model is used?
2. It is not given the learner's readings, and an answer stating a value it was not given is replaced. It
   may still give the formula. That line was a judgement by the implementing agent, following the design's
   guidance on hints. Is it right for your learners, or should it be more, or less, forthcoming?

## What is not included yet

Guided, practice and assessment modes; educator assignment of experiments; and marking of the learner's conclusion.
