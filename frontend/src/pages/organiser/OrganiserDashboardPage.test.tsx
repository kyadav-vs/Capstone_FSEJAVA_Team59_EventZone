import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { getDb } from '../../mocks/db.ts'
import { ORGANISER, renderApp } from '../../test/renderApp.tsx'

async function deleteFromTable(title: string) {
  const user = userEvent.setup()
  renderApp('/organiser', ORGANISER)
  const row = (await screen.findByText(title)).closest('tr')!
  await user.click(within(row).getByRole('button', { name: 'Delete' }))
  return { user, dialog: screen.getByRole('dialog') }
}

describe('Organiser dashboard', () => {
  it('adds up tickets sold and revenue for own events only', async () => {
    renderApp('/organiser', ORGANISER)
    await screen.findByText('Rock Night 2027')
    const stat = (label: string) => screen.getByText(label, { selector: '.stat-label' }).nextElementSibling
    expect(stat('My events')).toHaveTextContent('5')
    // 2 General + 4 VIP + 1 React + 3 Cloud & AI
    expect(stat('Tickets sold')).toHaveTextContent('10')
    expect(stat('Revenue')).toHaveTextContent('₹28,990')
    expect(screen.queryByText('City Marathon 2027')).not.toBeInTheDocument()
  })

  it('shows a hint when there are no events', async () => {
    getDb().events = []
    renderApp('/organiser', ORGANISER)
    expect(await screen.findByText('No events yet')).toBeInTheDocument()
  })

  it('deletes an event without bookings', async () => {
    const { user, dialog } = await deleteFromTable('Jazz by the Bay')
    await user.click(within(dialog).getByRole('button', { name: 'Delete' }))
    expect(await screen.findByText('"Jazz by the Bay" deleted')).toBeInTheDocument()
    await waitFor(() => expect(screen.queryByText('Jazz by the Bay')).not.toBeInTheDocument())
  })

  it('keeps an event that has bookings', async () => {
    const { user, dialog } = await deleteFromTable('Rock Night 2027')
    await user.click(within(dialog).getByRole('button', { name: 'Delete' }))
    expect(await screen.findByText(/already has bookings and cannot be deleted/)).toBeInTheDocument()
    expect(getDb().events.some((e) => e.id === 'e1')).toBe(true)
  })

  it('does nothing when the delete is cancelled', async () => {
    const { user, dialog } = await deleteFromTable('Jazz by the Bay')
    await user.click(within(dialog).getByRole('button', { name: 'Cancel' }))
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(getDb().events.some((e) => e.id === 'e9')).toBe(true)
  })
})
