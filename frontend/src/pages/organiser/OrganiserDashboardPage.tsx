import { useState } from 'react'
import { Link } from 'react-router-dom'
import ConfirmDialog from '../../components/ConfirmDialog.tsx'
import EmptyState from '../../components/EmptyState.tsx'
import { PageLoading } from '../../components/Spinner.tsx'
import StatusBadge from '../../components/StatusBadge.tsx'
import { useAsync } from '../../hooks/useAsync.ts'
import { useAuth } from '../../hooks/useAuth.ts'
import { useToast } from '../../hooks/useToast.ts'
import { getErrorMessage } from '../../services/apiClient.ts'
import { deleteEvent, myEvents } from '../../services/organiserService.ts'
import type { OrganiserEvent } from '../../types/event.ts'
import { formatDateTime, formatPrice } from '../../utils/format.ts'
import { eventTotals } from '../../utils/stats.ts'

/** Organiser home: stats and the My Events table. */
function OrganiserDashboardPage() {
  const { user } = useAuth()
  const toast = useToast()
  const { data, loading, error, reload } = useAsync(myEvents, [])
  const [toDelete, setToDelete] = useState<OrganiserEvent | null>(null)
  const [busy, setBusy] = useState(false)
  const [now] = useState(() => Date.now())

  const events = data ?? []
  const totals = events.map(eventTotals)
  const sold = totals.reduce((s, t) => s + t.sold, 0)
  const revenue = totals.reduce((s, t) => s + t.revenue, 0)
  const upcoming = events.filter((e) => new Date(e.eventDate).getTime() > now).length

  async function doDelete() {
    if (!toDelete) return
    setBusy(true)
    try {
      await deleteEvent(toDelete.id)
      toast.success(`"${toDelete.title}" deleted`)
      setToDelete(null)
      reload()
    } catch (err) {
      toast.error(getErrorMessage(err))
      setToDelete(null)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>Organiser Dashboard</h1>
          <p className="muted">Welcome, {user?.name}. Manage your events and see how tickets are selling.</p>
        </div>
        <Link to="/organiser/events/new" className="btn btn-primary">
          + Create Event
        </Link>
      </div>

      <div className="stat-grid">
        <div className="stat-card">
          <div className="stat-label">My events</div>
          <div className="stat-value">{events.length}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Upcoming</div>
          <div className="stat-value">{upcoming}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Tickets sold</div>
          <div className="stat-value">{sold}</div>
        </div>
        <div className="stat-card">
          <div className="stat-label">Revenue</div>
          <div className="stat-value">{formatPrice(revenue)}</div>
        </div>
      </div>

      <h2>My Events</h2>
      {error && <div className="alert alert-error">{error}</div>}
      {loading ? (
        <PageLoading label="Loading your events" />
      ) : events.length === 0 ? (
        <EmptyState
          icon="📅"
          title="No events yet"
          message="Create your first event, then add ticket categories so attendees can book."
          action={
            <Link to="/organiser/events/new" className="btn btn-primary">
              + Create Event
            </Link>
          }
        />
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th className="hide-mobile">Cover</th>
                <th>Event</th>
                <th>Date</th>
                <th>Status</th>
                <th className="num">Sold / Seats</th>
                <th className="num">Revenue</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {events.map((e, i) => (
                <tr key={e.id}>
                  <td className="hide-mobile">
                    {e.coverImageUrl ? <img className="thumb" src={e.coverImageUrl} alt="" /> : <div className="thumb" />}
                  </td>
                  <td>
                    <strong>{e.title}</strong>
                    <div className="muted">
                      {e.categoryName} · {e.ticketCategories.length} ticket type(s)
                    </div>
                  </td>
                  <td>{formatDateTime(e.eventDate)}</td>
                  <td>
                    <StatusBadge value={e.active ? 'ACTIVE' : 'INACTIVE'} />
                  </td>
                  <td className="num">
                    {totals[i].sold} / {totals[i].seats}
                  </td>
                  <td className="num">{formatPrice(totals[i].revenue)}</td>
                  <td>
                    <div className="row-actions">
                      <Link to={`/organiser/events/${e.id}/tickets`} className="btn btn-outline btn-sm">
                        Tickets
                      </Link>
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

      {toDelete && (
        <ConfirmDialog
          title="Delete event"
          message={
            <>
              Delete <strong>{toDelete.title}</strong> and its ticket categories? This cannot be undone. Events that
              already have bookings cannot be deleted.
            </>
          }
          confirmLabel="Delete"
          danger
          busy={busy}
          onConfirm={doDelete}
          onCancel={() => setToDelete(null)}
        />
      )}
    </section>
  )
}

export default OrganiserDashboardPage
