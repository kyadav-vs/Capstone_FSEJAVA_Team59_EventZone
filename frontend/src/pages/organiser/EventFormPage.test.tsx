import { fireEvent, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { getDb } from '../../mocks/db.ts'
import { ADMIN, ORGANISER, renderApp } from '../../test/renderApp.tsx'

const setDate = (value: string) => fireEvent.change(screen.getByLabelText('Date and time'), { target: { value } })

describe('Create event', () => {
  it('lists every category', async () => {
    renderApp('/organiser/events/new', ORGANISER)
    for (const name of ['Concert', 'Conference', 'Sports', 'Workshop']) {
      expect(await screen.findByRole('option', { name })).toBeInTheDocument()
    }
  })

  it('shows an error under each empty required field and saves nothing', async () => {
    const before = getDb().events.length
    renderApp('/organiser/events/new', ORGANISER)
    await userEvent.click(screen.getByRole('button', { name: 'Create event' }))
    expect(screen.getByText('Title is required')).toBeInTheDocument()
    expect(screen.getByText('Description is required')).toBeInTheDocument()
    expect(screen.getByText('Date and time are required')).toBeInTheDocument()
    expect(screen.getByText('Venue is required')).toBeInTheDocument()
    expect(screen.getByLabelText('Category')).toHaveAccessibleDescription('Choose a category')
    expect(getDb().events).toHaveLength(before)
  })

  it('rejects a past date and a bad image link', async () => {
    const user = userEvent.setup()
    renderApp('/organiser/events/new', ORGANISER)
    setDate('2020-01-01T10:00')
    await user.type(screen.getByLabelText('Cover image URL (optional)'), 'picture.jpg')
    await user.click(screen.getByRole('button', { name: 'Create event' }))
    expect(screen.getByText('Choose a date in the future')).toBeInTheDocument()
    expect(screen.getByText('Must start with http:// or https://')).toBeInTheDocument()
  })

  it('saves the event and opens its ticket page', async () => {
    const user = userEvent.setup()
    renderApp('/organiser/events/new', ORGANISER)
    await screen.findByRole('option', { name: 'Workshop' })
    await user.type(screen.getByLabelText('Title'), 'Java Day')
    await user.type(screen.getByLabelText('Description'), 'Learn Spring Boot')
    setDate('2027-06-01T19:00')
    await user.selectOptions(screen.getByLabelText('Category'), 'Workshop')
    await user.type(screen.getByLabelText('Venue'), 'T-Hub')
    await user.click(screen.getByRole('button', { name: 'Create event' }))

    expect(await screen.findByRole('heading', { name: 'Java Day' })).toBeInTheDocument()
    expect(screen.getByText('No ticket categories yet')).toBeInTheDocument()
    expect(getDb().events.find((e) => e.title === 'Java Day')).toMatchObject({
      organiserId: ORGANISER.id,
      categoryId: 'c-workshop',
      venue: 'T-Hub',
      eventDate: new Date('2027-06-01T19:00').toISOString(),
    })
  })

  it('shows a message when the cover image cannot be loaded', async () => {
    renderApp('/organiser/events/new', ORGANISER)
    expect(screen.getByText('No image yet')).toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Cover image URL (optional)'), 'https://x.test/a.png')
    fireEvent.error(screen.getByRole('img', { name: 'Cover preview' }))
    expect(screen.getByText('Image could not be loaded')).toBeInTheDocument()
  })
})

describe('Edit event', () => {
  it('fills in the saved details and saves a change', async () => {
    const user = userEvent.setup()
    renderApp('/organiser/events/e1/edit', ORGANISER)
    const title = await screen.findByLabelText('Title')
    expect(title).toHaveValue('Rock Night 2027')
    expect(screen.getByLabelText('Venue')).toHaveValue('HICC, Hyderabad')
    await user.clear(title)
    await user.type(title, 'Rock Night Live')
    await user.click(screen.getByRole('button', { name: 'Save changes' }))
    expect(await screen.findByRole('heading', { name: 'Organiser Dashboard' })).toBeInTheDocument()
    const saved = getDb().events.find((e) => e.id === 'e1')!
    expect(saved.title).toBe('Rock Night Live')
    expect(saved.eventDate).toBe('2027-01-15T13:30:00.000Z')
  })

  it("does not load another organiser's event", async () => {
    renderApp('/organiser/events/e3/edit', ORGANISER)
    expect(await screen.findByRole('alert')).toHaveTextContent('You can only manage your own events')
  })

  it('takes an admin back to the admin panel', async () => {
    renderApp('/organiser/events/e1/edit', ADMIN)
    expect(await screen.findByRole('link', { name: 'Cancel' })).toHaveAttribute('href', '/admin')
  })
})
