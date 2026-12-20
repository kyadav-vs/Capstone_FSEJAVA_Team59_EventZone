import type { Booking, BookingRequest, BookingStatus } from '../types/booking.ts'
import apiClient from './apiClient.ts'
import { ServiceError } from './serviceError.ts'

// Spring Boot BookingController (/api/bookings). The JWT from login is sent by apiClient,
// and the backend finds the attendee from it.

export const MAX_TICKETS_PER_BOOKING = 5

/** What the backend returns for one booking (BookingResponse). */
interface BookingResponse {
  id: string
  /** The booking reference shown to the attendee (e.g. EVZ…); also used to cancel. */
  bookRefNum: string
  ticketCategoryId: string
  quantity: number
  unitPrice: number
  status: BookingStatus
  createdAt: string
  // Display details; null if the ticket category or event was deleted
  ticketCategoryName: string | null
  eventId: string | null
  eventTitle: string | null
  eventDate: string | null
  venue: string | null
  coverImageUrl: string | null
}

/** POST /api/bookings → 201 with the new booking. */
export async function createBooking(request: BookingRequest): Promise<Booking> {
  const { data } = await apiClient.post<BookingResponse>('/bookings', request)
  return toBooking(data)
}

/** GET /api/bookings/mine → the logged-in attendee's bookings, newest first. */
export async function myBookings(): Promise<Booking[]> {
  const { data } = await apiClient.get<BookingResponse[]>('/bookings/mine')
  return data.map(toBooking)
}

/** The backend has no GET /api/bookings/{id} yet, so find it in the attendee's own list. */
export async function getBooking(id: string): Promise<Booking> {
  const booking = (await myBookings()).find((b) => b.id === id)
  if (!booking) throw new ServiceError('BOOKING_NOT_FOUND', 'Booking was not found', `/api/bookings/${id}`)
  return booking
}

/** PUT /api/bookings/{bookingRef}/cancel → 204. The backend identifies the booking by its reference, not its id. */
export async function cancelBooking(bookingRef: string): Promise<void> {
  await apiClient.put(`/bookings/${encodeURIComponent(bookingRef)}/cancel`)
}

/** The backend has no booking reference, so one is made from the id (e.g. EZ-000005). */
function toBooking(b: BookingResponse): Booking {
  return {
    id: b.id,
    bookingRef: b.bookRefNum,
    status: b.status,
    quantity: b.quantity,
    createdAt: b.createdAt,
    ticketCategoryId: b.ticketCategoryId,
    ticketCategoryName: b.ticketCategoryName ?? 'Ticket',
    price: b.unitPrice,
    total: b.unitPrice * b.quantity,
    eventId: b.eventId ?? '',
    eventTitle: b.eventTitle ?? 'Event removed',
    eventDate: b.eventDate ?? '',
    venue: b.venue ?? '',
    coverImageUrl: b.coverImageUrl ?? '',
  }
}
