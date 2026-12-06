import { useState } from 'react'
import { api } from '../lib/api.js'
import { Link } from 'react-router-dom'
import RatingBadge from '../components/RatingBadge.jsx'
import { IRRIGATION, SEASONS, SOILS, WATER, labelOf } from '../lib/options.js'
import { dateIN, rupees } from '../lib/format.js'
import { cropIcon } from '../lib/cropIcons.js'

const RISK_STYLE = {
  low: 'bg-green-50 text-green-800 ring-green-200',
  medium: 'bg-yellow-50 text-yellow-800 ring-yellow-200',
  high: 'bg-red-50 text-red-800 ring-red-200',
}

const BAR_STYLE = { green: 'bg-green-500', yellow: 'bg-yellow-400', red: 'bg-red-500' }

function loadLast() {
  try {
    return JSON.parse(sessionStorage.getItem('smartcrop_last'))
  } catch {
    return null
  }
}

function Stat({ label, value, note }) {
  return (
    <div className="rounded-lg bg-stone-50 p-3">
      <div className="text-xs text-stone-500">{label}</div>
      <div className="font-semibold text-stone-800">{value}</div>
      {note && <div className="text-xs text-stone-500">{note}</div>}
    </div>
  )
}

const SENS_STYLE = {
  stable: 'bg-green-50 text-green-900 ring-green-200',
  mostly_stable: 'bg-sky-50 text-sky-900 ring-sky-200',
  close_call: 'bg-amber-50 text-amber-900 ring-amber-200',
  single: 'bg-stone-50 text-stone-700 ring-stone-200',
}

const SENS_TITLE = {
  stable: 'Stable result',
  mostly_stable: 'Mostly stable result',
  close_call: 'Close call',
  single: 'Only one crop fits',
}

function SensitivityNote({ sensitivity }) {
  if (!sensitivity) return null
  return (
    <p className={`rounded-lg p-3 text-sm ring-1 ${SENS_STYLE[sensitivity.status] ?? SENS_STYLE.single}`}>
      <span className="font-semibold">{SENS_TITLE[sensitivity.status] ?? 'Check'}:</span> {sensitivity.message}
    </p>
  )
}

function NoFitNotice({ input, result }) {
  if (result.feasibleCount > 0) return null
  const counts = {}
  for (const crop of result.results) {
    for (const b of crop.blockers) counts[b.tag] = (counts[b.tag] || 0) + 1
  }
  const [topTag, topCount] = Object.entries(counts).sort((a, b) => b[1] - a[1])[0] ?? ['', 0]
  const perAcre = Number(input.budget) / Number(input.areaAcres)

  return (
    <div className="rounded-lg bg-red-50 p-4 text-sm text-red-900 ring-1 ring-red-200">
      <p className="font-semibold">No crop fits all your limits right now.</p>
      {topTag && <p className="mt-1">Most common reason: {topTag} ({topCount} of {result.totalCrops} crops).</p>}
      {topTag === 'Over budget' && (
        <p className="mt-1">
          Your budget is about {rupees(perAcre)} per acre. Each card shows how many acres your budget can cover,
          or try a smaller area.
        </p>
      )}
      {topTag === 'Wrong season' && <p className="mt-1">Try another season.</p>}
      {topTag === 'Not enough water' && <p className="mt-1">Try a crop that needs less water, or add irrigation.</p>}
      <p className="mt-1">The crops below are still ranked by score, so you can see the closest options.</p>
    </div>
  )
}

const BASIS_STYLE = {
  district: 'bg-green-100 text-green-800',
  state: 'bg-sky-100 text-sky-800',
  india: 'bg-sky-100 text-sky-800',
  indicative: 'bg-amber-100 text-amber-800',
}

const BASIS_LABEL = { district: 'Your district', state: 'State', india: 'India', indicative: 'Indicative' }

