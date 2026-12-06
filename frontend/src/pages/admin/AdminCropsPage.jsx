import { Link } from 'react-router-dom'
import Loading from '../../components/Loading.jsx'
import { useApiGet } from '../../lib/useApiGet.js'
import { needsSource, splitList } from '../../lib/cropForm.js'
import { SEASONS, labelOf } from '../../lib/options.js'
import { rupees } from '../../lib/format.js'
import { cropIcon } from '../../lib/cropIcons.js'

export default function AdminCropsPage() {
  const { data, error, loading } = useApiGet('/api/admin/crops')

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-stone-600">
          These numbers drive the ranking. Changes apply to the next recommendation. Switch a crop off instead of deleting it.
        </p>
        <Link to="/admin/crops/new" className="rounded-md bg-green-700 px-4 py-2 text-sm font-semibold text-white shadow hover:bg-green-800">
          Add crop
        </Link>
      </div>
      <Loading loading={loading} error={error} />
      {data && (
        <div className="overflow-x-auto rounded-xl bg-white shadow-sm ring-1 ring-stone-200">
          <table className="w-full text-left text-sm">
            <thead className="bg-stone-50 text-xs uppercase text-stone-500">
              <tr>
                <th className="px-3 py-3">Crop</th>
                <th className="px-3 py-3">Seasons</th>
                <th className="px-3 py-3">Water</th>
                <th className="px-3 py-3 text-right">Cost / acre</th>
                <th className="px-3 py-3 text-right">Yield (q/acre)</th>
                <th className="px-3 py-3 text-right">Price / q</th>
                <th className="px-3 py-3 text-right">Days</th>
                <th className="px-3 py-3">Source</th>
                <th className="px-3 py-3" />
              </tr>
            </thead>
            <tbody>
              {data.map((c) => (
                <tr key={c.id} className={`border-t border-stone-100 ${c.active ? '' : 'bg-stone-50 text-stone-400'}`}>
                  <td className="px-3 py-3 font-medium">
                    <span className="mr-1.5" aria-hidden="true">{cropIcon(c.name)}</span>
                    {c.name}
                    {!c.active && <span className="ml-2 rounded-full bg-stone-200 px-2 py-0.5 text-xs text-stone-600">Off</span>}
                  </td>
                  <td className="px-3 py-3">{splitList(c.seasons).map((s) => labelOf(SEASONS, s).split(' ')[0]).join(', ')}</td>
                  <td className="px-3 py-3 capitalize">{c.waterNeed}</td>
                  <td className="px-3 py-3 text-right">{rupees(c.costPerAcre)}</td>
                  <td className="px-3 py-3 text-right">{c.yieldQPerAcre}</td>
                  <td className="px-3 py-3 text-right">{rupees(c.pricePerQ)}</td>
                  <td className="px-3 py-3 text-right">{c.durationDays}</td>
                  <td className="px-3 py-3">
                    {needsSource(c) ? (
                      <span className="rounded-full bg-amber-100 px-2 py-0.5 text-xs font-semibold text-amber-800">To verify</span>
                    ) : (
                      <span className="text-xs text-stone-600">{c.source} ({c.sourceYear})</span>
                    )}
                  </td>
                  <td className="px-3 py-3 text-right">
                    <Link to={`/admin/crops/${c.id}`} className="font-semibold text-green-700 hover:underline">Edit</Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
