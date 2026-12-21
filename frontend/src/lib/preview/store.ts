"use client";
import { useEffect, useState } from "react";

export type DataOrigin = "server" | "local-preview";

export type PreviewSubject = {
  id: string;
  name: string;
  code: string;
  description: string;
  courseCount: number;
  origin: "local-preview";
};

export type PreviewChapter = {
  index: number;
  title: string;
  durationMinutes: number;
  summary: string;
  passage: string;
};

export type PreviewCourse = {
  id: string;
  subjectId: string;
  subjectName: string;
  title: string;
  subtitle: string;
  level: "Foundations" | "Intermediate" | "Advanced";
  durationMinutes: number;
  author: string;
  resourceId: string;
  practiceSetId: string;
  deckId: string;
  assessmentId: string;
  description: string;
  outcomes: string[];
  chapters: PreviewChapter[];
  origin: "local-preview";
};

export type PreviewResource = {
  id: string;
  courseId: string;
  subjectId: string;
  subjectName: string;
  title: string;
  description: string;
  resourceType: "BOOK" | "ARTICLE" | "WORKSHEET";
  author: string;
  level: string;
  pages: number;
  status: "PUBLISHED" | "DRAFT";
  paragraphs: string[];
  chapterTitles: string[];
  localFileName?: string;
  origin: "local-preview";
};

export type PreviewNote = {
  id: string;
  resourceId: string;
  paragraphIndex: number;
  chapterTitle: string;
  title: string;
  content: string;
  tags: string[];
  updatedAt: string;
  origin: "local-preview";
};

export type PreviewHighlight = {
  id: string;
  resourceId: string;
  paragraphIndex: number;
  quote: string;
  createdAt: string;
  origin: "local-preview";
};

export type PreviewFlashcard = {
  id: string;
  chapter: string;
  prompt: string;
  hint: string;
  answer: string;
  difficult?: boolean;
  rating?: "AGAIN" | "GOOD";
};

export type PreviewDeck = {
  id: string;
  courseId: string;
  resourceId: string;
  subjectName: string;
  title: string;
  description: string;
  cards: PreviewFlashcard[];
  origin: "local-preview";
};

export type PreviewPracticeQuestion = {
  id: string;
  chapterIndex: number;
  prompt: string;
  options: string[];
  correctOption: string;
  hint: string;
  explanation: string;
};

export type PreviewPracticeSet = {
  id: string;
  courseId: string;
  subjectName: string;
  title: string;
  description: string;
  questions: PreviewPracticeQuestion[];
  completedCount: number;
  lastScore: number | null;
  answers: Record<string, { selected: string; correct: boolean }>;
  origin: "local-preview";
};

export type PreviewAssessment = {
  id: string;
  courseId: string;
  subjectName: string;
  title: string;
  assessmentType: "QUIZ" | "TEST" | "ASSIGNMENT";
  status: "DRAFT" | "PUBLISHED";
  questions: {
    id: string;
    prompt: string;
    options: string[];
    correctOption: string;
  }[];
  attemptStatus: "NOT_STARTED" | "STARTED" | "GRADED";
  answers: Record<string, string>;
  score: number | null;
  submittedAt: string | null;
  origin: "local-preview";
};

export type PreviewDemoLearner = {
  id: string;
  name: string;
  studentCode: string;
  classId: string;
  className: string;
  groupName: string;
  email: string;
  overallProgress: number;
  assignmentsCompleted: number;
  assignmentsTotal: number;
  quizzesCompleted: number;
  quizzesTotal: number;
  averageScore: number;
  engagementRate: number;
  lastActive: string;
  status: "Active" | "Needs support" | "On track";
  topicScores: { topic: string; score: number }[];
  strengths: string[];
  areasForImprovement: string[];
  goals: { title: string; progress: number; status: string }[];
  recentActivity: { text: string; when: string }[];
  origin: "local-preview";
};

export type PreviewAssignment = {
  id: string;
  title: string;
  classId: string;
  className: string;
  subjectName: string;
  topicName: string;
  type: "Worksheet / Activity" | "Quiz" | "Project" | "Discussion";
  description: string;
  instructions: string;
  resourceIds: string[];
  attachments: { name: string; sizeLabel: string; localOnly: boolean }[];
  startDate: string;
  dueDate: string;
  dueTime: string;
  maxPoints: number;
  allowLate: boolean;
  showGrades: boolean;
  audience: "ALL_CLASS" | "SELECTED_LEARNERS";
  targetLearnerIds: string[];
  status: "Draft" | "Active" | "Scheduled" | "Completed" | "Archived";
  submittedCount: number;
  totalLearners: number;
  learnerSubmission?: {
    status: "NOT_STARTED" | "DRAFT" | "SUBMITTED" | "REVIEWED";
    responseText: string;
    attachmentName?: string;
    submittedAt?: string;
    score?: number;
    feedback?: string;
  };
  origin: "local-preview";
};

export type PreviewSubmissionRecord = {
  id: string;
  assignmentId: string;
  assignmentTitle: string;
  learnerId: string;
  learnerName: string;
  submittedAt: string;
  status: "Submitted" | "Reviewed" | "Pending";
  responseText: string;
  attachmentName: string;
  score: number | null;
  maxPoints: number;
  feedback: string;
  origin: "local-preview";
};

export type PreviewStudyGroup = {
  id: string;
  name: string;
  subjectName: string;
  className: string;
  focusArea: string;
  description: string;
  memberCount: number;
  members: string[];
  status: "Active" | "Scheduled" | "Completed";
  joined: boolean;
  createdDate: string;
  upcomingActivities: { title: string; when: string; type: string }[];
  posts: { id: string; author: string; text: string; when: string }[];
  sharedResources: { title: string; format: string }[];
  origin: "local-preview";
};

