import { useEffect, useState } from 'react'
import Loading from '../../components/Loading.jsx'
import { api } from '../../lib/api.js'
import { useApiGet } from '../../lib/useApiGet.js'
import { dateIN, dateTimeIN, rupees } from '../../lib/format.js'

const STATUS_STYLE = {
  OK: 'bg-green-100 text-green-800',
  PARTIAL: 'bg-yellow-100 text-yellow-800',
  FAILED: 'bg-red-100 text-red-800',
  RUNNING: 'bg-sky-100 text-sky-800',
}

function Badge({ text, style }) {
  return <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${style}`}>{text}</span>
}

export default function AdminPricesPage() {
  const status = useApiGet('/api/admin/prices/status')
  const latest = useApiGet('/api/admin/prices/latest')
  const [message, setMessage] = useState('')
  const running = status.data?.running
  const reloadStatus = status.reload
  const reloadLatest = latest.reload

  useEffect(() => {
    if (!running) return undefined
    const timer = setInterval(() => {
      reloadStatus()
      reloadLatest()
    }, 5000)
    return () => clearInterval(timer)
  }, [running, reloadStatus, reloadLatest])

  async function fetchNow() {
    setMessage('')
    try {
      const res = await api('/api/admin/prices/refresh', { method: 'POST' })
      setMessage(res.message)
      reloadStatus()
    } catch (err) {
      setMessage(err.message)
    }
  }

  const s = status.data

  return (
    <div className="space-y-6">
      <Loading loading={status.loading} error={status.error} />
      {s && (
        <div className="space-y-4 rounded-xl bg-white p-5 shadow-sm ring-1 ring-stone-200">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="space-y-1 text-sm">
              <p>
                Source: data.gov.in, Current Daily Price of Various Commodities from Various Markets (Mandi). Fetched
                every day at 6:30 pm.
              </p>
              <p className="text-stone-600">
                {s.rows} price rows saved. Latest market date: <span className="font-semibold">{s.latestDate ? dateIN(s.latestDate) : 'none yet'}</span>.
                {!s.configured && <span className="ml-1 font-semibold text-red-700">API key missing in backend/.env.</span>}
              </p>
            </div>
            <button
              type="button"
              onClick={fetchNow}
              disabled={running || !s.configured}
              className="rounded-md bg-green-700 px-4 py-2 text-sm font-semibold text-white shadow hover:bg-green-800 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {running ? 'Fetching...' : 'Fetch prices now'}
            </button>
          </div>
          {message && <p className="rounded-md bg-sky-50 p-3 text-sm text-sky-900 ring-1 ring-sky-200">{message}</p>}
          {s.recentRuns.length > 0 && (
            <table className="w-full text-left text-sm">
              <thead className="text-xs uppercase text-stone-500">
                <tr>
                  <th className="py-2">Started</th>
                  <th className="py-2">By</th>
                  <th className="py-2">Status</th>
                  <th className="py-2 text-right">Rows</th>
                  <th className="py-2 pl-4">Message</th>
                </tr>
              </thead>
              <tbody>
                {s.recentRuns.map((r) => (
                  <tr key={r.id} className="border-t border-stone-100">
                    <td className="py-2">{dateTimeIN(r.startedAt)}</td>
                    <td className="py-2 capitalize">{r.runTrigger}</td>
                    <td className="py-2"><Badge text={r.status} style={STATUS_STYLE[r.status] ?? STATUS_STYLE.FAILED} /></td>
                    <td className="py-2 text-right">{r.recordsSaved}</td>
                    <td className="py-2 pl-4 text-stone-600">{r.message}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <Loading loading={latest.loading} error={latest.error} />
      {latest.data && (
        <div className="overflow-x-auto rounded-xl bg-white shadow-sm ring-1 ring-stone-200">
          <table className="w-full text-left text-sm">
            <thead className="bg-stone-50 text-xs uppercase text-stone-500">
              <tr>
                <th className="px-3 py-3">Crop</th>
                <th className="px-3 py-3">Mandi names</th>
                <th className="px-3 py-3 text-right">Indicative / q</th>
                <th className="px-3 py-3 text-right">Mandi median / q</th>
                <th className="px-3 py-3">From</th>
              </tr>
            </thead>
            <tbody>
              {latest.data.map((c) => {
                const q = c.quote
                const live = q && q.basis !== 'indicative'
                return (
                  <tr key={c.crop} className={`border-t border-stone-100 ${c.active ? '' : 'text-stone-400'}`}>
                    <td className="px-3 py-3 font-medium">{c.crop}</td>
                    <td className="px-3 py-3 text-xs text-stone-600">{(c.marketNames ?? '').split('|').join(', ') || '—'}</td>
                    <td className="px-3 py-3 text-right">{rupees(c.indicativePrice)}</td>
                    <td className="px-3 py-3 text-right font-semibold">{live ? rupees(q.pricePerQ) : '—'}</td>
                    <td className="px-3 py-3 text-xs">
                      {live ? `${q.label}, ${dateIN(q.date)} (${q.markets} markets)` : <Badge text="No recent mandi price" style="bg-amber-100 text-amber-800" />}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
