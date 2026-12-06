import { useState } from 'react'
import Loading from '../../components/Loading.jsx'
import { useApiGet } from '../../lib/useApiGet.js'
import { rupees } from '../../lib/format.js'
import { IRRIGATION, SEASONS, SOILS, WATER, labelOf } from '../../lib/options.js'

const STATUS = {
  stable: { label: 'Stable', style: 'bg-green-100 text-green-800' },
  mostly_stable: { label: 'Mostly stable', style: 'bg-sky-100 text-sky-800' },
  close_call: { label: 'Close call', style: 'bg-amber-100 text-amber-800' },
  single: { label: 'Only one crop fits', style: 'bg-stone-200 text-stone-700' },
  none: { label: 'No crop fits', style: 'bg-red-100 text-red-800' },
}

export default function AdminReportsPage() {
  const [params, setParams] = useState({ areaAcres: 1, budget: 150000, irrigation: 'well' })
  const [form, setForm] = useState(params)
  const path = `/api/admin/reports/sensitivity?areaAcres=${params.areaAcres}&budget=${params.budget}&irrigation=${params.irrigation}`
  const { data, error, loading } = useApiGet(path)

  function run(e) {
    e.preventDefault()
    setParams({ areaAcres: Number(form.areaAcres) || 1, budget: Number(form.budget) || 150000, irrigation: form.irrigation })
  }

  const fits = data ? data.farms - data.counts.none : 0

  return (
    <div className="space-y-5">
      <div className="rounded-xl bg-white p-5 text-sm shadow-sm ring-1 ring-stone-200">
        <h2 className="text-lg font-bold">Sensitivity report</h2>
        <p className="mt-1 text-stone-600">
          For every combination of soil, season and water (6 × 3 × 3 = 54 farm types), SmartCrop ranks the crops with
          today's prices, then moves each of the six weights {data?.step ?? 10} points up and down (12 changes, the other
          weights adjusted so the total stays 100) and checks whether the same crop stays on top.
          Stable = top in 12 of 12; mostly stable = 9 to 11; close call = 8 or fewer.
        </p>
        <form onSubmit={run} className="mt-4 flex flex-wrap items-end gap-3">
          <label className="block">
            <span className="text-xs font-medium text-stone-600">Area (acres)</span>
            <input type="number" min="0.1" step="0.1" value={form.areaAcres} onChange={(e) => setForm({ ...form, areaAcres: e.target.value })}
              className="mt-1 block w-28 rounded-md border border-stone-300 px-2 py-1.5" />
          </label>
          <label className="block">
            <span className="text-xs font-medium text-stone-600">Budget (₹)</span>
            <input type="number" min="1000" step="1000" value={form.budget} onChange={(e) => setForm({ ...form, budget: e.target.value })}
              className="mt-1 block w-36 rounded-md border border-stone-300 px-2 py-1.5" />
          </label>
          <label className="block">
            <span className="text-xs font-medium text-stone-600">Irrigation</span>
            <select value={form.irrigation} onChange={(e) => setForm({ ...form, irrigation: e.target.value })}
              className="mt-1 block rounded-md border border-stone-300 px-2 py-1.5">
              {IRRIGATION.map((o) => <option key={o.value} value={o.value}>{o.label}</option>)}
            </select>
          </label>
          <button type="submit" className="rounded-md bg-green-700 px-4 py-2 font-semibold text-white hover:bg-green-800">Run</button>
        </form>
      </div>

      <Loading loading={loading} error={error} />
      {data && (
        <>
          <div className="grid gap-3 sm:grid-cols-5">
            {Object.entries(data.counts).map(([k, v]) => (
              <div key={k} className="rounded-xl bg-white p-4 shadow-sm ring-1 ring-stone-200">
                <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${STATUS[k].style}`}>{STATUS[k].label}</span>
                <div className="mt-2 text-2xl font-bold">{v}</div>
                <div className="text-xs text-stone-500">of {data.farms} farm types</div>
              </div>
            ))}
          </div>
          <p className="rounded-lg bg-sky-50 p-4 text-sm text-sky-900 ring-1 ring-sky-200">
            Summary for the report: with {data.areaAcres} acre(s), a budget of {rupees(data.budget)} and {labelOf(IRRIGATION, data.irrigation).toLowerCase()} irrigation,
            at least one crop fits in {fits} of {data.farms} farm types. Of these, the top crop stayed on top under all 12 weight
            changes in {data.counts.stable} ({fits ? Math.round((data.counts.stable / fits) * 100) : 0}%), and in at least 9 of 12 in{' '}
            {data.counts.stable + data.counts.mostly_stable} ({fits ? Math.round(((data.counts.stable + data.counts.mostly_stable) / fits) * 100) : 0}%).
            {data.counts.single > 0 && ` In ${data.counts.single} farm types only one crop fits, so there is nothing to compare.`}
          </p>
          <div className="overflow-x-auto rounded-xl bg-white shadow-sm ring-1 ring-stone-200">
            <table className="w-full text-left text-sm">
              <thead className="bg-stone-50 text-xs uppercase text-stone-500">
                <tr>
                  <th className="px-3 py-2">Soil</th>
                  <th className="px-3 py-2">Season</th>
                  <th className="px-3 py-2">Water</th>
                  <th className="px-3 py-2">Top crop</th>
                  <th className="px-3 py-2">Result</th>
                  <th className="px-3 py-2 text-right">Kept</th>
                  <th className="px-3 py-2 text-right">Lead</th>
                  <th className="px-3 py-2">Would win instead</th>
                </tr>
              </thead>
              <tbody>
                {data.rows.map((r) => (
                  <tr key={`${r.soil}-${r.season}-${r.water}`} className="border-t border-stone-100">
                    <td className="px-3 py-2">{labelOf(SOILS, r.soil)}</td>
                    <td className="px-3 py-2">{labelOf(SEASONS, r.season)}</td>
                    <td className="px-3 py-2">{labelOf(WATER, r.water)}</td>
                    <td className="px-3 py-2 font-medium">{r.top || '—'}</td>
                    <td className="px-3 py-2">
                      <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${STATUS[r.status].style}`}>{STATUS[r.status].label}</span>
                    </td>
                    <td className="px-3 py-2 text-right">{r.total ? `${r.kept}/${r.total}` : '—'}</td>
                    <td className="px-3 py-2 text-right">{r.total ? `${r.margin} pts` : '—'}</td>
                    <td className="px-3 py-2 text-xs text-stone-600">{r.challengers}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </div>
  )
}
