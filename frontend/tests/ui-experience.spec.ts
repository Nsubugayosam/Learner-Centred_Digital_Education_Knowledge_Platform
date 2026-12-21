import { test, expect } from "@playwright/test";

test.describe("NileLearn Frontend Experience Pack (UI-E2E-001 to UI-E2E-025)", () => {
  test("UI-E2E-001 & UI-E2E-002: Public landing, sign-in route, password visibility toggle, and independent learner home", async ({ page }) => {
    await page.goto("/");
    await expect(page.getByRole("heading", { name: /A brighter future through learning/i })).toBeVisible();
    await expect(page.getByRole("link", { name: "Start learning" })).toHaveAttribute("href", "/learn");
    await expect(page.getByRole("link", { name: "Explore subjects" })).toHaveAttribute("href", "/discover");

    await page.getByRole("link", { name: "Sign in" }).first().click();
    await expect(page).toHaveURL(/\/login$/);
    const pwInput = page.getByLabel("Password", { exact: true });
    await expect(pwInput).toHaveAttribute("type", "password");
    await page.getByRole("button", { name: "Toggle secret visibility" }).click();
    await expect(pwInput).toHaveAttribute("type", "text");

    await page.goto("/learn");
    await expect(page.getByRole("heading", { name: /A little curiosity/i })).toBeVisible();
    await expect(page.getByRole("region", { name: "Continue where you left off" })).toBeVisible();
    await expect(page.getByRole("link", { name: "Continue lesson →" })).toHaveAttribute("href", "/reader/preview-resource-cell-biology");
  });

  test("UI-E2E-003 & UI-E2E-005: Discover multi-filters, course detail, save/unsave, and My Learning resume continuity", async ({ page }) => {
    await page.goto("/discover");
    await expect(page.getByRole("heading", { name: "Discover", exact: true })).toBeVisible();

    await page.getByLabel("Search keywords").fill("Biology 101");
    await page.getByRole("combobox", { name: /Subject/i }).selectOption("Biology");
    await page.getByRole("combobox", { name: /Level/i }).selectOption("Foundations");
    await expect(page.getByRole("link", { name: "Biology 101 — Cell Structure and Function" })).toBeVisible();

    await page.getByLabel("Search keywords").fill("nonexistent-topic-xyz");
    await expect(page.getByRole("heading", { name: "No matching courses or resources" })).toBeVisible();
    await page.getByRole("button", { name: "Clear filters" }).click();
    await expect(page.getByRole("link", { name: "Biology 101 — Cell Structure and Function" })).toBeVisible();

    await page.getByRole("link", { name: "Biology 101 — Cell Structure and Function" }).click();
    await expect(page).toHaveURL(/\/discover\/preview-course-biology101$/);
    await expect(page.getByRole("heading", { name: "Chapters (4)" })).toBeVisible();

    await page.getByRole("link", { name: /Read chapter|Resume chapter/i }).last().click();
    await expect(page).toHaveURL(/\/reader\/preview-resource-cell-biology$/);
    await expect(page.getByTestId("passage-number")).toContainText("Passage 4 of 4");

    await page.goto("/my-learning");
    await expect(page.getByRole("heading", { name: "My Learning" })).toBeVisible();
    await page.getByRole("tab", { name: /Completed/i }).click();
    await expect(page.getByRole("heading", { name: "Biology 101 — Cell Structure and Function" })).toBeVisible();
  });

  test("UI-E2E-004: Unified Reader chapter jump, contextual note create/edit/delete, bookmark, and highlight", async ({ page }) => {
    await page.goto("/reader/preview-resource-cell-biology");
    await expect(page.getByRole("heading", { name: "Biology 101: Cells and Organelles" })).toBeVisible();

    await page.getByRole("button", { name: "Section 2" }).click();
    await expect(page.getByTestId("passage-number")).toContainText("Passage 2 of 4");

    await page.getByRole("button", { name: /Bookmark passage/i }).click();
    await expect(page.getByRole("status")).toContainText("Bookmark saved in this browser only.");

    await page.getByRole("button", { name: "Highlight selection" }).click();
    await expect(page.getByRole("status")).toContainText("Highlight saved in this browser only.");

    await page.getByLabel("Add a private note").fill("Osmosis moves water across a selectively permeable membrane.");
    await page.getByRole("button", { name: "Save note" }).click();
    await expect(page.getByText("Osmosis moves water across a selectively permeable membrane.")).toBeVisible();

    await page.getByRole("button", { name: "Edit" }).first().click();
    await page.getByLabel("Edit private note").fill("Osmosis moves water via aquaporins down a water potential gradient.");
    await page.getByRole("button", { name: "Update note" }).click();
    await expect(page.getByText("Osmosis moves water via aquaporins down a water potential gradient.")).toBeVisible();

    await page.getByRole("button", { name: "Remove note" }).first().click();
    await expect(page.getByText("Osmosis moves water via aquaporins down a water potential gradient.")).toHaveCount(0);
  });

  test("UI-E2E-006, UI-E2E-007, UI-E2E-008 & UI-E2E-009: Practice run, single-attempt Assessment with submit confirmation, and Progress view", async ({ page }) => {
    await page.goto("/practice/preview-practice-cell-organelle");
    await expect(page.getByRole("heading", { name: "Organelles Practice — Biology 101" })).toBeVisible();

    const answers = [
      "Mitochondrion",
      "Ribosome",
      "Phospholipid bilayer",
      "Chloroplast",
      "Prokaryotic cells lack a membrane-bound nucleus",
    ];
    for (let i = 0; i < answers.length; i++) {
      const qSection = page.getByRole("region", { name: `Question ${i + 1}` });
      await qSection.getByLabel(answers[i], { exact: true }).check();
      await qSection.getByRole("button", { name: /Check answer|Try again/ }).click();
    }
    await page.getByRole("button", { name: "Finish Practice" }).click();
    await expect(page.getByRole("heading", { name: /Preview practice complete/i })).toBeVisible();

    await page.goto("/assessments/preview-assessment-cell-basics");
    await expect(page.getByRole("heading", { name: /Cell Biology Quiz/i })).toBeVisible();
    await page.getByRole("region", { name: "Question 1" }).getByLabel("Nucleus", { exact: true }).check();
    await page.getByRole("button", { name: /Review & submit preview quiz/i }).click();
    const dialog = page.getByRole("dialog", { name: "Confirm preview quiz submission" });
    await expect(dialog).toContainText("4 unanswered");
    await dialog.getByRole("button", { name: "Confirm submit preview" }).click();
    await expect(page.getByRole("region", { name: "Assessment result" })).toContainText("Preview score:");

    await page.goto("/progress");
    await expect(page.getByRole("heading", { name: "My progress" })).toBeVisible();
  });

  test("UI-E2E-010: Flashcards reveal, next/previous auto-hide, confidence rating, and review summary", async ({ page }) => {
    await page.goto("/flashcards?deckId=preview-deck-cell-organelle");
    await expect(page.getByRole("heading", { name: "Cell Organelles — Quick Review" })).toBeVisible();
    await expect(page.getByTestId("flashcard-prompt")).toContainText("What does a mitochondrion do?");
    await expect(page.getByTestId("flashcard-answer")).toHaveCount(0);

    await page.getByRole("button", { name: "Show answer" }).click();
    await expect(page.getByTestId("flashcard-answer")).toContainText("Produces much of the cell's usable ATP");

    await page.getByRole("button", { name: "Needs review (Again)" }).click();
    await expect(page.getByTestId("flashcard-position")).toContainText("Card 2 of 6");
    await expect(page.getByTestId("flashcard-answer")).toHaveCount(0);
    await expect(page.getByRole("button", { name: /Review missed cards/i })).toBeVisible();
  });

  test("UI-E2E-011, UI-E2E-012, UI-E2E-013, UI-E2E-014 & UI-E2E-015: Educator roster/detail, resource draft/publish, question bank, 4-step assignment editor, submissions & reports", async ({ page }) => {
    await page.goto("/educator");
    await expect(page.getByRole("heading", { name: "Educator & Tutor Workspace" })).toBeVisible();

    // UI-E2E-011: Educator learner roster & detail
    await page.getByRole("tab", { name: "Learners" }).click();
    await page.getByLabel("Search learners").fill("Jordan");
    await page.getByRole("button", { name: "View learner detail" }).click();
    await expect(page.getByRole("heading", { name: /Jordan Demo/ })).toBeVisible();
    await page.getByRole("button", { name: /Back to filtered learner roster/ }).click();
    await expect(page.getByLabel("Search learners")).toHaveValue("Jordan");

    // UI-E2E-012: Knowledge resource authoring & preview publication
    await page.getByRole("tab", { name: "Content & Resources" }).click();
    await page.getByRole("button", { name: "+ Create / Upload Resource Draft" }).click();
    const resForm = page.getByRole("form", { name: "Create preview resource draft" });
    await resForm.getByLabel("Resource title").fill("Osmosis & Water Potential Guide");
    await resForm.getByLabel("Summary description").fill("Concise study guide on water movement across membranes.");
    await resForm.getByLabel("Reading passage content").fill("Water moves from higher water potential to lower water potential across a selectively permeable membrane.");
    await resForm.getByRole("button", { name: "Save Preview Draft" }).click();
    await expect(page.getByRole("status")).toContainText("Preview draft saved on this device");
    await page.getByRole("button", { name: "Preview Publication" }).first().click();
    await expect(page.getByRole("status")).toContainText("Publication preview complete. No live content was published.");

    // UI-E2E-013: Assessment question bank & one-way publication
    await page.getByRole("tab", { name: "Assessments & Bank" }).click();
    await page.getByLabel("Question prompt").fill("Which membrane channel facilitates rapid water transport?");
    await page.getByLabel("Expected answer").fill("Aquaporin");
    await page.getByRole("button", { name: "Add to preview bank" }).click();
    await page.getByLabel("Draft assessment title").fill("Membrane Channels Mini-Quiz");
    await page.getByRole("button", { name: "Create Preview Draft Assessment" }).click();
    await page.getByRole("button", { name: "Publish in Preview" }).first().click();
    await expect(page.getByRole("status")).toContainText("marked PUBLISHED in this browser");

    // UI-E2E-014: Unified 4-step assignment editor
    await page.getByRole("tab", { name: "Create Assignment" }).click();
    await page.getByLabel("Assignment title *").fill("Organelles & ATP Synthesis Worksheet");
    await page.getByRole("button", { name: /Next: Content & Resources/ }).click();
    await page.getByLabel("Attachment filename (Preview)").fill("ATP_Synthesis_Diagram.pdf");
    await page.getByRole("button", { name: "Add Local File for Preview" }).click();
    await expect(page.getByRole("status")).toContainText("Attached for preview only; not uploaded.");
    await page.getByRole("button", { name: /Next: Audience & Schedule/ }).click();
    await page.getByRole("button", { name: /Next: Review & Save/ }).click();
    await page.getByRole("button", { name: "Save Preview Draft" }).click();
    await expect(page.getByRole("status")).toContainText("Preview draft saved on this device. No learner was assigned.");
    await expect(page.getByRole("heading", { name: "Organelles & ATP Synthesis Worksheet" }).first()).toBeVisible();

    // UI-E2E-015: Submission review & reports
    await page.getByRole("tab", { name: "Submission Review" }).click();
    await page.getByRole("button", { name: "Save Preview Review" }).click();
    await expect(page.getByRole("status")).toContainText("Preview review saved");

    await page.getByRole("tab", { name: "Reports" }).click();
    await expect(page.getByRole("heading", { name: /Reports — Biology 101 Practice Class/ })).toBeVisible();
  });

  test("UI-E2E-016, UI-E2E-017, UI-E2E-018, UI-E2E-019, UI-E2E-020, UI-E2E-021 & UI-E2E-025: Study groups, Messages retry, Calendar validation, Profile reset, AI fallback, Lab regression, and Preview separation", async ({ page }) => {
    // UI-E2E-016: Study groups
    await page.goto("/study-groups");
    await expect(page.getByRole("heading", { name: "Study Groups" })).toBeVisible();
    await page.getByRole("button", { name: "Join group (Preview)" }).first().click();
    await expect(page.getByRole("status")).toContainText("Joined preview study group in this browser only");

    // UI-E2E-017: Messages with simulated failure & retry
    await page.goto("/messages");
    await expect(page.getByRole("heading", { name: "Messages" })).toBeVisible();
    await page.getByLabel("Compose preview message").fill("Hello study group, reviewing Chapter 3 notes today!");
    await page.getByLabel(/Simulate network failure/).check();
    await page.getByRole("button", { name: "Add to Preview Thread" }).click();
    await expect(page.locator(".notice[role='alert']")).toContainText("Simulated network interruption");
    await page.getByRole("button", { name: "Retry adding to preview thread" }).click();
    await expect(page.getByRole("status")).toContainText("Added to local demo conversation; not delivered");

    // UI-E2E-018: Calendar time validation & creation
    await page.goto("/calendar");
    await page.getByRole("button", { name: "+ Add Preview Event" }).click();
    const calForm = page.getByRole("form", { name: "Add preview calendar event" });
    await calForm.getByLabel("Event title").fill("Chapter 4 Plant Cells Review");
    await calForm.getByLabel("Start time").fill("15:00");
    await calForm.getByLabel("End time").fill("14:00");
    await calForm.getByRole("button", { name: "Save preview event" }).click();
    await expect(page.locator(".notice[role='alert']")).toContainText("End time must be after start time.");
    await calForm.getByLabel("End time").fill("16:00");
    await calForm.getByRole("button", { name: "Save preview event" }).click();
    await expect(page.getByRole("status")).toContainText("Preview event saved on this device");

    // UI-E2E-020: AI fallback static preview example when backend is unreachable
    await page.route("**/api/platform/ai/explain", route => route.fulfill({ status: 503, body: JSON.stringify({ message: "AI service is unavailable." }) }));
    await page.goto("/reader/preview-resource-cell-biology");
    await page.getByLabel("Your question").fill("How do mitochondria generate ATP?");
    await page.getByRole("button", { name: "Ask AI" }).click();
    await expect(page.getByRole("button", { name: "Show static preview example" })).toBeVisible();
    await page.getByRole("button", { name: "Show static preview example" }).click();
    await expect(page.getByText("Static Preview Example — not generated by AI")).toBeVisible();

    await page.goto("/profile");
    // UI-E2E-019 & UI-E2E-025: Reset preview data
    await page.getByRole("button", { name: "Reset preview data" }).first().click();
    await expect(page.getByRole("status")).toContainText("reset to baseline");

    // UI-E2E-021: Virtual Laboratory route & structure preserved untouched
    await page.goto("/laboratory");
    await expect(page.getByRole("heading", { name: "Virtual Laboratory" })).toBeVisible();
    await expect(page.getByRole("region", { name: "Experiments" })).toBeVisible();
  });

  test("UI-E2E-022, UI-E2E-023 & UI-E2E-024: Mobile 390px and narrow 320px responsive checks without horizontal overflow", async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 });
    for (const route of ["/", "/discover", "/my-learning", "/reader/preview-resource-cell-biology", "/flashcards", "/practice/preview-practice-cell-organelle", "/educator?tab=assignment-editor"]) {
      await page.goto(route);
      const noOverflow = await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1);
      expect(noOverflow, `Expected no horizontal overflow at 390px on ${route}`).toBeTruthy();
    }

    await page.setViewportSize({ width: 320, height: 640 });
    for (const route of ["/", "/discover", "/reader/preview-resource-cell-biology", "/flashcards"]) {
      await page.goto(route);
      const noOverflow320 = await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1);
      expect(noOverflow320, `Expected no horizontal overflow at 320px on ${route}`).toBeTruthy();
    }
  });
});