export type PreviewMessageThread = {
  id: string;
  title: string;
  subtitle: string;
  category: "Classes" | "Study Groups" | "Tutors" | "Announcements";
  participantCount: number;
  participants: string[];
  unreadCount: number;
  sharedFiles: { name: string; date: string }[];
  messages: {
    id: string;
    sender: string;
    role: string;
    text: string;
    timestamp: string;
    isOwn?: boolean;
    deliveryState?: "local-preview" | "failed";
  }[];
  origin: "local-preview";
};

export type PreviewCalendarEvent = {
  id: string;
  title: string;
  eventType: "Classes" | "Assignments" | "Assessments" | "Study Groups" | "Personal";
  subjectName: string;
  date: string;
  startTime: string;
  endTime: string;
  description: string;
  linkedRoute: string;
  origin: "local-preview";
};

export type PreviewQuestionBankItem = {
  id: string;
  subjectName: string;
  topicName: string;
  prompt: string;
  expectedAnswer: string;
  origin: "local-preview";
};

export type PreviewState = {
  subjects: PreviewSubject[];
  courses: PreviewCourse[];
  resources: PreviewResource[];
  savedIds: string[];
  readingPositions: Record<string, { paragraphIndex: number; percentageComplete: number; updatedAt: string }>;
  notes: PreviewNote[];
  highlights: PreviewHighlight[];
  decks: PreviewDeck[];
  practiceSets: PreviewPracticeSet[];
  assessments: PreviewAssessment[];
  questionBank: PreviewQuestionBankItem[];
  demoLearners: PreviewDemoLearner[];
  assignments: PreviewAssignment[];
  submissions: PreviewSubmissionRecord[];
  studyGroups: PreviewStudyGroup[];
  messageThreads: PreviewMessageThread[];
  calendarEvents: PreviewCalendarEvent[];
};

const STORAGE_KEY = "nilelearn_preview_v1";

export function relativeIsoDate(daysOffset: number): string {
  const d = new Date();
  d.setDate(d.getDate() + daysOffset);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
}

