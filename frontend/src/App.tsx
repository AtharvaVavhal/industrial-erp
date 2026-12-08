import { NavLink, Route, Routes } from 'react-router-dom'

const modules = [
  { path: '/', title: 'Dashboard' },
  { path: '/items', title: 'Item Master' },
  { path: '/customers', title: 'Customer Master' },
  { path: '/suppliers', title: 'Supplier Master' },
  { path: '/mappings/customers', title: 'Item-Customer Mapping' },
  { path: '/mappings/suppliers', title: 'Item-Supplier Mapping' },
]

function Placeholder({ title }: { title: string }) {
  return (
    <section>
      <h1 className="text-2xl font-semibold">{title}</h1>
      <p className="mt-2 text-slate-500">Not implemented yet.</p>
    </section>
  )
}

export default function App() {
  return (
    <div className="flex min-h-screen bg-slate-50 text-slate-900">
      <nav className="w-60 shrink-0 bg-slate-900 p-4 text-slate-300">
        <p className="mb-4 font-semibold text-white">Industrial ERP</p>
        {modules.map((m) => (
          <NavLink
            key={m.path}
            to={m.path}
            end
            className={({ isActive }) =>
              `block rounded px-3 py-2 text-sm ${isActive ? 'bg-sky-600 text-white' : 'hover:bg-slate-800'}`
            }
          >
            {m.title}
          </NavLink>
        ))}
      </nav>
      <main className="flex-1 p-8">
        <Routes>
          {modules.map((m) => (
            <Route key={m.path} path={m.path} element={<Placeholder title={m.title} />} />
          ))}
          <Route path="*" element={<Placeholder title="Page not found" />} />
        </Routes>
      </main>
    </div>
  )
}
