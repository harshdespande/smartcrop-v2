import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth.js'

function navClass({ isActive }) {
  return `rounded-md px-3 py-2 text-sm font-medium ${
    isActive ? 'bg-green-800 text-white' : 'text-green-50 hover:bg-green-600'
  }`
}

export default function Layout() {
  const { auth, logout } = useAuth()
  const navigate = useNavigate()

  function handleLogout() {
    logout()
    navigate('/')
  }

  return (
    <div className="flex min-h-screen flex-col">
      <header className="bg-green-700 shadow print:hidden">
        <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-2 px-4 py-3">
          <Link to="/" className="text-xl font-bold text-white">
            🌱 SmartCrop
          </Link>
          <nav className="flex flex-wrap items-center gap-1">
            <NavLink to="/" end className={navClass}>Home</NavLink>
            {auth && <NavLink to="/farm" className={navClass}>Check my farm</NavLink>}
            {auth && <NavLink to="/chat" className={navClass}>Ask SmartCrop</NavLink>}
            {auth?.role === 'ADMIN' && <NavLink to="/admin" className={navClass}>Admin</NavLink>}
            {auth ? (
              <>
                <span className="px-2 text-sm text-green-100">Hi, {auth.name}</span>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="rounded-md bg-white px-3 py-2 text-sm font-medium text-green-800 hover:bg-green-50"
                >
                  Log out
                </button>
              </>
            ) : (
              <>
                <NavLink to="/login" className={navClass}>Log in</NavLink>
                <NavLink to="/register" className={navClass}>Register</NavLink>
              </>
            )}
          </nav>
        </div>
      </header>

      <main className="mx-auto w-full max-w-5xl flex-1 px-4 py-8">
        <Outlet />
      </main>

      <footer className="border-t border-stone-200 bg-white">
        <p className="mx-auto max-w-5xl px-4 py-4 text-xs text-stone-500">
          SmartCrop is a first-level decision aid for students and farmers. Crop figures are indicative.
          It does not replace your Soil Health Card or advice from your local agriculture officer.
        </p>
      </footer>
    </div>
  )
}
