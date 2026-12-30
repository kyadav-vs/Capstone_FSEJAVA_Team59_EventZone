import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { readSession } from '../services/session.ts'
import { ATTENDEE, ORGANISER, renderApp } from '../test/renderApp.tsx'

describe('Top bar', () => {
  it('searches events and clears the search', async () => {
    const user = userEvent.setup()
    renderApp('/')
    await user.type(screen.getByRole('searchbox', { name: 'Search events or venues' }), 'marathon{Enter}')
    expect(await screen.findByText(/Results for “marathon”/)).toBeInTheDocument()
    expect(await screen.findByRole('heading', { name: 'City Marathon 2027' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'React for Beginners' })).not.toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Clear search' }))
    expect(await screen.findByRole('heading', { name: 'React for Beginners' })).toBeInTheDocument()
    expect(screen.getByRole('searchbox', { name: 'Search events or venues' })).toHaveValue('')
  })

  it('offers all events when nothing matches', async () => {
    renderApp('/?q=zzzz')
    await userEvent.click(await screen.findByRole('button', { name: 'Show all events' }))
    expect(await screen.findByRole('heading', { name: 'React for Beginners' })).toBeInTheDocument()
  })

  it('opens the profile from the user menu', async () => {
    const user = userEvent.setup()
    renderApp('/', ORGANISER)
    await user.click(screen.getByRole('button', { name: /Arjun Events/ }))
    await user.click(screen.getByRole('menuitem', { name: 'My profile' }))
    expect(screen.getByRole('heading', { name: 'My profile' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Go to Organiser Dashboard' })).toHaveAttribute('href', '/organiser')
    expect(screen.queryByRole('menu')).not.toBeInTheDocument()
  })

  it('closes the user menu when clicking elsewhere', async () => {
    const user = userEvent.setup()
    renderApp('/', ATTENDEE)
    await user.click(screen.getByRole('button', { name: /Divya/ }))
    expect(screen.getByRole('menu')).toBeInTheDocument()
    await user.click(screen.getByRole('heading', { name: 'Upcoming Events' }))
    expect(screen.queryByRole('menu')).not.toBeInTheDocument()
  })

  it('logs out after confirming', async () => {
    const user = userEvent.setup()
    renderApp('/', ATTENDEE)
    await user.click(screen.getByRole('button', { name: /Divya/ }))
    await user.click(screen.getByRole('menuitem', { name: 'Logout' }))
    await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Logout' }))
    expect(await screen.findByText('Logged out')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Login' })).toBeInTheDocument()
    expect(readSession()).toBeNull()
  })
})

describe('Home page', () => {
  it('moves the banner with the arrows and dots', async () => {
    const user = userEvent.setup()
    renderApp('/')
    const banner = await screen.findByRole('region', { name: 'Featured events' })
    const title = () => within(banner).getByRole('heading').textContent
    expect(title()).toBe('Rock Night 2027')
    await user.click(within(banner).getByRole('button', { name: 'Next event' }))
    expect(title()).toBe('City Marathon 2027')
    await user.click(within(banner).getByRole('button', { name: 'Previous event' }))
    expect(title()).toBe('Rock Night 2027')
    await user.click(within(banner).getByRole('button', { name: 'Show React for Beginners' }))
    expect(title()).toBe('React for Beginners')
  })

  it('sorts by lowest price', async () => {
    renderApp('/')
    await screen.findByRole('heading', { name: 'React for Beginners' })
    await userEvent.selectOptions(screen.getByLabelText('Sort by'), 'Price: low to high')
    // City Marathon has the cheapest ticket (499)
    await waitFor(() =>
      expect(document.querySelector('.event-grid h3')).toHaveTextContent('City Marathon 2027'),
    )
  })

  it.each([
    '/login',
    '/register',
  ])('%s opens the dialog over the home page', async (path) => {
    renderApp(path)
    expect(await screen.findByRole('dialog')).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Upcoming Events' })).toBeInTheDocument()
  })
})
