import type { EventDetail, EventSummary } from '../types/event.ts'
import apiClient from './apiClient.ts'

// Spring Boot EventController: GET /api/events and GET /api/events/{id} (public, no login needed).

export type EventSort = 'date' | 'price-low' | 'price-high'

export interface EventFilter {
  categoryId?: string
  search?: string
  sort?: EventSort
}

/** Public catalog: active, upcoming events only. Empty filters are left out of the query. */
export async function listEvents(filter: EventFilter = {}): Promise<EventSummary[]> {
  const { data } = await apiClient.get<EventSummary[]>('/events', {
    params: {
      categoryId: filter.categoryId || undefined,
      search: filter.search?.trim() || undefined,
      sort: filter.sort,
    },
  })
  return data.map((e) => ({ ...e, coverImageUrl: e.coverImageUrl ?? '' }))
}

export async function getEvent(id: string): Promise<EventDetail> {
  const { data } = await apiClient.get<EventDetail>(`/events/${id}`)
  return { ...data, coverImageUrl: data.coverImageUrl ?? '' }
}
