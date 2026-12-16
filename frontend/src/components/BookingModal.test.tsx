import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { EventDetail } from '../types/event.ts'
import BookingModal from './BookingModal.tsx'

const event: EventDetail = {
  id: 'e1',
  title: 'Rock Night 2027',
  description: 'Live music',
  eventDate: '2027-01-15T13:30:00.000Z',
  venue: 'HICC, Hyderabad',
  coverImageUrl: '',
  categoryId: 'c-concert',
  categoryName: 'Concert',
  organiserName: 'Arjun Events',
  ticketCategories: [
    { id: 't-e1-1', name: 'General', price: 999, totalSeats: 200, availableSeats: 198 },
    { id: 't-e1-2', name: 'VIP', price: 2499, totalSeats: 50, availableSeats: 3 },
    { id: 't-e1-3', name: 'Backstage', price: 5000, totalSeats: 5, availableSeats: 0 },
  ],
}

function renderModal() {
  const user = userEvent.setup()
  render(<BookingModal event={event} onClose={vi.fn()} onBooked={vi.fn()} />)
  return user
}

const total = () => screen.getByTestId('booking-total').textContent

describe('BookingModal', () => {
  it('updates the total when the quantity changes', async () => {
    const user = renderModal()
    expect(total()).toBe('₹999')
    await user.click(screen.getByRole('button', { name: 'More tickets' }))
    await user.click(screen.getByRole('button', { name: 'More tickets' }))
    expect(screen.getByLabelText('Number of tickets')).toHaveTextContent('3')
    expect(total()).toBe('₹2,997')
  })

  it('does not allow more than 5 tickets', async () => {
    const user = renderModal()
    const more = screen.getByRole('button', { name: 'More tickets' })
    for (let i = 0; i < 6; i++) await user.click(more)
    expect(screen.getByLabelText('Number of tickets')).toHaveTextContent('5')
    expect(more).toBeDisabled()
  })

  it('does not allow more tickets than seats left', async () => {
    const user = renderModal()
    await user.click(screen.getByRole('radio', { name: /VIP/ }))
    const more = screen.getByRole('button', { name: 'More tickets' })
    for (let i = 0; i < 5; i++) await user.click(more)
    expect(screen.getByLabelText('Number of tickets')).toHaveTextContent('3')
    expect(more).toBeDisabled()
    expect(total()).toBe('₹7,497')
  })

  it('disables sold-out ticket categories', () => {
    renderModal()
    expect(screen.getByRole('radio', { name: /Backstage/ })).toBeDisabled()
  })
})