export function buildInitialPreviewState(): PreviewState {
  const bioChapters: PreviewChapter[] = [
    {
      index: 0,
      title: "Chapter 1 · Cell theory and types of cells",
      durationMinutes: 20,
      summary: "How living organisms are built from prokaryotic and eukaryotic cells.",
      passage:
        "All living organisms are composed of one or more cells. According to cell theory, the cell is the basic unit of structure and organisation in organisms, and all cells arise from pre-existing cells. Cells fall into two broad categories: prokaryotic cells, which lack a membrane-bound nucleus, and eukaryotic cells, which contain a true nucleus and specialised membrane-bound organelles.",
    },
    {
      index: 1,
      title: "Chapter 2 · The cell membrane and transport",
      durationMinutes: 25,
      summary: "Phospholipid bilayer structure, selective permeability, diffusion, and osmosis.",
      passage:
        "The plasma membrane surrounds the cell as a selectively permeable phospholipid bilayer with embedded transport proteins. Small non-polar molecules cross by simple diffusion down their concentration gradient, while water moves across semi-permeable membranes by osmosis. Facilitated diffusion and active transport use membrane proteins to move ions and larger polar solutes.",
    },
    {
      index: 2,
      title: "Chapter 3 · Cytoplasm and organelles",
      durationMinutes: 30,
      summary: "Functions of the nucleus, mitochondria, ribosomes, endoplasmic reticulum, and Golgi apparatus.",
      passage:
        "The cytoplasm is the jelly-like substance inside the cell membrane where organelles are suspended. It provides a medium for chemical reactions and helps maintain the cell's shape. The nucleus houses genetic material (DNA) and coordinates cellular activities. Mitochondria generate most of the cell's usable ATP through aerobic cellular respiration, while ribosomes synthesise polypeptide chains from messenger RNA templates.",
    },
    {
      index: 3,
      title: "Chapter 4 · Plant vs animal cells and review",
      durationMinutes: 25,
      summary: "Comparing cell walls, chloroplasts, and large central vacuoles with animal cell structures.",
      passage:
        "Plant and animal cells share a plasma membrane, nucleus, cytoplasm, mitochondria, and ribosomes. However, plant cells possess a rigid cellulose cell wall outside the membrane, chloroplasts that capture light energy for photosynthesis, and a large central vacuole that maintains turgor pressure.",
    },
  ];

  const chemChapters: PreviewChapter[] = [
    {
      index: 0,
      title: "Chapter 1 · Atomic structure and subatomic particles",
      durationMinutes: 25,
      summary: "Protons, neutrons, electrons, atomic number, and mass number.",
      passage:
        "An atom consists of a dense positively charged nucleus containing protons and neutrons, surrounded by negatively charged electrons arranged in energy shells. The atomic number (Z) equals the number of protons and defines the chemical element, while the mass number (A) is the sum of protons and neutrons.",
    },
    {
      index: 1,
      title: "Chapter 2 · Acids, bases and neutralisation",
      durationMinutes: 30,
      summary: "Hydrogen ions, hydroxide ions, pH scale, and stoichiometric titration.",
      passage:
        "In aqueous solution, acids release hydrogen ions (H+) and bases release hydroxide ions (OH-). Neutralisation occurs when an acid reacts with a base to form a salt and water: H+(aq) + OH-(aq) -> H2O(l). Volumetric titration determines an unknown concentration by measuring the exact equivalence volume.",
    },
  ];

  const mathChapters: PreviewChapter[] = [
    {
      index: 0,
      title: "Chapter 1 · Balancing one-variable linear equations",
      durationMinutes: 20,
      summary: "Inverse operations, preserving equality, and checking by substitution.",
      passage:
        "A linear equation in one variable has the form ax + b = c where a is non-zero. Applying the same arithmetic operation to both sides preserves equality. Always verify your solution by substituting the value back into the original equation.",
    },
    {
      index: 1,
      title: "Chapter 2 · Equations with variables on both sides",
      durationMinutes: 25,
      summary: "Collecting like terms and simplifying multi-step algebraic expressions.",
      passage:
        "When the variable appears on both sides of an equation, collect variable terms on one side and constant terms on the other using inverse addition or subtraction, then divide by the coefficient of the variable.",
    },
  ];

  return {
    subjects: [
      {
        id: "preview-subject-biology",
        name: "Biology",
        code: "BIO-101",
        description: "Explore cell structure, organelles, membrane transport, genetics, and living systems.",
        courseCount: 2,
        origin: "local-preview",
      },
      {
        id: "preview-subject-chemistry",
        name: "Chemistry",
        code: "CHEM-101",
        description: "Understand atomic structure, chemical bonding, stoichiometry, acids, and bases.",
        courseCount: 2,
        origin: "local-preview",
      },
      {
        id: "preview-subject-maths",
        name: "Mathematics",
        code: "MATH-101",
        description: "Build algebraic reasoning, linear equations, functions, and quantitative problem solving.",
        courseCount: 2,
        origin: "local-preview",
      },
    ],
    courses: [
      {
        id: "preview-course-biology101",
        subjectId: "preview-subject-biology",
        subjectName: "Biology",
        title: "Biology 101 — Cell Structure and Function",
        subtitle: "Prokaryotic and eukaryotic cells, membranes, and organelle functions",
        level: "Foundations",
        durationMinutes: 100,
        author: "Dr. Sarah Johnson (Demo Fixture)",
        resourceId: "preview-resource-cell-biology",
        practiceSetId: "preview-practice-cell-organelle",
        deckId: "preview-deck-cell-organelle",
        assessmentId: "preview-assessment-cell-basics",
        description:
          "A structured four-chapter foundation course covering cell theory, membrane transport, cytoplasmic organelles, and the comparison between plant and animal cells.",
        outcomes: [
          "State the three core principles of cell theory and distinguish prokaryotic from eukaryotic cells.",
          "Explain how the phospholipid bilayer regulates transport across the plasma membrane.",
          "Identify the functions of the nucleus, mitochondria, ribosomes, endoplasmic reticulum, and Golgi apparatus.",
          "Compare structural features of plant and animal cells.",
        ],
        chapters: bioChapters,
        origin: "local-preview",
      },
      {
        id: "preview-course-chemistry101",
        subjectId: "preview-subject-chemistry",
        subjectName: "Chemistry",
        title: "Introductory Chemistry — Atoms and Reactions",
        subtitle: "Subatomic particles, periodic trends, and acid-base neutralisation",
        level: "Foundations",
        durationMinutes: 85,
        author: "Prof. Michael Chen (Demo Fixture)",
        resourceId: "preview-resource-chemistry",
        practiceSetId: "preview-practice-cell-organelle",
        deckId: "preview-deck-atomic-structure",
        assessmentId: "preview-assessment-cell-basics",
        description:
          "Explore atomic structure, electron shells, ionic and covalent bonding, and quantitative acid-base neutralisation.",
        outcomes: [
          "Determine proton, neutron, and electron counts from atomic and mass numbers.",
          "Explain neutralisation reactions and equivalence points in acid-base titrations.",
        ],
        chapters: chemChapters,
        origin: "local-preview",
      },
      {
        id: "preview-course-algebra",
        subjectId: "preview-subject-maths",
        subjectName: "Mathematics",
        title: "Algebra Foundations — Linear Equations",
        subtitle: "Solving one-variable equations and verifying solutions by substitution",
        level: "Foundations",
        durationMinutes: 75,
        author: "Dr. Emily Davis (Demo Fixture)",
        resourceId: "preview-resource-plant-cells",
        practiceSetId: "preview-practice-cell-organelle",
        deckId: "preview-deck-linear-equations",
        assessmentId: "preview-assessment-cell-basics",
        description:
          "Master step-by-step algebraic manipulation, inverse operations, and verification by substitution.",
        outcomes: [
          "Solve one-variable linear equations using inverse operations.",
          "Check algebraic solutions by substituting back into the original equation.",
        ],
        chapters: mathChapters,
        origin: "local-preview",
      },
    ],
    resources: [
      {
        id: "preview-resource-cell-biology",
        courseId: "preview-course-biology101",
        subjectId: "preview-subject-biology",
        subjectName: "Biology",
        title: "Biology 101: Cells and Organelles",
        description: "Four-chapter illustrated reading guide on cell theory, membranes, cytoplasm, and organelles.",
        resourceType: "BOOK",
        author: "Dr. Sarah Johnson (Demo)",
        level: "Foundations",
        pages: 4,
        status: "PUBLISHED",
        paragraphs: bioChapters.map(c => c.passage),
        chapterTitles: bioChapters.map(c => c.title),
        origin: "local-preview",
      },
      {
        id: "preview-resource-plant-cells",
        courseId: "preview-course-biology101",
        subjectId: "preview-subject-biology",
        subjectName: "Biology",
        title: "Plant vs Animal Cells — Comparative Study Guide",
        description: "Focused comparison of cell walls, chloroplasts, vacuoles, and shared eukaryotic organelles.",
        resourceType: "ARTICLE",
        author: "NileLearn Curriculum Team (Demo)",
        level: "Foundations",
        pages: 2,
        status: "PUBLISHED",
        paragraphs: [bioChapters[3].passage, bioChapters[2].passage],
        chapterTitles: [
          "Section 1 · Structural differences in plant and animal cells",
          "Section 2 · Shared eukaryotic organelles",
        ],
        origin: "local-preview",
      },
      {
        id: "preview-resource-chemistry",
        courseId: "preview-course-chemistry101",
        subjectId: "preview-subject-chemistry",
        subjectName: "Chemistry",
        title: "Atomic Structure and Acid-Base Notes",
        description: "Core reference notes on subatomic particles, shells, and aqueous neutralisation reactions.",
        resourceType: "BOOK",
        author: "Prof. Michael Chen (Demo)",
        level: "Foundations",
        pages: 2,
        status: "PUBLISHED",
        paragraphs: chemChapters.map(c => c.passage),
        chapterTitles: chemChapters.map(c => c.title),
        origin: "local-preview",
      },
    ],
    savedIds: ["preview-course-biology101", "preview-resource-cell-biology"],
    readingPositions: {
      "preview-resource-cell-biology": {
        paragraphIndex: 2,
        percentageComplete: 75,
        updatedAt: relativeIsoDate(0),
      },
    },
    notes: [
      {
        id: "preview-note-1",
        resourceId: "preview-resource-cell-biology",
        paragraphIndex: 2,
        chapterTitle: "Chapter 3 · Cytoplasm and organelles",
        title: "Cytoplasm overview",
        content: "The cytoplasm is the jelly-like substance where organelles are suspended and chemical reactions occur.",
        tags: ["Cytoplasm", "Definition"],
        updatedAt: relativeIsoDate(-1),
        origin: "local-preview",
      },
      {
        id: "preview-note-2",
        resourceId: "preview-resource-cell-biology",
        paragraphIndex: 2,
        chapterTitle: "Chapter 3 · Cytoplasm and organelles",
        title: "Mitochondria and ribosomes",
        content: "Mitochondria generate usable ATP via cellular respiration; ribosomes synthesise polypeptide chains.",
        tags: ["Organelles", "ATP"],
        updatedAt: relativeIsoDate(0),
        origin: "local-preview",
      },
    ],
    highlights: [
      {
        id: "preview-highlight-1",
        resourceId: "preview-resource-cell-biology",
        paragraphIndex: 2,
        quote: "Mitochondria generate most of the cell's usable ATP through aerobic cellular respiration",
        createdAt: relativeIsoDate(0),
        origin: "local-preview",
      },
    ],
    decks: [
      {
        id: "preview-deck-cell-organelle",
        courseId: "preview-course-biology101",
        resourceId: "preview-resource-cell-biology",
        subjectName: "Biology",
        title: "Cell Organelles — Quick Review",
        description: "Active-recall flashcards aligned with Biology 101 Chapters 1–4.",
        origin: "local-preview",
        cards: [
          {
            id: "preview-card-1",
            chapter: "Chapter 3",
            prompt: "What does a mitochondrion do?",
            hint: "Think about aerobic cellular respiration and energy currency.",
            answer: "Produces much of the cell's usable ATP through aerobic cellular respiration.",
          },
          {
            id: "preview-card-2",
            chapter: "Chapter 3",
            prompt: "What is the primary role of ribosomes?",
            hint: "Consider how messenger RNA instructions become proteins.",
            answer: "Synthesise polypeptide chains (proteins) from messenger RNA templates.",
          },
          {
            id: "preview-card-3",
            chapter: "Chapter 3",
            prompt: "What is the function of the cell nucleus?",
            hint: "Think about DNA storage and cellular coordination.",
            answer: "Houses the cell's genetic material (DNA) and coordinates growth, metabolism, and reproduction.",
          },
          {
            id: "preview-card-4",
            chapter: "Chapter 2",
            prompt: "How does the plasma membrane regulate what enters and leaves the cell?",
            hint: "Think about the phospholipid bilayer and embedded proteins.",
            answer: "Acts as a selectively permeable phospholipid bilayer with transport proteins for ions and polar molecules.",
          },
          {
            id: "preview-card-5",
            chapter: "Chapter 4",
            prompt: "Which three structures are present in plant cells but absent in typical animal cells?",
            hint: "Think about rigidity, photosynthesis, and turgor pressure.",
            answer: "A rigid cellulose cell wall, chloroplasts for photosynthesis, and a large central vacuole.",
          },
          {
            id: "preview-card-6",
            chapter: "Chapter 1",
            prompt: "What distinguishes a eukaryotic cell from a prokaryotic cell?",
            hint: "Look at how genetic material and internal compartments are organised.",
            answer: "Eukaryotic cells possess a membrane-bound nucleus and membrane-bound organelles, whereas prokaryotic cells do not.",
          },
        ],
      },
      {
        id: "preview-deck-atomic-structure",
        courseId: "preview-course-chemistry101",
        resourceId: "preview-resource-chemistry",
        subjectName: "Chemistry",
        title: "Atomic Structure & Neutralisation",
        description: "Quick review cards for subatomic particles and acid-base reactions.",
        origin: "local-preview",
        cards: [
          {
            id: "preview-card-chem-1",
            chapter: "Chapter 1",
            prompt: "What does the atomic number (Z) of an element represent?",
            hint: "Look at the positively charged particles in the nucleus.",
            answer: "The number of protons in the atom's nucleus.",
          },
          {
            id: "preview-card-chem-2",
            chapter: "Chapter 2",
            prompt: "What is the net ionic equation for aqueous acid-base neutralisation?",
            hint: "Combine a hydrogen ion with a hydroxide ion.",
            answer: "H+(aq) + OH-(aq) -> H2O(l).",
          },
        ],
      },
    ],
    practiceSets: [
      {
        id: "preview-practice-cell-organelle",
        courseId: "preview-course-biology101",
        subjectName: "Biology",
        title: "Organelles Practice — Biology 101",
        description: "Five formative questions on cell theory, membranes, and organelle functions with immediate explanations.",
        completedCount: 0,
        lastScore: null,
        answers: {},
        origin: "local-preview",
        questions: [
          {
            id: "preview-pq-1",
            chapterIndex: 2,
            prompt: "Which organelle produces most of a eukaryotic cell's usable ATP through aerobic cellular respiration?",
            options: ["Mitochondrion", "Golgi apparatus", "Ribosome", "Lysosome"],
            correctOption: "Mitochondrion",
            hint: "Look at Chapter 3's discussion of cellular energy conversion.",
            explanation: "Mitochondria carry out aerobic cellular respiration, generating the majority of usable ATP.",
          },
          {
            id: "preview-pq-2",
            chapterIndex: 2,
            prompt: "Which cellular structure is directly responsible for assembling amino acids into polypeptide chains?",
            options: ["Ribosome", "Cell wall", "Central vacuole", "Chloroplast"],
            correctOption: "Ribosome",
            hint: "It translates messenger RNA templates.",
            explanation: "Ribosomes translate mRNA sequences into polypeptide chains during protein synthesis.",
          },
          {
            id: "preview-pq-3",
            chapterIndex: 1,
            prompt: "What forms the fundamental structural barrier of the selectively permeable cell membrane?",
            options: ["Phospholipid bilayer", "Cellulose microfibrils", "Starch granules", "DNA double helix"],
            correctOption: "Phospholipid bilayer",
            hint: "Review Chapter 2 on membrane structure.",
            explanation: "The plasma membrane is built from a phospholipid bilayer with embedded transport proteins.",
          },
          {
            id: "preview-pq-4",
            chapterIndex: 3,
            prompt: "Which structure is found in plant cells to capture light energy for photosynthesis?",
            options: ["Chloroplast", "Centriole", "Mitochondrion", "Nucleolus"],
            correctOption: "Chloroplast",
            hint: "See Chapter 4 comparing plant and animal cells.",
            explanation: "Chloroplasts contain chlorophyll and convert light energy into chemical energy during photosynthesis.",
          },
          {
            id: "preview-pq-5",
            chapterIndex: 0,
            prompt: "How do prokaryotic cells differ from eukaryotic cells?",
            options: [
              "Prokaryotic cells lack a membrane-bound nucleus",
              "Prokaryotic cells contain chloroplasts and mitochondria",
              "Prokaryotic cells have no genetic material",
              "Prokaryotic cells are always multicellular",
            ],
            correctOption: "Prokaryotic cells lack a membrane-bound nucleus",
            hint: "Recall the distinction in Chapter 1.",
            explanation: "Prokaryotes lack a membrane-bound nucleus and membrane-bound organelles.",
          },
        ],
      },
    ],
    assessments: [
      {
        id: "preview-assessment-cell-basics",
        courseId: "preview-course-biology101",
        subjectName: "Biology",
        title: "Cell Biology Quiz (Preview Demonstration)",
        assessmentType: "QUIZ",
        status: "PUBLISHED",
        attemptStatus: "NOT_STARTED",
        answers: {},
        score: null,
        submittedAt: null,
        origin: "local-preview",
        questions: [
          {
            id: "preview-aq-1",
            prompt: "Which structure houses the cell's DNA and coordinates cellular activities in eukaryotes?",
            options: ["Nucleus", "Ribosome", "Golgi apparatus", "Cell wall"],
            correctOption: "Nucleus",
          },
          {
            id: "preview-aq-2",
            prompt: "What is the movement of water across a selectively permeable membrane called?",
            options: ["Osmosis", "Active transport", "Endocytosis", "Transcription"],
            correctOption: "Osmosis",
          },
          {
            id: "preview-aq-3",
            prompt: "Which organelle generates ATP through aerobic cellular respiration?",
            options: ["Mitochondrion", "Chloroplast", "Vacuole", "Peroxisome"],
            correctOption: "Mitochondrion",
          },
          {
            id: "preview-aq-4",
            prompt: "Which structure provides rigidity outside the plasma membrane in plant cells?",
            options: ["Cellulose cell wall", "Phospholipid bilayer", "Cytoplasm", "Rough ER"],
            correctOption: "Cellulose cell wall",
          },
          {
            id: "preview-aq-5",
            prompt: "Which structure synthesises proteins from mRNA templates?",
            options: ["Ribosome", "Lysosome", "Vacuole", "Golgi apparatus"],
            correctOption: "Ribosome",
          },
        ],
      },
    ],
    questionBank: [
      {
        id: "preview-qb-1",
        subjectName: "Biology",
        topicName: "Cell Structure and Function",
        prompt: "Identify the organelle responsible for aerobic ATP production.",
        expectedAnswer: "Mitochondrion",
        origin: "local-preview",
      },
      {
        id: "preview-qb-2",
        subjectName: "Biology",
        topicName: "Membrane Transport",
        prompt: "Define osmosis across a selectively permeable membrane.",
        expectedAnswer: "Net movement of water molecules from higher water potential to lower water potential.",
        origin: "local-preview",
      },
    ],
    demoLearners: [
      {
        id: "preview-learner-sam",
        name: "Sam Demo",
        studentCode: "DEMO-S4-001",
        classId: "preview-class-biology",
        className: "Biology 101 — Practice Class",
        groupName: "Group A",
        email: "sam.demo@example.test",
        overallProgress: 86,
        assignmentsCompleted: 3,
        assignmentsTotal: 3,
        quizzesCompleted: 2,
        quizzesTotal: 2,
        averageScore: 88,
        engagementRate: 90,
        lastActive: "2 hours ago",
        status: "On track",
        topicScores: [
          { topic: "Cell Structure", score: 90 },
          { topic: "Organelles", score: 92 },
          { topic: "Membrane Transport", score: 82 },
          { topic: "Plant vs Animal Cells", score: 88 },
        ],
        strengths: [
          "Consistent understanding of organelle functions and ATP production.",
          "Completes assigned worksheets ahead of schedule with clear diagrams.",
        ],
        areasForImprovement: [
          "Review water potential terminology in membrane osmosis questions.",
        ],
        goals: [
          { title: "Complete Biology 101 Cell Structure chapters", progress: 90, status: "On track" },
          { title: "Score 85%+ on Cell Biology Quiz", progress: 88, status: "Completed" },
        ],
        recentActivity: [
          { text: "Submitted Cell Membrane Worksheet", when: "2 hours ago" },
          { text: "Completed Organelles Practice (5/5)", when: "1 day ago" },
          { text: "Read Chapter 3: Cytoplasm and organelles", when: "2 days ago" },
        ],
        origin: "local-preview",
      },
      {
        id: "preview-learner-jordan",
        name: "Jordan Demo",
        studentCode: "DEMO-S4-002",
        classId: "preview-class-biology",
        className: "Biology 101 — Practice Class",
        groupName: "Group B",
        email: "jordan.demo@example.test",
        overallProgress: 64,
        assignmentsCompleted: 2,
        assignmentsTotal: 3,
        quizzesCompleted: 1,
        quizzesTotal: 2,
        averageScore: 72,
        engagementRate: 74,
        lastActive: "1 day ago",
        status: "Needs support",
        topicScores: [
          { topic: "Cell Structure", score: 78 },
          { topic: "Organelles", score: 74 },
          { topic: "Membrane Transport", score: 62 },
          { topic: "Plant vs Animal Cells", score: 74 },
        ],
        strengths: [
          "Good recall of prokaryotic vs eukaryotic cell differences.",
        ],
        areasForImprovement: [
          "Needs targeted practice on active vs passive membrane transport.",
          "Encourage flashcard review on endoplasmic reticulum and Golgi functions.",
        ],
        goals: [
          { title: "Revise Chapter 2 Membrane Transport", progress: 60, status: "In progress" },
          { title: "Complete Cell Organelles Flashcard Deck", progress: 50, status: "In progress" },
        ],
        recentActivity: [
          { text: "Submitted Cell Membrane Worksheet", when: "1 day ago" },
          { text: "Started Cell Organelles Flashcard Deck", when: "2 days ago" },
        ],
        origin: "local-preview",
      },
    ],
    assignments: [
      {
        id: "preview-assignment-cell-worksheet",
        title: "Cell Membrane Worksheet",
        classId: "preview-class-biology",
        className: "Biology 101 — Practice Class",
        subjectName: "Biology",
        topicName: "Cell Structure and Function",
        type: "Worksheet / Activity",
        description:
          "Compare passive diffusion, osmosis, and active transport across the phospholipid bilayer using examples from Chapter 2.",
        instructions:
          "1. Read Biology 101 Chapter 2 and Chapter 3.\n2. Answer all three structured questions in your own words.\n3. Check how membrane structure relates to selective permeability.",
        resourceIds: ["preview-resource-cell-biology", "preview-resource-plant-cells"],
        attachments: [
          { name: "Cell_Membrane_Notes_Preview.pdf", sizeLabel: "245 KB", localOnly: true },
        ],
        startDate: relativeIsoDate(-1),
        dueDate: relativeIsoDate(5),
        dueTime: "23:59",
        maxPoints: 20,
        allowLate: true,
        showGrades: true,
        audience: "ALL_CLASS",
        targetLearnerIds: ["preview-learner-sam", "preview-learner-jordan"],
        status: "Active",
        submittedCount: 2,
        totalLearners: 2,
        learnerSubmission: {
          status: "NOT_STARTED",
          responseText: "",
        },
        origin: "local-preview",
      },
      {
        id: "preview-assignment-organelles-comparison",
        title: "Plant vs Animal Organelles Summary",
        classId: "preview-class-biology",
        className: "Biology 101 — Practice Class",
        subjectName: "Biology",
        topicName: "Plant vs Animal Cells",
        type: "Discussion",
        description:
          "Write a short comparison explaining why plant cells require chloroplasts and a cellulose cell wall.",
        instructions:
          "Summarise the structural and energy-capture differences between plant and animal cells in 150–250 words.",
        resourceIds: ["preview-resource-plant-cells"],
        attachments: [],
        startDate: relativeIsoDate(0),
        dueDate: relativeIsoDate(7),
        dueTime: "18:00",
        maxPoints: 15,
        allowLate: true,
        showGrades: true,
        audience: "ALL_CLASS",
        targetLearnerIds: ["preview-learner-sam", "preview-learner-jordan"],
        status: "Scheduled",
        submittedCount: 1,
        totalLearners: 2,
        origin: "local-preview",
      },
    ],
    submissions: [
      {
        id: "preview-submission-sam-1",
        assignmentId: "preview-assignment-cell-worksheet",
        assignmentTitle: "Cell Membrane Worksheet",
        learnerId: "preview-learner-sam",
        learnerName: "Sam Demo",
        submittedAt: relativeIsoDate(0),
        status: "Reviewed",
        responseText:
          "The phospholipid bilayer has hydrophobic tails facing inward, so only small non-polar molecules pass by simple diffusion. Water moves by osmosis through aquaporins, while ions require transport proteins.",
        attachmentName: "Sam_Demo_Membrane_Worksheet.pdf (Preview fixture)",
        score: 18,
        maxPoints: 20,
        feedback: "Clear explanation of selective permeability and protein-mediated transport.",
        origin: "local-preview",
      },
      {
        id: "preview-submission-jordan-1",
        assignmentId: "preview-assignment-cell-worksheet",
        assignmentTitle: "Cell Membrane Worksheet",
        learnerId: "preview-learner-jordan",
        learnerName: "Jordan Demo",
        submittedAt: relativeIsoDate(0),
        status: "Submitted",
        responseText:
          "The cell membrane controls what enters and leaves the cell. Diffusion moves substances from high to low concentration without ATP, while active transport requires cellular energy.",
        attachmentName: "Jordan_Demo_Membrane_Notes.docx (Preview fixture)",
        score: null,
        maxPoints: 20,
        feedback: "",
        origin: "local-preview",
      },
    ],
    studyGroups: [
      {
        id: "preview-group-cell-study",
        name: "Cell Biology Study Group",
        subjectName: "Biology",
        className: "Biology 101 (Optional Peer Group)",
        focusArea: "Cell Structure & Organelles",
        description:
          "An optional peer study group to discuss cell structure, organelle functions, membrane transport, and flashcard review.",
        memberCount: 4,
        members: ["Alex Demo (Learner)", "Sam Demo", "Jordan Demo", "Lee Demo (Educator Facilitator)"],
        status: "Active",
        joined: true,
        createdDate: relativeIsoDate(-10),
        upcomingActivities: [
          { title: "Chapter 3 Organelles Flashcard Review", when: `${relativeIsoDate(3)} · 16:00`, type: "Discussion" },
          { title: "Cell Membrane Worksheet Q&A", when: `${relativeIsoDate(5)} · 15:00`, type: "Study Session" },
        ],
        posts: [
          {
            id: "preview-post-1",
            author: "Sam Demo",
            text: "Remember that Chapter 3 covers both mitochondria (ATP generation) and ribosomes (protein synthesis).",
            when: "Yesterday",
          },
          {
            id: "preview-post-2",
            author: "Lee Demo (Educator)",
            text: "Use the Cell Organelles flashcard deck to check your recall before the preview quiz.",
            when: "Today",
          },
        ],
        sharedResources: [
          { title: "Biology 101: Cells and Organelles", format: "Course Reader" },
          { title: "Plant vs Animal Cells — Comparative Study Guide", format: "Article" },
        ],
        origin: "local-preview",
      },
      {
        id: "preview-group-chem-titration",
        name: "Chemistry Quantitative Analysis Peers",
        subjectName: "Chemistry",
        className: "Independent Peer Group",
        focusArea: "Acids, Bases & Stoichiometry",
        description:
          "Collaborative practice on acid-base neutralisation equations and concentration calculations.",
        memberCount: 3,
        members: ["Sam Demo", "Jordan Demo", "Prof. Chen Demo"],
        status: "Active",
        joined: false,
        createdDate: relativeIsoDate(-7),
        upcomingActivities: [
          { title: "Neutralisation Stoichiometry Walkthrough", when: `${relativeIsoDate(4)} · 17:00`, type: "Peer Practice" },
        ],
        posts: [
          {
            id: "preview-post-chem-1",
            author: "Jordan Demo",
            text: "Working through the mole ratio practice questions for monoprotic acids.",
            when: "2 days ago",
          },
        ],
        sharedResources: [
          { title: "Atomic Structure and Acid-Base Notes", format: "Book" },
        ],
        origin: "local-preview",
      },
      {
        id: "preview-group-algebra",
        name: "Algebra Foundations Circle",
        subjectName: "Mathematics",
        className: "Independent Peer Group",
        focusArea: "Linear Equations",
        description:
          "Step-by-step practice on solving linear equations and checking results by substitution.",
        memberCount: 3,
        members: ["Alex Demo (Learner)", "Sam Demo", "Dr. Davis Demo"],
        status: "Active",
        joined: false,
        createdDate: relativeIsoDate(-14),
        upcomingActivities: [
          { title: "Multi-step Linear Equations Practice", when: `${relativeIsoDate(6)} · 14:00`, type: "Practice" },
        ],
        posts: [],
        sharedResources: [],
        origin: "local-preview",
      },
    ],
    messageThreads: [
      {
        id: "preview-thread-biology101",
        title: "Biology 101 — Practice Class",
        subtitle: "Demo class announcements & study questions",
        category: "Classes",
        participantCount: 3,
        participants: ["Lee Demo (Educator)", "Sam Demo", "Jordan Demo"],
        unreadCount: 1,
        sharedFiles: [
          { name: "Cell_Membrane_Notes_Preview.pdf", date: relativeIsoDate(-1) },
          { name: "Organelles_Review_Checklist.pdf", date: relativeIsoDate(-3) },
        ],
        messages: [
          {
            id: "preview-msg-1",
            sender: "Lee Demo (Educator)",
            role: "Educator",
            text: "Welcome to the Biology 101 demonstration thread! The Cell Membrane Worksheet is open for practice review.",
            timestamp: "09:15",
          },
          {
            id: "preview-msg-2",
            sender: "Sam Demo",
            role: "Learner",
            text: "Could you clarify whether question 2 requires comparing simple diffusion with facilitated diffusion?",
            timestamp: "09:22",
          },
          {
            id: "preview-msg-3",
            sender: "Lee Demo (Educator)",
            role: "Educator",
            text: "Yes — compare how non-polar molecules cross the bilayer directly versus how ions and polar molecules use transport proteins.",
            timestamp: "09:30",
          },
        ],
        origin: "local-preview",
      },
      {
        id: "preview-thread-study-group",
        title: "Cell Biology Study Group",
        subtitle: "Peer study group conversation",
        category: "Study Groups",
        participantCount: 4,
        participants: ["Alex Demo", "Sam Demo", "Jordan Demo", "Lee Demo"],
        unreadCount: 0,
        sharedFiles: [
          { name: "Chapter_3_Organelles_Summary.txt", date: relativeIsoDate(-2) },
        ],
        messages: [
          {
            id: "preview-msg-sg-1",
            sender: "Jordan Demo",
            role: "Learner",
            text: "I found the Cell Organelles flashcard deck really helpful for distinguishing rough ER from Golgi.",
            timestamp: "Yesterday",
          },
        ],
        origin: "local-preview",
      },
      {
        id: "preview-thread-educator-lee",
        title: "Lee Demo (Biology Tutor / Educator)",
        subtitle: "1-to-1 subject guidance demonstration",
        category: "Tutors",
        participantCount: 2,
        participants: ["Lee Demo (Educator)", "Alex Demo (Learner)"],
        unreadCount: 0,
        sharedFiles: [],
        messages: [
          {
            id: "preview-msg-tutor-1",
            sender: "Lee Demo (Educator)",
            role: "Tutor",
            text: "Let me know whenever you want to review Chapter 3 Cytoplasm and Organelles or practice osmosis questions.",
            timestamp: "2 days ago",
          },
        ],
        origin: "local-preview",
      },
    ],
    calendarEvents: [
      {
        id: "preview-event-1",
        title: "Cell Biology Quiz (Preview Deadline)",
        eventType: "Assessments",
        subjectName: "Biology",
        date: relativeIsoDate(3),
        startTime: "10:00",
        endTime: "11:00",
        description: "Five-question formative quiz covering Biology 101 Chapters 1–4.",
        linkedRoute: "/assessments/preview-assessment-cell-basics",
        origin: "local-preview",
      },
      {
        id: "preview-event-2",
        title: "Cell Membrane Worksheet Due",
        eventType: "Assignments",
        subjectName: "Biology",
        date: relativeIsoDate(5),
        startTime: "14:00",
        endTime: "15:00",
        description: "Preview class worksheet on phospholipid bilayer transport and osmosis.",
        linkedRoute: "/educator?tab=assignments",
        origin: "local-preview",
      },
      {
        id: "preview-event-3",
        title: "Cell Biology Study Group — Organelles Review",
        eventType: "Study Groups",
        subjectName: "Biology",
        date: relativeIsoDate(7),
        startTime: "16:00",
        endTime: "17:00",
        description: "Optional peer study session reviewing mitochondria, ribosomes, and plant cell structures.",
        linkedRoute: "/study-groups",
        origin: "local-preview",
      },
      {
        id: "preview-event-4",
        title: "Biology 101 — Chapter 3 Reading Block",
        eventType: "Personal",
        subjectName: "Biology",
        date: relativeIsoDate(1),
        startTime: "09:00",
        endTime: "10:00",
        description: "Personal study block for Cytoplasm and Organelles.",
        linkedRoute: "/reader/preview-resource-cell-biology",
        origin: "local-preview",
      },
    ],
  };
}

