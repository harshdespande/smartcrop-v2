import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import Loading from '../../components/Loading.jsx'
import { ErrorBox, PrimaryButton, TextInput } from '../../components/FormField.jsx'
import { api } from '../../lib/api.js'
import { useApiGet } from '../../lib/useApiGet.js'
import { EMPTY_CROP, LEVELS, cropToForm, formToRequest } from '../../lib/cropForm.js'
import { SEASONS, SOILS } from '../../lib/options.js'
import { rupees } from '../../lib/format.js'

function CheckboxGroup({ label, options, selected, disabled = [], onChange }) {
  function toggle(value) {
    onChange(selected.includes(value) ? selected.filter((v) => v !== value) : [...selected, value])
  }
  return (
    <fieldset>
      <legend className="text-sm font-medium text-stone-700">{label}</legend>
      <div className="mt-2 flex flex-wrap gap-2">
        {options.map((o) => {
          const off = disabled.includes(o.value)
          const on = selected.includes(o.value)
          return (
            <label
              key={o.value}
              className={`flex items-center gap-2 rounded-md px-3 py-1.5 text-sm ring-1 ${
                off ? 'cursor-not-allowed bg-stone-100 text-stone-400 ring-stone-200' : on ? 'cursor-pointer bg-green-50 text-green-800 ring-green-500' : 'cursor-pointer bg-white ring-stone-300'
              }`}
            >
              <input type="checkbox" checked={on} disabled={off} onChange={() => toggle(o.value)} />
              {o.label}
            </label>
          )
        })}
      </div>
    </fieldset>
  )
}

function LevelSelect({ label, value, onChange }) {
  return (
    <label className="block">
      <span className="text-sm font-medium text-stone-700">{label}</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="mt-1 block w-full rounded-md border border-stone-300 bg-white px-3 py-2 capitalize shadow-sm focus:border-green-600 focus:outline-none focus:ring-1 focus:ring-green-600"
      >
        {LEVELS.map((l) => <option key={l} value={l}>{l}</option>)}
      </select>
    </label>
  )
}

