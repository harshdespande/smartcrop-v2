export function TextInput({ label, hint, ...props }) {
  return (
    <label className="block">
      <span className="text-sm font-medium text-stone-700">{label}</span>
      <input
        {...props}
        className="mt-1 block w-full rounded-md border border-stone-300 bg-white px-3 py-2 text-stone-900 shadow-sm focus:border-green-600 focus:outline-none focus:ring-1 focus:ring-green-600"
      />
      {hint && <span className="mt-1 block text-xs text-stone-500">{hint}</span>}
    </label>
  )
}

export function ChoiceGroup({ label, name, options, value, onChange }) {
  return (
    <fieldset>
      <legend className="text-sm font-medium text-stone-700">{label}</legend>
      <div className="mt-2 grid gap-2 sm:grid-cols-2 lg:grid-cols-3">
        {options.map((o) => (
          <label
            key={o.value}
            className={`cursor-pointer rounded-lg border p-3 text-sm shadow-sm ${
              value === o.value ? 'border-green-600 bg-green-50 ring-1 ring-green-600' : 'border-stone-300 bg-white hover:border-green-400'
            }`}
          >
            <input
              type="radio"
              name={name}
              value={o.value}
              checked={value === o.value}
              onChange={() => onChange(o.value)}
              className="sr-only"
            />
            <span className="block font-semibold text-stone-800">{o.label}</span>
            {o.hint && <span className="block text-xs text-stone-500">{o.hint}</span>}
          </label>
        ))}
      </div>
    </fieldset>
  )
}

export function ErrorBox({ message }) {
  if (!message) return null
  return <p className="rounded-md bg-red-50 p-3 text-sm text-red-700 ring-1 ring-red-200">{message}</p>
}

export function PrimaryButton({ children, ...props }) {
  return (
    <button
      {...props}
      className="w-full rounded-md bg-green-700 px-4 py-2.5 font-semibold text-white shadow hover:bg-green-800 disabled:cursor-not-allowed disabled:opacity-60"
    >
      {children}
    </button>
  )
}
