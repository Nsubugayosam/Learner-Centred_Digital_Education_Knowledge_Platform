"use client";
import Link from "next/link";
import { useState } from "react";
import { useApi } from "@/lib/api/useApi";
import { OriginBadge, PreviewBanner } from "@/components/PreviewBanner";
import {
  relativeIsoDate,
  usePreviewStore,
  type PreviewAssignment,
} from "@/lib/preview/store";

export type EducatorTab =
  | "dashboard"
  | "classes"
  | "learners"
  | "resources"
  | "assignments"
  | "assignment-editor"
  | "assessments"
  | "reports"
  | "submissions"
  | "tutor";

type LiveOrg = { organisationId: string; name: string; organisationType: string; myMemberships: { membershipRole: string; status: string }[] };
type LiveCoach = { relationshipId: string; learnerId: string; subjectId: string; status: string; viewerRole: string };

const TAB_ITEMS: { id: EducatorTab; label: string; screenCode: string }[] = [
  { id: "dashboard", label: "Dashboard", screenCode: "S22" },
  { id: "classes", label: "My Classes", screenCode: "S23" },
  { id: "learners", label: "Learners", screenCode: "S24" },
  { id: "resources", label: "Content & Resources", screenCode: "S25" },
  { id: "assignments", label: "Assignments", screenCode: "S26" },
  { id: "assignment-editor", label: "Create Assignment", screenCode: "S27" },
  { id: "assessments", label: "Assessments & Bank", screenCode: "S28" },
  { id: "reports", label: "Reports", screenCode: "S29" },
  { id: "submissions", label: "Submission Review", screenCode: "S30" },
  { id: "tutor", label: "Tutor Workspace", screenCode: "S31" },
];

