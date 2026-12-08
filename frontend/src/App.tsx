import { Link, NavLink, Route, Routes, useLocation } from 'react-router-dom'
import { Icon } from './components/Icon'
import { masters } from './masters'
import { Dashboard } from './pages/Dashboard'
import { MasterForm } from './pages/MasterForm'
import { MasterList } from './pages/MasterList'

const nav = [
  { path: '/', title: 'Dashboard', icon: 'dashboard' as const },
  ...masters.map((m) => ({ path: `/${m.route}`, title: m.title, icon: m.route })),
]

/** Page title and breadcrumb trail derived from the URL. */
function PageHeader() {
  const { pathname } = useLocation()
  const [route, id, action] = pathname.split('/').filter(Boolean)
  const master = masters.find((m) => m.route === route)
  const crumbs: { label: string; to?: string }[] = [{ label: 'Dashboard', to: '/' }]
  let title = route ? 'Page not found' : 'Dashboard'

  if (master) {
    const step = !id ? '' : id === 'new' ? 'New' : action === 'edit' ? 'Edit' : 'View'
    title = step ? `${step} ${master.singular}` : master.title
    crumbs.push({ label: master.title, to: step ? `/${master.route}` : undefined })
    if (step) crumbs.push({ label: step })
  }

  return (
    <header className="border-b border-slate-200 bg-white px-4 py-3 md:px-5">
      <nav aria-label="Breadcrumb">
        <ol className="flex gap-1.5 text-xs text-slate-500">
          {(route ? crumbs : [{ label: 'Home' }]).map((c, i) => (
            <li key={c.label} className="flex gap-1.5">
              {i > 0 && <span aria-hidden="true" className="text-slate-300">/</span>}
              {c.to ? <Link className="hover:text-brand hover:underline" to={c.to}>{c.label}</Link> : <span>{c.label}</span>}
            </li>
          ))}
        </ol>
      </nav>
      <h1 className="mt-0.5 text-lg font-semibold text-navy">{title}</h1>
    </header>
  )
}

export default function App() {
  return (
    <div className="flex min-h-screen flex-col bg-canvas text-slate-900 md:flex-row">
      <aside className="shrink-0 bg-navy p-3 text-slate-300 md:sticky md:top-0 md:h-screen md:w-56 md:overflow-y-auto">
        <p className="mb-3 border-b border-white/10 px-3 pt-1 pb-3 font-semibold tracking-wide text-white">
          Industrial ERP
          <span className="block text-xs font-normal tracking-normal text-slate-400">Master Management</span>
        </p>
        <nav aria-label="Main" className="flex flex-wrap gap-1 md:flex-col">
          {nav.map((n) => (
            <NavLink
              key={n.path}
              to={n.path}
              end={n.path === '/'}
              className={({ isActive }) =>
                `flex items-center gap-2.5 rounded px-3 py-2 text-sm ${isActive ? 'bg-brand font-medium text-white' : 'hover:bg-white/10 hover:text-white'}`
              }
            >
              <Icon name={n.icon} />
              {n.title}
            </NavLink>
          ))}
        </nav>
      </aside>
      <div className="flex min-w-0 flex-1 flex-col">
        <PageHeader />
        <main className="flex-1 p-4 md:p-5">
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
