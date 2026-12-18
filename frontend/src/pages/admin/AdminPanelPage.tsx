import { useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import ConfirmDialog from '../../components/ConfirmDialog.tsx'
import EmptyState from '../../components/EmptyState.tsx'
import FormField from '../../components/FormField.tsx'
import Modal from '../../components/Modal.tsx'
import Spinner, { PageLoading } from '../../components/Spinner.tsx'
import StatusBadge from '../../components/StatusBadge.tsx'
import { useAsync } from '../../hooks/useAsync.ts'
import { useToast } from '../../hooks/useToast.ts'
import {
  getStats,
  listAllEvents,
  listUsers,
  promoteToOrganiser,
  setEventActive,
  setUserActive,
} from '../../services/adminService.ts'
import { getErrorMessage } from '../../services/apiClient.ts'
import {
  countEventsByCategory,
  createCategory,
  deleteCategory,
  listCategories,
  updateCategory,
} from '../../services/categoryService.ts'
import { deleteEvent } from '../../services/organiserService.ts'
import type { AdminEvent, EventCategory } from '../../types/event.ts'
import type { UserSummary } from '../../types/user.ts'
import { formatDate, formatDateTime } from '../../utils/format.ts'
import './AdminPanelPage.css'

type Tab = 'overview' | 'categories' | 'events' | 'users'
const TABS: { id: Tab; label: string; icon: string }[] = [
  { id: 'overview', label: 'Overview', icon: '📊' },
  { id: 'categories', label: 'Categories', icon: '🏷️' },
  { id: 'events', label: 'Events', icon: '📅' },
  { id: 'users', label: 'Users', icon: '👥' },
]

/** Admin: overview, category CRUD, activate / deactivate events, users. */
function AdminPanelPage() {
  const [tab, setTab] = useState<Tab>('overview')

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Admin Panel</h1>
          <p className="muted">Manage categories, events and users.</p>
        </div>
      </div>
      <div className="admin-layout">
        <nav className="admin-sidebar" aria-label="Admin sections">
          {TABS.map((t) => (
            <button
              key={t.id}
              type="button"
              className={`admin-tab${tab === t.id ? ' active' : ''}`}
              aria-current={tab === t.id ? 'page' : undefined}
              onClick={() => setTab(t.id)}
            >
              <span aria-hidden="true">{t.icon}</span> {t.label}
            </button>
          ))}
        </nav>
        <div className="admin-content">
          {tab === 'overview' && <OverviewTab onOpen={setTab} />}
          {tab === 'categories' && <CategoriesTab />}
          {tab === 'events' && <EventsTab />}
          {tab === 'users' && <UsersTab />}
        </div>
      </div>
    </section>
  )
}

function OverviewTab({ onOpen }: { onOpen: (tab: Tab) => void }) {
  const { data, loading, error } = useAsync(getStats, [])
  if (loading) return <PageLoading />
  if (error || !data) return <div className="alert alert-error">{error}</div>
  const cards: [string, number, Tab][] = [
    ['Total events', data.totalEvents, 'events'],
    ['Active events', data.activeEvents, 'events'],
    ['Categories', data.categories, 'categories'],
    ['Confirmed bookings', data.confirmedBookings, 'events'],
    ['Users', data.users, 'users'],
  ]
  return (
    <>
      <h2>Overview</h2>
      <div className="stat-grid">
        {cards.map(([label, value, target]) => (
          <button key={label} type="button" className="stat-card admin-stat" onClick={() => onOpen(target)}>
            <div className="stat-label">{label}</div>
            <div className="stat-value">{value}</div>
          </button>
        ))}
      </div>
    </>
  )
}