function CropForm({ id, initial }) {
  const navigate = useNavigate()
  const [form, setForm] = useState(initial)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  function set(field) {
    return (value) => setForm((f) => ({ ...f, [field]: value }))
  }
  function setInput(field) {
    return (e) => set(field)(e.target.value)
  }

  const profitPerAcre = Number(form.yieldQPerAcre) * Number(form.pricePerQ) - Number(form.costPerAcre)

  function validate() {
    if (!form.name.trim()) return 'Please enter the crop name.'
    if (form.idealSoils.length === 0) return 'Choose at least one ideal soil.'
    if (form.seasons.length === 0) return 'Choose at least one season.'
    if (form.tempMin === '' || form.tempMax === '') return 'Enter the temperature range.'
    if (Number(form.tempMin) >= Number(form.tempMax)) return 'Minimum temperature must be lower than maximum.'
    for (const f of ['costPerAcre', 'yieldQPerAcre', 'pricePerQ', 'durationDays']) {
      if (!(Number(form[f]) > 0)) return 'Cost, yield, price and days must all be more than zero.'
    }
    return ''
  }

  async function handleSubmit(e) {
    e.preventDefault()
    const problem = validate()
    setError(problem)
    if (problem) return
    setBusy(true)
    try {
      const body = formToRequest(form)
      if (id) {
        await api(`/api/admin/crops/${id}`, { method: 'PUT', body })
      } else {
        await api('/api/admin/crops', { method: 'POST', body })
      }
      navigate('/admin/crops')
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-6 rounded-xl bg-white p-6 shadow-sm ring-1 ring-stone-200">
      <div className="grid gap-4 sm:grid-cols-2">
        <TextInput label="Crop name" required maxLength={100} value={form.name} onChange={setInput('name')} />
        <TextInput label="Marathi name (optional)" maxLength={100} value={form.marathiName} onChange={setInput('marathiName')} />
      </div>

      <CheckboxGroup label="Ideal soils" options={SOILS} selected={form.idealSoils} disabled={form.okSoils} onChange={set('idealSoils')} />
      <CheckboxGroup label="OK soils (suitable, not ideal)" options={SOILS} selected={form.okSoils} disabled={form.idealSoils} onChange={set('okSoils')} />
      <CheckboxGroup label="Seasons" options={SEASONS} selected={form.seasons} onChange={set('seasons')} />

      <div className="grid gap-4 sm:grid-cols-3">
        <TextInput label="Min temperature (°C)" type="number" step="0.5" value={form.tempMin} onChange={setInput('tempMin')} />
        <TextInput label="Max temperature (°C)" type="number" step="0.5" value={form.tempMax} onChange={setInput('tempMax')} />
        <TextInput label="Days, sowing to harvest" type="number" min="15" max="730" value={form.durationDays} onChange={setInput('durationDays')} />
      </div>

      <div className="grid gap-4 sm:grid-cols-3">
        <TextInput label="Cost per acre (₹)" type="number" min="1" value={form.costPerAcre} onChange={setInput('costPerAcre')} />
        <TextInput label="Yield (quintals per acre)" type="number" min="0.1" step="0.1" value={form.yieldQPerAcre} onChange={setInput('yieldQPerAcre')} />
        <TextInput label="Indicative price per quintal (₹)" type="number" min="1" value={form.pricePerQ} onChange={setInput('pricePerQ')} />
      </div>
      {Number.isFinite(profitPerAcre) && form.costPerAcre !== '' && (
        <p className={`text-sm ${profitPerAcre > 0 ? 'text-green-700' : 'text-red-700'}`}>
          Check: expected profit per acre = {rupees(profitPerAcre)}
        </p>
      )}

      <div className="grid gap-4 sm:grid-cols-4">
        <LevelSelect label="Water need" value={form.waterNeed} onChange={set('waterNeed')} />
        <LevelSelect label="Market demand" value={form.demand} onChange={set('demand')} />
        <LevelSelect label="Price volatility" value={form.priceVolatility} onChange={set('priceVolatility')} />
        <LevelSelect label="Weather sensitivity" value={form.weatherSensitivity} onChange={set('weatherSensitivity')} />
      </div>

      <TextInput label="Mandi names (Agmarknet commodity names, comma separated)" maxLength={255}
        hint="Must match data.gov.in exactly, for example: Bhindi(Ladies Finger), Ladies Finger"
        value={form.marketNames} onChange={setInput('marketNames')} />

      <div className="grid gap-4 sm:grid-cols-3">
        <div className="sm:col-span-2">
          <TextInput label="Source of these numbers" maxLength={255} hint="For example: a state agriculture department or university publication."
            value={form.source} onChange={setInput('source')} />
        </div>
        <TextInput label="Source year" maxLength={50} value={form.sourceYear} onChange={setInput('sourceYear')} />
      </div>

      <label className="flex items-center gap-3 text-sm">
        <input type="checkbox" checked={form.active} onChange={(e) => set('active')(e.target.checked)} className="h-4 w-4" />
        <span><span className="font-medium">Crop is in use.</span> Untick to hide it from recommendations.</span>
      </label>

      <ErrorBox message={error} />
      <div className="flex gap-3">
        <div className="flex-1">
          <PrimaryButton type="submit" disabled={busy}>{busy ? 'Saving...' : id ? 'Save changes' : 'Add crop'}</PrimaryButton>
        </div>
        <Link to="/admin/crops" className="rounded-md px-4 py-2.5 font-semibold text-stone-700 ring-1 ring-stone-300 hover:bg-stone-50">
          Cancel
        </Link>
      </div>
    </form>
  )
}

export default function AdminCropEditPage() {
  const { id } = useParams()
  const { data, error, loading } = useApiGet(id ? `/api/admin/crops/${id}` : null)

  return (
    <div className="space-y-4">
      <h2 className="text-xl font-bold">{id ? `Edit ${data?.name ?? 'crop'}` : 'Add a crop'}</h2>
      <Loading loading={loading} error={error} />
      {id ? data && <CropForm key={data.id} id={id} initial={cropToForm(data)} /> : <CropForm initial={EMPTY_CROP} />}
    </div>
  )
}
