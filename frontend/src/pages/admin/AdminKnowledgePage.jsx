import { useEffect, useState } from 'react'
import Loading from '../../components/Loading.jsx'
import { ErrorBox, TextInput } from '../../components/FormField.jsx'
import { api } from '../../lib/api.js'
import { useApiGet } from '../../lib/useApiGet.js'
import { dateTimeIN } from '../../lib/format.js'

const BLANK = { id: null, title: '', body: '', source: '', active: true }

function EntryForm({ initial, onDone }) {
  const [form, setForm] = useState(initial)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function save(e) {
    e.preventDefault()
    setError('')
    setBusy(true)
    try {
      const body = { title: form.title, body: form.body, source: form.source, active: form.active }
      if (form.id) await api(`/api/admin/knowledge/${form.id}`, { method: 'PUT', body })
      else await api('/api/admin/knowledge', { method: 'POST', body })
      onDone()
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={save} className="space-y-3 rounded-xl bg-white p-5 shadow-sm ring-1 ring-green-300">
      <h3 className="font-semibold">{form.id ? 'Edit entry' : 'Add an entry'}</h3>
      <TextInput label="Title" required maxLength={200} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
      <label className="block">
        <span className="text-sm font-medium text-stone-700">Text</span>
        <textarea required maxLength={5000} rows={5} value={form.body} onChange={(e) => setForm({ ...form, body: e.target.value })}
          className="mt-1 block w-full rounded-md border border-stone-300 bg-white px-3 py-2 shadow-sm focus:border-green-600 focus:outline-none focus:ring-1 focus:ring-green-600" />
      </label>
      <TextInput label="Source (optional)" maxLength={255} hint="Where this information comes from."
        value={form.source} onChange={(e) => setForm({ ...form, source: e.target.value })} />
      <label className="flex items-center gap-2 text-sm">
        <input type="checkbox" checked={form.active} onChange={(e) => setForm({ ...form, active: e.target.checked })} />
        Use this entry in answers
      </label>
      <ErrorBox message={error} />
      <div className="flex gap-2">
        <button type="submit" disabled={busy} className="rounded-md bg-green-700 px-4 py-2 text-sm font-semibold text-white hover:bg-green-800 disabled:opacity-60">
          {busy ? 'Saving...' : 'Save'}
        </button>
        <button type="button" onClick={onDone} className="rounded-md px-4 py-2 text-sm font-semibold text-stone-700 ring-1 ring-stone-300">Cancel</button>
      </div>
    </form>
  )
}

export default function AdminKnowledgePage() {
  const status = useApiGet('/api/admin/knowledge/status')
  const list = useApiGet('/api/admin/knowledge')
  const [editing, setEditing] = useState(null)
  const [open, setOpen] = useState(null)
  const [message, setMessage] = useState('')
  const syncing = status.data?.syncing
  const reloadStatus = status.reload
  const reloadList = list.reload

  useEffect(() => {
    if (!syncing) return undefined
    const timer = setInterval(() => {
      reloadStatus()
      reloadList()
    }, 4000)
    return () => clearInterval(timer)
  }, [syncing, reloadStatus, reloadList])

  async function rebuild() {
    try {
      const res = await api('/api/admin/knowledge/rebuild', { method: 'POST' })
      setMessage(res.message)
      reloadStatus()
    } catch (err) {
      setMessage(err.message)
    }
  }

  function done() {
    setEditing(null)
    reloadList()
    reloadStatus()
  }

  const s = status.data

  return (
    <div className="space-y-5">
      <Loading loading={status.loading} error={status.error} />
      {s && (
        <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl bg-white p-5 text-sm shadow-sm ring-1 ring-stone-200">
          <div className="space-y-1">
            <p>
              <span className="font-semibold">{s.active}</span> entries in use, <span className="font-semibold">{s.embedded}</span> ready for search.
              Models: {s.embedModel} (search), {s.chatModel} (answers). Minimum match: {s.minScore}.
            </p>
            <p className="text-stone-600">Entries are rebuilt from the help file, crop table and prices at start-up and every day at 7 pm.</p>
            {!s.configured && <p className="font-semibold text-red-700">GEMINI_API_KEY is missing in backend/.env.</p>}
          </div>
          <div className="flex gap-2">
            <button type="button" onClick={() => setEditing(BLANK)} className="rounded-md px-4 py-2 font-semibold text-green-800 ring-1 ring-green-300 hover:bg-green-50">
              Add entry
            </button>
            <button type="button" onClick={rebuild} disabled={syncing}
              className="rounded-md bg-green-700 px-4 py-2 font-semibold text-white hover:bg-green-800 disabled:opacity-60">
              {syncing ? 'Rebuilding...' : 'Rebuild now'}
            </button>
          </div>
        </div>
      )}
      {message && <p className="rounded-md bg-sky-50 p-3 text-sm text-sky-900 ring-1 ring-sky-200">{message}</p>}
      {editing && <EntryForm key={editing.id ?? 'new'} initial={editing} onDone={done} />}

      <Loading loading={list.loading} error={list.error} />
      {list.data && (
        <div className="divide-y divide-stone-100 overflow-hidden rounded-xl bg-white shadow-sm ring-1 ring-stone-200">
          {list.data.map((e) => (
            <div key={e.id} className={`p-4 ${e.active ? '' : 'opacity-50'}`}>
              <div className="flex flex-wrap items-center gap-2">
                <span className="rounded bg-stone-100 px-2 py-0.5 text-xs font-semibold text-stone-600">{e.kind}</span>
                <button type="button" onClick={() => setOpen(open === e.id ? null : e.id)} className="text-left font-medium hover:text-green-700">
                  {e.title}
                </button>
                {!e.embedded && e.active && <span className="rounded-full bg-amber-100 px-2 py-0.5 text-xs text-amber-800">Not searchable yet</span>}
                {!e.active && <span className="rounded-full bg-stone-200 px-2 py-0.5 text-xs">Off</span>}
                {e.editable && (
                  <button type="button" onClick={() => setEditing({ id: e.id, title: e.title, body: e.body, source: e.source ?? '', active: e.active })}
                    className="ml-auto text-sm font-semibold text-green-700 hover:underline">Edit</button>
                )}
              </div>
              {open === e.id && (
                <div className="mt-2 space-y-1 text-sm text-stone-700">
                  <p className="whitespace-pre-line">{e.body}</p>
                  <p className="text-xs text-stone-500">Source: {e.source} · Updated {dateTimeIN(e.updatedAt)}</p>
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  )
}
