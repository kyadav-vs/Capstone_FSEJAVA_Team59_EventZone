import { delay, getDb, newId, requireRole, saveDb } from '../mocks/db.ts'
import type { EventCategory } from '../types/event.ts'
import { ServiceError } from './serviceError.ts'

// MOCK: GET/POST /api/categories, PUT/DELETE /api/categories/{id}

export function listCategories(): Promise<EventCategory[]> {
  const list = [...getDb().categories].sort((a, b) => a.name.localeCompare(b.name))
  return delay(list.map((c) => ({ ...c })))
}

function checkName(name: string, path: string, exceptId?: string): string {
  const trimmed = name.trim()
  if (!trimmed) throw new ServiceError('VALIDATION_ERROR', 'Category name is required', path)
  if (getDb().categories.some((c) => c.id !== exceptId && c.name.toLowerCase() === trimmed.toLowerCase())) {
    throw new ServiceError('CONFLICT', `Category '${trimmed}' already exists`, path)
  }
  return trimmed
}

export async function createCategory(name: string): Promise<EventCategory> {
  const path = '/api/categories'
  requireRole(path, 'ADMIN')
  await delay(null)
  const category = { id: newId('c'), name: checkName(name, path) }
  getDb().categories.push(category)
  saveDb()
  return { ...category }
}

export async function updateCategory(id: string, name: string): Promise<EventCategory> {
  const path = `/api/categories/${id}`
  requireRole(path, 'ADMIN')
  await delay(null)
  const category = getDb().categories.find((c) => c.id === id)
  if (!category) throw new ServiceError('NOT_FOUND', 'Category not found', path)
  category.name = checkName(name, path, id)
  saveDb()
  return { ...category }
}

export async function deleteCategory(id: string): Promise<void> {
  const path = `/api/categories/${id}`
  requireRole(path, 'ADMIN')
  await delay(null)
  const db = getDb()
  const used = db.events.filter((e) => e.categoryId === id).length
  if (used > 0) {
    throw new ServiceError('CONFLICT', `This category is used by ${used} event(s) and cannot be deleted`, path)
  }
  db.categories = db.categories.filter((c) => c.id !== id)
  saveDb()
}

/** Number of events in each category (admin list). */
export function countEventsByCategory(): Record<string, number> {
  const counts: Record<string, number> = {}
  for (const e of getDb().events) counts[e.categoryId] = (counts[e.categoryId] ?? 0) + 1
  return counts
}
