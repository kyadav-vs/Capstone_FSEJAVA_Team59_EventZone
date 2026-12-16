import type { DbEvent, DbTicket } from '../mocks/data.ts'
import { delay, getDb, newId, requireRole, saveDb } from '../mocks/db.ts'
import type { AuthUser } from '../types/user.ts'
import type { EventRequest, OrganiserEvent, TicketCategoryRequest, TicketCategoryStats } from '../types/event.ts'
import { ServiceError } from './serviceError.ts'

// MOCK of the organiser APIs already built in the backend:
// GET /api/organiser/events, GET /api/organiser/events/{id}, POST/PUT/DELETE /api/events/{id},
// GET /api/organiser/events/{id}/ticket-categories, POST /api/events/{id}/ticket-categories,
// PUT/DELETE /api/ticket-categories/{id}

export function toTicketStats(t: DbTicket): TicketCategoryStats {
  const confirmed = getDb().bookings.filter((b) => b.ticketCategoryId === t.id && b.status === 'CONFIRMED')
  const ticketsBooked = confirmed.reduce((sum, b) => sum + b.quantity, 0)
  return {
    id: t.id,
    name: t.name,
    price: t.price,
    totalSeats: t.totalSeats,
    availableSeats: t.availableSeats,
    bookingCount: confirmed.length,
    ticketsBooked,
    revenue: ticketsBooked * t.price,
  }
}

export function toOrganiserEvent(e: DbEvent): OrganiserEvent {
  const db = getDb()
  return {
    id: e.id,
    title: e.title,
    description: e.description,
    eventDate: e.eventDate,
    venue: e.venue,
    coverImageUrl: e.coverImageUrl,
    categoryId: e.categoryId,
    categoryName: db.categories.find((c) => c.id === e.categoryId)?.name ?? '',
    active: e.active,
    createdAt: e.createdAt,
    ticketCategories: db.tickets
      .filter((t) => t.eventId === e.id)
      .sort((a, b) => a.price - b.price)
      .map(toTicketStats),
  }
}

/** The event if the user is its organiser (or an admin, when allowed); 404 / 403 otherwise. */
function findEditable(id: string, user: AuthUser, path: string, adminAllowed = true): DbEvent {
  const event = getDb().events.find((e) => e.id === id)
  if (!event) throw new ServiceError('NOT_FOUND', 'Event not found', path)
  if (event.organiserId !== user.id && !(adminAllowed && user.role === 'ADMIN')) {
    throw new ServiceError('FORBIDDEN', 'You can only manage your own events', path)
  }
  return event
}

function validateEvent(request: EventRequest, path: string): void {
  if (!request.title.trim() || !request.description.trim() || !request.venue.trim()) {
    throw new ServiceError('VALIDATION_ERROR', 'Title, description and venue are required', path)
  }
  if (!(new Date(request.eventDate).getTime() > Date.now())) {
    throw new ServiceError('VALIDATION_ERROR', 'eventDate: must be a future date', path)
  }
  if (!getDb().categories.some((c) => c.id === request.categoryId)) {
    throw new ServiceError('BAD_REQUEST', 'Event category not found', path)
  }
}

function apply(event: DbEvent, request: EventRequest): void {
  event.title = request.title.trim()
  event.description = request.description.trim()
  event.eventDate = new Date(request.eventDate).toISOString()
  event.venue = request.venue.trim()
  event.coverImageUrl = request.coverImageUrl.trim() || null
  event.categoryId = request.categoryId
}

export async function myEvents(): Promise<OrganiserEvent[]> {
  const user = requireRole('/api/organiser/events', 'ORGANISER')
  const list = getDb()
    .events.filter((e) => e.organiserId === user.id)
    .sort((a, b) => a.eventDate.localeCompare(b.eventDate))
    .map(toOrganiserEvent)
  return delay(list)
}

export async function getMyEvent(id: string): Promise<OrganiserEvent> {
  const path = `/api/organiser/events/${id}`
  const user = requireRole(path, 'ORGANISER', 'ADMIN')
  await delay(null)
  return toOrganiserEvent(findEditable(id, user, path))
}

export async function createEvent(request: EventRequest): Promise<OrganiserEvent> {
  const path = '/api/events'
  const user = requireRole(path, 'ORGANISER')
  await delay(null)
  validateEvent(request, path)
  const event: DbEvent = {
    id: newId('e'),
    organiserId: user.id,
    categoryId: '',
    title: '',
    description: '',
    eventDate: '',
    venue: '',
    coverImageUrl: null,
    active: true,
    createdAt: new Date().toISOString(),
  }
  apply(event, request)
  getDb().events.push(event)
  saveDb()
  return toOrganiserEvent(event)
}

