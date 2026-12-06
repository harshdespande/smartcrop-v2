import { Link } from 'react-router-dom'
import Loading from '../../components/Loading.jsx'
import { useApiGet } from '../../lib/useApiGet.js'

function Card({ title, value, note, to }) {
  return (
    <Link to={to} className="block rounded-xl bg-white p-5 shadow-sm ring-1 ring-stone-200 hover:ring-green-400">
      <div className="text-sm text-stone-500">{title}</div>
      <div className="mt-1 text-3xl font-bold text-stone-800">{value}</div>
      {note && <div className="mt-1 text-xs text-stone-500">{note}</div>}
    </Link>
  )
}

export default function AdminOverviewPage() {
  const { data, error, loading } = useApiGet('/api/admin/stats')

  return (
    <div className="space-y-6">
      <Loading loading={loading} error={error} />
      {data && (
        <>
          <div className="grid gap-4 sm:grid-cols-3">
            <Card title="Users" value={data.users} note={`${data.farmers} farmers, ${data.admins} admin`} to="/admin/users" />
            <Card title="Crops in use" value={`${data.activeCrops} / ${data.crops}`} note="Switched-off crops are not ranked" to="/admin/crops" />
            <Card title="Crops to verify" value={data.cropsToVerify} note="Missing a source or year" to="/admin/crops" />
          </div>
          {data.cropsToVerify > 0 && (
            <p className="rounded-lg bg-amber-50 p-4 text-sm text-amber-900 ring-1 ring-amber-200">
              {data.cropsToVerify} crops still use indicative numbers with no source. Open each crop, check cost,
              yield and price against a trusted source (for example a state agriculture department or university
              publication), and fill in the source and year.
            </p>
          )}
        </>
      )}
    </div>
  )
}
