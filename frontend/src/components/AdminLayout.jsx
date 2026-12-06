import { NavLink, Outlet } from 'react-router-dom'

function tabClass({ isActive }) {
  return `rounded-md px-4 py-2 text-sm font-semibold ${
    isActive ? 'bg-green-700 text-white' : 'bg-white text-stone-700 ring-1 ring-stone-200 hover:bg-stone-50'
  }`
}

export default function AdminLayout() {
  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <h1 className="text-2xl font-bold">Admin</h1>
        <nav className="flex flex-wrap gap-2">
          <NavLink to="/admin" end className={tabClass}>Overview</NavLink>
          <NavLink to="/admin/users" className={tabClass}>Users</NavLink>
          <NavLink to="/admin/crops" className={tabClass}>Crops</NavLink>
          <NavLink to="/admin/prices" className={tabClass}>Prices</NavLink>
          <NavLink to="/admin/knowledge" className={tabClass}>Knowledge</NavLink>
          <NavLink to="/admin/chats" className={tabClass}>Chat log</NavLink>
          <NavLink to="/admin/reports" className={tabClass}>Reports</NavLink>
        </nav>
      </div>
      <Outlet />
    </div>
  )
}
