import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { ADMIN, ATTENDEE, ORGANISER, renderApp } from './test/renderApp.tsx'

describe('Public pages', () => {
  it('shows the home page with events at /', async () => {
    renderApp('/')
    expect(screen.getByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument()
    expect(await screen.findByRole('heading', { name: 'React for Beginners' })).toBeInTheDocument()
  })

  it('filters events by category', async () => {
    renderApp('/')
    await screen.findByRole('heading', { name: 'React for Beginners' })
    await userEvent.click(screen.getByRole('tab', { name: 'Sports' }))
    await waitFor(() =>
      expect(screen.queryByRole('heading', { name: 'React for Beginners' })).not.toBeInTheDocument(),
    )
    expect(await screen.findByRole('heading', { name: 'City Marathon 2027' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Premier Football Finals' })).toBeInTheDocument()
  })

  it('shows the event details page at /events/:id', async () => {
    renderApp('/events/e1')
    expect(await screen.findByRole('heading', { name: 'Rock Night 2027', level: 1 })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'VIP' })).toBeInTheDocument()
  })

  it('shows the not found page for unknown routes', () => {
    renderApp('/nope')
    expect(screen.getByRole('heading', { name: 'Page not found' })).toBeInTheDocument()
  })
})

describe('Role-protected pages', () => {
  it('opens the login dialog when a guest opens My Bookings', async () => {
    renderApp('/my-bookings')
    const dialog = await screen.findByRole('dialog')
    expect(within(dialog).getByRole('heading', { name: 'Login' })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument()
  })

  it('lets an attendee see their bookings', async () => {
    renderApp('/my-bookings', ATTENDEE)
    expect(screen.getByRole('heading', { name: 'My Bookings' })).toBeInTheDocument()
    expect(await screen.findByText('EZ-7KQ2MX')).toBeInTheDocument()
  })

  it('lets an organiser see the dashboard with their events', async () => {
    renderApp('/organiser', ORGANISER)
    expect(screen.getByRole('heading', { name: 'Organiser Dashboard' })).toBeInTheDocument()
    expect(await screen.findByText('Rock Night 2027')).toBeInTheDocument()
  })

  it('lets an admin see the admin panel', () => {
    renderApp('/admin', ADMIN)
    expect(screen.getByRole('heading', { name: 'Admin Panel' })).toBeInTheDocument()
  })

  it('sends an attendee away from the admin panel with a message', async () => {
    renderApp('/admin', ATTENDEE)
    expect(screen.getByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument()
    expect(await screen.findByText("You don't have access to that page")).toBeInTheDocument()
  })

  it('sends an organiser away from the admin panel', () => {
    renderApp('/admin', ORGANISER)
    expect(screen.getByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument()
  })
})

describe('Navigation by role', () => {
  it('shows Login and Register buttons to a guest', () => {
    renderApp('/')
    expect(screen.getByRole('button', { name: 'Login' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Register' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'Admin' })).not.toBeInTheDocument()
  })

  it('shows the Admin link only to an admin', () => {
    renderApp('/', ADMIN)
    expect(screen.getByRole('link', { name: 'Admin' })).toBeInTheDocument()
    expect(screen.queryByRole('link', { name: 'My Bookings' })).not.toBeInTheDocument()
  })
})