function PriceLine({ quote }) {
  if (!quote) return null
  const markets = quote.markets ? ` (${quote.markets} ${quote.markets === 1 ? 'market' : 'markets'})` : ''
  const date = quote.date ? `, ${dateIN(quote.date)}` : ''
  return (
    <p className="mt-2 flex flex-wrap items-center gap-2 text-xs text-stone-600">
      <span className={`rounded-full px-2 py-0.5 font-semibold ${BASIS_STYLE[quote.basis] ?? BASIS_STYLE.indicative}`}>
        {BASIS_LABEL[quote.basis] ?? quote.basis} price
      </span>
      {rupees(quote.pricePerQ)} per quintal from {quote.label}{date}{markets}.
    </p>
  )
}

function ExplainBox({ input, crop }) {
  const [state, setState] = useState({ busy: false, text: '', error: '' })

  async function load() {
    setState({ busy: true, text: '', error: '' })
    try {
      const res = await api('/api/explain', {
        method: 'POST',
        body: { farm: { ...input, areaAcres: Number(input.areaAcres), budget: Number(input.budget) }, crop },
      })
      setState({ busy: false, text: res.text, error: '' })
    } catch (err) {
      setState({ busy: false, text: '', error: err.message })
    }
  }

  if (!state.text && !state.busy && !state.error) {
    return (
      <button type="button" onClick={load} className="text-sm font-semibold text-green-700 hover:underline">
        Explain in simple words
      </button>
    )
  }
  return (
    <div className="mt-3 w-full rounded-lg bg-green-50 p-4 text-sm text-stone-800 ring-1 ring-green-200">
      {state.busy && <p className="text-stone-500">Writing an explanation...</p>}
      {state.error && <p className="text-red-700">{state.error}</p>}
      {state.text && (
        <>
          <p className="whitespace-pre-line">{state.text}</p>
          <p className="mt-2 text-xs text-stone-500">
            Written by AI (Google Gemini) from the numbers on this card. The score itself comes from the SmartCrop formula.
          </p>
        </>
      )}
    </div>
  )
}

function CropCard({ crop, quote, input }) {
  const [open, setOpen] = useState(false)
  const e = crop.economics

  return (
    <article className={`rounded-xl bg-white p-5 shadow-sm ring-1 ${crop.feasible ? 'ring-stone-200' : 'ring-red-200'}`}>
      <div className="flex flex-wrap items-center gap-3">
        <span className="flex h-9 w-9 items-center justify-center rounded-full bg-stone-100 font-bold text-stone-700">
          {crop.rank}
        </span>
        <span className="text-3xl" aria-hidden="true">{cropIcon(crop.name)}</span>
        <h2 className="text-lg font-bold">{crop.name}</h2>
        <span className="text-lg font-semibold text-stone-600">{crop.score}/100</span>
        <RatingBadge rating={crop.rating} label={crop.feasible ? undefined : 'Not possible now'} />
        {crop.blockers.map((b) => (
          <span key={b.key} className="rounded-full bg-red-600 px-2.5 py-0.5 text-xs font-semibold text-white">{b.tag}</span>
        ))}
      </div>

      <p className="mt-3 text-sm text-stone-700">{crop.summary}</p>
      {crop.blockers.length > 0 && (
        <ul className="mt-2 space-y-1 text-sm text-red-700">
          {crop.blockers.map((b) => <li key={b.key}>• {b.reason}</li>)}
        </ul>
      )}

      <div className="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-4">
        <Stat label="Total cost" value={rupees(e.cost)} />
        <Stat label="Expected income" value={rupees(e.revenue)} note={`${e.yieldQuintals} quintals × ${rupees(e.pricePerQuintal)}`} />
        <Stat label="Expected profit" value={rupees(e.profit)} note={`₹${e.returnPerRupee} per ₹1 spent`} />
        <Stat label="Profit range" value={`${rupees(e.profitLow)} to ${rupees(e.profitHigh)}`} note={`If price moves ±${e.priceSwingPct}%`} />
      </div>

      <PriceLine quote={quote} />

      <div className="mt-3 flex flex-wrap items-center gap-2 text-xs">
        <span className="text-stone-500">Risks:</span>
        {Object.entries(crop.risk).map(([key, r]) => (
          <span key={key} title={r.reason} className={`rounded-full px-2 py-0.5 font-medium capitalize ring-1 ${RISK_STYLE[r.level]}`}>
            {key}: {r.level}
          </span>
        ))}
        <span className="text-stone-500">· About {crop.durationDays} days from sowing to harvest</span>
      </div>

      <div className="mt-4 flex flex-wrap items-start gap-x-6 gap-y-2">
        <button type="button" onClick={() => setOpen(!open)} className="text-sm font-semibold text-green-700 hover:underline">
          {open ? 'Hide details' : 'Why this score?'}
        </button>
        {crop.feasible ? (
          <Link to={`/plan/${encodeURIComponent(crop.name)}`} className="text-sm font-semibold text-green-700 hover:underline">
            Cultivation plan →
          </Link>
        ) : (
          <span className="text-sm text-stone-400">Cultivation plan: fix the red limit first</span>
        )}
        <ExplainBox input={input} crop={crop.name} />
      </div>

      {open && (
        <div className="mt-3 space-y-3">
          {crop.factors.map((f) => (
            <div key={f.key}>
              <div className="flex items-baseline justify-between text-sm">
                <span className="font-medium">{f.label} <span className="text-stone-400">(weight {f.weight})</span></span>
                <span className="text-stone-600">{f.score}/100 → {f.points} points</span>
              </div>
              <div className="mt-1 h-2 rounded-full bg-stone-100">
                <div className={`h-2 rounded-full ${BAR_STYLE[f.rating]}`} style={{ width: `${f.score}%` }} />
              </div>
              <p className="mt-1 text-xs text-stone-600">{f.reason}</p>
            </div>
          ))}
          <ul className="space-y-1 rounded-lg bg-stone-50 p-3 text-xs text-stone-600">
            {Object.entries(crop.risk).map(([key, r]) => (
              <li key={key}><span className="font-semibold capitalize">{key} risk ({r.level}):</span> {r.reason}</li>
            ))}
          </ul>
        </div>
      )}
    </article>
  )
}

