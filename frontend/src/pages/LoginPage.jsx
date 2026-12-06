import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth.js'
import { ErrorBox, PrimaryButton, TextInput } from '../components/FormField.jsx'
import FarmScene from '../components/FarmScene.jsx'

export default function LoginPage() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    setBusy(true)
    try {
      const user = await login(email.trim(), password)
      const fallback = user.role === 'ADMIN' ? '/admin' : '/farm'
      navigate(location.state?.from || fallback, { replace: true })
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="mx-auto grid max-w-4xl overflow-hidden rounded-xl bg-white shadow-sm ring-1 ring-stone-200 md:grid-cols-2">
      <FarmScene className="hidden h-full w-full md:block" />
      <div className="p-8">
      <h1 className="text-2xl font-bold">Log in</h1>
      <form onSubmit={handleSubmit} className="mt-6 space-y-4">
        <TextInput label="Email" type="email" autoComplete="email" required value={email} onChange={(e) => setEmail(e.target.value)} />
        <TextInput label="Password" type="password" autoComplete="current-password" required value={password} onChange={(e) => setPassword(e.target.value)} />
        <ErrorBox message={error} />
        <PrimaryButton type="submit" disabled={busy}>{busy ? 'Logging in...' : 'Log in'}</PrimaryButton>
      </form>
      <p className="mt-6 text-sm text-stone-600">
        New here? <Link to="/register" className="font-semibold text-green-700 hover:underline">Create an account</Link>
      </p>
      </div>
    </div>
  )
}
