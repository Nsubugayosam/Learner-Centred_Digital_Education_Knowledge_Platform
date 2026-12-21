"use client";
import { useState } from "react";
import type { PanelProps } from "./Bench";

type Observed = { buretteReadingMl: number; buretteCapacityMl: number; acidVolumeMl: number; baseConcentrationM: number;
  indicatorAdded: boolean; colour: "COLOURLESS" | "PALE_PINK" | "PINK"; phMeterReading: number };

const FLASK_FILL = { COLOURLESS: "#dfeef2", PALE_PINK: "#f6cfe0", PINK: "#e0559b" };
const COLOUR_WORD = { COLOURLESS: "colourless", PALE_PINK: "pale pink", PINK: "pink" };

/** A 2D picture of the state the server returned. It never works out a result by itself. */
function Apparatus({ observed }: { observed: Observed }) {
  const remaining = 1 - observed.buretteReadingMl / observed.buretteCapacityMl;
  return <svg viewBox="0 0 200 300" role="img" className="lab-apparatus"
    aria-label={`Burette reads ${observed.buretteReadingMl.toFixed(2)} millilitres. The solution is ${COLOUR_WORD[observed.colour]}.`}>
    <rect x="92" y="10" width="16" height="170" fill="#fff" stroke="#4a5a5a" />
    <rect x="93" y={11 + (1 - remaining) * 168} width="14" height={remaining * 168} fill="#cfe3f4" />
    {[0, 10, 20, 30, 40, 50].map(mark => <g key={mark}>
      <line x1="108" x2="116" y1={11 + mark / 50 * 168} y2={11 + mark / 50 * 168} stroke="#4a5a5a" />
      <text x="120" y={15 + mark / 50 * 168} fontSize="9" fill="#4a5a5a">{mark}</text></g>)}
    <path d="M96 180 L104 180 L101 200 L99 200 Z" fill="#4a5a5a" />
    <path d="M85 215 L115 215 L115 235 L160 285 L40 285 L85 235 Z" fill="#fff" stroke="#4a5a5a" />
    <path d="M70 252 L130 252 L155 282 L45 282 Z" fill={FLASK_FILL[observed.colour]} />
  </svg>;
}

/** Burette, flask and pH meter for a titration. */
export function TitrationPanel({ observed: state, open, busy, act }: PanelProps) {
  const observed = state as Observed;
  const [volume, setVolume] = useState("1.00");
  return <>
    <Apparatus observed={observed} />
    <ul aria-label="Instruments">
      <li>Burette reading: {observed.buretteReadingMl.toFixed(2)} mL</li>
      <li>Solution colour: {COLOUR_WORD[observed.colour]}</li>
      <li>pH meter: {observed.phMeterReading.toFixed(2)}</li>
      <li>In the flask: {observed.acidVolumeMl.toFixed(2)} mL of acid, concentration unknown</li>
      <li>In the burette: sodium hydroxide, {observed.baseConcentrationM.toFixed(3)} mol/L</li>
    </ul>
    {open && <div className="form">
      <button className="secondary" disabled={busy || observed.indicatorAdded}
        onClick={() => act({ actionType: "ADD_INDICATOR" })}>Add indicator</button>
      <label>Volume to add (mL)<input type="number" min="0.05" step="0.05" value={volume}
        onChange={event => setVolume(event.target.value)} /></label>
      <button disabled={busy} onClick={() => act({ actionType: "ADD_TITRANT",
        parameters: { volumeMl: Number(volume) } })}>Add from burette</button>
    </div>}
  </>;
}
