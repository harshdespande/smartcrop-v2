import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api } from '../lib/api.js'
import { dateIN, rupees } from '../lib/format.js'
import { ErrorBox } from '../components/FormField.jsx'
import { cropIcon } from '../lib/cropIcons.js'

const STAGE_COLOR = {
  prep: 'bg-amber-400',
  sow: 'bg-green-600',
  weed: 'bg-lime-500',
  feed: 'bg-emerald-500',
  water: 'bg-sky-400',
  protect: 'bg-rose-400',
  harvest: 'bg-orange-500',
}

function loadInput() {
  try {
    return JSON.parse(sessionStorage.getItem('smartcrop_last'))?.input ?? null
  } catch {
    return null
  }
}

function dayLabel(d) {
  if (d === 0) return 'sowing day'
  return d < 0 ? `${-d} days before sowing` : `day ${d}`
}

export default function PlanPage() {
  const { crop } = useParams()
  const [input] = useState(loadInput)
  const [sowingDate, setSowingDate] = useState('')
  const [state, setState] = useState({ key: null, plan: null, error: '' })
  const key = `${crop}|${sowingDate}`

  useEffect(() => {
    if (!input) return undefined
    let alive = true
    api('/api/plan', {
      method: 'POST',
      body: {
        crop,
        areaAcres: Number(input.areaAcres),
        irrigation: input.irrigation,
        season: input.season,
        sowingDate: sowingDate || null,
      },
    })
      .then((plan) => alive && setState({ key, plan, error: '' }))
      .catch((err) => alive && setState({ key, plan: null, error: err.message }))
    return () => {
      alive = false
    }
  }, [crop, input, sowingDate, key])

  if (!input) {
    return (
      <div className="text-center">
        <p className="text-stone-600">Enter your farm details first.</p>
        <Link to="/farm" className="mt-4 inline-block font-semibold text-green-700 hover:underline">Check my farm</Link>
      </div>
    )
  }

  const plan = state.plan
  const loading = state.key !== key
  const minDay = plan ? Math.min(...plan.stages.map((s) => s.startDay)) : 0
  const span = plan ? plan.durationDays - minDay : 1
  const pct = (d) => `${((d - minDay) / span) * 100}%`

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <Link to="/results" className="text-sm font-semibold text-green-700 hover:underline print:hidden">← Back to results</Link>
          <h1 className="mt-1 text-2xl font-bold"><span aria-hidden="true">{cropIcon(plan?.crop ?? crop)}</span> Cultivation plan: {plan?.crop ?? crop}</h1>
          {plan && (
            <p className="mt-1 text-stone-600">
              {plan.areaAcres} acres · total cost {rupees(plan.totalCost)} · about {plan.durationDays} days from sowing to harvest
            </p>
          )}
        </div>
        <button type="button" onClick={() => window.print()}
          className="rounded-md bg-white px-4 py-2 text-sm font-semibold text-green-800 shadow-sm ring-1 ring-stone-300 hover:bg-stone-50 print:hidden">
          Print plan
        </button>
      </div>

      <div className="flex flex-wrap items-end gap-6 rounded-xl bg-white p-5 shadow-sm ring-1 ring-stone-200">
        <label className="block">
          <span className="text-sm font-medium text-stone-700">Sowing (or transplanting) date</span>
          <input type="date" value={sowingDate || plan?.sowingDate || ''} onChange={(e) => setSowingDate(e.target.value)}
            className="mt-1 block rounded-md border border-stone-300 px-3 py-2 shadow-sm focus:border-green-600 focus:outline-none focus:ring-1 focus:ring-green-600" />
        </label>
        {plan && (
          <div className="text-sm">
            <p className="text-stone-500">Expected harvest</p>
            <p className="text-lg font-semibold">{dateIN(plan.harvestDate)}</p>
          </div>
        )}
        {loading && <p className="text-sm text-stone-500">Updating plan...</p>}
      </div>

      <ErrorBox message={state.error} />
      {plan?.warning && (
        <p className="rounded-lg bg-amber-50 p-4 text-sm font-medium text-amber-900 ring-1 ring-amber-300">⚠ {plan.warning}</p>
      )}

      {plan && (
        <>
          <div className="rounded-xl bg-white p-5 shadow-sm ring-1 ring-stone-200">
            <h2 className="font-semibold">Timeline</h2>
            <div className="mt-4 space-y-2">
              {plan.stages.map((s) => (
                <div key={s.key} className="grid grid-cols-[9rem_1fr] items-center gap-3 text-sm">
                  <span className="truncate text-stone-700">{s.title}</span>
                  <div className="relative h-5 rounded bg-stone-100">
                    <div className={`absolute h-5 rounded ${STAGE_COLOR[s.key] ?? 'bg-stone-400'}`}
                      style={{ left: pct(s.startDay), width: `max(4px, calc(${pct(s.endDay)} - ${pct(s.startDay)}))` }} />
                  </div>
                </div>
              ))}
              <div className="grid grid-cols-[9rem_1fr] gap-3 text-xs text-stone-500">
                <span />
                <div className="flex justify-between">
                  <span>{dateIN(plan.stages[0].startDate)}</span>
                  <span>Sowing {dateIN(plan.sowingDate)}</span>
                  <span>{dateIN(plan.harvestDate)}</span>
                </div>
              </div>
            </div>
          </div>

          <div className="overflow-x-auto rounded-xl bg-white shadow-sm ring-1 ring-stone-200">
            <table className="w-full text-left text-sm">
              <thead className="bg-stone-50 text-xs uppercase text-stone-500">
                <tr>
                  <th className="px-4 py-3">Stage</th>
                  <th className="px-4 py-3">When</th>
                  <th className="px-4 py-3">What to do</th>
                  <th className="px-4 py-3 text-right">Cost</th>
                </tr>
              </thead>
              <tbody>
                {plan.stages.map((s) => (
                  <tr key={s.key} className="border-t border-stone-100 align-top">
                    <td className="px-4 py-3 font-medium">
                      <span className={`mr-2 inline-block h-2.5 w-2.5 rounded-full ${STAGE_COLOR[s.key] ?? 'bg-stone-400'}`} />
                      {s.title}
                    </td>
                    <td className="whitespace-nowrap px-4 py-3">
                      {dateIN(s.startDate)} to {dateIN(s.endDate)}
                      <div className="text-xs text-stone-500">{dayLabel(s.startDay)} to {dayLabel(s.endDay)}</div>
                    </td>
                    <td className="px-4 py-3 text-stone-700">{s.note}</td>
                    <td className="whitespace-nowrap px-4 py-3 text-right">
                      {rupees(s.cost)}
                      <div className="text-xs text-stone-500">{s.sharePct}% of cost</div>
                    </td>
                  </tr>
                ))}
                <tr className="border-t-2 border-stone-200 font-semibold">
                  <td className="px-4 py-3" colSpan={3}>Total</td>
                  <td className="px-4 py-3 text-right">{rupees(plan.totalCost)}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <p className="rounded-lg bg-amber-50 p-4 text-sm text-amber-900 ring-1 ring-amber-200">{plan.note}</p>
        </>
      )}
    </div>
  )
}