export default function ResultsPage() {
  const [last] = useState(loadLast)

  if (!last?.result) {
    return (
      <div className="text-center">
        <p className="text-stone-600">No results yet.</p>
        <Link to="/farm" className="mt-4 inline-block font-semibold text-green-700 hover:underline">Enter your farm details</Link>
      </div>
    )
  }

  const { input, result } = last
  const chips = [
    `${labelOf(SOILS, input.soil)} soil`,
    labelOf(SEASONS, input.season),
    `${labelOf(WATER, input.water)} water`,
    labelOf(IRRIGATION, input.irrigation),
    `${input.areaAcres} acres`,
    `Budget ${rupees(Number(input.budget))}`,
  ]
  if (input.district) chips.push(`${input.district} district`)
  if (input.village) chips.push(input.village)

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold">Crops for your farm</h1>
          <p className="mt-1 text-stone-600">
            {result.feasibleCount > 0
              ? `${result.feasibleCount} of ${result.totalCrops} crops fit your farm. They are listed first, best score first.`
              : `None of the ${result.totalCrops} crops fits all your limits.`}
          </p>
        </div>
        <Link to="/farm" className="rounded-md bg-white px-4 py-2 text-sm font-semibold text-green-800 shadow-sm ring-1 ring-stone-300 hover:bg-stone-50">
          Change farm details
        </Link>
      </div>

      <div className="flex flex-wrap gap-2">
        {chips.map((c) => (
          <span key={c} className="rounded-full bg-green-50 px-3 py-1 text-sm text-green-800 ring-1 ring-green-200">{c}</span>
        ))}
      </div>

      <NoFitNotice input={input} result={result} />
      <SensitivityNote sensitivity={result.sensitivity} />

      <div className="space-y-1 rounded-lg bg-sky-50 p-3 text-sm text-sky-900 ring-1 ring-sky-200">
        <p>{result.weatherNote}</p>
        {result.priceNote && <p>{result.priceNote}</p>}
      </div>

      <div className="space-y-4">
        {result.results.map((crop) => <CropCard key={crop.name} crop={crop} quote={result.prices?.[crop.name]} input={input} />)}
      </div>

      <p className="rounded-lg bg-amber-50 p-4 text-sm text-amber-900 ring-1 ring-amber-200">{result.disclaimer}</p>
    </div>
  )
}
