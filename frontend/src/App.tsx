import { NavLink, Route, Routes, useLocation } from 'react-router-dom'
import { masters } from './masters'
import { Dashboard } from './pages/Dashboard'
import { MasterForm } from './pages/MasterForm'
import { MasterList } from './pages/MasterList'

const nav = [
  { path: '/', title: 'Dashboard' },
  ...masters.map((m) => ({ path: `/${m.route}`, title: m.title })),
]

export default function App() {
  const { pathname } = useLocation()
  const current = nav.find((n) => n.path !== '/' && pathname.startsWith(n.path)) ?? nav[0]

  return (
    <div className="flex min-h-screen flex-col bg-slate-100 text-slate-900 md:flex-row">
      <nav className="shrink-0 bg-[#0f1e3d] p-3 text-slate-300 md:w-56">
        <p className="mb-3 border-b border-white/10 px-3 pb-3 font-semibold text-white">Industrial ERP</p>
        <div className="flex flex-wrap gap-1 md:flex-col">
          {nav.map((n) => (
            <NavLink
              key={n.path}
              to={n.path}
              end={n.path === '/'}
              className={({ isActive }) =>
                `rounded px-3 py-2 text-sm ${isActive ? 'bg-sky-700 text-white' : 'hover:bg-white/10'}`
              }
            >
              {n.title}
            </NavLink>
          ))}
        </div>
      </nav>
      <div className="min-w-0 flex-1">
        <header className="flex items-center justify-between border-b border-slate-200 bg-white px-5 py-3">
          <h1 className="font-semibold">{current.title}</h1>
          <span className="text-xs text-slate-500">Master Management</span>
        </header>
        <main className="p-4 md:p-5">
          <Routes>
            <Route path="/" element={<Dashboard />} />
            {masters.flatMap((m) => [
              <Route key={m.route} path={`/${m.route}`} element={<MasterList key={m.route} master={m} />} />,
              <Route key={`${m.route}-new`} path={`/${m.route}/new`}
                element={<MasterForm key={`${m.route}-new`} master={m} mode="new" />} />,
              <Route key={`${m.route}-view`} path={`/${m.route}/:id`}
                element={<MasterForm key={`${m.route}-view`} master={m} mode="view" />} />,
              <Route key={`${m.route}-edit`} path={`/${m.route}/:id/edit`}
                element={<MasterForm key={`${m.route}-edit`} master={m} mode="edit" />} />,
            ])}
            <Route path="*" element={<p className="text-sm">Page not found.</p>} />
          </Routes>
        </main>
      </div>
    </div>
  )
}
