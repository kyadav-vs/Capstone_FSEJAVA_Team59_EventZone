import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import App from './App.tsx'
import AuthProvider from './context/AuthProvider.tsx'
import type { AuthUser, Role } from './types/user.ts'

function userWithRole(role: Role): AuthUser {
  return { id: 'u1', name: 'Test User', email: 'test@eventzone.com', role }
}

function renderAt(path: string, user: AuthUser | null = null) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider initialUser={user}>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  )
}

describe('Public pages', () => {
  it('shows the home page at /', () => {
    renderAt('/')
    expect(screen.getByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument()
  })

  it('shows the event details page at /events/:id', () => {
    renderAt('/events/abc123')
    expect(screen.getByText(/abc123/)).toBeInTheDocument()
  })

  it('shows the not found page for unknown routes', () => {
    renderAt('/nope')
    expect(screen.getByRole('heading', { name: 'Page not found' })).toBeInTheDocument()
  })
})

describe('Role-protected pages', () => {
  it('sends a guest to login', () => {
    renderAt('/my-bookings')
    expect(screen.getByRole('heading', { name: 'Login' })).toBeInTheDocument()
  })

  it('lets an attendee see My Bookings', () => {
    renderAt('/my-bookings', userWithRole('ATTENDEE'))
    expect(screen.getByRole('heading', { name: 'My Bookings' })).toBeInTheDocument()
  })

  it('lets an organiser see the dashboard', () => {
    renderAt('/organiser', userWithRole('ORGANISER'))
    expect(screen.getByRole('heading', { name: 'Organiser Dashboard' })).toBeInTheDocument()
  })

  it('lets an admin see the admin panel', () => {
    renderAt('/admin', userWithRole('ADMIN'))
    expect(screen.getByRole('heading', { name: 'Admin Panel' })).toBeInTheDocument()
  })

  it('sends an attendee away from the admin panel', () => {
    renderAt('/admin', userWithRole('ATTENDEE'))
    expect(screen.getByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument()
  })

  it('sends an organiser away from the admin panel', () => {
    renderAt('/admin', userWithRole('ORGANISER'))
    expect(screen.getByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument()
  })
})

describe('Navigation by role', () => {
  it('shows Login and Register to a guest', () => {
    renderAt('/')
    expect(screen.getByRole('link', { name: 'Login' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Admin' })).not.toBeInTheDocument()
  })

  it('shows the Admin link only to an admin', () => {
    renderAt('/', userWithRole('ADMIN'))
    expect(screen.getByRole('link', { name: 'Admin' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'My Bookings' })).not.toBeInTheDocument()
  })
})
