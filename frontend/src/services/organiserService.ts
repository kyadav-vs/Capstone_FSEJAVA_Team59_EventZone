import type { EventRequest, OrganiserEvent, TicketCategoryRequest, TicketCategoryStats } from '../types/event.ts'
import apiClient from './apiClient.ts'

// Spring Boot OrganiserController. Organisers manage their own events; admins may also view,
// edit and delete any event. Ticket categories are the organiser's only.

/** The form gives a local "2026-12-20T19:00"; the backend needs an exact moment in time. */
function toApiRequest(request: EventRequest): EventRequest {
  return { ...request, eventDate: new Date(request.eventDate).toISOString() }
}

/** GET /api/organiser/events */
export async function myEvents(): Promise<OrganiserEvent[]> {
  const { data } = await apiClient.get<OrganiserEvent[]>('/organiser/events')
  return data
}

/** GET /api/organiser/events/{id} */
export async function getMyEvent(id: string): Promise<OrganiserEvent> {
  const { data } = await apiClient.get<OrganiserEvent>(`/organiser/events/${id}`)
  return data
}

/** POST /api/events → 201 */
export async function createEvent(request: EventRequest): Promise<OrganiserEvent> {
  const { data } = await apiClient.post<OrganiserEvent>('/events', toApiRequest(request))
  return data
}

/** PUT /api/events/{id} */
export async function updateEvent(id: string, request: EventRequest): Promise<OrganiserEvent> {
  const { data } = await apiClient.put<OrganiserEvent>(`/events/${id}`, toApiRequest(request))
  return data
}

/** DELETE /api/events/{id} → 204, or 409 once the event has bookings. */
export async function deleteEvent(id: string): Promise<void> {
  await apiClient.delete(`/events/${id}`)
}

/** GET /api/organiser/events/{id}/ticket-categories (cheapest first) */
export async function listTicketCategories(eventId: string): Promise<TicketCategoryStats[]> {
  const { data } = await apiClient.get<TicketCategoryStats[]>(`/organiser/events/${eventId}/ticket-categories`)
  return data
}

/** POST /api/events/{id}/ticket-categories → 201, or 409 if the name is taken for this event. */
export async function addTicketCategory(eventId: string, request: TicketCategoryRequest): Promise<TicketCategoryStats> {
  const { data } = await apiClient.post<TicketCategoryStats>(`/events/${eventId}/ticket-categories`, request)
  return data
}

/** PUT /api/ticket-categories/{id}. Seats already booked are kept. */
export async function updateTicketCategory(id: string, request: TicketCategoryRequest): Promise<TicketCategoryStats> {
  const { data } = await apiClient.put<TicketCategoryStats>(`/ticket-categories/${id}`, request)
  return data
}

/** DELETE /api/ticket-categories/{id} → 204, or 409 once it has bookings. */
export async function deleteTicketCategory(id: string): Promise<void> {
  await apiClient.delete(`/ticket-categories/${id}`)
}
