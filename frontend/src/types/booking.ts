export type BookingStatus = 'CONFIRMED' | 'CANCELLED'

/** Body of POST /api/bookings */
export interface BookingRequest {
  ticketCategoryId: string
  quantity: number
}

/** One booking in GET /api/bookings/mine */
export interface Booking {
  id: string
  bookingRef: string
  status: BookingStatus
  quantity: number
  createdAt: string
  ticketCategoryId: string
  ticketCategoryName: string
  price: number
  total: number
  eventId: string
  eventTitle: string
  eventDate: string
  venue: string
  coverImageUrl: string
}
