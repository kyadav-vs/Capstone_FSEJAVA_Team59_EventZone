import { useState, type FormEvent } from 'react'
import { Link, useParams } from 'react-router-dom'
import ConfirmDialog from '../../components/ConfirmDialog.tsx'
import EmptyState from '../../components/EmptyState.tsx'
import FormField from '../../components/FormField.tsx'
import Modal from '../../components/Modal.tsx'
import Spinner, { PageLoading } from '../../components/Spinner.tsx'
import StatusBadge from '../../components/StatusBadge.tsx'
import { useAsync } from '../../hooks/useAsync.ts'
import { useToast } from '../../hooks/useToast.ts'
import { getErrorMessage } from '../../services/apiClient.ts'
import {
  addTicketCategory,
  deleteTicketCategory,
  getMyEvent,
  updateTicketCategory,
} from '../../services/organiserService.ts'
import type { TicketCategoryStats } from '../../types/event.ts'
import { formatDateTime, formatPrice } from '../../utils/format.ts'
import { eventTotals } from '../../utils/stats.ts'
import { validateTicket, type TicketFormValues } from '../../utils/validation.ts'

/** Add, edit and delete the ticket categories of one event, with booking totals. */
function ManageTicketsPage() {
  const { id = '' } = useParams()
  const toast = useToast()
  const { data: event, loading, error, reload } = useAsync(() => getMyEvent(id), [id])
  const [editing, setEditing] = useState<TicketCategoryStats | 'new' | null>(null)
  const [toDelete, setToDelete] = useState<TicketCategoryStats | null>(null)
  const [busy, setBusy] = useState(false)

  if (loading && !event) return <PageLoading label="Loading event" />
  if (error || !event) {
    return (
      <EmptyState
        icon="😕"
        title="Event not found"
        message={error}
        action={
          <Link to="/organiser" className="btn btn-primary">
            Back to dashboard
          </Link>
        }
      />
    )
  }

  const totals = eventTotals(event)
  const tickets = event.ticketCategories

  async function doDelete() {
    if (!toDelete) return
    setBusy(true)
    try {
      await deleteTicketCategory(toDelete.id)
      toast.success(`"${toDelete.name}" deleted`)
      reload()
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setBusy(false)
      setToDelete(null)
    }
  }

  return (
    <section>
      <Link to="/organiser" className="back-link">
        ← Back to dashboard
      </Link>

      <div className="card" style={{ display: 'flex', gap: 16, alignItems: 'center', marginBottom: 20, flexWrap: 'wrap' }}>
        {event.coverImageUrl && (
          <img src={event.coverImageUrl} alt="" style={{ width: 160, height: 90, objectFit: 'cover', borderRadius: 8 }} />
        )}
        <div style={{ flex: 1, minWidth: 200 }}>
          <h1 style={{ marginBottom: 4 }}>{event.title}</h1>
          <div className="muted">
            {formatDateTime(event.eventDate)} · {event.venue} · {event.categoryName}
          </div>
          <div style={{ marginTop: 6 }}>
            <StatusBadge value={event.active ? 'ACTIVE' : 'INACTIVE'} />
          </div>
        </div>
        <Link to={`/organiser/events/${event.id}/edit`} className="btn btn-ghost">
          Edit event
        </Link>
      </div>

      <div className="page-header">
        <div>
          <h2 style={{ margin: 0 }}>Ticket categories</h2>
          <p className="muted">Each ticket type has its own price and seats (e.g. General, VIP).</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={() => setEditing('new')}>
          + Add ticket category
        </button>
      </div>

      {tickets.length === 0 ? (
        <EmptyState
          title="No ticket categories yet"
          message="Attendees can't book until you add at least one ticket category."
          action={
            <button type="button" className="btn btn-primary" onClick={() => setEditing('new')}>
              + Add ticket category
            </button>
          }
        />
      ) : (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Name</th>
                <th className="num">Price</th>
                <th className="num">Total seats</th>
                <th className="num">Available</th>
                <th className="num">Bookings</th>
                <th className="num">Tickets sold</th>
                <th className="num">Revenue</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {tickets.map((t) => (
                <tr key={t.id}>
                  <td>
                    <strong>{t.name}</strong>
                  </td>
                  <td className="num">{formatPrice(t.price)}</td>
                  <td className="num">{t.totalSeats}</td>
                  <td className="num">{t.availableSeats}</td>
                  <td className="num">{t.bookingCount}</td>
                  <td className="num">{t.ticketsBooked}</td>
                  <td className="num">{formatPrice(t.revenue)}</td>
                  <td>
                    <div className="row-actions">
                      <button type="button" className="btn btn-ghost btn-sm" onClick={() => setEditing(t)}>
                        Edit
                      </button>
                      <button
                        type="button"
                        className="btn btn-ghost btn-sm"
                        style={{ color: 'var(--danger)' }}
                        onClick={() => setToDelete(t)}
                      >
                        Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
            <tfoot>
              <tr>
                <td>Total</td>
                <td />
                <td className="num">{totals.seats}</td>
                <td className="num">{tickets.reduce((s, t) => s + t.availableSeats, 0)}</td>
                <td className="num">{tickets.reduce((s, t) => s + t.bookingCount, 0)}</td>
                <td className="num">{totals.sold}</td>
                <td className="num">{formatPrice(totals.revenue)}</td>
                <td />
              </tr>
            </tfoot>
          </table>
        </div>
      )}

      {editing && (
        <TicketFormModal
          eventId={event.id}
          ticket={editing === 'new' ? null : editing}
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
          title="Delete ticket category"
          message={
            <>
              Delete <strong>{toDelete.name}</strong>? Ticket categories that already have bookings cannot be deleted.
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

interface TicketFormModalProps {
  eventId: string
  ticket: TicketCategoryStats | null
  onClose: () => void
  onSaved: (message: string) => void
}

/** Add / edit form for one ticket category (opens in a dialog). */
function TicketFormModal({ eventId, ticket, onClose, onSaved }: TicketFormModalProps) {
  const [values, setValues] = useState<TicketFormValues>({
    name: ticket?.name ?? '',
    price: ticket ? String(ticket.price) : '',
    totalSeats: ticket ? String(ticket.totalSeats) : '',
  })
  const [errors, setErrors] = useState<Partial<Record<keyof TicketFormValues, string>>>({})
  const [formError, setFormError] = useState('')
  const [busy, setBusy] = useState(false)
  const booked = ticket ? ticket.totalSeats - ticket.availableSeats : 0

  const set = (field: keyof TicketFormValues) => (e: { target: { value: string } }) =>
    setValues((v) => ({ ...v, [field]: e.target.value }))

  async function submit(e: FormEvent) {
    e.preventDefault()
    const next = validateTicket(values)
    if (!next.totalSeats && Number(values.totalSeats) < booked) {
      next.totalSeats = `Cannot be less than the ${booked} seats already booked`
    }
    setErrors(next)
    setFormError('')
    if (Object.keys(next).length > 0) return
    const request = { name: values.name, price: Number(values.price), totalSeats: Number(values.totalSeats) }
    setBusy(true)
    try {
      if (ticket) {
        await updateTicketCategory(ticket.id, request)
        onSaved(`"${request.name.trim()}" updated`)
      } else {
        await addTicketCategory(eventId, request)
        onSaved(`"${request.name.trim()}" added`)
      }
    } catch (err) {
      setFormError(getErrorMessage(err))
      setBusy(false)
    }
  }

  return (
    <Modal title={ticket ? 'Edit ticket category' : 'Add ticket category'} size="sm" onClose={onClose} locked={busy}>
      <form onSubmit={submit} noValidate>
        {formError && (
          <div className="alert alert-error" role="alert">
            {formError}
          </div>
        )}
        <FormField label="Name" error={errors.name}>
          <input value={values.name} onChange={set('name')} placeholder="e.g. General, VIP" maxLength={100} data-autofocus />
        </FormField>
        <FormField label="Price (₹)" error={errors.price}>
          <input type="text" inputMode="decimal" value={values.price} onChange={set('price')} placeholder="e.g. 499 or 499.50" />
        </FormField>
        <FormField
          label="Total seats"
          error={errors.totalSeats}
          hint={booked > 0 ? `${booked} seats are already booked` : undefined}
        >
          <input type="number" min="1" step="1" inputMode="numeric" value={values.totalSeats} onChange={set('totalSeats')} />
        </FormField>
        <div className="form-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose} disabled={busy}>
            Cancel
          </button>
          <button type="submit" className="btn btn-primary" disabled={busy}>
            {busy && <Spinner />}
            {ticket ? 'Save' : 'Add'}
          </button>
        </div>
      </form>
    </Modal>
  )
}

export default ManageTicketsPage
