const ROWS = [
  { y: 268, count: 9, size: 4, color: '#4d7c0f' },
  { y: 290, count: 10, size: 5, color: '#4d7c0f' },
  { y: 315, count: 11, size: 6, color: '#3f6212' },
  { y: 343, count: 12, size: 7, color: '#3f6212' },
  { y: 375, count: 13, size: 8, color: '#365314' },
]

function Plant({ x, y, s, color }) {
  return (
    <g transform={`translate(${x} ${y})`}>
      <path d={`M0 0 L0 ${-s * 1.6}`} stroke={color} strokeWidth={s * 0.25} strokeLinecap="round" />
      <ellipse cx={-s * 0.55} cy={-s * 1.1} rx={s * 0.6} ry={s * 0.28} fill={color} transform={`rotate(-30 ${-s * 0.55} ${-s * 1.1})`} />
      <ellipse cx={s * 0.55} cy={-s * 1.3} rx={s * 0.6} ry={s * 0.28} fill={color} transform={`rotate(30 ${s * 0.55} ${-s * 1.3})`} />
    </g>
  )
}

export default function FarmScene({ className = '' }) {
  return (
    <svg viewBox="0 0 600 400" preserveAspectRatio="xMidYMid slice" className={className} role="img" aria-label="Illustration of a farm with crop rows, hills and the sun">
      <defs>
        <linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#bae6fd" />
          <stop offset="1" stopColor="#fef3c7" />
        </linearGradient>
        <linearGradient id="field" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#a3e635" />
          <stop offset="1" stopColor="#65a30d" />
        </linearGradient>
        <radialGradient id="glow">
          <stop offset="0" stopColor="#fde68a" stopOpacity="0.9" />
          <stop offset="1" stopColor="#fde68a" stopOpacity="0" />
        </radialGradient>
      </defs>

      <rect width="600" height="400" fill="url(#sky)" />
      <circle cx="470" cy="95" r="90" fill="url(#glow)" />
      <circle cx="470" cy="95" r="42" fill="#fbbf24" />

      <g fill="#ffffff" opacity="0.9">
        <ellipse cx="120" cy="70" rx="42" ry="14" />
        <ellipse cx="150" cy="60" rx="30" ry="14" />
        <ellipse cx="320" cy="110" rx="36" ry="11" />
        <ellipse cx="345" cy="102" rx="24" ry="11" />
      </g>

      <g stroke="#334155" strokeWidth="2" fill="none" strokeLinecap="round">
        <path d="M230 80 q6 -6 12 0 q6 -6 12 0" />
        <path d="M262 64 q5 -5 10 0 q5 -5 10 0" />
        <path d="M205 96 q4 -4 8 0 q4 -4 8 0" />
      </g>

      <path d="M0 230 C90 170 170 175 260 215 C340 175 440 160 600 215 L600 400 L0 400 Z" fill="#bbf7d0" />
      <path d="M0 252 C120 205 230 215 320 240 C410 215 500 210 600 240 L600 400 L0 400 Z" fill="#86efac" />

      <g transform="translate(395 205)">
        <rect x="0" y="12" width="46" height="30" fill="#fef3c7" stroke="#b45309" strokeWidth="2" />
        <path d="M-6 14 L23 -8 L52 14 Z" fill="#dc2626" />
        <rect x="18" y="24" width="10" height="18" fill="#92400e" />
        <rect x="5" y="20" width="8" height="8" fill="#7dd3fc" stroke="#b45309" />
      </g>

      <path d="M0 262 C150 240 450 240 600 262 L600 400 L0 400 Z" fill="url(#field)" />
      {ROWS.map((row, i) => (
        <path key={`r${i}`} d={`M-10 ${row.y + 2} C150 ${row.y - 6} 450 ${row.y - 6} 610 ${row.y + 2}`} stroke="#4d7c0f" strokeOpacity="0.35" strokeWidth={row.size * 0.6} fill="none" />
      ))}
      {ROWS.map((row, i) =>
        Array.from({ length: row.count }, (_, k) => {
          const x = (600 / row.count) * (k + 0.5) + (i % 2 ? 12 : 0)
          return <Plant key={`p${i}-${k}`} x={x} y={row.y} s={row.size} color={row.color} />
        }),
      )}

      <g transform="translate(70 250)">
        <rect x="-5" y="-10" width="10" height="40" fill="#92400e" />
        <circle cx="0" cy="-30" r="26" fill="#15803d" />
        <circle cx="-18" cy="-16" r="18" fill="#16a34a" />
        <circle cx="18" cy="-16" r="18" fill="#16a34a" />
      </g>
    </svg>
  )
}