export async function updateEvent(id: string, request: EventRequest): Promise<OrganiserEvent> {
  const path = `/api/events/${id}`
  const user = requireRole(path, 'ORGANISER', 'ADMIN')
  await delay(null)
  const event = findEditable(id, user, path)
  validateEvent(request, path)
  apply(event, request)
  saveDb()
  return toOrganiserEvent(event)
}

export async function deleteEvent(id: string): Promise<void> {
  const path = `/api/events/${id}`
  const user = requireRole(path, 'ORGANISER', 'ADMIN')
  await delay(null)
  findEditable(id, user, path)
  const db = getDb()
  const ticketIds = db.tickets.filter((t) => t.eventId === id).map((t) => t.id)
  if (db.bookings.some((b) => ticketIds.includes(b.ticketCategoryId))) {
    throw new ServiceError('CONFLICT', 'This event already has bookings and cannot be deleted', path)
  }
  db.tickets = db.tickets.filter((t) => t.eventId !== id)
  db.events = db.events.filter((e) => e.id !== id)
  saveDb()
}

function validateTicket(request: TicketCategoryRequest, path: string): string {
  const name = request.name.trim()
  if (!name) throw new ServiceError('VALIDATION_ERROR', 'name: must not be blank', path)
  if (!(request.price >= 0)) throw new ServiceError('VALIDATION_ERROR', 'price: must be 0 or more', path)
  if (!Number.isInteger(request.totalSeats) || request.totalSeats < 1) {
    throw new ServiceError('VALIDATION_ERROR', 'totalSeats: must be at least 1', path)
  }
  return name
}

function nameTaken(eventId: string, name: string, exceptId?: string): boolean {
  return getDb().tickets.some(
    (t) => t.eventId === eventId && t.id !== exceptId && t.name.toLowerCase() === name.toLowerCase(),
  )
}

export async function listTicketCategories(eventId: string): Promise<TicketCategoryStats[]> {
  const path = `/api/organiser/events/${eventId}/ticket-categories`
  const user = requireRole(path, 'ORGANISER')
  await delay(null)
  findEditable(eventId, user, path, false)
  return getDb()
    .tickets.filter((t) => t.eventId === eventId)
    .sort((a, b) => a.price - b.price)
    .map(toTicketStats)
}

export async function addTicketCategory(eventId: string, request: TicketCategoryRequest): Promise<TicketCategoryStats> {
  const path = `/api/events/${eventId}/ticket-categories`
  const user = requireRole(path, 'ORGANISER')
  await delay(null)
  findEditable(eventId, user, path, false)
  const name = validateTicket(request, path)
  if (nameTaken(eventId, name)) {
    throw new ServiceError('CONFLICT', `Ticket category '${name}' already exists for this event`, path)
  }
  const ticket: DbTicket = {
    id: newId('t'),
    eventId,
    name,
    price: request.price,
    totalSeats: request.totalSeats,
    availableSeats: request.totalSeats,
  }
  getDb().tickets.push(ticket)
  saveDb()
  return toTicketStats(ticket)
}

export async function updateTicketCategory(id: string, request: TicketCategoryRequest): Promise<TicketCategoryStats> {
  const path = `/api/ticket-categories/${id}`
  const user = requireRole(path, 'ORGANISER')
  await delay(null)
  const ticket = getDb().tickets.find((t) => t.id === id)
  if (!ticket) throw new ServiceError('NOT_FOUND', 'Ticket category not found', path)
  findEditable(ticket.eventId, user, path, false)
  const name = validateTicket(request, path)
  if (nameTaken(ticket.eventId, name, id)) {
    throw new ServiceError('CONFLICT', `Ticket category '${name}' already exists for this event`, path)
  }
  const booked = ticket.totalSeats - ticket.availableSeats
  if (request.totalSeats < booked) {
    throw new ServiceError('BAD_REQUEST', `Total seats cannot be less than the ${booked} seats already booked`, path)
  }
  ticket.name = name
  ticket.price = request.price
  ticket.totalSeats = request.totalSeats
  ticket.availableSeats = request.totalSeats - booked
  saveDb()
  return toTicketStats(ticket)
}

export async function deleteTicketCategory(id: string): Promise<void> {
  const path = `/api/ticket-categories/${id}`
  const user = requireRole(path, 'ORGANISER')
  await delay(null)
  const db = getDb()
  const ticket = db.tickets.find((t) => t.id === id)
  if (!ticket) throw new ServiceError('NOT_FOUND', 'Ticket category not found', path)
  findEditable(ticket.eventId, user, path, false)
  if (db.bookings.some((b) => b.ticketCategoryId === id)) {
    throw new ServiceError('CONFLICT', 'This ticket category already has bookings and cannot be deleted', path)
  }
  db.tickets = db.tickets.filter((t) => t.id !== id)
  saveDb()
}
