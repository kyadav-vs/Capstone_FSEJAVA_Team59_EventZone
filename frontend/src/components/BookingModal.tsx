import { useState } from 'react'
import { getErrorMessage } from '../services/apiClient.ts'
import { createBooking, MAX_TICKETS_PER_BOOKING } from '../services/bookingService.ts'
import type { Booking } from '../types/booking.ts'
import type { EventDetail } from '../types/event.ts'
import { formatDateTime, formatPrice } from '../utils/format.ts'
import Modal from './Modal.tsx'
import Spinner from './Spinner.tsx'
import './BookingModal.css'

interface BookingModalProps {
  event: EventDetail
  /** Ticket category to select first (e.g. the one the user clicked). */
  initialTicketId?: string
  onClose: () => void
  onBooked: (booking: Booking) => void
}

/** Choose a ticket category and 1-5 tickets, see the total, confirm. */
function BookingModal({ event, initialTicketId, onClose, onBooked }: BookingModalProps) {
  const firstAvailable = event.ticketCategories.find((t) => t.availableSeats > 0)
  const [ticketId, setTicketId] = useState(
    event.ticketCategories.some((t) => t.id === initialTicketId && t.availableSeats > 0)
      ? initialTicketId
      : firstAvailable?.id,
  )
  const [quantity, setQuantity] = useState(1)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const ticket = event.ticketCategories.find((t) => t.id === ticketId)
  const maxQty = ticket ? Math.min(MAX_TICKETS_PER_BOOKING, ticket.availableSeats) : 1
  const total = ticket ? ticket.price * quantity : 0

  function selectTicket(id: string) {
    setTicketId(id)
    const t = event.ticketCategories.find((x) => x.id === id)
    if (t) setQuantity((q) => Math.min(q, Math.min(MAX_TICKETS_PER_BOOKING, t.availableSeats)))
    setError('')
  }

  async function confirm() {
    if (!ticket) return
    setBusy(true)
    setError('')
    try {
      onBooked(await createBooking({ ticketCategoryId: ticket.id, quantity }))
    } catch (err) {
      setError(getErrorMessage(err))
      setBusy(false)
    }
  }

  return (
    <Modal
      title="Book tickets"
      size="md"
      onClose={onClose}
      locked={busy}
      footer={
        <div className="booking-footer">
          <div>
            <span className="muted booking-total-label">Total</span>
            <strong className="booking-total" data-testid="booking-total">
              {formatPrice(total)}
            </strong>
          </div>
          <button type="button" className="btn btn-primary" onClick={confirm} disabled={!ticket || busy}>
            {busy && <Spinner />}
            {busy ? 'Booking…' : 'Confirm Booking'}
          </button>
        </div>
      }
    >
      <div className="booking-event">
        <strong>{event.title}</strong>
        <span className="muted">
          {formatDateTime(event.eventDate)} · {event.venue}
        </span>
      </div>

      {error && (
        <div className="alert alert-error" role="alert">
          {error}
        </div>
      )}

      <fieldset className="booking-section">
        <legend>1. Choose ticket type</legend>
        <div className="ticket-options">
          {event.ticketCategories.map((t) => {
            const soldOut = t.availableSeats === 0
            return (
              <label key={t.id} className={`ticket-option${ticketId === t.id ? ' selected' : ''}${soldOut ? ' disabled' : ''}`}>
                <input
                  type="radio"
                  name="ticket"
                  value={t.id}
                  checked={ticketId === t.id}
                  disabled={soldOut}
                  onChange={() => selectTicket(t.id)}
                />
                <span className="ticket-option-name">{t.name}</span>
                <span className="ticket-option-price">{formatPrice(t.price)}</span>
                <span className="ticket-option-seats">{soldOut ? 'Sold out' : `${t.availableSeats} left`}</span>
              </label>
            )
          })}
        </div>
      </fieldset>

      <fieldset className="booking-section">
        <legend>2. How many tickets? (max {MAX_TICKETS_PER_BOOKING})</legend>
        <div className="qty-picker">
          <button
            type="button"
            className="qty-btn"
            aria-label="Fewer tickets"
            onClick={() => setQuantity((q) => Math.max(1, q - 1))}
            disabled={quantity <= 1 || !ticket}
          >
            −
          </button>
          <output className="qty-value" aria-live="polite" aria-label="Number of tickets">
            {quantity}
          </output>
          <button
            type="button"
            className="qty-btn"
            aria-label="More tickets"
            onClick={() => setQuantity((q) => Math.min(maxQty, q + 1))}
            disabled={quantity >= maxQty || !ticket}
          >
            +
          </button>
          {ticket && (
            <span className="muted">
              {quantity} × {formatPrice(ticket.price)}
            </span>
          )}
        </div>
      </fieldset>
    </Modal>
  )
}

export default BookingModal
