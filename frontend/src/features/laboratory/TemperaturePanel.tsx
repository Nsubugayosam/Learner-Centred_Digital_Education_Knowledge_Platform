"use client";
import { useState } from "react";
import type { PanelProps } from "./Bench";

type Observed = { readings: { baseAddedMl: number; temperatureC: number }[]; acidVolumeMl: number; baseConcentrationM: number;
  baseAddedMl: number; baseAvailableMl: number; thermometerC: number; highestTemperatureC: number };

/** A 2D picture of the state the server returned. It never works out a result by itself. */
function Apparatus({ observed }: { observed: Observed }) {
  const scale = (observed.thermometerC - 15) / 20;
  const level = Math.min(1, Math.max(0, scale)) * 130;
  return <svg viewBox="0 0 200 240" role="img" className="lab-apparatus"
    aria-label={`The thermometer reads ${observed.thermometerC.toFixed(1)} degrees Celsius.`}>
    <path d="M40 90 L150 90 L138 225 L52 225 Z" fill="#fff" stroke="#4a5a5a" />
    <path d="M45 130 L145 130 L137 222 L53 222 Z" fill="#dfeef2" />
    <rect x="92" y="20" width="12" height="165" rx="6" fill="#fff" stroke="#4a5a5a" />
    <rect x="95" y={175 - level} width="6" height={level + 6} fill="#c8402f" />
    <circle cx="98" cy="190" r="10" fill="#c8402f" stroke="#4a5a5a" />
  </svg>;
}

/** Insulated cup, thermometer and a table of readings for a temperature-change experiment. */
export function TemperaturePanel({ observed: state, open, busy, act }: PanelProps) {
  const observed = state as Observed;
  const [volume, setVolume] = useState("5");
  return <>
    <Apparatus observed={observed} />
    <ul aria-label="Instruments">
      <li>Thermometer: {observed.thermometerC.toFixed(1)} °C</li>
      <li>In the cup: {observed.acidVolumeMl.toFixed(2)} mL of acid, concentration unknown</li>
      <li>Base: sodium hydroxide, {observed.baseConcentrationM.toFixed(3)} mol/L</li>
      <li>Base added: {observed.baseAddedMl} mL of {observed.baseAvailableMl} mL</li>
    </ul>
    <table aria-label="Readings">
      <thead><tr><th scope="col">Base added (mL)</th><th scope="col">Temperature (°C)</th></tr></thead>
      <tbody>{observed.readings.map(row => <tr key={row.baseAddedMl}>
        <td>{row.baseAddedMl}</td><td>{row.temperatureC.toFixed(1)}</td></tr>)}</tbody>
    </table>
    {open && <div className="form">
      <label>Volume to add (mL)<input type="number" min="1" step="1" value={volume}
        onChange={event => setVolume(event.target.value)} /></label>
      <button disabled={busy} onClick={() => act({ actionType: "ADD_BASE",
        parameters: { volumeMl: Number(volume) } })}>Add base</button>
    </div>}
  </>;
}
