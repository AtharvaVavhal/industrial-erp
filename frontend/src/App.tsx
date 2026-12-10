import { useState } from 'react'
import { Link, NavLink, Route, Routes, useLocation } from 'react-router-dom'
import { version } from '../package.json'
import { useAuth } from './auth'
import { Icon } from './components/Icon'
import { ExportExcel } from './components/ExportExcel'
import { ImportExcel } from './components/ImportExcel'
import { masters, type Master } from './masters'
import { Dashboard } from './pages/Dashboard'
import { MasterForm } from './pages/MasterForm'
import { MasterList } from './pages/MasterList'

const nav = [
  { path: '/', title: 'Dashboard', icon: 'dashboard' as const },
  ...masters.map((m) => ({ path: `/${m.route}`, title: m.title, icon: m.route })),
]

const descriptions: Record<Master['route'], string> = {
  items: 'Items with their tax, pricing and customer and supplier mappings.',
  customers: 'Customer records with address, contact and tax details.',
  suppliers: 'Supplier records with address, contact and tax details.',
}

/** Breadcrumbs, title, description and primary action, all derived from the URL. */
function usePage() {
  const { pathname } = useLocation()
  const [route, id, action] = pathname.split('/').filter(Boolean)
  const master = masters.find((m) => m.route === route)

  if (!master) {
    const title = route ? 'Page not found' : 'Dashboard'
    const description = route ? '' : 'Live totals from your master data.'
    return { title, description, crumbs: [{ label: title }] as { label: string; to?: string }[] }
  }

  const step = !id ? '' : id === 'new' ? 'New' : action === 'edit' ? 'Edit' : 'View'
  return {
    title: step ? `${step} ${master.singular}` : master.title,
    description: step === '' ? descriptions[master.route]
      : step === 'New' ? 'Fields marked * are required.'
      : step === 'Edit' ? 'Update the record, then save your changes.'
      : 'Read-only view of this record.',
    crumbs: [
      { label: 'Dashboard', to: '/' },
      { label: master.title, to: step ? `/${master.route}` : undefined },
      ...(step ? [{ label: step }] : []),
    ],
    addTo: step ? undefined : { to: `/${master.route}/new`, label: `+ Add ${master.singular}` },
    exportMaster: step ? undefined : master,
  }
}

function Account() {
  const { user, signOut } = useAuth()

  function leave() {
    // MasterForm marks unsaved work; signing out would drop it.
    if (document.querySelector('[data-dirty]') && !window.confirm('Discard unsaved changes and sign out?')) return
    void signOut()
  }

  return (
    <div className="flex items-center gap-3 text-[13px] text-muted">
      <span>
        <span className="font-medium text-ink">{user.username}</span>
        {user.role === 'ADMIN' ? ' · Administrator' : ' · Read only'}
      </span>
      <button type="button" className="btn btn-sm" onClick={leave}>Sign out</button>
    </div>
  )
}

function Sidebar() {
  return (
    <aside className="flex shrink-0 flex-col border-line bg-surface max-md:border-b md:sticky md:top-0 md:h-screen md:w-56 md:overflow-y-auto md:border-r">
      <div className="flex h-14 items-center gap-2.5 border-b border-line px-4">
        <span aria-hidden="true" className="grid size-7 place-items-center rounded-md bg-midnight">
          <span className="size-2.5 rounded-[3px] bg-brand" />
        </span>
        <span className="text-[15px] font-semibold tracking-tight text-midnight">Industrial ERP</span>
      </div>
      <div className="flex-1 p-3">
        <p className="px-2 pb-2 text-[11px] font-semibold tracking-wider text-muted uppercase">Workspace</p>
        <nav aria-label="Main" className="flex flex-wrap gap-1 md:flex-col">
          {nav.map((n) => (
            <NavLink
              key={n.path}
              to={n.path}
              end={n.path === '/'}
              className={({ isActive }) =>
                `flex h-9 items-center gap-2.5 rounded-md px-2 text-sm font-medium transition-colors ${isActive ? 'bg-brand-soft text-brand-hover' : 'text-muted hover:bg-canvas hover:text-ink'}`
              }
            >
              <Icon name={n.icon} className="size-[18px]" />
              {n.title}
            </NavLink>
          ))}
        </nav>
      </div>
      <footer className="border-t border-line px-4 py-3 text-xs text-muted max-md:hidden">
        Master Management · v{version}
      </footer>
    </aside>
  )
}

export default function App() {
  const page = usePage()
  const { canEdit } = useAuth()
  // Remounts the list after an import so it shows the new records.
  const [imports, setImports] = useState(0)
  const readOnlyNotice = <p className="text-sm text-muted">Your account is read-only.</p>

  return (
    <div className="flex min-h-screen flex-col md:flex-row">
      <Sidebar />
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-14 items-center justify-between gap-3 border-b border-line bg-surface px-6">
          <nav aria-label="Breadcrumb">
            <ol className="flex gap-2 text-[13px] text-muted">
              {page.crumbs.map((c, i) => (
                <li key={c.label} className="flex gap-2">
                  {i > 0 && <span aria-hidden="true" className="text-line">/</span>}
                  {c.to
                    ? <Link className="hover:text-brand-hover" to={c.to}>{c.label}</Link>
                    : <span aria-current="page" className="font-medium text-ink">{c.label}</span>}
                </li>
              ))}
            </ol>
          </nav>
          <Account />
        </header>
        <main className="mx-auto w-full max-w-7xl flex-1 px-6 py-5">
          <div className="mb-4 flex flex-wrap items-end justify-between gap-3">
            <div>
              <h1 className="text-[22px] leading-7 font-semibold tracking-tight text-midnight">{page.title}</h1>
              {page.description && <p className="mt-1 text-sm text-muted">{page.description}</p>}
            </div>
            {page.addTo && (
              <div className="flex flex-wrap items-start gap-2">
                {page.exportMaster && <ExportExcel key={page.exportMaster.route} master={page.exportMaster} />}
                {canEdit && page.exportMaster && (
                  <ImportExcel key={page.exportMaster.route} master={page.exportMaster}
                    onImported={() => setImports((n) => n + 1)} />
                )}
                {canEdit && <Link className="btn btn-primary" to={page.addTo.to}>{page.addTo.label}</Link>}
              </div>
            )}
          </div>
          <Routes>
            <Route path="/" element={<Dashboard />} />
            {masters.flatMap((m) => [
              <Route key={m.route} path={`/${m.route}`} element={<MasterList key={`${m.route}-${imports}`} master={m} />} />,
              <Route key={`${m.route}-new`} path={`/${m.route}/new`}
                element={canEdit ? <MasterForm key={`${m.route}-new`} master={m} mode="new" /> : readOnlyNotice} />,
              <Route key={`${m.route}-view`} path={`/${m.route}/:id`}
                element={<MasterForm key={`${m.route}-view`} master={m} mode="view" />} />,
              <Route key={`${m.route}-edit`} path={`/${m.route}/:id/edit`}
                element={canEdit ? <MasterForm key={`${m.route}-edit`} master={m} mode="edit" /> : readOnlyNotice} />,
            ])}
            <Route path="*" element={<p className="text-sm text-muted">There is nothing at this address.</p>} />
          </Routes>
        </main>
      </div>
    </div>
  )
}
