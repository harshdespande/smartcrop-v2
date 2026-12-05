import { useEffect, useState } from 'react'
import { api } from '../lib/api.js'

export default function AdminPage() {
  const [message, setMessage] = useState('Checking admin access...')

  useEffect(() => {
    let alive = true
    api('/api/admin/ping')
      .then((data) => alive && setMessage(data.message))
      .catch((err) => alive && setMessage(err.message))
    return () => {
      alive = false
    }
  }, [])

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold">Admin dashboard</h1>
      <p className="rounded-lg bg-white p-4 shadow-sm ring-1 ring-stone-200">{message}</p>
      <p className="text-sm text-stone-600">User and crop management screens come in the next step.</p>
    </div>
  )
}
