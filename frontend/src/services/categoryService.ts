import type { EventCategory } from '../types/event.ts'
import apiClient from './apiClient.ts'

// Spring Boot CategoryController (/api/categories). Listing is public; changes are admin only.

/** All categories by name, each with eventCount (number of events using it). */
export async function listCategories(): Promise<EventCategory[]> {
  const { data } = await apiClient.get<EventCategory[]>('/categories')
  return data
}

/** POST /api/categories → 201, or 409 if the name is taken. */
export async function createCategory(name: string): Promise<EventCategory> {
  const { data } = await apiClient.post<EventCategory>('/categories', { name })
  return data
}

/** PUT /api/categories/{id} → renamed category, or 409 if the name is taken. */
export async function updateCategory(id: string, name: string): Promise<EventCategory> {
  const { data } = await apiClient.put<EventCategory>(`/categories/${id}`, { name })
  return data
}

/** DELETE /api/categories/{id} → 204, or 409 while events use it. */
export async function deleteCategory(id: string): Promise<void> {
  await apiClient.delete(`/categories/${id}`)
}
