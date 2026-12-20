/** Agreed data shapes between frontend and backend. Change only after telling the team. */

export interface EventCategory {
  id: string
  name: string
  /** GET /api/categories: how many events use it (shown to admins). */
  eventCount?: number
}

/** One item in GET /api/events */
export interface EventSummary {
  id: string
  title: string
  categoryId: string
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
  categoryId: string
  categoryName: string
  organiserName: string
  ticketCategories: TicketCategory[]
}

/** Ticket category as the organiser sees it (backend TicketCategoryResponse). */
export interface TicketCategoryStats extends TicketCategory {
  bookingCount: number
  ticketsBooked: number
  revenue: number
}

/** GET /api/organiser/events (backend OrganiserEventResponse) */
export interface OrganiserEvent {
  id: string
  title: string
  description: string
  eventDate: string
  venue: string
  coverImageUrl: string | null
  categoryId: string
  categoryName: string
  active: boolean
  createdAt: string
  ticketCategories: TicketCategoryStats[]
}

/** Admin > Events list: an organiser event plus who owns it. */
export interface AdminEvent extends OrganiserEvent {
  organiserName: string
}

/** Body of POST /api/events and PUT /api/events/{id} */
export interface EventRequest {
  title: string
  description: string
  eventDate: string
  venue: string
  coverImageUrl: string
  categoryId: string
}

/** Body of POST /api/events/{id}/ticket-categories and PUT /api/ticket-categories/{id} */
export interface TicketCategoryRequest {
  name: string
  price: number
  totalSeats: number
}
