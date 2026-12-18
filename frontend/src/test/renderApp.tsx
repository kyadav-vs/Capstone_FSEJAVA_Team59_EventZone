import { render } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import App from '../App.tsx'
import AppProviders from '../context/AppProviders.tsx'
import type { AuthUser } from '../types/user.ts'

/** Demo users from the mock data (same ids, so the mock services accept them). */
export const ATTENDEE: AuthUser = { id: 'u-att1', name: 'Divya', email: 'user1@eventzone.com', role: 'ATTENDEE' }
export const ORGANISER: AuthUser = { id: 'u-org1', name: 'Arjun Events', email: 'org1@eventzone.com', role: 'ORGANISER' }
export const ADMIN: AuthUser = { id: 'u-admin', name: 'Admin', email: 'admin@eventzone.com', role: 'ADMIN' }

/** Renders the whole app at a path, as a guest or as the given user. */
export function renderApp(path: string, user: AuthUser | null = null) {
  return render(
    <MemoryRouter initialEntries={[path]}>
      <AppProviders initialUser={user}>
        <App />
      </AppProviders>
    </MemoryRouter>,
  )
}
