import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { getDb } from '../../mocks/db.ts'
import { ADMIN, renderApp } from '../../test/renderApp.tsx'

async function openTab(name: 'Categories' | 'Events' | 'Users', rowText: string) {
  const user = userEvent.setup()
  renderApp('/admin', ADMIN)
  await user.click(within(screen.getByRole('navigation', { name: 'Admin sections' })).getByRole('button', { name }))
  const row = (await screen.findByText(rowText, { selector: 'strong' })).closest('tr')!
  return { user, row }
}

const confirm = (user: ReturnType<typeof userEvent.setup>, name: string) =>
  user.click(within(screen.getByRole('dialog')).getByRole('button', { name }))

describe('Admin overview', () => {
  it('shows the counts and opens the matching section', async () => {
    renderApp('/admin', ADMIN)
    const users = await screen.findByRole('button', { name: 'Users 5' })
    expect(screen.getByRole('button', { name: 'Total events 9' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Confirmed bookings 4' })).toBeInTheDocument()
    await userEvent.click(users)
    expect(await screen.findByRole('heading', { name: 'Users' })).toBeInTheDocument()
  })
})

describe('Admin categories', () => {
  it('adds a category', async () => {
    const { user } = await openTab('Categories', 'Sports')
    await user.click(screen.getByRole('button', { name: '+ Add category' }))
    await confirm(user, 'Save')
    expect(screen.getByText('Name is required')).toBeInTheDocument()
    await user.type(screen.getByLabelText('Category name'), 'Comedy')
    await confirm(user, 'Save')
    expect(await screen.findByText('Category "Comedy" added')).toBeInTheDocument()
    expect(getDb().categories.some((c) => c.name === 'Comedy')).toBe(true)
  })

  it('does not allow a duplicate name', async () => {
    const { user } = await openTab('Categories', 'Sports')
    await user.click(screen.getByRole('button', { name: '+ Add category' }))
    await user.type(screen.getByLabelText('Category name'), 'concert')
    await confirm(user, 'Save')
    expect(await screen.findByText("Category 'concert' already exists")).toBeInTheDocument()
  })

  it('renames a category', async () => {
    const { user, row } = await openTab('Categories', 'Sports')
    await user.click(within(row).getByRole('button', { name: 'Rename' }))
    const name = screen.getByLabelText('Category name')
    expect(name).toHaveValue('Sports')
    await user.clear(name)
    await user.type(name, 'Games')
    await confirm(user, 'Save')
    expect(await screen.findByText('Category renamed to "Games"')).toBeInTheDocument()
    expect(getDb().categories.find((c) => c.id === 'c-sports')?.name).toBe('Games')
  })

  it('deletes an unused category but keeps one that events use', async () => {
    getDb().categories.push({ id: 'c-unused', name: 'Unused' })
    const { user, row } = await openTab('Categories', 'Unused')
    await user.click(within(row).getByRole('button', { name: 'Delete' }))
    await confirm(user, 'Delete')
    expect(await screen.findByText('Category "Unused" deleted')).toBeInTheDocument()

    const used = (await screen.findByText('Sports', { selector: 'strong' })).closest('tr')!
    await user.click(within(used).getByRole('button', { name: 'Delete' }))
    await confirm(user, 'Delete')
    expect(await screen.findByText(/used by 2 event\(s\) and cannot be deleted/)).toBeInTheDocument()
    expect(getDb().categories.some((c) => c.id === 'c-sports')).toBe(true)
  })
})

describe('Admin events', () => {
  it('filters by search text and category', async () => {
    const { user } = await openTab('Events', 'Rock Night 2027')
    await user.type(screen.getByLabelText('Search events'), 'meera')
    expect(screen.queryByText('Rock Night 2027')).not.toBeInTheDocument()
    expect(screen.getByText('City Marathon 2027')).toBeInTheDocument()
    await user.selectOptions(screen.getByLabelText('Filter by category'), 'Concert')
    expect(screen.getByText('No events match')).toBeInTheDocument()
  })

  it('hides an event and shows it again', async () => {
    const { user } = await openTab('Events', 'Rock Night 2027')
    await user.click(screen.getByRole('checkbox', { name: 'Deactivate Rock Night 2027' }))
    await confirm(user, 'Deactivate')
    const activate = await screen.findByRole('checkbox', { name: 'Activate Rock Night 2027' })
    expect(getDb().events.find((e) => e.id === 'e1')?.active).toBe(false)
    await user.click(activate)
    await confirm(user, 'Activate')
    expect(await screen.findByRole('checkbox', { name: 'Deactivate Rock Night 2027' })).toBeChecked()
    expect(getDb().events.find((e) => e.id === 'e1')?.active).toBe(true)
  })

  it('deletes an event without bookings but keeps one with bookings', async () => {
    const { user, row } = await openTab('Events', 'Jazz by the Bay')
    await user.click(within(row).getByRole('button', { name: 'Delete' }))
    await confirm(user, 'Delete')
    expect(await screen.findByText('"Jazz by the Bay" deleted')).toBeInTheDocument()

    const booked = (await screen.findByText('Rock Night 2027', { selector: 'strong' })).closest('tr')!
    await user.click(within(booked).getByRole('button', { name: 'Delete' }))
    await confirm(user, 'Delete')
    expect(await screen.findByText(/already has bookings and cannot be deleted/)).toBeInTheDocument()
    expect(getDb().events.some((e) => e.id === 'e1')).toBe(true)
  })
})

describe('Admin users', () => {
  it('promotes an attendee to organiser', async () => {
    const { user, row } = await openTab('Users', 'Divya')
    await user.click(within(row).getByRole('button', { name: 'Promote to Organiser' }))
    await confirm(user, 'Promote')
    expect(await screen.findByText('Divya is now an organiser')).toBeInTheDocument()
    expect(getDb().users.find((u) => u.id === 'u-att1')?.role).toBe('ORGANISER')
  })

  it('deactivates and activates a user', async () => {
    const { user } = await openTab('Users', 'Divya')
    await user.click(screen.getByRole('checkbox', { name: 'Deactivate Divya' }))
    await confirm(user, 'Deactivate')
    const activate = await screen.findByRole('checkbox', { name: 'Activate Divya' })
    expect(getDb().users.find((u) => u.id === 'u-att1')?.active).toBe(false)
    await user.click(activate)
    await confirm(user, 'Activate')
    await waitFor(() => expect(getDb().users.find((u) => u.id === 'u-att1')?.active).toBe(true))
  })

  it('has no on/off switch or promote button for an admin account', async () => {
    const { row } = await openTab('Users', 'Admin')
    expect(within(row).queryByRole('checkbox')).not.toBeInTheDocument()
    expect(within(row).queryByRole('button')).not.toBeInTheDocument()
  })
})
