import '@testing-library/jest-dom/vitest'
import { cleanup } from '@testing-library/react'
import { afterEach, beforeEach } from 'vitest'
import { resetDb, setMockDelay } from '../mocks/db.ts'

// Every test starts with fresh demo data and no fake network delay.
beforeEach(() => {
  localStorage.clear()
  setMockDelay(0)
  resetDb()
})

// Remove rendered components after each test so tests don't affect each other.
afterEach(() => {
  cleanup()
})
