import type { OrganiserEvent } from '../types/event.ts'

/** Sum of seats, tickets sold and revenue across an event's ticket categories. */
export function eventTotals(e: OrganiserEvent) {
  return e.ticketCategories.reduce(
    (t, c) => ({ seats: t.seats + c.totalSeats, sold: t.sold + c.ticketsBooked, revenue: t.revenue + c.revenue }),
    { seats: 0, sold: 0, revenue: 0 },
  )
}
