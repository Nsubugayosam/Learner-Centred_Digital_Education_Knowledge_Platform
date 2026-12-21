"use client";
import type { PanelProps } from "./Bench";

type Flame = "CRIMSON" | "YELLOW" | "LILAC" | "ORANGE_RED" | "GREEN" | "MIXED";
type Observed = { samples: { label: string; flame: Flame | null }[]; loopClean: boolean; flame: Flame | null };

const FLAME_FILL: Record<Flame, string> = { CRIMSON: "#b3123f", YELLOW: "#f4c20d", LILAC: "#b48ad6",
  ORANGE_RED: "#e8622c", GREEN: "#2f9e5b", MIXED: "#c79a4a" };
const FLAME_WORD: Record<Flame, string> = { CRIMSON: "crimson", YELLOW: "yellow", LILAC: "lilac",
  ORANGE_RED: "orange-red", GREEN: "green", MIXED: "mixed colours" };

/** A 2D picture of the state the server returned; the colour is always also given in words. */
function Apparatus({ flame }: { flame: Flame | null }) {
  const fill = flame ? FLAME_FILL[flame] : "#9cc4e8";
  return <svg viewBox="0 0 200 240" role="img" className="lab-apparatus"
    aria-label={flame ? `The flame shows ${FLAME_WORD[flame]}.` : "The flame is pale blue, with no sample in it."}>
    <path d="M100 30 C126 74 136 96 124 124 C118 140 82 140 76 124 C64 96 74 74 100 30 Z" fill={fill} />
    <path d="M100 86 C110 104 112 114 106 126 C102 132 98 132 94 126 C88 114 90 104 100 86 Z" fill="#fff" opacity="0.55" />
    <rect x="90" y="136" width="20" height="70" fill="#7a8a8a" stroke="#4a5a5a" />
    <rect x="60" y="206" width="80" height="14" rx="3" fill="#4a5a5a" />
  </svg>;
}

/** Burner, wire loop and labelled samples for a flame test. */
export function FlameTestPanel({ observed: state, open, busy, act }: PanelProps) {
  const observed = state as Observed;
  return <>
    <Apparatus flame={observed.flame} />
    <ul aria-label="Instruments">
      <li>Flame: {observed.flame ? FLAME_WORD[observed.flame] : "pale blue, no sample"}</li>
      <li>Wire loop: {observed.loopClean ? "clean" : "not clean"}</li>
    </ul>
    <ul aria-label="Samples">{observed.samples.map(sample => <li key={sample.label}>
      Sample {sample.label}: {sample.flame ? FLAME_WORD[sample.flame] : "not tested"}</li>)}</ul>
    {open && <div className="form">
      <button className="secondary" disabled={busy || observed.loopClean}
        onClick={() => act({ actionType: "CLEAN_LOOP" })}>Clean the loop</button>
      {observed.samples.map(sample => <button key={sample.label} disabled={busy}
        onClick={() => act({ actionType: "TEST_SAMPLE", parameters: { sample: sample.label } })}>
        Test sample {sample.label}</button>)}
    </div>}
  </>;
}
