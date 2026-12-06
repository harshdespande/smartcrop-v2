import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth.js'
import { ErrorBox, PrimaryButton, TextInput } from '../components/FormField.jsx'
import FarmScene from '../components/FarmScene.jsx'

export default function RegisterPage() {
  const { register } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ name: '', email: '', password: '', confirm: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  function update(field) {
    return (e) => setForm({ ...form, [field]: e.target.value })
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setError('')
    if (form.password.length < 8) {
      setError('Password must be at least 8 characters.')
      return
    }
    if (form.password !== form.confirm) {
      setError('The two passwords do not match.')
      return
    }
    setBusy(true)
    try {
      await register(form.name.trim(), form.email.trim(), form.password)
      navigate('/farm', { replace: true })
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
      <h1 className="text-2xl font-bold">Create your account</h1>
      <p className="mt-1 text-sm text-stone-600">Farmer accounts are free.</p>
      <form onSubmit={handleSubmit} className="mt-6 space-y-4">
        <TextInput label="Full name" autoComplete="name" required maxLength={100} value={form.name} onChange={update('name')} />
        <TextInput label="Email" type="email" autoComplete="email" required maxLength={150} value={form.email} onChange={update('email')} />
        <TextInput label="Password" type="password" autoComplete="new-password" required hint="At least 8 characters." value={form.password} onChange={update('password')} />
        <TextInput label="Confirm password" type="password" autoComplete="new-password" required value={form.confirm} onChange={update('confirm')} />
        <ErrorBox message={error} />
        <PrimaryButton type="submit" disabled={busy}>{busy ? 'Creating account...' : 'Create account'}</PrimaryButton>
      </form>
      <p className="mt-6 text-sm text-stone-600">
        Already registered? <Link to="/login" className="font-semibold text-green-700 hover:underline">Log in</Link>
      </p>
      </div>
    </div>
  )
}
