"use client";
import { type ComponentType, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { api } from "@/lib/api/client";
import { useApi } from "@/lib/api/useApi";
import { Feedback } from "@/components/Feedback";
import { Explain } from "./Explain";
import { FlameTestPanel } from "./FlameTestPanel";
import { TemperaturePanel } from "./TemperaturePanel";
import { TitrationPanel } from "./TitrationPanel";

type Measurement = { quantity: string; value: number; unit: string };
type Reading = { quantity: string; unit: string; label: string };
type Attempt = { attemptId: string; experimentId: string; modelKey: string; title: string; objective: string;
  safetyNote: string; procedure: string[]; conceptIds?: string[]; mode: "LEARNER" | "REVIEW";
  status: "STARTED" | "COMPLETED"; observed: unknown; readings: Reading[]; remaining: string[];
  measurements: Measurement[]; observations: string[]; analysis?: string; reflection?: string;
  conclusion?: string };
type Started = { attemptId: string };

/** What every experiment's panel receives: the server's state, and a way to ask it to act. */
export type PanelProps = { observed: unknown; open: boolean; busy: boolean;
  act: (action: { actionType: string; parameters?: unknown }) => void };

const PANELS: Record<string, ComponentType<PanelProps>> = {
  "strong-acid-strong-base-titration": TitrationPanel, "metal-ion-flame-test": FlameTestPanel,
  "neutralisation-temperature-change": TemperaturePanel };

function ReadingForm({ reading, busy, record }: { reading: Reading; busy: boolean;
  record: (reading: Reading, value: number) => Promise<boolean> }) {
  const [value, setValue] = useState("");
  return <form className="form" onSubmit={async event => { event.preventDefault();
    if (await record(reading, Number(value))) setValue(""); }}>
    <label>{reading.label} ({reading.unit})<input type="number" step="0.01" min="0" required value={value}
      onChange={event => setValue(event.target.value)} /></label>
    <button className="secondary" disabled={busy}>Record {reading.label.toLowerCase()}</button>
  </form>;
}

/** The practical bench: the learner acts, the scientific model answers, the screen shows it. */
export function Bench({ attemptId }: { attemptId: string }) {
  const router = useRouter();
  const route = `laboratory/attempts/${attemptId}`;
  const attempt = useApi<Attempt>(route);
  const [observation, setObservation] = useState("");
  const [analysis, setAnalysis] = useState("");
  const [reflection, setReflection] = useState("");
  const [conclusion, setConclusion] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function send(path: string, body: unknown) {
    setBusy(true); setError("");
    try { await api(`${route}/${path}`, "POST", body); attempt.reload(); return true; }
    catch (cause) { setError(cause instanceof Error ? cause.message : "That did not work. Please try again."); return false; }
    finally { setBusy(false); }
  }

  async function repeatExperiment(experimentId: string) {
    setBusy(true); setError("");
    try {
      const next = await api<Started>(`laboratory/experiments/${experimentId}/attempts`, "POST");
      router.push(`/laboratory/attempts/${next.attemptId}`);
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "That did not work. Please try again.");
    } finally { setBusy(false); }
  }

  const data = attempt.data;
  const open = data?.status === "STARTED";
  const Panel = data ? PANELS[data.modelKey] : undefined;
  const label = (quantity: string) => data?.readings.find(item => item.quantity === quantity)?.label ?? quantity;
  return <div className="page-shell">
    <Link className="back" href="/laboratory">← Laboratory</Link>
    <header className="page-header">
      <div>
        <p className="eyebrow">Virtual Laboratory · Authoritative Scientific Simulation</p>
        <h1>{data?.title ?? "Laboratory bench"}</h1>
      </div>
      {data && <span className={`badge ${data.status === "COMPLETED" ? "status-completed" : "status-active"}`}>
        {data.status === "COMPLETED" ? "Completed" : "Bench Active"}
      </span>}
    </header>
    <Feedback loading={attempt.loading} error={attempt.error?.message} />
    {data?.mode === "REVIEW" && <p className="notice">Reviewer trial run: this is not recorded as learning.</p>}
    {error && <p role="alert" className="notice">{error}</p>}
    {data && <>
      <div className="bench-grid">
        <div>
          <section className="panel" aria-label="Before you start">
            <h2>Before you start</h2>
            <p>{data.objective}</p>
            <p className="muted">{data.safetyNote}</p>
            {data.conceptIds && data.conceptIds.length > 0 && <p className="muted">Linked concepts: {data.conceptIds.map((id, i) =>
              <span key={id}>{i > 0 && ", "}<Link href={`/concepts/${id}`}>Concept {i + 1}</Link></span>)}</p>}
            <ol aria-label="Procedure">{data.procedure.map(step => <li key={step}>{step}</li>)}</ol>
          </section>
          <section className="panel" aria-label="Apparatus">
            <h2>Apparatus</h2>
            {Panel ? <Panel observed={data.observed} open={open} busy={busy} act={action => void send("actions", action)} />
              : <p className="notice">This experiment cannot be shown here yet.</p>}
          </section>
        </div>

        <div>
          <section className="panel" aria-label="Your record">
            <h2>Your record</h2>
            {data.measurements.length > 0 && <ul aria-label="Measurements">{data.measurements.map((item, index) =>
              <li key={index}>{label(item.quantity)}: {item.value} {item.unit}</li>)}</ul>}
            {data.observations.length > 0 && <ul aria-label="Observations">{data.observations.map((item, index) =>
              <li key={index}>{item}</li>)}</ul>}
            {data.analysis && <p aria-label="Saved analysis"><strong>Calculations and analysis:</strong> {data.analysis}</p>}
            {data.reflection && <p aria-label="Saved reflection"><strong>Reflection:</strong> {data.reflection}</p>}
            {open && <>
              {data.readings.map(reading => <ReadingForm key={reading.quantity} reading={reading} busy={busy}
                record={(item, value) => send("measurements", { quantity: item.quantity, value, unit: item.unit })} />)}
              <form className="form" onSubmit={async event => { event.preventDefault();
                if (await send("observations", { text: observation })) setObservation(""); }}>
                <label>What did you observe?<textarea required maxLength={1000} value={observation}
                  onChange={event => setObservation(event.target.value)} /></label>
                <button className="secondary" disabled={busy}>Save observation</button>
              </form>
              <form className="form" onSubmit={async event => { event.preventDefault();
                if (await send("notebook", { analysis, reflection })) { setAnalysis(""); setReflection(""); } }}>
                <label>Calculations and analysis<textarea maxLength={2000} value={analysis}
                  onChange={event => setAnalysis(event.target.value)} /></label>
                <label>Reflection<textarea maxLength={2000} value={reflection}
                  onChange={event => setReflection(event.target.value)} /></label>
                <button className="secondary" disabled={busy}>Save notebook notes</button>
              </form>
              {data.remaining.length > 0 && <ul aria-label="Still to do">{data.remaining.map(item => <li key={item}>{item}</li>)}</ul>}
              <form className="form" onSubmit={event => { event.preventDefault(); void send("complete", { conclusion }); }}>
                <label>Your conclusion<textarea required maxLength={2000} value={conclusion}
                  onChange={event => setConclusion(event.target.value)} /></label>
                <button disabled={busy}>Finish experiment</button>
              </form>
            </>}
            {data.status === "COMPLETED" && <>
              <p role="status" className="feedback-banner">Experiment finished. Your conclusion: {data.conclusion}</p>
              {data.mode === "LEARNER" && <button className="secondary" disabled={busy}
                onClick={() => void repeatExperiment(data.experimentId)}>Start another attempt</button>}
            </>}
          </section>
          <Explain attemptId={attemptId} />
        </div>
      </div>
    </>}
  </div>;
}
