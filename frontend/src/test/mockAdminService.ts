import { delay, getDb, requireRole, saveDb } from '../mocks/db.ts'
import type { AdminEvent } from '../types/event.ts'
import type { UserSummary } from '../types/user.ts'
import { toOrganiserEvent } from './mockOrganiserService.ts'
import { ServiceError } from '../services/serviceError.ts'

/**
 * Tests only: stands in for services/adminService.ts (which calls the Spring Boot API),
 * so component tests run on the in-memory demo data without a backend.
 */

export interface AdminStats {
  totalEvents: number
  activeEvents: number
  categories: number
  confirmedBookings: number
  users: number
}

export async function getStats(): Promise<AdminStats> {
  requireRole('/api/admin/stats', 'ADMIN')
  const db = getDb()
  return delay({
    totalEvents: db.events.length,
    activeEvents: db.events.filter((e) => e.active).length,
    categories: db.categories.length,
    confirmedBookings: db.bookings.filter((b) => b.status === 'CONFIRMED').length,
    users: db.users.length,
  })
}

export async function listAllEvents(): Promise<AdminEvent[]> {
  requireRole('/api/admin/events', 'ADMIN')
  const db = getDb()
  const list = [...db.events]
    .sort((a, b) => a.eventDate.localeCompare(b.eventDate))
    .map((e) => ({ ...toOrganiserEvent(e), organiserName: db.users.find((u) => u.id === e.organiserId)?.name ?? '' }))
  return delay(list)
}

export async function setEventActive(id: string, active: boolean): Promise<void> {
  const path = `/api/admin/events/${id}/active`
  requireRole(path, 'ADMIN')
  await delay(null)
  const event = getDb().events.find((e) => e.id === id)
  if (!event) throw new ServiceError('NOT_FOUND', 'Event not found', path)
  event.active = active
  saveDb()
}

export async function listUsers(): Promise<UserSummary[]> {
  requireRole('/api/admin/users', 'ADMIN')
  const list = getDb().users.map(({ id, name, email, role, createdAt, active }) => ({
    id,
    name,
    email,
    role,
    createdAt,
    active: active !== false,
  }))
  return delay(list.sort((a, b) => a.name.localeCompare(b.name)))
}

export async function promoteToOrganiser(id: string): Promise<void> {
  const path = `/api/admin/users/${id}/role`
  requireRole(path, 'ADMIN')
  await delay(null)
  const user = getDb().users.find((u) => u.id === id)
  if (!user) throw new ServiceError('NOT_FOUND', 'User not found', path)
  if (user.role !== 'ATTENDEE') throw new ServiceError('BAD_REQUEST', 'Only attendees can be promoted', path)
  user.role = 'ORGANISER'
  saveDb()
}

/** Deactivate (block login) or activate a user. Admin accounts cannot be deactivated. */
export async function setUserActive(id: string, active: boolean): Promise<void> {
  const path = `/api/admin/users/${id}/active`
  requireRole(path, 'ADMIN')
  await delay(null)
  const user = getDb().users.find((u) => u.id === id)
  if (!user) throw new ServiceError('NOT_FOUND', 'User not found', path)
  if (user.role === 'ADMIN') throw new ServiceError('BAD_REQUEST', 'Admin accounts cannot be deactivated', path)
  user.active = active
  saveDb()
}
