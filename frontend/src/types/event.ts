/** Agreed data shapes between frontend and backend. Change only after telling the team. */

export interface EventCategory {
  id: string
  name: string
}

/** One item in GET /api/events */
export interface EventSummary {
  id: string
  title: string
  categoryName: string
  eventDate: string
  venue: string
  coverImageUrl: string
  minPrice: number | null
  maxPrice: number | null
}

export interface TicketCategory {
  id: string
  name: string
  price: number
  totalSeats: number
  availableSeats: number
}

/** GET /api/events/{id} */
export interface EventDetail {
  id: string
  title: string
  description: string
  eventDate: string
  venue: string
  coverImageUrl: string
  categoryName: string
  organiserName: string
  ticketCategories: TicketCategory[]
}
