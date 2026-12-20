import { Link, useParams } from 'react-router-dom'
import EmptyState from '../../components/EmptyState.tsx'
import { PageLoading } from '../../components/Spinner.tsx'
import { useAsync } from '../../hooks/useAsync.ts'
import { useToast } from '../../hooks/useToast.ts'
import { getBooking } from '../../services/bookingService.ts'
import { formatDateTime, formatPrice } from '../../utils/format.ts'
import './BookingConfirmationPage.css'

/** Shown right after booking: the booking reference and a summary. */
function BookingConfirmationPage() {
  const { id = '' } = useParams()
  const toast = useToast()
  const { data: booking, loading, error } = useAsync(() => getBooking(id), [id])

  if (loading) return <PageLoading label="Loading booking" />
  if (error || !booking) {
    return (
      <EmptyState
        icon="😕"
        title="Booking not found"
        message={error}
        action={
          <Link to="/my-bookings" className="btn btn-primary">
            My Bookings
          </Link>
        }
      />
    )
  }

  async function copyRef() {
    try {
      await navigator.clipboard.writeText(booking!.bookingRef)
      toast.success('Booking reference copied')
    } catch {
      toast.error('Could not copy. Please note it down.')
    }
  }

  return (
    <section className="confirmation card">
      <div className="confirmation-icon" aria-hidden="true">
        ✓
      </div>
      <h1>Booking confirmed!</h1>
      <p className="muted">Show this booking reference at the venue.</p>

      <div className="confirmation-ref">
        <span className="muted">Booking reference</span>
        <strong>{booking.bookingRef}</strong>
        <button type="button" className="btn btn-outline btn-sm" onClick={copyRef}>
          Copy
        </button>
      </div>

      <dl className="confirmation-details">
        <dt>Event</dt>
        <dd>{booking.eventTitle}</dd>
        <dt>Date</dt>
        <dd>{formatDateTime(booking.eventDate)}</dd>
        <dt>Venue</dt>
        <dd>{booking.venue}</dd>
        <dt>Tickets</dt>
        <dd>
          {booking.quantity} × {booking.ticketCategoryName} ({formatPrice(booking.price)} each)
        </dd>
        <dt>Total</dt>
        <dd>
          <strong>{formatPrice(booking.total)}</strong>
        </dd>
      </dl>

      <div className="confirmation-actions">
        <Link to="/my-bookings" className="btn btn-primary">
          Go to My Bookings
        </Link>
        <Link to="/" className="btn btn-outline">
          Browse more events
        </Link>
      </div>
    </section>
  )
}

export default BookingConfirmationPage
