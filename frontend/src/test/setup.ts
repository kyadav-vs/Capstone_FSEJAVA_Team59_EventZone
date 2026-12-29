import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach, beforeEach, vi } from 'vitest'
import { resetDb, setMockDelay } from '../mocks/db.ts'

// The real services call the Spring Boot API; tests use in-memory stand-ins (src/test/mock*Service.ts).
vi.mock('../services/authService.ts', () => import('./mockAuthService.ts'))
vi.mock('../services/bookingService.ts', () => import('./mockBookingService.ts'))
vi.mock('../services/eventService.ts', () => import('./mockEventService.ts'))
vi.mock('../services/categoryService.ts', () => import('./mockCategoryService.ts'))
vi.mock('../services/organiserService.ts', () => import('./mockOrganiserService.ts'))
vi.mock('../services/adminService.ts', () => import('./mockAdminService.ts'))

// Every test starts with fresh demo data and no fake network delay.
// "Today" is fixed because the demo events have fixed dates (the first is 15 Jan 2027).
beforeEach(() => {
  vi.setSystemTime(new Date('2026-12-15T10:00:00.000Z'))
  localStorage.clear()
  setMockDelay(0)
  resetDb()
})

// Remove rendered components after each test so tests don't affect each other.
afterEach(() => {
  cleanup()
  vi.useRealTimers()
})