let memoryState: PreviewState | null = null;
const listeners = new Set<() => void>();

function notify() {
  for (const listener of listeners) listener();
}

/**
 * Reads preview state without writing to localStorage on initial load.
 * This preserves `localStorage.length === 0` for real-auth Playwright tests on `/learn`.
 */
export function getPreviewState(): PreviewState {
  if (typeof window === "undefined") {
    return memoryState ?? buildInitialPreviewState();
  }
  if (memoryState) return memoryState;
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (raw) {
      memoryState = { ...buildInitialPreviewState(), ...JSON.parse(raw) };
      return memoryState!;
    }
  } catch {
    // Ignore storage read restrictions.
  }
  memoryState = buildInitialPreviewState();
  return memoryState;
}

export function updatePreviewState(updater: (prev: PreviewState) => PreviewState): PreviewState {
  const current = getPreviewState();
  const next = updater(current);
  memoryState = next;
  if (typeof window !== "undefined") {
    try {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
    } catch {
      // Ignore storage quota errors.
    }
  }
  notify();
  return next;
}

export function resetPreviewStore(): PreviewState {
  memoryState = buildInitialPreviewState();
  if (typeof window !== "undefined") {
    try {
      window.localStorage.removeItem(STORAGE_KEY);
    } catch {
      // Ignore storage errors.
    }
  }
  notify();
  return memoryState;
}

export function usePreviewStore() {
  const [state, setState] = useState<PreviewState>(() => getPreviewState());
  useEffect(() => {
    const listener = () => setState(getPreviewState());
    listeners.add(listener);
    return () => {
      listeners.delete(listener);
    };
  }, []);
  return {
    state,
    update: updatePreviewState,
    reset: resetPreviewStore,
  };
}
