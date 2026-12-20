import type { DbBooking } from '../mocks/data.ts'
import { delay, getDb, newBookingRef, newId, requireRole, saveDb } from '../mocks/db.ts'
import type { Booking, BookingRequest } from '../types/booking.ts'
import { ServiceError } from '../services/serviceError.ts'

/**
 * Tests only: stands in for services/bookingService.ts (which calls the Spring Boot API),
 * so component tests run on the in-memory demo data without a backend.
 */

export const MAX_TICKETS_PER_BOOKING = 5

function toBooking(b: DbBooking): Booking {
  const db = getDb()
  const t = db.tickets.find((x) => x.id === b.ticketCategoryId)
  const e = db.events.find((x) => x.id === t?.eventId)
  return {
    id: b.id,
    bookingRef: b.bookingRef,
    status: b.status,
    quantity: b.quantity,
    createdAt: b.createdAt,
    ticketCategoryId: b.ticketCategoryId,
    ticketCategoryName: t?.name ?? '',
    price: t?.price ?? 0,
    total: (t?.price ?? 0) * b.quantity,
    eventId: e?.id ?? '',
    eventTitle: e?.title ?? 'Event removed',
    eventDate: e?.eventDate ?? '',
    venue: e?.venue ?? '',
    coverImageUrl: e?.coverImageUrl ?? '',
  }
}

export async function createBooking(request: BookingRequest): Promise<Booking> {
  const path = '/api/bookings'
  const user = requireRole(path, 'ATTENDEE')
  await delay(null)
  const db = getDb()
  const ticket = db.tickets.find((t) => t.id === request.ticketCategoryId)
  const event = db.events.find((e) => e.id === ticket?.eventId)
  if (!ticket || !event || !event.active) throw new ServiceError('NOT_FOUND', 'Ticket category not found', path)
  if (new Date(event.eventDate).getTime() <= Date.now()) {
    throw new ServiceError('BAD_REQUEST', 'This event has already happened', path)
  }
  if (!Number.isInteger(request.quantity) || request.quantity < 1 || request.quantity > MAX_TICKETS_PER_BOOKING) {
    throw new ServiceError('VALIDATION_ERROR', `You can book 1 to ${MAX_TICKETS_PER_BOOKING} tickets`, path)
  }
  if (request.quantity > ticket.availableSeats) {
    throw new ServiceError('BAD_REQUEST', `Only ${ticket.availableSeats} seat(s) left for ${ticket.name}`, path)
  }
  ticket.availableSeats -= request.quantity
  const booking: DbBooking = {
    id: newId('b'),
    userId: user.id,
    ticketCategoryId: ticket.id,
    bookingRef: newBookingRef(),
    quantity: request.quantity,
    status: 'CONFIRMED',
    createdAt: new Date().toISOString(),
  }
  db.bookings.push(booking)
  saveDb()
  return toBooking(booking)
}

export async function myBookings(): Promise<Booking[]> {
  const user = requireRole('/api/bookings/mine', 'ATTENDEE')
  const list = getDb()
    .bookings.filter((b) => b.userId === user.id)
    .map(toBooking)
    .sort((a, b) => b.createdAt.localeCompare(a.createdAt))
  return delay(list)
}

export async function getBooking(id: string): Promise<Booking> {
  const path = `/api/bookings/${id}`
  const user = requireRole(path, 'ATTENDEE')
  await delay(null)
  const booking = getDb().bookings.find((b) => b.id === id && b.userId === user.id)
  if (!booking) throw new ServiceError('NOT_FOUND', 'Booking not found', path)
  return toBooking(booking)
}

export async function cancelBooking(bookingRef: string): Promise<void> {
  const path = `/api/bookings/${bookingRef}/cancel`
  const user = requireRole(path, 'ATTENDEE')
  await delay(null)
  const db = getDb()
  const booking = db.bookings.find((b) => b.bookingRef === bookingRef && b.userId === user.id)
  if (!booking) throw new ServiceError('NOT_FOUND', 'Booking not found', path)
  if (booking.status === 'CANCELLED') throw new ServiceError('BAD_REQUEST', 'Booking is already cancelled', path)
  booking.status = 'CANCELLED'
  const ticket = db.tickets.find((t) => t.id === booking.ticketCategoryId)
  if (ticket) ticket.availableSeats += booking.quantity
  saveDb()
}
