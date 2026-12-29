import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { DEMO_PASSWORD } from '../../mocks/data.ts'
import { getDb } from '../../mocks/db.ts'
import { ATTENDEE, ORGANISER, renderApp } from '../../test/renderApp.tsx'

const seatsLeft = (id: string) => getDb().tickets.find((t) => t.id === id)!.availableSeats

describe('Booking tickets', () => {
  it('books the chosen ticket and shows the booking reference', async () => {
    const user = userEvent.setup()
    renderApp('/events/e1', ATTENDEE)
    const vip = (await screen.findByRole('heading', { name: 'VIP' })).closest('.ticket-card') as HTMLElement
    await user.click(within(vip).getByRole('button', { name: 'Select' }))
    const dialog = screen.getByRole('dialog')
    expect(within(dialog).getByRole('radio', { name: /VIP/ })).toBeChecked()
    await user.click(within(dialog).getByRole('button', { name: 'More tickets' }))
    await user.click(within(dialog).getByRole('button', { name: 'Confirm Booking' }))

    expect(await screen.findByRole('heading', { name: 'Booking confirmed!' })).toBeInTheDocument()
    const booking = getDb().bookings.at(-1)!
    expect(booking).toMatchObject({ userId: ATTENDEE.id, ticketCategoryId: 't-e1-2', quantity: 2 })
    expect(await screen.findByText(booking.bookingRef)).toBeInTheDocument()
    expect(screen.getByText('₹4,998')).toBeInTheDocument()
    expect(seatsLeft('t-e1-2')).toBe(44)
  })

  it('shows the server message when the seats were just sold', async () => {
    const user = userEvent.setup()
    renderApp('/events/e1', ATTENDEE)
    await user.click(await screen.findByRole('button', { name: 'Book Tickets' }))
    getDb().tickets.find((t) => t.id === 't-e1-1')!.availableSeats = 0
    await user.click(screen.getByRole('button', { name: 'Confirm Booking' }))
    expect(await within(screen.getByRole('dialog')).findByRole('alert')).toHaveTextContent('Only 0 seat(s) left')
  })

  it('asks a guest to log in, then continues to the booking', async () => {
    const user = userEvent.setup()
    renderApp('/events/e1')
    await user.click(await screen.findByRole('button', { name: 'Book Tickets' }))
    const login = await screen.findByRole('dialog')
    await user.type(within(login).getByLabelText('Email'), ATTENDEE.email)
    await user.type(within(login).getByLabelText('Password'), DEMO_PASSWORD)
    await user.click(within(login).getByRole('button', { name: 'Login' }))
    await user.click(await within(login).findByRole('button', { name: 'OK' }))
    expect(await screen.findByRole('heading', { name: 'Book tickets' })).toBeInTheDocument()
  })

  it('does not let an organiser book', async () => {
    renderApp('/events/e1', ORGANISER)
    await userEvent.click(await screen.findByRole('button', { name: 'Book Tickets' }))
    expect(await screen.findByText('Only attendees can book tickets')).toBeInTheDocument()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('disables booking when every ticket is sold out', async () => {
    for (const t of getDb().tickets.filter((x) => x.eventId === 'e1')) t.availableSeats = 0
    renderApp('/events/e1', ATTENDEE)
    expect(await screen.findByRole('button', { name: 'Sold out' })).toBeDisabled()
  })

  it('shows a message for an unknown event', async () => {
    renderApp('/events/nope')
    expect(await screen.findByRole('link', { name: 'Browse events' })).toHaveAttribute('href', '/')
  })
})

describe('Booking confirmation', () => {
  it('copies the booking reference', async () => {
    const user = userEvent.setup()
    renderApp('/bookings/b1/confirmation', ATTENDEE)
    await user.click(await screen.findByRole('button', { name: 'Copy' }))
    expect(await screen.findByText('Booking reference copied')).toBeInTheDocument()
    expect(await navigator.clipboard.readText()).toBe('EZ-7KQ2MX')
  })

  it('tells the user when copying fails', async () => {
    const user = userEvent.setup()
    vi.spyOn(navigator.clipboard, 'writeText').mockRejectedValueOnce(new Error('blocked'))
    renderApp('/bookings/b1/confirmation', ATTENDEE)
    await user.click(await screen.findByRole('button', { name: 'Copy' }))
    expect(await screen.findByText('Could not copy. Please note it down.')).toBeInTheDocument()
  })

  it("does not show another attendee's booking", async () => {
    renderApp('/bookings/b3/confirmation', ATTENDEE)
    expect(await screen.findByRole('link', { name: 'My Bookings', hidden: false, current: false })).toBeInTheDocument()
    expect(screen.queryByText('EZ-3HD8RC')).not.toBeInTheDocument()
  })
})

describe('My bookings', () => {
  it('cancels a booking and releases its seats', async () => {
    const user = userEvent.setup()
    const before = seatsLeft('t-e1-1')
    renderApp('/my-bookings', ATTENDEE)
    const item = (await screen.findByText('EZ-7KQ2MX')).closest('.booking-item') as HTMLElement
    await user.click(within(item).getByRole('button', { name: 'Cancel' }))
    await user.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Cancel booking' }))
    expect(await screen.findByText('Booking EZ-7KQ2MX cancelled. Seats released.')).toBeInTheDocument()
    expect(seatsLeft('t-e1-1')).toBe(before + 2)
    await user.click(await screen.findByRole('tab', { name: 'Cancelled (1)' }))
    expect(screen.getByText('EZ-7KQ2MX')).toBeInTheDocument()
  })

  it('keeps the booking when the user changes their mind', async () => {
    const user = userEvent.setup()
    renderApp('/my-bookings', ATTENDEE)
    const item = (await screen.findByText('EZ-7KQ2MX')).closest('.booking-item') as HTMLElement
    await user.click(within(item).getByRole('button', { name: 'Cancel' }))
    await user.click(screen.getByRole('button', { name: 'Keep booking' }))
    expect(getDb().bookings.find((b) => b.id === 'b1')?.status).toBe('CONFIRMED')
  })

  it('shows a hint when there are no bookings', async () => {
    getDb().bookings = []
    renderApp('/my-bookings', ATTENDEE)
    expect(await screen.findByText('No upcoming bookings')).toBeInTheDocument()
  })
})
