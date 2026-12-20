import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import BookingModal from '../../components/BookingModal.tsx'
import EmptyState from '../../components/EmptyState.tsx'
import { PageLoading } from '../../components/Spinner.tsx'
import { useAsync } from '../../hooks/useAsync.ts'
import { useAuth } from '../../hooks/useAuth.ts'
import { useAuthDialog } from '../../hooks/useAuthDialog.ts'
import { useToast } from '../../hooks/useToast.ts'
import { getEvent } from '../../services/eventService.ts'
import type { TicketCategory } from '../../types/event.ts'
import { formatDateTime, formatPrice } from '../../utils/format.ts'
import './EventDetailPage.css'

/** Event details: description, ticket categories with seats left, and Book Tickets. */
function EventDetailPage() {
  const { id = '' } = useParams()
  const { user } = useAuth()
  const { openLogin } = useAuthDialog()
  const toast = useToast()
  const navigate = useNavigate()
  const { data: event, loading, error, reload } = useAsync(() => getEvent(id), [id])
  const [bookingOpen, setBookingOpen] = useState(false)
  const [selectedTicket, setSelectedTicket] = useState<string | undefined>()

  if (loading) return <PageLoading label="Loading event" />
  if (error || !event) {
    return (
      <EmptyState
        icon="😕"
        title="Event not found"
        message={error || 'This event does not exist or is no longer available.'}
        action={
          <Link to="/" className="btn btn-primary">
            Browse events
          </Link>
        }
      />
    )
  }

  const soldOut = event.ticketCategories.every((t) => t.availableSeats === 0)
  const canBook = event.ticketCategories.length > 0 && !soldOut
  const minPrice = event.ticketCategories.length ? Math.min(...event.ticketCategories.map((t) => t.price)) : null

  function startBooking(ticketId?: string) {
    setSelectedTicket(ticketId)
    if (!user) {
      openLogin({
        onSuccess: (u) => {
          if (u.role === 'ATTENDEE') setBookingOpen(true)
          else toast.info('Only attendees can book tickets')
        },
      })
      return
    }
    if (user.role !== 'ATTENDEE') {
      toast.info('Only attendees can book tickets')
      return
    }
    setBookingOpen(true)
  }

  return (
    <article className="event-detail">
      <Link to="/" className="back-link">
        ← All events
      </Link>

      <div className="event-detail-hero">
        <img src={event.coverImageUrl} alt={event.title} />
      </div>

      <div className="event-detail-grid">
        <div>
          <span className="chip">{event.categoryName}</span>
          <h1 className="event-detail-title">{event.title}</h1>
          <ul className="event-facts">
            <li>📅 {formatDateTime(event.eventDate)}</li>
            <li>📍 {event.venue}</li>
            <li>🎤 Organised by {event.organiserName}</li>
          </ul>
          <Countdown to={event.eventDate} />
          <h2 className="section-title">About the event</h2>
          <p className="event-description">{event.description}</p>

          <h2 className="section-title">Tickets</h2>
          {event.ticketCategories.length === 0 ? (
            <p className="muted">Tickets are not on sale yet.</p>
          ) : (
            <div className="ticket-cards">
              {event.ticketCategories.map((t) => (
                <TicketCard key={t.id} ticket={t} onBook={() => startBooking(t.id)} />
              ))}
            </div>
          )}
        </div>

        <aside className="book-box card">
          <span className="muted">Tickets from</span>
          <strong className="book-box-price">{minPrice === null ? '—' : formatPrice(minPrice)}</strong>
          <button type="button" className="btn btn-primary btn-block" disabled={!canBook} onClick={() => startBooking()}>
            {soldOut && event.ticketCategories.length > 0 ? 'Sold out' : 'Book Tickets'}
          </button>
          {user && user.role !== 'ATTENDEE' && (
            <p className="field-hint">You are logged in as {user.role.toLowerCase()}. Only attendees can book.</p>
          )}
          {!user && <p className="field-hint">You will be asked to log in first.</p>}
        </aside>
      </div>

      {bookingOpen && (
        <BookingModal
          event={event}
          initialTicketId={selectedTicket}
          onClose={() => {
            setBookingOpen(false)
            reload()
          }}
          onBooked={(booking) => {
            setBookingOpen(false)
            toast.success('Booking confirmed!')
            navigate(`/bookings/${booking.id}/confirmation`)
          }}
        />
      )}
    </article>
  )
}

function TicketCard({ ticket, onBook }: { ticket: TicketCategory; onBook: () => void }) {
  const soldOut = ticket.availableSeats === 0
  const fewLeft = !soldOut && ticket.availableSeats <= Math.max(10, ticket.totalSeats * 0.1)
  return (
    <div className={`ticket-card${soldOut ? ' sold-out' : ''}`}>
      <div>
        <h3>{ticket.name}</h3>
        <span className="muted">
          {soldOut ? 'No seats left' : `${ticket.availableSeats} of ${ticket.totalSeats} seats left`}
        </span>
        {soldOut && <span className="badge badge-danger">Sold out</span>}
        {fewLeft && <span className="badge badge-warning">Few left</span>}
      </div>
      <div className="ticket-card-right">
        <strong>{formatPrice(ticket.price)}</strong>
        <button type="button" className="btn btn-outline btn-sm" disabled={soldOut} onClick={onBook}>
          Select
        </button>
      </div>
    </div>
  )
}

/** Countdown to the event date (stretch goal in the brief). */
function Countdown({ to }: { to: string }) {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(timer)
  }, [])
  const diff = new Date(to).getTime() - now
  if (diff <= 0) return null
  const parts = [
    ['Days', Math.floor(diff / 86_400_000)],
    ['Hours', Math.floor(diff / 3_600_000) % 24],
    ['Mins', Math.floor(diff / 60_000) % 60],
    ['Secs', Math.floor(diff / 1000) % 60],
  ] as const
  return (
    <div className="countdown" aria-label="Time until the event">
      {parts.map(([label, value]) => (
        <div key={label} className="countdown-part">
          <strong>{String(value).padStart(2, '0')}</strong>
          <span>{label}</span>
        </div>
      ))}
    </div>
  )
}

export default EventDetailPage
