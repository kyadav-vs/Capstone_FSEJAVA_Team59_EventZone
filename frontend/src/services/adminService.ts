import type { AdminEvent } from '../types/event.ts'
import type { UserSummary } from '../types/user.ts'
import apiClient from './apiClient.ts'

// Spring Boot AdminController (/api/admin), ADMIN role only.

export interface AdminStats {
  totalEvents: number
  activeEvents: number
  categories: number
  confirmedBookings: number
  users: number
}

export async function getStats(): Promise<AdminStats> {
  const { data } = await apiClient.get<AdminStats>('/admin/stats')
  return data
}

/** Every event, active or not, soonest first. */
export async function listAllEvents(): Promise<AdminEvent[]> {
  const { data } = await apiClient.get<AdminEvent[]>('/admin/events')
  return data
}

/** Hide (false) or show (true) an event in the public catalog. */
export async function setEventActive(id: string, active: boolean): Promise<void> {
  await apiClient.put(`/admin/events/${id}/active`, { active })
}

/** All users, sorted by name. */
export async function listUsers(): Promise<UserSummary[]> {
  const { data } = await apiClient.get<UserSummary[]>('/admin/users')
  return data
}

/** Makes an attendee an organiser. They get the new role at their next login. */
export async function promoteToOrganiser(id: string): Promise<void> {
  await apiClient.put(`/admin/users/${id}/role`)
}

/** Deactivate (block login) or activate a user. Admin accounts cannot be deactivated. */
export async function setUserActive(id: string, active: boolean): Promise<void> {
  await apiClient.put(`/admin/users/${id}/active`, { active })
}
