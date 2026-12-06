import { useEffect, useRef, useState } from 'react'
import { api } from '../lib/api.js'

const EXAMPLES = [
  'Which soil is ideal for onion?',
  'What is the mandi price of tomato?',
  'Why is a crop with a high score marked red?',
  'How is the profit score calculated?',
  'Does SmartCrop replace the Soil Health Card?',
]

const KIND_STYLE = {
  CROP: 'bg-green-100 text-green-800',
  PRICE: 'bg-sky-100 text-sky-800',
  RULES: 'bg-purple-100 text-purple-800',
  HOWTO: 'bg-stone-200 text-stone-700',
  FAQ: 'bg-amber-100 text-amber-800',
}

function Message({ m }) {
  if (m.role === 'user') {
    return (
      <div className="flex justify-end">
        <p className="max-w-[80%] rounded-2xl rounded-br-sm bg-green-700 px-4 py-2 text-white">{m.text}</p>
      </div>
    )
  }
  return (
    <div className="flex items-start justify-start gap-2">
      <span className="mt-1 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-green-100 text-lg" aria-hidden="true">🌱</span>
      <div className={`max-w-[85%] rounded-2xl rounded-bl-sm px-4 py-3 shadow-sm ring-1 ${
        m.error ? 'bg-red-50 ring-red-200 text-red-800' : m.found === false ? 'bg-amber-50 ring-amber-200 text-amber-900' : 'bg-white ring-stone-200'
      }`}>
        <p className="whitespace-pre-line">{m.text}</p>
        {m.sources?.length > 0 && (
          <div className="mt-3 border-t border-stone-100 pt-2">
            <p className="text-xs text-stone-500">Sources:</p>
            <div className="mt-1 flex flex-wrap gap-1.5">
              {m.sources.map((s) => (
                <span key={s.title} title={`${s.source} (match ${s.score})`}
                  className={`rounded-full px-2 py-0.5 text-xs font-medium ${KIND_STYLE[s.kind] ?? 'bg-stone-100 text-stone-700'}`}>
                  {s.title}
                </span>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  )
}

export default function ChatPage() {
  const [messages, setMessages] = useState([])
  const [question, setQuestion] = useState('')
  const [busy, setBusy] = useState(false)
  const endRef = useRef(null)

  useEffect(() => {
    endRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, busy])

  async function ask(text) {
    const q = text.trim()
    if (!q || busy) return
    setQuestion('')
    setMessages((list) => [...list, { role: 'user', text: q }])
    setBusy(true)
    try {
      const res = await api('/api/chat', { method: 'POST', body: { question: q } })
      setMessages((list) => [...list, { role: 'bot', text: res.answer, found: res.found, sources: res.sources }])
    } catch (err) {
      setMessages((list) => [...list, { role: 'bot', text: err.message, error: true }])
    } finally {
      setBusy(false)
    }
  }

  function handleSubmit(e) {
    e.preventDefault()
    ask(question)
  }

  return (
    <div className="mx-auto flex max-w-3xl flex-col gap-4">
      <div>
        <h1 className="text-2xl font-bold">Ask SmartCrop</h1>
        <p className="mt-1 text-sm text-stone-600">
          Answers come only from SmartCrop's own data: the crop table, the latest mandi prices, the scoring rules and the
          help pages. If the answer is not there, it says so. It cannot see your farm details.
        </p>
      </div>

      <div className="min-h-[300px] space-y-3 rounded-xl bg-stone-100 p-4">
        {messages.length === 0 && (
          <div className="space-y-2">
            <p className="text-sm text-stone-600">Try one of these:</p>
            <div className="flex flex-wrap gap-2">
              {EXAMPLES.map((ex) => (
                <button key={ex} type="button" onClick={() => ask(ex)}
                  className="rounded-full bg-white px-3 py-1.5 text-sm text-green-800 shadow-sm ring-1 ring-green-200 hover:bg-green-50">
                  {ex}
                </button>
              ))}
            </div>
          </div>
        )}
        {messages.map((m, i) => <Message key={i} m={m} />)}
        {busy && <p className="text-sm text-stone-500">Looking in the knowledge base...</p>}
        <div ref={endRef} />
      </div>

      <form onSubmit={handleSubmit} className="flex gap-2">
        <input
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          maxLength={500}
          placeholder="Type your question..."
          className="flex-1 rounded-md border border-stone-300 bg-white px-3 py-2 shadow-sm focus:border-green-600 focus:outline-none focus:ring-1 focus:ring-green-600"
        />
        <button type="submit" disabled={busy || !question.trim()}
          className="rounded-md bg-green-700 px-5 py-2 font-semibold text-white shadow hover:bg-green-800 disabled:cursor-not-allowed disabled:opacity-60">
          Ask
        </button>
      </form>
      <p className="text-xs text-stone-500">
        The chatbot uses Google Gemini to write answers. Your question is sent, but not your name or email.
      </p>
    </div>
  )
}
