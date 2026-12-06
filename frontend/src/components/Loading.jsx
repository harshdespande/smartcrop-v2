import { ErrorBox } from './FormField.jsx'

export default function Loading({ loading, error }) {
  if (error) return <ErrorBox message={error} />
  if (loading) return <p className="text-sm text-stone-500">Loading...</p>
  return null
}
