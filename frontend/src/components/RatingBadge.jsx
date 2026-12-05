const STYLES = {
  green: 'bg-green-100 text-green-800 ring-green-600/30',
  yellow: 'bg-yellow-100 text-yellow-800 ring-yellow-600/30',
  red: 'bg-red-100 text-red-800 ring-red-600/30',
}

const LABELS = { green: 'Good', yellow: 'Fair', red: 'Poor' }

export default function RatingBadge({ rating, label }) {
  return (
    <span className={`inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${STYLES[rating] ?? STYLES.red}`}>
      <span className="text-[0.6rem]">●</span>
      {label ?? LABELS[rating] ?? rating}
    </span>
  )
}
