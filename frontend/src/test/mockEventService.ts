import { delay, getDb } from '../mocks/db.ts'
import type { EventDetail, EventSummary } from '../types/event.ts'
import { ServiceError } from '../services/serviceError.ts'

/**
 * Tests only: stands in for services/eventService.ts (which calls the Spring Boot API),
 * so component tests run on the in-memory demo data without a backend.
 */

export type EventSort = 'date' | 'price-low' | 'price-high'

export interface EventFilter {
  categoryId?: string
  search?: string
  sort?: EventSort
}

/** Public catalog: active, upcoming events only. */
export function listEvents(filter: EventFilter = {}): Promise<EventSummary[]> {
  const db = getDb()
  const now = Date.now()
  const search = filter.search?.trim().toLowerCase() ?? ''
  const list: EventSummary[] = db.events
    .filter((e) => e.active && new Date(e.eventDate).getTime() > now)
    .filter((e) => !filter.categoryId || e.categoryId === filter.categoryId)
    .filter((e) => !search || e.title.toLowerCase().includes(search) || e.venue.toLowerCase().includes(search))
    .map((e) => {
      const prices = db.tickets.filter((t) => t.eventId === e.id).map((t) => t.price)
      return {
        id: e.id,
        title: e.title,
        categoryId: e.categoryId,
        categoryName: db.categories.find((c) => c.id === e.categoryId)?.name ?? '',
        eventDate: e.eventDate,
        venue: e.venue,
        coverImageUrl: e.coverImageUrl ?? '',
        minPrice: prices.length ? Math.min(...prices) : null,
        maxPrice: prices.length ? Math.max(...prices) : null,
      }
    })
  const sort = filter.sort ?? 'date'
  list.sort((a, b) => {
    if (sort === 'price-low') return (a.minPrice ?? Infinity) - (b.minPrice ?? Infinity)
    if (sort === 'price-high') return (b.minPrice ?? -1) - (a.minPrice ?? -1)
    return a.eventDate.localeCompare(b.eventDate)
  })
  return delay(list)
}

export async function getEvent(id: string): Promise<EventDetail> {
  const db = getDb()
  const e = db.events.find((x) => x.id === id && x.active)
  await delay(null)
  if (!e) {
    throw new ServiceError('NOT_FOUND', 'Event not found', `/api/events/${id}`)
  }
  return {
    id: e.id,
    title: e.title,
    description: e.description,
    eventDate: e.eventDate,
    venue: e.venue,
    coverImageUrl: e.coverImageUrl ?? '',
    categoryId: e.categoryId,
    categoryName: db.categories.find((c) => c.id === e.categoryId)?.name ?? '',
    organiserName: db.users.find((u) => u.id === e.organiserId)?.name ?? '',
    ticketCategories: db.tickets
      .filter((t) => t.eventId === e.id)
      .sort((a, b) => a.price - b.price)
      .map((t) => ({ id: t.id, name: t.name, price: t.price, totalSeats: t.totalSeats, availableSeats: t.availableSeats })),
  }
}