export function EducatorWorkspace({
  initialTab = "dashboard",
  initialLearnerId = "",
}: {
  initialTab?: string;
  initialLearnerId?: string;
}) {
  const validTab = TAB_ITEMS.some(t => t.id === initialTab) ? (initialTab as EducatorTab) : "dashboard";
  const [activeTab, setActiveTab] = useState<EducatorTab>(validTab);
  const { state: preview, update } = usePreviewStore();
  const liveOrgs = useApi<LiveOrg[]>("organisations");
  const liveCoaching = useApi<LiveCoach[]>("organisations/coach-relationships");

  const [statusMessage, setStatusMessage] = useState("");
  const [errorMessage, setErrorMessage] = useState("");

  // S24 Learner roster & detail state
  const [rosterSearch, setRosterSearch] = useState("");
  const [rosterStatus, setRosterStatus] = useState("ALL");
  const [selectedLearnerId, setSelectedLearnerId] = useState<string | null>(
    initialLearnerId && preview.demoLearners.some(l => l.id === initialLearnerId) ? initialLearnerId : null
  );

  // S25 Resource library & authoring state
  const [resSearch, setResSearch] = useState("");
  const [resType, setResType] = useState("ALL");
  const [resViewMode, setResViewMode] = useState<"GRID" | "LIST">("GRID");
  const [showResForm, setShowResForm] = useState(false);
  const [localResFile, setLocalResFile] = useState("");

  // S26 Assignments state
  const [assignStatusFilter, setAssignStatusFilter] = useState("ALL");
  const [assignSearch, setAssignSearch] = useState("");
  const [selectedAssignmentId, setSelectedAssignmentId] = useState(preview.assignments[0]?.id ?? "preview-assignment-cell-worksheet");
  const [confirmArchiveId, setConfirmArchiveId] = useState<string | null>(null);

  // S27 Unified 4-Step Assignment Editor state
  const [editorStep, setEditorStep] = useState<1 | 2 | 3 | 4>(1);
  const [editingAssignmentId, setEditingAssignmentId] = useState<string | null>(null);
  const [edTitle, setEdTitle] = useState("Cell Membrane Transport & Osmosis Worksheet");
  const [edType, setEdType] = useState<PreviewAssignment["type"]>("Worksheet / Activity");
  const [edSubject, setEdSubject] = useState("Biology");
  const [edTopic, setEdTopic] = useState("Cell Structure and Function");
  const [edDescription, setEdDescription] = useState(
    "Analyse how phospholipid bilayer structure controls passive diffusion, osmosis, and protein-mediated active transport."
  );
  const [edInstructions, setEdInstructions] = useState(
    "1. Read Biology 101 Chapter 2.\n2. Complete all questions in your own words.\n3. Explain how water potential affects plant and animal cells."
  );
  const [edResourceIds, setEdResourceIds] = useState<string[]>(["preview-resource-cell-biology"]);
  const [edAttachments, setEdAttachments] = useState<{ name: string; sizeLabel: string; localOnly: boolean }[]>([
    { name: "Membrane_Transport_Diagram_Preview.pdf", sizeLabel: "180 KB", localOnly: true },
  ]);
  const [edNewAttachmentName, setEdNewAttachmentName] = useState("");
  const [edAudience, setEdAudience] = useState<"ALL_CLASS" | "SELECTED_LEARNERS">("ALL_CLASS");
  const [edTargetLearners, setEdTargetLearners] = useState<string[]>(["preview-learner-sam", "preview-learner-jordan"]);
  const [edStartDate, setEdStartDate] = useState(relativeIsoDate(0));
  const [edDueDate, setEdDueDate] = useState(relativeIsoDate(7));
  const [edDueTime, setEdDueTime] = useState("23:59");
  const [edMaxPoints, setEdMaxPoints] = useState(20);
  const [edAllowLate, setEdAllowLate] = useState(true);
  const [edShowGrades, setEdShowGrades] = useState(true);

  // S28 Assessments & Question Bank state
  const [qbPrompt, setQbPrompt] = useState("");
  const [qbAnswer, setQbAnswer] = useState("");
  const [newAssessmentTitle, setNewAssessmentTitle] = useState("");

  // S29 Reports state
  const [reportPeriod, setReportPeriod] = useState("Last 30 days");

  // S30 Submission Review state
  const [subFilter, setSubFilter] = useState<"ALL" | "Submitted" | "Reviewed">("ALL");
  const [activeSubId, setActiveSubId] = useState(preview.submissions[0]?.id ?? "preview-submission-jordan-1");
  const [reviewScore, setReviewScore] = useState<string>("17");
  const [reviewFeedback, setReviewFeedback] = useState<string>(
    "Good comparison of diffusion and active transport. Add a short note on aquaporins in osmosis."
  );

  // Derived metrics (computed dynamically from preview dataset — never mismatched hardcoded figures)
  const totalDemoLearners = preview.demoLearners.length;
  const avgClassScore =
    totalDemoLearners > 0
      ? Math.round(preview.demoLearners.reduce((acc, l) => acc + l.averageScore, 0) / totalDemoLearners)
      : 0;
  const activeAssignmentsCount = preview.assignments.filter(a => a.status === "Active" || a.status === "Scheduled").length;
  const pendingSubmissionsCount = preview.submissions.filter(s => s.status === "Submitted").length;

  function openAssignmentInEditor(assignment: PreviewAssignment) {
    setEditingAssignmentId(assignment.id);
    setEdTitle(assignment.title);
    setEdType(assignment.type);
    setEdSubject(assignment.subjectName);
    setEdTopic(assignment.topicName);
    setEdDescription(assignment.description);
    setEdInstructions(assignment.instructions);
    setEdResourceIds(assignment.resourceIds);
    setEdAttachments(assignment.attachments);
    setEdAudience(assignment.audience);
    setEdTargetLearners(assignment.targetLearnerIds);
    setEdStartDate(assignment.startDate);
    setEdDueDate(assignment.dueDate);
    setEdDueTime(assignment.dueTime);
    setEdMaxPoints(assignment.maxPoints);
    setEdAllowLate(assignment.allowLate);
    setEdShowGrades(assignment.showGrades);
    setEditorStep(1);
    setActiveTab("assignment-editor");
  }

  function validateAndMoveStep(targetStep: 1 | 2 | 3 | 4) {
    setErrorMessage("");
    if (targetStep > 1) {
      if (!edTitle.trim() || !edDescription.trim()) {
        setErrorMessage("Provide an assignment title and description in Step 1 (Basics) before continuing.");
        setEditorStep(1);
        return;
      }
    }
    if (targetStep > 3) {
      if (edDueDate < edStartDate) {
        setErrorMessage("Due date cannot be earlier than the start date in Step 3 (Audience & Schedule).");
        setEditorStep(3);
        return;
      }
      if (edAudience === "SELECTED_LEARNERS" && edTargetLearners.length === 0) {
        setErrorMessage("Select at least one demo learner in Step 3 (Audience & Schedule).");
        setEditorStep(3);
        return;
      }
    }
    setEditorStep(targetStep);
  }

  function saveAssignmentFromEditor(mode: "Draft" | "Active") {
    setErrorMessage("");
    if (!edTitle.trim() || !edDescription.trim()) {
      setErrorMessage("Assignment title and description are required.");
      setEditorStep(1);
      return;
    }
    if (edDueDate < edStartDate) {
      setErrorMessage("Due date cannot be earlier than the start date.");
      setEditorStep(3);
      return;
    }
    const id = editingAssignmentId ?? `preview-assignment-${Date.now()}`;
    const record: PreviewAssignment = {
      id,
      title: edTitle.trim(),
      classId: "preview-class-biology",
      className: "Biology 101 — Practice Class",
      subjectName: edSubject,
      topicName: edTopic,
      type: edType,
      description: edDescription.trim(),
      instructions: edInstructions.trim(),
      resourceIds: edResourceIds,
      attachments: edAttachments,
      startDate: edStartDate,
      dueDate: edDueDate,
      dueTime: edDueTime,
      maxPoints: Number(edMaxPoints) || 20,
      allowLate: edAllowLate,
      showGrades: edShowGrades,
      audience: edAudience,
      targetLearnerIds: edAudience === "ALL_CLASS" ? preview.demoLearners.map(l => l.id) : edTargetLearners,
      status: mode,
      submittedCount: 0,
      totalLearners: edAudience === "ALL_CLASS" ? preview.demoLearners.length : edTargetLearners.length,
      learnerSubmission: { status: "NOT_STARTED", responseText: "" },
      origin: "local-preview",
    };

    update(prev => {
      const exists = prev.assignments.some(a => a.id === id);
      return {
        ...prev,
        assignments: exists ? prev.assignments.map(a => (a.id === id ? record : a)) : [record, ...prev.assignments],
      };
    });
    setEditingAssignmentId(id);
    setSelectedAssignmentId(id);
    setStatusMessage(
      mode === "Draft"
        ? "Preview draft saved on this device. No learner was assigned."
        : "Saved as a preview on this device — not assigned to real learners."
    );
    setActiveTab("assignments");
  }

  function createResourceDraft(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setErrorMessage("");
    const form = event.currentTarget;
    const data = new FormData(form);
    const title = String(data.get("title") ?? "").trim();
    const subjectName = String(data.get("subjectName") ?? "Biology");
    const resourceType = String(data.get("resourceType") ?? "ARTICLE") as "BOOK" | "ARTICLE" | "WORKSHEET";
    const description = String(data.get("description") ?? "").trim();
    const passage = String(data.get("passage") ?? "").trim();

    if (!title || !description || !passage) {
      setErrorMessage("Title, summary description, and passage text are required.");
      return;
    }

    const newId = `preview-resource-${Date.now()}`;
    update(prev => ({
      ...prev,
      resources: [
        {
          id: newId,
          courseId: "preview-course-biology101",
          subjectId: "preview-subject-biology",
          subjectName,
          title,
          description,
          resourceType,
          author: "Lee Demo (Educator Preview)",
          level: "Foundations",
          pages: 1,
          status: "DRAFT",
          paragraphs: [passage],
          chapterTitles: [`Section 1 · ${title}`],
          localFileName: localResFile || undefined,
          origin: "local-preview",
        },
        ...prev.resources,
      ],
    }));
    form.reset();
    setLocalResFile("");
    setShowResForm(false);
    setStatusMessage("Preview draft saved on this device — not uploaded or published to the server.");
  }

  function publishPreviewResource(resourceId: string) {
    update(prev => ({
      ...prev,
      resources: prev.resources.map(r => (r.id === resourceId ? { ...r, status: "PUBLISHED" } : r)),
    }));
    setStatusMessage("Publication preview complete. No live content was published.");
  }

  function addQuestionBankItem(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!qbPrompt.trim() || !qbAnswer.trim()) {
      setErrorMessage("Provide both a question prompt and expected answer.");
      return;
    }
    update(prev => ({
      ...prev,
      questionBank: [
        {
          id: `preview-qb-${Date.now()}`,
          subjectName: "Biology",
          topicName: "Cell Structure and Function",
          prompt: qbPrompt.trim(),
          expectedAnswer: qbAnswer.trim(),
          origin: "local-preview",
        },
        ...prev.questionBank,
      ],
    }));
    setQbPrompt("");
    setQbAnswer("");
    setStatusMessage("Question added to local preview question bank.");
  }

  function createDraftAssessment(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!newAssessmentTitle.trim()) {
      setErrorMessage("Provide a title for the preview assessment draft.");
      return;
    }
    update(prev => ({
      ...prev,
      assessments: [
        {
          id: `preview-assessment-${Date.now()}`,
          courseId: "preview-course-biology101",
          subjectName: "Biology",
          title: newAssessmentTitle.trim(),
          assessmentType: "QUIZ",
          status: "DRAFT",
          attemptStatus: "NOT_STARTED",
          answers: {},
          score: null,
          submittedAt: null,
          origin: "local-preview",
          questions: prev.questionBank.slice(0, 3).map((q, idx) => ({
            id: `preview-gen-q-${idx}`,
            prompt: q.prompt,
            options: [q.expectedAnswer, "Golgi apparatus", "Cell wall", "Vacuole"],
            correctOption: q.expectedAnswer,
          })),
        },
        ...prev.assessments,
      ],
    }));
    setNewAssessmentTitle("");
    setStatusMessage("Preview draft assessment assembled — not published to server.");
  }

  function publishPreviewAssessment(id: string) {
    update(prev => ({
      ...prev,
      assessments: prev.assessments.map(a => (a.id === id ? { ...a, status: "PUBLISHED" } : a)),
    }));
    setStatusMessage("Preview assessment marked PUBLISHED in this browser (one-way transition; questions are now locked).");
  }

  function saveSubmissionReview(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const targetSub = preview.submissions.find(s => s.id === activeSubId) ?? preview.submissions[0];
    if (!targetSub) return;
    const numericScore = Math.max(0, Math.min(targetSub.maxPoints, Number(reviewScore) || 0));
    update(prev => ({
      ...prev,
      submissions: prev.submissions.map(s =>
        s.id === targetSub.id
          ? {
              ...s,
              status: "Reviewed",
              score: numericScore,
              feedback: reviewFeedback.trim() || "Reviewed in preview workspace.",
            }
          : s
      ),
    }));
    setStatusMessage(`Preview review saved for ${targetSub.learnerName} (${numericScore}/${targetSub.maxPoints}) — local demonstration only.`);
  }

  function exportPreviewCsv() {
    const header = "# PREVIEW ANALYTICS — SAMPLE DATA ONLY (NOT OFFICIAL RECORDS)\nLearner,Student Code,Group,Progress %,Assignments,Quizzes,Average Score %,Status\n";
    const rows = preview.demoLearners
      .map(
        l =>
          `"${l.name}","${l.studentCode}","${l.groupName}",${l.overallProgress},"${l.assignmentsCompleted}/${l.assignmentsTotal}","${l.quizzesCompleted}/${l.quizzesTotal}",${l.averageScore},"${l.status}"`
      )
      .join("\n");
    const blob = new Blob([header + rows], { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = "nilelearn-preview-class-report.csv";
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    setStatusMessage("Downloaded explicitly labeled Preview CSV built from the displayed demo records.");
  }

  const filteredRoster = preview.demoLearners.filter(l => {
    if (rosterStatus !== "ALL" && l.status !== rosterStatus) return false;
    if (rosterSearch.trim()) {
      const hay = `${l.name} ${l.studentCode} ${l.groupName}`.toLowerCase();
      if (!hay.includes(rosterSearch.trim().toLowerCase())) return false;
    }
    return true;
  });

  const selectedLearner = preview.demoLearners.find(l => l.id === selectedLearnerId) ?? null;

  return (
    <div className="page-shell">
      <header className="page-header">
        <div>
          <p className="eyebrow">Teaching, Authoring &amp; Scoped Support · S22–S31</p>
          <h1>Educator &amp; Tutor Workspace</h1>
          <p className="muted">Manage classes, relationship-scoped learner progress, curriculum resources, unified assignments, question banks, submission reviews, and analytics.</p>
        </div>
        <div className="reader-actions">
          <button
            type="button"
            className="primary"
            onClick={() => {
              setEditingAssignmentId(null);
              setEditorStep(1);
              setActiveTab("assignment-editor");
            }}
          >
            + Create Assignment
          </button>
          <Link className="secondary" href="/organisations">Live Organisations</Link>
          <Link className="secondary" href="/coaching">Live Tutors</Link>
        </div>
      </header>

      <PreviewBanner
        title="Educator & Tutor Demonstration · Isolated Preview Store"
        detail="Live school and coaching memberships appear under Live Connected Scope; fictional demo learners (Sam Demo, Jordan Demo) and authoring previews stay on this device and never expose real users."
      />

      {statusMessage && <p role="status" className="feedback-banner">{statusMessage}</p>}
      {errorMessage && <p role="alert" className="notice">{errorMessage}</p>}

      <div className="tab-bar" role="tablist" aria-label="Educator workspace sections">
        {TAB_ITEMS.map(item => (
          <button
            key={item.id}
            type="button"
            role="tab"
            aria-selected={activeTab === item.id}
            className={activeTab === item.id ? "tab-btn active" : "tab-btn"}
            onClick={() => {
              setErrorMessage("");
              setActiveTab(item.id);
            }}
          >
            {item.label}
          </button>
        ))}
      </div>

      {/* S22: Educator Dashboard */}
      {activeTab === "dashboard" && (
        <div aria-label="Educator dashboard">
          <div className="kpi-row">
            <div className="kpi-card">
              <span className="kpi-label">Demo Classes</span>
              <span className="kpi-value">1</span>
              <span className="small muted">Biology 101 — Practice Class</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Demo Learners</span>
              <span className="kpi-value">{totalDemoLearners}</span>
              <span className="small muted">Sam Demo &amp; Jordan Demo</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Active Assignments</span>
              <span className="kpi-value">{activeAssignmentsCount}</span>
              <span className="small muted">Preview class worksheets</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Pending Reviews</span>
              <span className="kpi-value">{pendingSubmissionsCount}</span>
              <span className="small muted">Awaiting educator feedback</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Average Progress</span>
              <span className="kpi-value">{avgClassScore}%</span>
              <span className="small muted">Across demo roster</span>
            </div>
          </div>

          <div className="workspace-grid">
            <div>
              <section className="panel" aria-label="What needs attention">
                <div className="page-header">
                  <div>
                    <span className="eyebrow">Priority Queue</span>
                    <h2>What needs attention</h2>
                  </div>
                  <OriginBadge origin="local-preview" label="Preview class" />
                </div>
                <div className="saved-item">
                  <div>
                    <strong>Review submitted worksheet: Jordan Demo</strong>
                    <p className="muted small">Cell Membrane Worksheet · Submitted for feedback</p>
                  </div>
                  <button type="button" className="primary small-btn" onClick={() => setActiveTab("submissions")}>
                    Review submission
                  </button>
                </div>
                <div className="saved-item">
                  <div>
                    <strong>Learner support needed: Jordan Demo (62% on Membrane Transport)</strong>
                    <p className="muted small">Inspect topic breakdown and assign targeted reading or practice</p>
                  </div>
                  <button
                    type="button"
                    className="secondary small-btn"
                    onClick={() => {
                      setSelectedLearnerId("preview-learner-jordan");
                      setActiveTab("learners");
                    }}
                  >
                    Open learner detail
                  </button>
                </div>
              </section>

              <section className="panel" aria-label="Demo class roster summary">
                <div className="page-header">
                  <h2>My Learners — Biology 101 Practice Class</h2>
                  <button type="button" className="secondary small-btn" onClick={() => setActiveTab("learners")}>
                    View full roster →
                  </button>
                </div>
                <div className="table-scroll">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Learner</th>
                        <th>Group</th>
                        <th>Progress</th>
                        <th>Average Score</th>
                        <th>Status</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {preview.demoLearners.map(l => (
                        <tr key={l.id}>
                          <td><strong>{l.name}</strong> <span className="muted small">({l.studentCode})</span></td>
                          <td>{l.groupName}</td>
                          <td>{l.overallProgress}%</td>
                          <td>{l.averageScore}%</td>
                          <td>
                            <span className={`badge ${l.status === "On track" ? "status-completed" : "status-developing"}`}>
                              {l.status}
                            </span>
                          </td>
                          <td>
                            <button
                              type="button"
                              className="quiet"
                              onClick={() => {
                                setSelectedLearnerId(l.id);
                                setActiveTab("learners");
                              }}
                            >
                              Inspect →
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            </div>

            <aside>
              <section className="panel" aria-label="Live connected scope">
                <div className="page-header">
                  <div>
                    <span className="eyebrow">Real Backend Relationships</span>
                    <h2>Live Connected Scope</h2>
                  </div>
                  <OriginBadge origin="server" label="Authoritative API" />
                </div>
                <p className="muted small">
                  Connected schools/organisations: <strong>{liveOrgs.data?.length ?? 0}</strong> · Active coaching relationships: <strong>{liveCoaching.data?.length ?? 0}</strong>
                </p>
                <div className="reader-actions">
                  <Link className="secondary small-btn" href="/organisations">Manage Schools &amp; Classes</Link>
                  <Link className="secondary small-btn" href="/coaching">Manage Coaching</Link>
                </div>
              </section>

              <section className="panel" aria-label="Educator quick actions">
                <span className="eyebrow">Teaching Tools</span>
                <h2>Quick Actions</h2>
                <div className="quick-actions-grid" style={{ margin: "0.5rem 0 0" }}>
                  <button type="button" className="secondary" onClick={() => { setEditingAssignmentId(null); setEditorStep(1); setActiveTab("assignment-editor"); }}>
                    Create Assignment
                  </button>
                  <button type="button" className="secondary" onClick={() => setActiveTab("resources")}>
                    Content &amp; Resources
                  </button>
                  <button type="button" className="secondary" onClick={() => setActiveTab("assessments")}>
                    Question Bank
                  </button>
                  <button type="button" className="secondary" onClick={() => setActiveTab("reports")}>
                    Class Reports
                  </button>
                </div>
              </section>
            </aside>
          </div>
        </div>
      )}

      {/* S23: My Classes */}
      {activeTab === "classes" && (
        <section className="panel" aria-label="Classes teaching workspace">
          <div className="page-header">
            <div>
              <span className="eyebrow">S23 · Classes &amp; Teaching Workspace</span>
              <h2>Biology 101 — Practice Class</h2>
              <p className="muted">Year 1 (Foundations) · {preview.demoLearners.length} demo learners · Subject: Biology</p>
            </div>
            <OriginBadge origin="local-preview" label="Preview class fixture" />
          </div>
          <div className="workspace-grid">
            <div>
              <h3>Enrolled Demo Learners ({preview.demoLearners.length})</h3>
              {preview.demoLearners.map(learner => (
                <div className="saved-item" key={learner.id}>
                  <div>
                    <strong>{learner.name}</strong> <span className="muted small">({learner.studentCode} · {learner.groupName})</span>
                    <p className="muted small">Progress: {learner.overallProgress}% · Average score: {learner.averageScore}%</p>
                  </div>
                  <button
                    type="button"
                    className="secondary small-btn"
                    onClick={() => {
                      setSelectedLearnerId(learner.id);
                      setActiveTab("learners");
                    }}
                  >
                    Learner detail →
                  </button>
                </div>
              ))}
            </div>
            <div>
              <h3>Class Assignments ({preview.assignments.length})</h3>
              {preview.assignments.map(a => (
                <div className="saved-item" key={a.id}>
                  <div>
                    <strong>{a.title}</strong>
                    <p className="muted small">Due {a.dueDate} · {a.submittedCount}/{a.totalLearners} submitted</p>
                  </div>
                  <button
                    type="button"
                    className="secondary small-btn"
                    onClick={() => {
                      setSelectedAssignmentId(a.id);
                      setActiveTab("assignments");
                    }}
                  >
                    Open →
                  </button>
                </div>
              ))}
            </div>
          </div>
        </section>
      )}

      {/* S24: Educator Learners Roster + Learner Detail (R09 + R16) */}
      {activeTab === "learners" && (
        <div aria-label="Educator learners workspace">
          {selectedLearner ? (
            <section className="panel" aria-label={`Learner detail for ${selectedLearner.name}`}>
              <div className="page-header">
                <div>
                  <button
                    type="button"
                    className="quiet"
                    onClick={() => setSelectedLearnerId(null)}
                  >
                    ← Back to filtered learner roster
                  </button>
                  <span className="eyebrow">S24 · Scoped Learner Detail (R16)</span>
                  <h2>{selectedLearner.name} ({selectedLearner.studentCode})</h2>
                  <p className="muted">{selectedLearner.className} · {selectedLearner.groupName} · Last active {selectedLearner.lastActive}</p>
                </div>
                <div className="reader-actions">
                  <OriginBadge origin="local-preview" label="Demo learner fixture" />
                  <button
                    type="button"
                    className="primary"
                    onClick={() => {
                      setEdAudience("SELECTED_LEARNERS");
                      setEdTargetLearners([selectedLearner.id]);
                      setEditorStep(1);
                      setActiveTab("assignment-editor");
                    }}
                  >
                    Assign work (Preview)
                  </button>
                </div>
              </div>

              <div className="kpi-row">
                <div className="kpi-card">
                  <span className="kpi-label">Overall Progress</span>
                  <span className="kpi-value">{selectedLearner.overallProgress}%</span>
                  <span className="small muted">Biology 101 scope</span>
                </div>
                <div className="kpi-card">
                  <span className="kpi-label">Assignments</span>
                  <span className="kpi-value">{selectedLearner.assignmentsCompleted} / {selectedLearner.assignmentsTotal}</span>
                  <span className="small muted">Completed in class</span>
                </div>
                <div className="kpi-card">
                  <span className="kpi-label">Quizzes</span>
                  <span className="kpi-value">{selectedLearner.quizzesCompleted} / {selectedLearner.quizzesTotal}</span>
                  <span className="small muted">Average score {selectedLearner.averageScore}%</span>
                </div>
              </div>

              <div className="workspace-grid">
                <div>
                  <h3>Progress by Topic (Biology 101 Scope)</h3>
                  <div className="bar-chart">
                    {selectedLearner.topicScores.map(ts => (
                      <div className="bar-row" key={ts.topic}>
                        <span>{ts.topic}</span>
                        <div className="progress-track" aria-hidden="true">
                          <div className="progress-fill" style={{ width: `${ts.score}%` }} />
                        </div>
                        <strong>{ts.score}%</strong>
                      </div>
                    ))}
                  </div>

                  <h3>Strengths &amp; Areas for Improvement</h3>
                  <div className="card-grid">
                    <div className="panel-subtle">
                      <strong>Strengths</strong>
                      <ul>
                        {selectedLearner.strengths.map(s => <li key={s}>{s}</li>)}
                      </ul>
                    </div>
                    <div className="panel-subtle">
                      <strong>Areas for Improvement</strong>
                      <ul>
                        {selectedLearner.areasForImprovement.map(a => <li key={a}>{a}</li>)}
                      </ul>
                    </div>
                  </div>
                </div>

                <aside>
                  <h3>Learning Goals</h3>
                  {selectedLearner.goals.map(g => (
                    <div className="panel-subtle" key={g.title} style={{ marginBottom: "0.65rem" }}>
                      <div className="page-header" style={{ marginBottom: "0.25rem" }}>
                        <strong>{g.title}</strong>
                        <span className="badge status-neutral">{g.status}</span>
                      </div>
                      <div className="progress-track" aria-hidden="true">
                        <div className="progress-fill secure" style={{ width: `${g.progress}%` }} />
                      </div>
                    </div>
                  ))}
                  <h3>Recent Activity</h3>
                  <ul>
                    {selectedLearner.recentActivity.map(act => (
                      <li key={act.text}>{act.text} <span className="muted small">({act.when})</span></li>
                    ))}
                  </ul>
                </aside>
              </div>
            </section>
          ) : (
            <section className="panel" aria-label="Scoped learner roster">
              <div className="page-header">
                <div>
                  <span className="eyebrow">S24 · Relationship-Scoped Learner Roster (R09)</span>
                  <h2>Learners in Biology 101 — Practice Class</h2>
                  <p className="muted">Educators only see learners within their authorised class or coaching relationship scope — never a global list of platform users.</p>
                </div>
                <OriginBadge origin="local-preview" label="Demo roster only" />
              </div>

              <div className="search-form">
                <label>
                  Search learners
                  <input
                    type="search"
                    value={rosterSearch}
                    onChange={e => setRosterSearch(e.target.value)}
                    placeholder="Search Sam Demo, Jordan Demo, DEMO-S4…"
                  />
                </label>
                <label>
                  Status filter
                  <select value={rosterStatus} onChange={e => setRosterStatus(e.target.value)}>
                    <option value="ALL">All statuses</option>
                    <option value="On track">On track</option>
                    <option value="Needs support">Needs support</option>
                  </select>
                </label>
              </div>

              <div className="table-scroll">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Learner</th>
                      <th>Class Group</th>
                      <th>Overall Progress</th>
                      <th>Assignments</th>
                      <th>Average Score</th>
                      <th>Status</th>
                      <th>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredRoster.map(l => (
                      <tr key={l.id}>
                        <td><strong>{l.name}</strong> <span className="muted small">({l.studentCode})</span></td>
                        <td>{l.groupName}</td>
                        <td>{l.overallProgress}%</td>
                        <td>{l.assignmentsCompleted} / {l.assignmentsTotal}</td>
                        <td>{l.averageScore}%</td>
                        <td>
                          <span className={`badge ${l.status === "On track" ? "status-completed" : "status-developing"}`}>
                            {l.status}
                          </span>
                        </td>
                        <td>
                          <button type="button" className="secondary small-btn" onClick={() => setSelectedLearnerId(l.id)}>
                            View learner detail
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>
          )}
        </div>
      )}

      {/* S25: Consolidated Educator Content & Resources (R03 + R15) */}
      {activeTab === "resources" && (
        <section className="panel" aria-label="Educator content and resources">
          <div className="page-header">
            <div>
              <span className="eyebrow">S25 · Consolidated Educator Content &amp; Resource Library (R03 + R15)</span>
              <h2>Content &amp; Resources</h2>
              <p className="muted">Browse curated teaching resources, create draft reading guides, and preview publication lifecycle.</p>
            </div>
            <div className="reader-actions">
              <button
                type="button"
                className={resViewMode === "GRID" ? "chip active" : "chip"}
                onClick={() => setResViewMode("GRID")}
              >
                Grid view
              </button>
              <button
                type="button"
                className={resViewMode === "LIST" ? "chip active" : "chip"}
                onClick={() => setResViewMode("LIST")}
              >
                List view
              </button>
              <button type="button" className="primary" onClick={() => setShowResForm(v => !v)}>
                {showResForm ? "Close authoring form" : "+ Create / Upload Resource Draft"}
              </button>
            </div>
          </div>

          {showResForm && (
            <form className="panel-accent form" onSubmit={createResourceDraft} aria-label="Create preview resource draft">
              <h3>Create or attach a preview resource draft</h3>
              <p className="muted small">
                Binary file uploads are not sent to the server in this preview; attached filenames are labeled <strong>Attached for preview only; not uploaded</strong>.
              </p>
              <label>Resource title<input name="title" required maxLength={160} placeholder="For example, Cell Transport & Osmosis Notes" /></label>
              <div className="card-grid">
                <label>
                  Subject
                  <select name="subjectName" defaultValue="Biology">
                    <option value="Biology">Biology</option>
                    <option value="Chemistry">Chemistry</option>
                    <option value="Mathematics">Mathematics</option>
                  </select>
                </label>
                <label>
                  Resource type
                  <select name="resourceType" defaultValue="ARTICLE">
                    <option value="BOOK">Book / Chapter</option>
                    <option value="ARTICLE">Article / Notes</option>
                    <option value="WORKSHEET">Worksheet Guide</option>
                  </select>
                </label>
                <label>
                  Add local file for preview (optional)
                  <input
                    type="file"
                    onChange={e => {
                      const f = e.target.files?.[0];
                      setLocalResFile(f ? f.name : "");
                      if (f) setStatusMessage(`Attached "${f.name}" for preview only; not uploaded.`);
                    }}
                  />
                </label>
              </div>
              {localResFile && (
                <p className="small">
                  <span className="badge status-preview">Attached for preview only; not uploaded</span> {localResFile}
                </p>
              )}
              <label>Summary description<input name="description" required maxLength={300} placeholder="Brief summary for the resource card…" /></label>
              <label>Reading passage content<textarea name="passage" required maxLength={4000} placeholder="Enter the educational reading passage…" /></label>
              <div className="reader-actions">
                <button type="submit">Save Preview Draft</button>
                <button type="button" className="secondary" onClick={() => setShowResForm(false)}>Cancel</button>
              </div>
            </form>
          )}

          <div className="search-form">
            <label>
              Search resources
              <input
                type="search"
                value={resSearch}
                onChange={e => setResSearch(e.target.value)}
                placeholder="Search title, subject, author…"
              />
            </label>
            <label>
              Resource type
              <select value={resType} onChange={e => setResType(e.target.value)}>
                <option value="ALL">All types</option>
                <option value="BOOK">Books</option>
                <option value="ARTICLE">Articles</option>
                <option value="WORKSHEET">Worksheets</option>
              </select>
            </label>
          </div>

          <div className={resViewMode === "GRID" ? "card-grid" : ""}>
            {preview.resources
              .filter(r => (resType === "ALL" ? true : r.resourceType === resType))
              .filter(r => (!resSearch.trim() ? true : `${r.title} ${r.description} ${r.subjectName}`.toLowerCase().includes(resSearch.trim().toLowerCase())))
              .map(res => (
                <article className="panel goal-card" key={res.id}>
                  <div className="page-header">
                    <span className="badge status-neutral">{res.resourceType} · {res.subjectName}</span>
                    <OriginBadge
                      origin="local-preview"
                      label={res.status === "PUBLISHED" ? "Published (Preview)" : "Draft (Preview)"}
                    />
                  </div>
                  <h3>{res.title}</h3>
                  <p className="muted">{res.description}</p>
                  {res.localFileName && (
                    <p className="small muted">Local attachment: {res.localFileName} (Preview only — not uploaded)</p>
                  )}
                  <div className="reader-actions">
                    <Link className="secondary small-btn" href={`/reader/${res.id}`}>Open in Reader</Link>
                    {res.status === "DRAFT" && (
                      <button
                        type="button"
                        className="primary small-btn"
                        onClick={() => publishPreviewResource(res.id)}
                      >
                        Preview Publication
                      </button>
                    )}
                  </div>
                </article>
              ))}
          </div>
        </section>
      )}

      {/* S26: Educator Assignments List & Detail (R06) */}
      {activeTab === "assignments" && (
        <div className="workspace-grid" aria-label="Educator assignments list and detail">
          <section className="panel">
            <div className="page-header">
              <div>
                <span className="eyebrow">S26 · Educator Assignments (R06)</span>
                <h2>Assignments ({preview.assignments.length})</h2>
              </div>
              <button
                type="button"
                className="primary small-btn"
                onClick={() => {
                  setEditingAssignmentId(null);
                  setEditorStep(1);
                  setActiveTab("assignment-editor");
                }}
              >
                + Create Assignment
              </button>
            </div>

            <div className="chip-row">
              {["ALL", "Active", "Draft", "Scheduled", "Archived"].map(st => (
                <button
                  key={st}
                  type="button"
                  className={assignStatusFilter === st ? "chip active" : "chip"}
                  onClick={() => setAssignStatusFilter(st)}
                >
                  {st === "ALL" ? "All Assignments" : st}
                </button>
              ))}
            </div>

            <div className="search-form">
              <label>
                Search assignments
                <input
                  type="search"
                  value={assignSearch}
                  onChange={e => setAssignSearch(e.target.value)}
                  placeholder="Search worksheet, organelles…"
                />
              </label>
            </div>

            {preview.assignments
              .filter(a => (assignStatusFilter === "ALL" ? true : a.status === assignStatusFilter))
              .filter(a => (!assignSearch.trim() ? true : `${a.title} ${a.topicName}`.toLowerCase().includes(assignSearch.trim().toLowerCase())))
              .map(a => (
                <article
                  key={a.id}
                  className="panel goal-card"
                  style={{ borderColor: selectedAssignmentId === a.id ? "var(--accent)" : undefined }}
                >
                  <div className="page-header">
                    <div>
                      <span className="eyebrow">{a.className} · {a.type}</span>
                      <h3>{a.title}</h3>
                    </div>
                    <OriginBadge origin="local-preview" label={`${a.status} (Preview)`} />
                  </div>
                  <p className="muted small">Due {a.dueDate} at {a.dueTime} · Submissions: {a.submittedCount} / {a.totalLearners}</p>
                  <div className="progress-track" aria-hidden="true">
                    <div
                      className="progress-fill"
                      style={{ width: `${a.totalLearners > 0 ? Math.round((a.submittedCount / a.totalLearners) * 100) : 0}%` }}
                    />
                  </div>
                  <div className="reader-actions">
                    <button type="button" className="secondary small-btn" onClick={() => setSelectedAssignmentId(a.id)}>
                      Inspect details
                    </button>
                    <button type="button" className="secondary small-btn" onClick={() => openAssignmentInEditor(a)}>
                      Edit in S27 Editor
                    </button>
                    <button
                      type="button"
                      className="quiet small-btn"
                      onClick={() => {
                        const copyId = `preview-assignment-copy-${Date.now()}`;
                        update(prev => ({
                          ...prev,
                          assignments: [
                            { ...a, id: copyId, title: `${a.title} (Draft Copy)`, status: "Draft", submittedCount: 0 },
                            ...prev.assignments,
                          ],
                        }));
                        setStatusMessage(`Duplicated "${a.title}" as a preview draft.`);
                      }}
                    >
                      Duplicate as draft
                    </button>
                    {a.status !== "Archived" && (
                      <button type="button" className="quiet danger small-btn" onClick={() => setConfirmArchiveId(a.id)}>
                        Archive
                      </button>
                    )}
                  </div>
                  {confirmArchiveId === a.id && (
                    <div className="panel-subtle" role="dialog" aria-label="Confirm archiving assignment">
                      <p>Archive <strong>{a.title}</strong> in this preview store?</p>
                      <div className="reader-actions">
                        <button
                          type="button"
                          className="danger secondary small-btn"
                          onClick={() => {
                            update(prev => ({
                              ...prev,
                              assignments: prev.assignments.map(item => (item.id === a.id ? { ...item, status: "Archived" } : item)),
                            }));
                            setConfirmArchiveId(null);
                            setStatusMessage(`Archived "${a.title}" in preview store.`);
                          }}
                        >
                          Confirm archive
                        </button>
                        <button type="button" className="secondary small-btn" onClick={() => setConfirmArchiveId(null)}>
                          Cancel
                        </button>
                      </div>
                    </div>
                  )}
                </article>
              ))}
          </section>

          {(() => {
            const detail = preview.assignments.find(a => a.id === selectedAssignmentId) ?? preview.assignments[0];
            if (!detail) return null;
            return (
              <aside className="panel" aria-label="Selected assignment detail">
                <div className="page-header">
                  <div>
                    <span className="eyebrow">Assignment Detail</span>
                    <h2>{detail.title}</h2>
                  </div>
                  <OriginBadge origin="local-preview" label={`${detail.status} · Preview`} />
                </div>
                <p>{detail.description}</p>
                <div className="panel-subtle">
                  <p style={{ margin: "0.2rem 0" }}><strong>Class:</strong> {detail.className}</p>
                  <p style={{ margin: "0.2rem 0" }}><strong>Topic:</strong> {detail.topicName}</p>
                  <p style={{ margin: "0.2rem 0" }}><strong>Start Date:</strong> {detail.startDate}</p>
                  <p style={{ margin: "0.2rem 0" }}><strong>Due Date:</strong> {detail.dueDate} at {detail.dueTime}</p>
                  <p style={{ margin: "0.2rem 0" }}><strong>Max Points:</strong> {detail.maxPoints}</p>
                </div>
                <h3>Instructions</h3>
                <p className="muted" style={{ whiteSpace: "pre-wrap" }}>{detail.instructions}</p>
                <div className="reader-actions">
                  <button type="button" className="primary" onClick={() => openAssignmentInEditor(detail)}>
                    Edit Assignment
                  </button>
                  <button type="button" className="secondary" onClick={() => setActiveTab("submissions")}>
                    View Submissions ({detail.submittedCount})
                  </button>
                </div>
              </aside>
            );
          })()}
        </div>
      )}

      {/* S27: Unified 4-Step Assignment Editor (R11 + R23 Consolidated) */}
      {activeTab === "assignment-editor" && (
        <div className="workspace-grid" aria-label="Unified assignment editor">
          <section className="panel">
            <div className="page-header">
              <div>
                <span className="eyebrow">S27 · Unified 4-Step Assignment Editor (R11 + R23 Consolidated)</span>
                <h2>{editingAssignmentId ? "Edit Assignment" : "Create Assignment"}</h2>
              </div>
              <OriginBadge origin="local-preview" label="Assignment preview — not sent to learners" />
            </div>

            <div className="wizard-steps" role="tablist" aria-label="Assignment editor steps">
              {[
                { step: 1 as const, label: "1. Basic Details" },
                { step: 2 as const, label: "2. Content & Resources" },
                { step: 3 as const, label: "3. Audience & Schedule" },
                { step: 4 as const, label: "4. Review & Save" },
              ].map(s => (
                <button
                  key={s.step}
                  type="button"
                  role="tab"
                  aria-selected={editorStep === s.step}
                  className={`wizard-step ${editorStep === s.step ? "active" : editorStep > s.step ? "done" : ""}`}
                  onClick={() => validateAndMoveStep(s.step)}
                >
                  {s.label}
                </button>
              ))}
            </div>

            {editorStep === 1 && (
              <div className="form" aria-label="Step 1 Basic details">
                <label>
                  Assignment title *
                  <input value={edTitle} onChange={e => setEdTitle(e.target.value)} required maxLength={160} />
                </label>
                <div className="card-grid">
                  <label>
                    Assignment type
                    <select value={edType} onChange={e => setEdType(e.target.value as PreviewAssignment["type"])}>
                      <option value="Worksheet / Activity">Worksheet / Activity</option>
                      <option value="Quiz">Quiz</option>
                      <option value="Project">Project</option>
                      <option value="Discussion">Discussion</option>
                    </select>
                  </label>
                  <label>
                    Subject
                    <select value={edSubject} onChange={e => setEdSubject(e.target.value)}>
                      <option value="Biology">Biology</option>
                      <option value="Chemistry">Chemistry</option>
                      <option value="Mathematics">Mathematics</option>
                    </select>
                  </label>
                  <label>
                    Topic
                    <input value={edTopic} onChange={e => setEdTopic(e.target.value)} maxLength={120} />
                  </label>
                </div>
                <label>
                  Description *
                  <textarea value={edDescription} onChange={e => setEdDescription(e.target.value)} required maxLength={1000} />
                </label>
                <label>
                  Instructions for learners
                  <textarea value={edInstructions} onChange={e => setEdInstructions(e.target.value)} maxLength={2000} />
                </label>
                <div className="reader-actions">
                  <button type="button" className="primary" onClick={() => validateAndMoveStep(2)}>
                    Next: Content &amp; Resources →
                  </button>
                </div>
              </div>
            )}

            {editorStep === 2 && (
              <div className="form" aria-label="Step 2 Content and resources">
                <h3>Select linked reading resources</h3>
                {preview.resources.map(res => {
                  const checked = edResourceIds.includes(res.id);
                  return (
                    <label
                      key={res.id}
                      className="panel-subtle"
                      style={{ flexDirection: "row", alignItems: "center", gap: "0.65rem" }}
                    >
                      <input
                        type="checkbox"
                        style={{ width: "auto" }}
                        checked={checked}
                        onChange={e =>
                          setEdResourceIds(prev =>
                            e.target.checked ? [...prev, res.id] : prev.filter(id => id !== res.id)
                          )
                        }
                      />
                      <span><strong>{res.title}</strong> ({res.resourceType})</span>
                    </label>
                  );
                })}

                <h3>Local preview attachments (not uploaded to server)</h3>
                {edAttachments.map(att => (
                  <div className="saved-item" key={att.name}>
                    <span>
                      {att.name} <span className="badge status-preview">Attached for preview only; not uploaded</span>
                    </span>
                    <button
                      type="button"
                      className="quiet danger"
                      onClick={() => setEdAttachments(prev => prev.filter(i => i.name !== att.name))}
                    >
                      Remove
                    </button>
                  </div>
                ))}
                <div className="search-form">
                  <label>
                    Attachment filename (Preview)
                    <input
                      value={edNewAttachmentName}
                      onChange={e => setEdNewAttachmentName(e.target.value)}
                      placeholder="For example, Cell_Diagram_Worksheet.pdf"
                    />
                  </label>
                  <button
                    type="button"
                    className="secondary"
                    onClick={() => {
                      if (!edNewAttachmentName.trim()) return;
                      setEdAttachments(prev => [
                        ...prev,
                        { name: edNewAttachmentName.trim(), sizeLabel: "150 KB", localOnly: true },
                      ]);
                      setEdNewAttachmentName("");
                      setStatusMessage("Attached for preview only; not uploaded.");
                    }}
                  >
                    Add Local File for Preview
                  </button>
                </div>

                <div className="reader-actions">
                  <button type="button" className="secondary" onClick={() => setEditorStep(1)}>← Back: Basic Details</button>
                  <button type="button" className="primary" onClick={() => validateAndMoveStep(3)}>Next: Audience &amp; Schedule →</button>
                </div>
              </div>
            )}

            {editorStep === 3 && (
              <div className="form" aria-label="Step 3 Audience and schedule">
                <div className="card-grid">
                  <label>
                    Start Date *
                    <input type="date" value={edStartDate} onChange={e => setEdStartDate(e.target.value)} required />
                  </label>
                  <label>
                    Due Date *
                    <input type="date" value={edDueDate} onChange={e => setEdDueDate(e.target.value)} required />
                  </label>
                  <label>
                    Due Time
                    <input type="time" value={edDueTime} onChange={e => setEdDueTime(e.target.value)} />
                  </label>
                  <label>
                    Max Points
                    <input
                      type="number"
                      min={1}
                      max={100}
                      value={edMaxPoints}
                      onChange={e => setEdMaxPoints(Number(e.target.value))}
                    />
                  </label>
                </div>

                <h3>Assign To (Preview Scope)</h3>
                <label className="panel-subtle" style={{ flexDirection: "row", alignItems: "center", gap: "0.65rem" }}>
                  <input
                    type="radio"
                    name="audience"
                    style={{ width: "auto" }}
                    checked={edAudience === "ALL_CLASS"}
                    onChange={() => setEdAudience("ALL_CLASS")}
                  />
                  <span>All demo learners in Biology 101 — Practice Class ({preview.demoLearners.length} learners)</span>
                </label>
                <label className="panel-subtle" style={{ flexDirection: "row", alignItems: "center", gap: "0.65rem" }}>
                  <input
                    type="radio"
                    name="audience"
                    style={{ width: "auto" }}
                    checked={edAudience === "SELECTED_LEARNERS"}
                    onChange={() => setEdAudience("SELECTED_LEARNERS")}
                  />
                  <span>Select specific demo learners</span>
                </label>

                {edAudience === "SELECTED_LEARNERS" && (
                  <div className="panel-subtle">
                    {preview.demoLearners.map(l => (
                      <label key={l.id} style={{ flexDirection: "row", alignItems: "center", gap: "0.5rem" }}>
                        <input
                          type="checkbox"
                          style={{ width: "auto" }}
                          checked={edTargetLearners.includes(l.id)}
                          onChange={e =>
                            setEdTargetLearners(prev =>
                              e.target.checked ? [...prev, l.id] : prev.filter(id => id !== l.id)
                            )
                          }
                        />
                        <span>{l.name} ({l.studentCode})</span>
                      </label>
                    ))}
                  </div>
                )}

                <label className="panel-subtle" style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
                  <span>Allow late submissions</span>
                  <input type="checkbox" style={{ width: "auto" }} checked={edAllowLate} onChange={e => setEdAllowLate(e.target.checked)} />
                </label>
                <label className="panel-subtle" style={{ flexDirection: "row", alignItems: "center", justifyContent: "space-between" }}>
                  <span>Show grades &amp; feedback when released</span>
                  <input type="checkbox" style={{ width: "auto" }} checked={edShowGrades} onChange={e => setEdShowGrades(e.target.checked)} />
                </label>

                <div className="reader-actions">
                  <button type="button" className="secondary" onClick={() => setEditorStep(2)}>← Back: Content &amp; Resources</button>
                  <button type="button" className="primary" onClick={() => validateAndMoveStep(4)}>Next: Review &amp; Save →</button>
                </div>
              </div>
            )}

            {editorStep === 4 && (
              <div aria-label="Step 4 Review and save">
                <h3>Review Assignment Configuration</h3>
                <div className="panel-subtle">
                  <p><strong>Title:</strong> {edTitle}</p>
                  <p><strong>Type:</strong> {edType} · <strong>Subject:</strong> {edSubject} ({edTopic})</p>
                  <p><strong>Schedule:</strong> Starts {edStartDate} · Due {edDueDate} at {edDueTime}</p>
                  <p><strong>Resources:</strong> {edResourceIds.length} linked · <strong>Attachments:</strong> {edAttachments.length} local preview files</p>
                  <p><strong>Audience:</strong> {edAudience === "ALL_CLASS" ? "All demo learners in Biology 101 Practice Class" : `${edTargetLearners.length} selected demo learner(s)`}</p>
                </div>
                <div className="reader-actions" style={{ marginTop: "1rem" }}>
                  <button type="button" className="secondary" onClick={() => setEditorStep(3)}>← Back: Audience &amp; Schedule</button>
                  <button type="button" className="secondary" onClick={() => saveAssignmentFromEditor("Draft")}>
                    Save Preview Draft
                  </button>
                  <button type="button" className="primary" onClick={() => saveAssignmentFromEditor("Active")}>
                    Assign in Preview
                  </button>
                </div>
              </div>
            )}
          </section>

          <aside className="panel" aria-label="Preview for learners">
            <span className="eyebrow">Live Learner Card Preview</span>
            <h2>Preview for Learners</h2>
            <div className="panel-subtle">
              <span className="badge status-preview">{edType} · {edMaxPoints} pts</span>
              <h3 style={{ marginTop: "0.5rem" }}>{edTitle || "Untitled assignment"}</h3>
              <p className="muted small">{edDescription || "Description will appear here."}</p>
              <p className="small"><strong>Due:</strong> {edDueDate} at {edDueTime}</p>
              <p className="small"><strong>Linked resources:</strong> {edResourceIds.length}</p>
            </div>
            <p className="muted small" style={{ marginTop: "0.75rem" }}>
              Saving or assigning this item updates the isolated browser preview store only; no real learner receives an assignment notification.
            </p>
          </aside>
        </div>
      )}

      {/* S28: Educator Assessments & Question Bank (R02) */}
      {activeTab === "assessments" && (
        <div className="workspace-grid" aria-label="Educator assessments and question bank">
          <section className="panel">
            <div className="page-header">
              <div>
                <span className="eyebrow">S28 · Educator Assessments &amp; One-Way Publication (R02)</span>
                <h2>Assessments ({preview.assessments.length})</h2>
                <p className="muted">Published assessments are immutable per CHG-020/021 policy.</p>
              </div>
              <OriginBadge origin="local-preview" label="Preview authoring" />
            </div>

            {preview.assessments.map(assm => (
              <article className="panel goal-card" key={assm.id}>
                <div className="page-header">
                  <div>
                    <span className="eyebrow">{assm.subjectName} · {assm.assessmentType}</span>
                    <h3>{assm.title}</h3>
                  </div>
                  <span className={`badge ${assm.status === "PUBLISHED" ? "status-completed" : "status-active"}`}>
                    {assm.status} (Preview)
                  </span>
                </div>
                <p className="muted small">{assm.questions.length} questions · {assm.status === "PUBLISHED" ? "Immutable (published)" : "Editable draft"}</p>
                <div className="reader-actions">
                  {assm.status === "DRAFT" ? (
                    <button type="button" className="primary small-btn" onClick={() => publishPreviewAssessment(assm.id)}>
                      Publish in Preview
                    </button>
                  ) : (
                    <Link className="secondary small-btn" href={`/assessments/${assm.id}`}>
                      Open in Learner Preview Runner →
                    </Link>
                  )}
                </div>
              </article>
            ))}

            <form className="panel-subtle form" onSubmit={createDraftAssessment}>
              <h3>Assemble new draft assessment from bank</h3>
              <label>
                Draft assessment title
                <input
                  value={newAssessmentTitle}
                  onChange={e => setNewAssessmentTitle(e.target.value)}
                  placeholder="For example, Chapter 2 Membrane Transport Check"
                />
              </label>
              <button type="submit">Create Preview Draft Assessment</button>
            </form>
          </section>

          <aside className="panel" aria-label="Preview question bank">
            <span className="eyebrow">Question Bank</span>
            <h2>Owned Questions ({preview.questionBank.length})</h2>
            {preview.questionBank.map(item => (
              <div className="panel-subtle" key={item.id} style={{ marginBottom: "0.65rem" }}>
                <span className="small muted">{item.subjectName} · {item.topicName}</span>
                <p style={{ margin: "0.25rem 0" }}><strong>Q:</strong> {item.prompt}</p>
                <p className="small muted" style={{ margin: 0 }}>Expected: {item.expectedAnswer}</p>
              </div>
            ))}
            <form className="form" onSubmit={addQuestionBankItem} style={{ marginTop: "0.85rem" }}>
              <h3>Add question to preview bank</h3>
              <label>
                Question prompt
                <input value={qbPrompt} onChange={e => setQbPrompt(e.target.value)} placeholder="Enter question prompt…" />
              </label>
              <label>
                Expected answer
                <input value={qbAnswer} onChange={e => setQbAnswer(e.target.value)} placeholder="Enter expected answer…" />
              </label>
              <button type="submit">Add to preview bank</button>
            </form>
          </aside>
        </div>
      )}

      {/* S29: Educator Reports (R08) */}
      {activeTab === "reports" && (
        <section className="panel" aria-label="Educator reports and analytics">
          <div className="page-header">
            <div>
              <span className="eyebrow">S29 · Grounded Class Analytics &amp; Reports (R08)</span>
              <h2>Reports — Biology 101 Practice Class</h2>
              <p className="muted">Metrics and charts below are computed directly from the demo class roster and submissions dataset ({reportPeriod}).</p>
            </div>
            <div className="reader-actions">
              <label style={{ flexDirection: "row", alignItems: "center", gap: "0.4rem" }}>
                <span className="small muted">Period:</span>
                <select value={reportPeriod} onChange={e => setReportPeriod(e.target.value)}>
                  <option value="Last 30 days">Last 30 days</option>
                  <option value="Current term">Current term</option>
                </select>
              </label>
              <button type="button" className="secondary" onClick={exportPreviewCsv}>
                Export Preview CSV
              </button>
            </div>
          </div>

          <div className="kpi-row">
            <div className="kpi-card">
              <span className="kpi-label">Scoped Learners</span>
              <span className="kpi-value">{totalDemoLearners}</span>
              <span className="small muted">Biology 101 Practice Class</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Class Average Score</span>
              <span className="kpi-value">{avgClassScore}%</span>
              <span className="small muted">Matches learner table average</span>
            </div>
            <div className="kpi-card">
              <span className="kpi-label">Submissions Recorded</span>
              <span className="kpi-value">{preview.submissions.length}</span>
              <span className="small muted">{preview.submissions.filter(s => s.status === "Reviewed").length} reviewed</span>
            </div>
          </div>

          <div className="workspace-grid">
            <div className="panel-subtle">
              <h3>Performance by Topic (Class Mean)</h3>
              <div className="bar-chart" role="img" aria-label="Bar chart of class mean score by Biology topic">
                {["Cell Structure", "Organelles", "Membrane Transport", "Plant vs Animal Cells"].map(topic => {
                  const scores = preview.demoLearners.map(
                    l => l.topicScores.find(t => t.topic === topic)?.score ?? 0
                  );
                  const mean = scores.length > 0 ? Math.round(scores.reduce((a, b) => a + b, 0) / scores.length) : 0;
                  return (
                    <div className="bar-row" key={topic}>
                      <span>{topic}</span>
                      <div className="progress-track" aria-hidden="true">
                        <div className="progress-fill" style={{ width: `${mean}%` }} />
                      </div>
                      <strong>{mean}%</strong>
                    </div>
                  );
                })}
              </div>
            </div>

            <div className="panel-subtle">
              <h3>Learner Performance Summary Table</h3>
              <div className="table-scroll">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Learner</th>
                      <th>Progress</th>
                      <th>Average Score</th>
                      <th>Status</th>
                      <th>Detail</th>
                    </tr>
                  </thead>
                  <tbody>
                    {preview.demoLearners.map(l => (
                      <tr key={l.id}>
                        <td><strong>{l.name}</strong></td>
                        <td>{l.overallProgress}%</td>
                        <td>{l.averageScore}%</td>
                        <td>{l.status}</td>
                        <td>
                          <button
                            type="button"
                            className="quiet"
                            onClick={() => {
                              setSelectedLearnerId(l.id);
                              setActiveTab("learners");
                            }}
                          >
                            Inspect →
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </section>
      )}

      {/* S30: Submission Review Workspace (F13) */}
      {activeTab === "submissions" && (
        <div className="workspace-grid" aria-label="Educator submission review workspace">
          <section className="panel">
            <div className="page-header">
              <div>
                <span className="eyebrow">S30 · Submission Review Workspace (F13)</span>
                <h2>Learner Submissions ({preview.submissions.length})</h2>
              </div>
              <OriginBadge origin="local-preview" label="Isolated preview store" />
            </div>

            <div className="chip-row">
              {(["ALL", "Submitted", "Reviewed"] as const).map(st => (
                <button
                  key={st}
                  type="button"
                  className={subFilter === st ? "chip active" : "chip"}
                  onClick={() => setSubFilter(st)}
                >
                  {st === "ALL" ? "All Submissions" : st}
                </button>
              ))}
            </div>

            {preview.submissions
              .filter(s => (subFilter === "ALL" ? true : s.status === subFilter))
              .map(sub => (
                <article
                  key={sub.id}
                  className="panel goal-card"
                  style={{ borderColor: activeSubId === sub.id ? "var(--accent)" : undefined }}
                >
                  <div className="page-header">
                    <div>
                      <span className="eyebrow">{sub.assignmentTitle} · {sub.submittedAt}</span>
                      <h3>{sub.learnerName}</h3>
                    </div>
                    <span className={`badge ${sub.status === "Reviewed" ? "status-completed" : "status-active"}`}>
                      {sub.status} {sub.score !== null ? `· ${sub.score}/${sub.maxPoints}` : ""}
                    </span>
                  </div>
                  <p className="muted small">{sub.responseText}</p>
                  <button
                    type="button"
                    className="secondary small-btn"
                    onClick={() => {
                      setActiveSubId(sub.id);
                      setReviewScore(String(sub.score ?? 18));
                      setReviewFeedback(sub.feedback || "Clear understanding of membrane transport.");
                    }}
                  >
                    Open for review
                  </button>
                </article>
              ))}
          </section>

          {(() => {
            const activeSub = preview.submissions.find(s => s.id === activeSubId) ?? preview.submissions[0];
            if (!activeSub) return null;
            return (
              <aside className="panel" aria-label="Review selected submission">
                <span className="eyebrow">Review &amp; Feedback (Preview)</span>
                <h2>{activeSub.learnerName} — {activeSub.assignmentTitle}</h2>
                <div className="panel-subtle">
                  <strong>Learner response:</strong>
                  <p>{activeSub.responseText}</p>
                  <p className="small muted">Attachment: {activeSub.attachmentName}</p>
                </div>
                <form className="form" style={{ marginTop: "1rem" }} onSubmit={saveSubmissionReview}>
                  <label>
                    Score (out of {activeSub.maxPoints})
                    <input
                      type="number"
                      min={0}
                      max={activeSub.maxPoints}
                      value={reviewScore}
                      onChange={e => setReviewScore(e.target.value)}
                      required
                    />
                  </label>
                  <label>
                    Educator feedback
                    <textarea
                      value={reviewFeedback}
                      onChange={e => setReviewFeedback(e.target.value)}
                      required
                      maxLength={1000}
                    />
                  </label>
                  <button type="submit">Save Preview Review</button>
                </form>
              </aside>
            );
          })()}
        </div>
      )}

      {/* S31: Tutor / Coach Contextual Workspace */}
      {activeTab === "tutor" && (
        <section className="panel" aria-label="Tutor contextual workspace">
          <div className="page-header">
            <div>
              <span className="eyebrow">S31 · Tutor / Coach Contextual Workspace</span>
              <h2>1-to-1 Subject Tutoring Overview</h2>
              <p className="muted">Tutor access is strictly consent-based and scoped to the agreed subject. Manage real coaching relationships on the Tutors page, or explore the isolated demo below.</p>
            </div>
            <div className="reader-actions">
              <OriginBadge origin="local-preview" label="Preview tutor workspace" />
              <Link className="primary" href="/coaching">Open Live Tutors &amp; Consent Requests →</Link>
            </div>
          </div>

          <div className="workspace-grid">
            <div className="panel-subtle">
              <h3>Demo Coached Learners (Fictional Fixtures)</h3>
              {preview.demoLearners.map(l => (
                <div className="saved-item" key={l.id}>
                  <div>
                    <strong>{l.name}</strong> <span className="muted small">· Subject: Biology</span>
                    <p className="muted small">Current focus: Cell Structure &amp; Membrane Osmosis · Progress: {l.overallProgress}%</p>
                  </div>
                  <button
                    type="button"
                    className="secondary small-btn"
                    onClick={() => {
                      setSelectedLearnerId(l.id);
                      setActiveTab("learners");
                    }}
                  >
                    View scoped progress
                  </button>
                </div>
              ))}
            </div>
            <div className="panel-subtle">
              <h3>Upcoming 1-to-1 Demo Coaching Sessions</h3>
              <div className="saved-item">
                <div>
                  <strong>Jordan Demo — Membrane Osmosis Walkthrough</strong>
                  <p className="muted small">{relativeIsoDate(2)} · 15:00 – 15:45</p>
                </div>
                <span className="badge status-active">Scheduled (Preview)</span>
              </div>
              <div className="saved-item">
                <div>
                  <strong>Sam Demo — Cell Biology Quiz Review</strong>
                  <p className="muted small">{relativeIsoDate(4)} · 16:00 – 16:45</p>
                </div>
                <span className="badge status-neutral">Scheduled (Preview)</span>
              </div>
            </div>
          </div>
        </section>
      )}
    </div>
  );
}
