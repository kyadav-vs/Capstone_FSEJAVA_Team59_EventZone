import { useState } from 'react'
import { Link } from 'react-router-dom'
import ConfirmDialog from '../../components/ConfirmDialog.tsx'
import EmptyState from '../../components/EmptyState.tsx'
import { PageLoading } from '../../components/Spinner.tsx'
import StatusBadge from '../../components/StatusBadge.tsx'
import { useAsync } from '../../hooks/useAsync.ts'
import { useToast } from '../../hooks/useToast.ts'
import { getErrorMessage } from '../../services/apiClient.ts'
import { cancelBooking, myBookings } from '../../services/bookingService.ts'
import type { Booking } from '../../types/booking.ts'
import { formatDateTime, formatPrice } from '../../utils/format.ts'
import './MyBookingsPage.css'

type Tab = 'upcoming' | 'past' | 'cancelled'

/** The attendee's bookings, with Cancel. */
function MyBookingsPage() {
  const toast = useToast()
  const { data, loading, error, reload } = useAsync(myBookings, [])
  const [tab, setTab] = useState<Tab>('upcoming')
  const [toCancel, setToCancel] = useState<Booking | null>(null)
  const [busy, setBusy] = useState(false)
  const [now] = useState(() => Date.now())

  const bookings = data ?? []
  const groups: Record<Tab, Booking[]> = {
    upcoming: bookings.filter((b) => b.status === 'CONFIRMED' && new Date(b.eventDate).getTime() > now),
    past: bookings.filter((b) => b.status === 'CONFIRMED' && new Date(b.eventDate).getTime() <= now),
    cancelled: bookings.filter((b) => b.status === 'CANCELLED'),
  }
  const list = groups[tab]

  async function doCancel() {
    if (!toCancel) return
    setBusy(true)
    try {
      await cancelBooking(toCancel.id)
      toast.success(`Booking ${toCancel.bookingRef} cancelled. Seats released.`)
      setToCancel(null)
      reload()
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section>
      <div className="page-header">
        <div>
          <h1>My Bookings</h1>
          <p className="muted">All your tickets in one place.</p>
        </div>
        <Link to="/" className="btn btn-outline">
          Browse events
        </Link>
      </div>

      <div className="tabs" role="tablist">
        {(['upcoming', 'past', 'cancelled'] as Tab[]).map((t) => (
          <button
            key={t}
            type="button"
            role="tab"
            aria-selected={tab === t}
            className={`tab${tab === t ? ' active' : ''}`}
            onClick={() => setTab(t)}
          >
            {t.charAt(0).toUpperCase() + t.slice(1)} ({groups[t].length})
          </button>
        ))}
      </div>

      {error && <div className="alert alert-error">{error}</div>}

      {loading ? (
        <PageLoading label="Loading bookings" />
      ) : list.length === 0 ? (
        <EmptyState
          title={tab === 'upcoming' ? 'No upcoming bookings' : `No ${tab} bookings`}
          message={tab === 'upcoming' ? 'Find an event you love and book your first tickets.' : undefined}
          action={
            tab === 'upcoming' && (
              <Link to="/" className="btn btn-primary">
                Browse events
              </Link>
            )
          }
        />
      ) : (
        <div className="booking-list">
          {list.map((b) => (
            <div key={b.id} className={`booking-item${b.status === 'CANCELLED' ? ' cancelled' : ''}`}>
              <img className="booking-thumb" src={b.coverImageUrl} alt="" />
              <div className="booking-main">
                <Link to={`/events/${b.eventId}`} className="booking-title">
                  {b.eventTitle}
                </Link>
                <span className="muted">
                  {b.eventDate && formatDateTime(b.eventDate)} · {b.venue}
                </span>
                <span>
                  {b.quantity} × {b.ticketCategoryName} · <strong>{formatPrice(b.total)}</strong>
                </span>
              </div>
              <div className="booking-side">
                <span className="booking-ref" title="Booking reference">
                  {b.bookingRef}
                </span>
                <StatusBadge value={b.status} />
                {tab === 'upcoming' && (
                  <button type="button" className="btn btn-ghost btn-sm booking-cancel" onClick={() => setToCancel(b)}>
                    Cancel
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {toCancel && (
        <ConfirmDialog
          title="Cancel booking"
          message={
            <>
              Cancel <strong>{toCancel.quantity} × {toCancel.ticketCategoryName}</strong> for{' '}
              <strong>{toCancel.eventTitle}</strong> ({toCancel.bookingRef})? The seats will be released.
            </>
          }
          confirmLabel="Cancel booking"
          cancelLabel="Keep booking"
          danger
          busy={busy}
          onConfirm={doCancel}
          onCancel={() => setToCancel(null)}
        />
      )}
    </section>
  )
}

export default MyBookingsPage
