import Loading from '../../components/Loading.jsx'
import { useApiGet } from '../../lib/useApiGet.js'
import { dateTimeIN } from '../../lib/format.js'

export default function AdminChatLogPage() {
  const { data, error, loading, reload } = useApiGet('/api/admin/knowledge/chats')
  const answered = data?.filter((c) => c.found).length ?? 0

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-sm text-stone-600">
          Last 100 questions. Use this to test the chatbot for the report: mark each answer as correct, correctly refused or wrong.
          {data && <span className="ml-1 font-semibold">{answered} answered, {data.length - answered} not found.</span>}
        </p>
        <button type="button" onClick={reload} className="rounded-md px-4 py-2 text-sm font-semibold text-green-800 ring-1 ring-green-300 hover:bg-green-50">
          Refresh
        </button>
      </div>
      <Loading loading={loading} error={error} />
      {data && (
        <div className="overflow-x-auto rounded-xl bg-white shadow-sm ring-1 ring-stone-200">
          <table className="w-full text-left text-sm">
            <thead className="bg-stone-50 text-xs uppercase text-stone-500">
              <tr>
                <th className="px-3 py-3">When</th>
                <th className="px-3 py-3">Question</th>
                <th className="px-3 py-3">Answer</th>
                <th className="px-3 py-3">Result</th>
                <th className="px-3 py-3 text-right">Best match</th>
              </tr>
            </thead>
            <tbody>
              {data.map((c) => (
                <tr key={c.id} className="border-t border-stone-100 align-top">
                  <td className="whitespace-nowrap px-3 py-3 text-xs text-stone-500">{dateTimeIN(c.createdAt)}<br />{c.userEmail}</td>
                  <td className="px-3 py-3 font-medium">{c.question}</td>
                  <td className="px-3 py-3 text-stone-700">
                    <p className="line-clamp-4 whitespace-pre-line">{c.answer}</p>
                    {c.sources && <p className="mt-1 text-xs text-stone-500">Sources: {c.sources}</p>}
                  </td>
                  <td className="px-3 py-3">
                    <span className={`rounded-full px-2 py-0.5 text-xs font-semibold ${c.found ? 'bg-green-100 text-green-800' : 'bg-amber-100 text-amber-800'}`}>
                      {c.found ? 'Answered' : 'Not found'}
                    </span>
                  </td>
                  <td className="px-3 py-3 text-right">{c.topScore}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  )
}
