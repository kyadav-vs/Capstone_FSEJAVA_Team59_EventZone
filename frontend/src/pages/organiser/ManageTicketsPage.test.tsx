import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { getDb } from '../../mocks/db.ts'
import { ORGANISER, renderApp } from '../../test/renderApp.tsx'

/** Opens the tickets of one event and waits for the table row of the given ticket. */
async function openTickets(eventId: string, ticketName: string) {
  const user = userEvent.setup()
  renderApp(`/organiser/events/${eventId}/tickets`, ORGANISER)
  const row = (await screen.findByText(ticketName)).closest('tr')!
  return { user, row }
}

const ticket = (id: string) => getDb().tickets.find((t) => t.id === id)

describe('Manage tickets', () => {
  it('shows seats, bookings and revenue with totals', async () => {
    const { row } = await openTickets('e1', 'VIP')
    const cells = (r: HTMLElement) => within(r).getAllByRole('cell').map((c) => c.textContent)
    // VIP: 4 of 50 seats booked at 2,499
    expect(cells(row).slice(0, 7)).toEqual(['VIP', '₹2,499', '50', '46', '1', '4', '₹9,996'])
    // Plus General: 2 of 200 booked at 999
    expect(cells(screen.getByText('Total').closest('tr')!).slice(2, 7)).toEqual(['250', '244', '2', '6', '₹11,994'])
  })

  it('shows a message for an unknown event', async () => {
    renderApp('/organiser/events/nope/tickets', ORGANISER)
    expect(await screen.findByText('Event not found', { selector: 'h1,h2,h3' })).toBeInTheDocument()
  })

  it('adds a ticket category', async () => {
    const { user } = await openTickets('e1', 'VIP')
    await user.click(screen.getByRole('button', { name: '+ Add ticket category' }))
    const dialog = screen.getByRole('dialog')
    await user.type(within(dialog).getByLabelText('Name'), 'Balcony')
    await user.type(within(dialog).getByLabelText('Price (₹)'), '499.50')
    await user.type(within(dialog).getByLabelText('Total seats'), '30')
    await user.click(within(dialog).getByRole('button', { name: 'Add' }))
    expect(await screen.findByText('"Balcony" added')).toBeInTheDocument()
    expect(getDb().tickets.find((t) => t.name === 'Balcony')).toMatchObject({
      eventId: 'e1',
      price: 499.5,
      totalSeats: 30,
      availableSeats: 30,
    })
  })

  it('uses a plain text box for the price and rejects letters', async () => {
    const { user } = await openTickets('e1', 'VIP')
    await user.click(screen.getByRole('button', { name: '+ Add ticket category' }))
    const dialog = screen.getByRole('dialog')
    const price = within(dialog).getByLabelText('Price (₹)')
    expect(price).toHaveAttribute('type', 'text')
    await user.type(price, 'abc')
    await user.click(within(dialog).getByRole('button', { name: 'Add' }))
    expect(price).toHaveAccessibleDescription('Enter numbers only, e.g. 499 or 499.50')
    expect(within(dialog).getByText('Name is required')).toBeInTheDocument()
  })

  it('shows the server message when the name is taken', async () => {
    const { user } = await openTickets('e1', 'VIP')
    await user.click(screen.getByRole('button', { name: '+ Add ticket category' }))
    const dialog = screen.getByRole('dialog')
    await user.type(within(dialog).getByLabelText('Name'), 'vip')
    await user.type(within(dialog).getByLabelText('Price (₹)'), '10')
    await user.type(within(dialog).getByLabelText('Total seats'), '10')
    await user.click(within(dialog).getByRole('button', { name: 'Add' }))
    expect(await within(dialog).findByRole('alert')).toHaveTextContent("'vip' already exists for this event")
  })

  it('edits seats but never below the seats already booked', async () => {
    const { user, row } = await openTickets('e1', 'VIP')
    await user.click(within(row).getByRole('button', { name: 'Edit' }))
    const dialog = screen.getByRole('dialog')
    const seats = within(dialog).getByLabelText('Total seats')
    expect(seats).toHaveAccessibleDescription('4 seats are already booked')
    await user.clear(seats)
    await user.type(seats, '3')
    await user.click(within(dialog).getByRole('button', { name: 'Save' }))
    expect(within(dialog).getByText('Cannot be less than the 4 seats already booked')).toBeInTheDocument()
    await user.clear(seats)
    await user.type(seats, '60')
    await user.click(within(dialog).getByRole('button', { name: 'Save' }))
    expect(await screen.findByText('"VIP" updated')).toBeInTheDocument()
    expect(ticket('t-e1-2')).toMatchObject({ totalSeats: 60, availableSeats: 56 })
  })

  it('deletes a ticket category without bookings', async () => {
    const { user, row } = await openTickets('e2', 'Early Bird')
    await user.click(within(row).getByRole('button', { name: 'Delete' }))
    await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Delete' }))
    expect(await screen.findByText('"Early Bird" deleted')).toBeInTheDocument()
    await waitFor(() => expect(screen.queryByText('Early Bird')).not.toBeInTheDocument())
    expect(ticket('t-e2-1')).toBeUndefined()
  })

  it('keeps a ticket category that has bookings', async () => {
    const { user, row } = await openTickets('e1', 'VIP')
    await user.click(within(row).getByRole('button', { name: 'Delete' }))
    await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Delete' }))
    expect(await screen.findByText(/already has bookings and cannot be deleted/)).toBeInTheDocument()
    expect(ticket('t-e1-2')).toBeDefined()
  })
})