function CategoriesTab() {
  const toast = useToast()
  const { data, loading, error, reload } = useAsync(listCategories, [])
  const [editing, setEditing] = useState<EventCategory | 'new' | null>(null)
  const [toDelete, setToDelete] = useState<EventCategory | null>(null)
  const [busy, setBusy] = useState(false)
  const counts = countEventsByCategory()

  async function doDelete() {
    if (!toDelete) return
    setBusy(true)
    try {
      await deleteCategory(toDelete.id)
      toast.success(`Category "${toDelete.name}" deleted`)
      reload()
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setBusy(false)
      setToDelete(null)
    }
  }

  return (
    <>
      <div className="page-header">
        <h2 style={{ margin: 0 }}>Event categories</h2>
        <button type="button" className="btn btn-primary" onClick={() => setEditing('new')}>
          + Add category
        </button>
      </div>
      {error && <div className="alert alert-error">{error}</div>}
      {loading ? (
        <PageLoading />
      ) : (data ?? []).length === 0 ? (
        <EmptyState icon="🏷️" title="No categories" message="Add a category so organisers can create events." />
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Name</th>
                <th className="num">Events</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {(data ?? []).map((c) => (
                <tr key={c.id}>
                  <td>
                    <strong>{c.name}</strong>
                  </td>
                  <td className="num">{counts[c.id] ?? 0}</td>
                  <td>
                    <div className="row-actions">
                      <button type="button" className="btn btn-ghost btn-sm" onClick={() => setEditing(c)}>
                        Rename
                      </button>
                      <button
                        type="button"
                        className="btn btn-ghost btn-sm"
                        style={{ color: 'var(--danger)' }}
                        onClick={() => setToDelete(c)}
                      >
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {editing && (
        <CategoryFormModal
          category={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={(message) => {
            setEditing(null)
            toast.success(message)
            reload()
          }}
        />
      )}
      {toDelete && (
        <ConfirmDialog
          title="Delete category"
          message={
            <>
              Delete <strong>{toDelete.name}</strong>? Categories used by events cannot be deleted.
            </>
          }
          confirmLabel="Delete"
          danger
          busy={busy}
          onConfirm={doDelete}
          onCancel={() => setToDelete(null)}
        />
      )}
    </>
  )
}

function CategoryFormModal({
  category,
  onClose,
  onSaved,
}: {
  category: EventCategory | null
  onClose: () => void
  onSaved: (message: string) => void
}) {
  const [name, setName] = useState(category?.name ?? '')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(e: FormEvent) {
    e.preventDefault()
    if (!name.trim()) {
      setError('Name is required')
      return
    }
    setBusy(true)
    setError('')
    try {
      if (category) {
        await updateCategory(category.id, name)
        onSaved(`Category renamed to "${name.trim()}"`)
      } else {
        await createCategory(name)
        onSaved(`Category "${name.trim()}" added`)
      }
    } catch (err) {
      setError(getErrorMessage(err))
      setBusy(false)
    }
  }

  return (
    <Modal title={category ? 'Rename category' : 'Add category'} size="sm" onClose={onClose} locked={busy}>
      <form onSubmit={submit} noValidate>
        <FormField label="Category name" error={error}>
          <input value={name} onChange={(e) => setName(e.target.value)} maxLength={100} placeholder="e.g. Comedy" data-autofocus />
        </FormField>
        <div className="form-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>
            Cancel
          </button>
          <button type="submit" className="btn btn-primary" disabled={busy}>
            {busy && <Spinner />}
            Save
          </button>
        </div>
      </form>
    </Modal>
  )
}

function EventsTab() {
  const toast = useToast()
  const { data, loading, error, reload, setData } = useAsync(listAllEvents, [])
  const categories = useAsync(listCategories, [])
  const [search, setSearch] = useState('')
  const [categoryId, setCategoryId] = useState('')
  const [toToggle, setToToggle] = useState<AdminEvent | null>(null)
  const [toDelete, setToDelete] = useState<AdminEvent | null>(null)
  const [busy, setBusy] = useState(false)

  const q = search.trim().toLowerCase()
  const list = (data ?? []).filter(
    (e) =>
      (!categoryId || e.categoryId === categoryId) &&
      (!q || e.title.toLowerCase().includes(q) || e.organiserName.toLowerCase().includes(q)),
  )

  async function doToggle() {
    if (!toToggle) return
    setBusy(true)
    try {
      await setEventActive(toToggle.id, !toToggle.active)
      toast.success(`"${toToggle.title}" ${toToggle.active ? 'deactivated' : 'activated'}`)
      setData((data ?? []).map((e) => (e.id === toToggle.id ? { ...e, active: !e.active } : e)))
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setBusy(false)
      setToToggle(null)
    }
  }

  async function doDelete() {
    if (!toDelete) return
    setBusy(true)
    try {
      await deleteEvent(toDelete.id)
      toast.success(`"${toDelete.title}" deleted`)
      reload()
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setBusy(false)
      setToDelete(null)
    }
  }

  return (
    <>
      <h2>All events</h2>
      <div className="admin-filters">
        <input
          type="search"
          className="input"
          placeholder="Search by title or organiser"
          aria-label="Search events"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <select className="input" aria-label="Filter by category" value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
          <option value="">All categories</option>
          {(categories.data ?? []).map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
      </div>
      {error && <div className="alert alert-error">{error}</div>}
      {loading ? (
        <PageLoading />
      ) : list.length === 0 ? (
        <EmptyState icon="📅" title="No events match" />
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Event</th>
                <th>Organiser</th>
                <th>Date</th>
                <th>Active</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {list.map((e) => (
                <tr key={e.id}>
                  <td>
                    <strong>{e.title}</strong>
                    <div className="muted">{e.categoryName}</div>
                  </td>
                  <td>{e.organiserName}</td>
                  <td>{formatDateTime(e.eventDate)}</td>
                  <td>
                    <label className="switch">
                      <input
                        type="checkbox"
                        checked={e.active}
                        onChange={() => setToToggle(e)}
                        aria-label={`${e.active ? 'Deactivate' : 'Activate'} ${e.title}`}
                      />
                      <span className="slider" />
                    </label>
                  </td>
                  <td>
                    <div className="row-actions">
                      {e.active && (
                        <Link to={`/events/${e.id}`} className="btn btn-ghost btn-sm">
                          View
                        </Link>
                      )}
                      <Link to={`/organiser/events/${e.id}/edit`} className="btn btn-ghost btn-sm">
                        Edit
                      </Link>
                      <button
                        type="button"
                        className="btn btn-ghost btn-sm"
                        style={{ color: 'var(--danger)' }}
                        onClick={() => setToDelete(e)}
                      >
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {toToggle && (
        <ConfirmDialog
          title={toToggle.active ? 'Deactivate event' : 'Activate event'}
          message={
            toToggle.active ? (
              <>
                Hide <strong>{toToggle.title}</strong> from the public catalog? Existing bookings stay.
              </>
            ) : (
              <>
                Show <strong>{toToggle.title}</strong> in the public catalog again?
              </>
            )
          }
          confirmLabel={toToggle.active ? 'Deactivate' : 'Activate'}
          danger={toToggle.active}
          busy={busy}
          onConfirm={doToggle}
          onCancel={() => setToToggle(null)}
        />
      )}
      {toDelete && (
        <ConfirmDialog
          title="Delete event"
          message={
            <>
              Delete <strong>{toDelete.title}</strong>? Events with bookings cannot be deleted; deactivate them instead.
            </>
          }
          confirmLabel="Delete"
          danger
          busy={busy}
          onConfirm={doDelete}
          onCancel={() => setToDelete(null)}
        />
      )}
    </>
  )
}

function UsersTab() {
  const toast = useToast()
  const { data, loading, error, reload } = useAsync(listUsers, [])
  const [toPromote, setToPromote] = useState<UserSummary | null>(null)
  const [toToggle, setToToggle] = useState<UserSummary | null>(null)
  const [busy, setBusy] = useState(false)

  async function doToggle() {
    if (!toToggle) return
    setBusy(true)
    try {
      await setUserActive(toToggle.id, !toToggle.active)
      toast.success(`${toToggle.name} ${toToggle.active ? 'deactivated' : 'activated'}`)
      reload()
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setBusy(false)
      setToToggle(null)
    }
  }

  async function doPromote() {
    if (!toPromote) return
    setBusy(true)
    try {
      await promoteToOrganiser(toPromote.id)
      toast.success(`${toPromote.name} is now an organiser`)
      reload()
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setBusy(false)
      setToPromote(null)
    }
  }

  return (
    <>
      <h2>Users</h2>
      <p className="muted">Organiser accounts are created by promoting an attendee. Deactivated users cannot log in.</p>
      {error && <div className="alert alert-error">{error}</div>}
      {loading ? (
        <PageLoading />
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Name</th>
                <th>Email</th>
                <th>Role</th>
                <th className="hide-mobile">Joined</th>
                <th>Active</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {(data ?? []).map((u) => (
                <tr key={u.id}>
                  <td>
                    <strong>{u.name}</strong>
                  </td>
                  <td>{u.email}</td>
                  <td>
                    <StatusBadge value={u.role} />
                  </td>
                  <td className="hide-mobile">{formatDate(u.createdAt)}</td>
                  <td>
                    {u.role === 'ADMIN' ? (
                      <span className="muted">—</span>
                    ) : (
                      <label className="switch">
                        <input
                          type="checkbox"
                          checked={u.active}
                          onChange={() => setToToggle(u)}
                          aria-label={`${u.active ? 'Deactivate' : 'Activate'} ${u.name}`}
                        />
                        <span className="slider" />
                      </label>
                    )}
                  </td>
                  <td>
                    {u.role === 'ATTENDEE' && (
                      <button type="button" className="btn btn-outline btn-sm" onClick={() => setToPromote(u)}>
                        Promote to Organiser
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {toToggle && (
        <ConfirmDialog
          title={toToggle.active ? 'Deactivate user' : 'Activate user'}
          message={
            toToggle.active ? (
              <>
                Deactivate <strong>{toToggle.name}</strong>? They will not be able to log in until activated again.
              </>
            ) : (
              <>
                Activate <strong>{toToggle.name}</strong> so they can log in again?
              </>
            )
          }
          confirmLabel={toToggle.active ? 'Deactivate' : 'Activate'}
          danger={toToggle.active}
          busy={busy}
          onConfirm={doToggle}
          onCancel={() => setToToggle(null)}
        />
      )}
      {toPromote && (
        <ConfirmDialog
          title="Promote to organiser"
          message={
            <>
              Make <strong>{toPromote.name}</strong> an organiser? They will be able to create and manage events.
            </>
          }
          confirmLabel="Promote"
          busy={busy}
          onConfirm={doPromote}
          onCancel={() => setToPromote(null)}
        />
      )}
    </>
  )
}

export default AdminPanelPage
