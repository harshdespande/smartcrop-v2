import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { api } from '../lib/api.js'
import { ChoiceGroup, ErrorBox, PrimaryButton, TextInput } from '../components/FormField.jsx'
import { IRRIGATION, SEASONS, SOILS, WATER } from '../lib/options.js'

const EMPTY = { village: '', soil: '', season: '', water: '', irrigation: '', areaAcres: '', budget: '' }

function loadLastInput() {
  try {
    return JSON.parse(sessionStorage.getItem('smartcrop_last'))?.input ?? EMPTY
  } catch {
    return EMPTY
  }
}

export default function FarmFormPage() {
  const navigate = useNavigate()
  const [form, setForm] = useState(loadLastInput)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  function set(field, value) {
    setForm((f) => ({ ...f, [field]: value }))
  }

  function validate() {
    if (!form.soil) return 'Please choose your soil type.'
    if (!form.season) return 'Please choose the season.'
    if (!form.water) return 'Please choose how much water you have.'
    if (!form.irrigation) return 'Please choose your irrigation.'
    const area = Number(form.areaAcres)
    if (!(area >= 0.1 && area <= 1000)) return 'Land area must be between 0.1 and 1000 acres.'
    const budget = Number(form.budget)
    if (!(budget >= 1000 && budget <= 100000000)) return 'Budget must be between ₹1,000 and ₹10,00,00,000.'
    return ''
  }

  async function handleSubmit(e) {
    e.preventDefault()
    const problem = validate()
    setError(problem)
    if (problem) return
    setBusy(true)
    try {
      const input = { ...form, village: form.village.trim() }
      const result = await api('/api/recommend', {
        method: 'POST',
        body: { ...input, areaAcres: Number(form.areaAcres), budget: Number(form.budget) },
      })
      sessionStorage.setItem('smartcrop_last', JSON.stringify({ input, result }))
      navigate('/results')
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="mx-auto max-w-3xl">
      <h1 className="text-2xl font-bold">Tell us about your farm</h1>
      <p className="mt-1 text-stone-600">Fill in what you know. It takes about one minute.</p>

      <form onSubmit={handleSubmit} className="mt-6 space-y-8 rounded-xl bg-white p-6 shadow-sm ring-1 ring-stone-200 sm:p-8">
        <ChoiceGroup label="1. Soil type" name="soil" options={SOILS} value={form.soil} onChange={(v) => set('soil', v)} />
        <ChoiceGroup label="2. Season you want to sow in" name="season" options={SEASONS} value={form.season} onChange={(v) => set('season', v)} />
        <ChoiceGroup label="3. Water available" name="water" options={WATER} value={form.water} onChange={(v) => set('water', v)} />
        <ChoiceGroup label="4. Irrigation" name="irrigation" options={IRRIGATION} value={form.irrigation} onChange={(v) => set('irrigation', v)} />

        <div className="grid gap-4 sm:grid-cols-3">
          <TextInput label="5. Land area (acres)" type="number" min="0.1" max="1000" step="0.1" required
            value={form.areaAcres} onChange={(e) => set('areaAcres', e.target.value)} />
          <TextInput label="6. Budget (₹)" type="number" min="1000" step="500" required hint="Money you can spend on this crop."
            value={form.budget} onChange={(e) => set('budget', e.target.value)} />
          <TextInput label="7. Village (optional)" maxLength={100} hint="Used later for local market prices."
            value={form.village} onChange={(e) => set('village', e.target.value)} />
        </div>

        <ErrorBox message={error} />
        <PrimaryButton type="submit" disabled={busy}>{busy ? 'Checking crops...' : 'Show suitable crops'}</PrimaryButton>
      </form>
    </div>
  )
}
