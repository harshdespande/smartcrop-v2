import { Link } from 'react-router-dom'
import { useAuth } from '../auth/useAuth.js'
import RatingBadge from '../components/RatingBadge.jsx'
import { WEIGHTS } from '../lib/options.js'

const STEPS = [
  { title: 'Create an account', text: 'Register with your name, email and a password. It is free.' },
  { title: 'Enter your farm details', text: 'Soil type, season, water, irrigation, land area, budget and village.' },
  { title: 'See crops ranked for you', text: 'Every crop gets a score out of 100 and a colour: green, yellow or red.' },
  { title: 'Read why', text: 'See cost, expected profit, risks and the reason behind every score. Ask the chatbot if anything is unclear.' },
]

export default function HomePage() {
  const { auth } = useAuth()

  return (
    <div className="space-y-12">
      <section className="rounded-2xl bg-gradient-to-br from-green-700 to-green-900 p-8 text-white shadow-lg sm:p-12">
        <h1 className="text-3xl font-bold sm:text-4xl">Which crop suits my farm?</h1>
        <p className="mt-4 max-w-2xl text-lg text-green-50">
          SmartCrop compares common crops with your soil, season, water and budget. It ranks them, shows
          the expected cost and profit, and explains every result in simple words.
        </p>
        <div className="mt-8 flex flex-wrap gap-3">
          {auth ? (
            <Link to="/farm" className="rounded-md bg-white px-5 py-3 font-semibold text-green-800 shadow hover:bg-green-50">
              Check my farm
            </Link>
          ) : (
            <>
              <Link to="/register" className="rounded-md bg-white px-5 py-3 font-semibold text-green-800 shadow hover:bg-green-50">
                Create a free account
              </Link>
              <Link to="/login" className="rounded-md px-5 py-3 font-semibold text-white ring-1 ring-white/60 hover:bg-white/10">
                Log in
              </Link>
            </>
          )}
        </div>
      </section>

      <section>
        <h2 className="text-2xl font-bold text-stone-800">How to use SmartCrop</h2>
        <ol className="mt-6 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {STEPS.map((s, i) => (
            <li key={s.title} className="rounded-xl bg-white p-5 shadow-sm ring-1 ring-stone-200">
              <span className="flex h-8 w-8 items-center justify-center rounded-full bg-green-100 font-bold text-green-800">
                {i + 1}
              </span>
              <h3 className="mt-3 font-semibold">{s.title}</h3>
              <p className="mt-1 text-sm text-stone-600">{s.text}</p>
            </li>
          ))}
        </ol>
      </section>

      <section className="grid gap-6 lg:grid-cols-2">
        <div className="rounded-xl bg-white p-6 shadow-sm ring-1 ring-stone-200">
          <h2 className="text-xl font-bold">What the colours mean</h2>
          <ul className="mt-4 space-y-3 text-sm">
            <li className="flex items-start gap-3"><RatingBadge rating="green" /> Score 70 or more. A good fit for your farm.</li>
            <li className="flex items-start gap-3"><RatingBadge rating="yellow" /> Score 45 to 69. Possible, but check the weak points.</li>
            <li className="flex items-start gap-3"><RatingBadge rating="red" /> Score below 45, or the crop breaks a hard limit (over budget, wrong season or far too little water).</li>
          </ul>
        </div>
        <div className="rounded-xl bg-white p-6 shadow-sm ring-1 ring-stone-200">
          <h2 className="text-xl font-bold">How the score is made</h2>
          <p className="mt-2 text-sm text-stone-600">
            A fixed formula, the same for everyone. No guessing: the same farm always gets the same result.
          </p>
          <table className="mt-4 w-full text-sm">
            <tbody>
              {WEIGHTS.map((w) => (
                <tr key={w.key} className="border-t border-stone-100">
                  <td className="py-2 font-medium">{w.label}</td>
                  <td className="py-2 text-stone-600">{w.text}</td>
                  <td className="py-2 text-right font-semibold">{w.weight}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="rounded-xl bg-amber-50 p-6 ring-1 ring-amber-200">
        <h2 className="text-lg font-bold text-amber-900">What SmartCrop is not</h2>
        <p className="mt-2 text-sm text-amber-900">
          SmartCrop is a first-level decision aid. It only asks for your soil type, not a lab test, and its crop
          costs, yields and prices are indicative. It does not replace your government Soil Health Card or advice
          from your local agriculture officer. Please check with them before you spend money.
        </p>
      </section>
    </div>
  )
}
