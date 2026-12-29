import { AxiosError, AxiosHeaders, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import apiClient from './apiClient.ts'
import { readSession } from './session.ts'
import { getToken, setToken } from './tokenStorage.ts'

// src/test/setup.ts replaces these services in page tests; here we test the real ones against a fake backend.
const admin = await vi.importActual<typeof import('./adminService.ts')>('./adminService.ts')
const auth = await vi.importActual<typeof import('./authService.ts')>('./authService.ts')
const bookings = await vi.importActual<typeof import('./bookingService.ts')>('./bookingService.ts')
const categories = await vi.importActual<typeof import('./categoryService.ts')>('./categoryService.ts')
const events = await vi.importActual<typeof import('./eventService.ts')>('./eventService.ts')
const organiser = await vi.importActual<typeof import('./organiserService.ts')>('./organiserService.ts')

const originalAdapter = apiClient.defaults.adapter
let sent: { method?: string; url?: string; body: unknown; params: unknown }[] = []
let reply: unknown

beforeEach(() => {
  sent = []
  reply = undefined
  apiClient.defaults.adapter = async (config: InternalAxiosRequestConfig): Promise<AxiosResponse> => {
    const body: unknown = config.data ? JSON.parse(config.data as string) : undefined
    sent.push({ method: config.method, url: config.url, body, params: config.params })
    return { data: reply, status: 200, statusText: 'OK', headers: new AxiosHeaders(), config }
  }
})

afterEach(() => {
  apiClient.defaults.adapter = originalAdapter
})

const ticket = { name: 'VIP', price: 10, totalSeats: 5 }

describe('Services call the right endpoint', () => {
  it.each<[string, () => Promise<unknown>, string, string, unknown]>([
    ['admin stats', () => admin.getStats(), 'get', '/admin/stats', undefined],
    ['admin events', () => admin.listAllEvents(), 'get', '/admin/events', undefined],
    ['event on/off', () => admin.setEventActive('e1', false), 'put', '/admin/events/e1/active', { active: false }],
    ['users', () => admin.listUsers(), 'get', '/admin/users', undefined],
    ['promote', () => admin.promoteToOrganiser('u1'), 'put', '/admin/users/u1/role', undefined],
    ['user on/off', () => admin.setUserActive('u1', true), 'put', '/admin/users/u1/active', { active: true }],
    ['categories', () => categories.listCategories(), 'get', '/categories', undefined],
    ['add category', () => categories.createCategory('Comedy'), 'post', '/categories', { name: 'Comedy' }],
    ['rename category', () => categories.updateCategory('c1', 'Fun'), 'put', '/categories/c1', { name: 'Fun' }],
    ['delete category', () => categories.deleteCategory('c1'), 'delete', '/categories/c1', undefined],
    ['my events', () => organiser.myEvents(), 'get', '/organiser/events', undefined],
    ['my event', () => organiser.getMyEvent('e1'), 'get', '/organiser/events/e1', undefined],
    ['delete event', () => organiser.deleteEvent('e1'), 'delete', '/events/e1', undefined],
    ['tickets', () => organiser.listTicketCategories('e1'), 'get', '/organiser/events/e1/ticket-categories', undefined],
    ['add ticket', () => organiser.addTicketCategory('e1', ticket), 'post', '/events/e1/ticket-categories', ticket],
    ['edit ticket', () => organiser.updateTicketCategory('t1', ticket), 'put', '/ticket-categories/t1', ticket],
    ['delete ticket', () => organiser.deleteTicketCategory('t1'), 'delete', '/ticket-categories/t1', undefined],
    ['cancel booking', () => bookings.cancelBooking('EVZ/1'), 'put', '/bookings/EVZ%2F1/cancel', undefined],
  ])('%s', async (_name, call, method, url, body) => {
    reply = { from: 'backend' }
    const result = await call()
    expect(sent).toEqual([{ method, url, body, params: undefined }])
    if (result !== undefined) expect(result).toEqual(reply)
  })
})

describe('organiserService', () => {
  it('sends the event date as an exact moment', async () => {
    const request = { title: 'A', description: 'B', eventDate: '2027-06-01T19:00', venue: 'C', coverImageUrl: '', categoryId: 'c' }
    const eventDate = new Date('2027-06-01T19:00').toISOString()
    await organiser.createEvent(request)
    await organiser.updateEvent('e1', request)
    expect(sent.map((s) => [s.method, s.url])).toEqual([
      ['post', '/events'],
      ['put', '/events/e1'],
    ])
    expect(sent[0].body).toEqual({ ...request, eventDate })
    expect(sent[1].body).toEqual({ ...request, eventDate })
  })
})

describe('eventService', () => {
  it('leaves empty filters out and replaces a missing cover image with an empty text', async () => {
    reply = [{ id: 'e1', coverImageUrl: null }]
    expect(await events.listEvents({ categoryId: '', search: '  rock ', sort: 'date' })).toEqual([
      { id: 'e1', coverImageUrl: '' },
    ])
    expect(sent[0].params).toEqual({ categoryId: undefined, search: 'rock', sort: 'date' })
  })

  it('loads one event', async () => {
    reply = { id: 'e1', coverImageUrl: null }
    expect(await events.getEvent('e1')).toEqual({ id: 'e1', coverImageUrl: '' })
    expect(sent[0].url).toBe('/events/e1')
  })
})

describe('bookingService', () => {
  const row = {
    id: 'b1', bookRefNum: 'EVZ-1', ticketCategoryId: 't1', quantity: 3, unitPrice: 100, status: 'CONFIRMED',
    createdAt: '2026-12-01T10:00:00Z', ticketCategoryName: 'VIP', eventId: 'e1', eventTitle: 'Rock',
    eventDate: '2027-01-15T13:30:00Z', venue: 'HICC', coverImageUrl: 'https://x.test/a.png',
  }

  it('creates a booking and works out the total', async () => {
    reply = row
    const booking = await bookings.createBooking({ ticketCategoryId: 't1', quantity: 3 })
    expect(sent[0]).toMatchObject({ method: 'post', url: '/bookings', body: { ticketCategoryId: 't1', quantity: 3 } })
    expect(booking).toMatchObject({ bookingRef: 'EVZ-1', price: 100, total: 300, eventTitle: 'Rock' })
  })

  it('uses safe text when the event was removed', async () => {
    reply = [{ ...row, ticketCategoryName: null, eventId: null, eventTitle: null, eventDate: null, venue: null, coverImageUrl: null }]
    expect((await bookings.myBookings())[0]).toMatchObject({
      ticketCategoryName: 'Ticket', eventTitle: 'Event removed', eventId: '', eventDate: '', venue: '', coverImageUrl: '',
    })
  })

  it('finds one booking in the list, or reports that it is missing', async () => {
    reply = [row]
    expect(await bookings.getBooking('b1')).toMatchObject({ id: 'b1' })
    await expect(bookings.getBooking('b2')).rejects.toThrow('Booking was not found')
  })
})

describe('authService', () => {
  const tokenFor = (claims: object) => `h.${btoa(JSON.stringify(claims)).replace(/\+/g, '-').replace(/\//g, '_')}.s`

  it('registers and returns an attendee', async () => {
    const request = { name: ' Asha ', email: ' Asha@Test.com ', password: 'secret123' }
    expect(await auth.register(request)).toMatchObject({ name: 'Asha', email: 'asha@test.com', role: 'ATTENDEE' })
    expect(sent[0]).toMatchObject({ method: 'post', url: '/auth/register', body: request })
  })

  it('logs in, reads the user from the token and saves the login', async () => {
    const token = tokenFor({ sub: 'org1@eventzone.com', roles: ['ORGANISER'] })
    reply = { token }
    const user = await auth.login({ email: 'org1@eventzone.com', password: 'secret123', role: 'ORGANISER' })
    expect(sent[0].body).toEqual({ email: 'org1@eventzone.com', password_hash: 'secret123', role: 'ORGANISER' })
    expect(user).toMatchObject({ email: 'org1@eventzone.com', role: 'ORGANISER' })
    expect(getToken()).toBe(token)
    expect(readSession()).toEqual(user)
  })

  it('clears the login on logout even when the server cannot be reached', async () => {
    reply = { token: tokenFor({ sub: 'user1@eventzone.com' }) }
    await auth.login({ email: 'user1@eventzone.com', password: 'secret123', role: 'ATTENDEE' })
    apiClient.defaults.adapter = () => Promise.reject(new AxiosError('Network Error'))
    await auth.logout()
    expect(getToken()).toBeNull()
    expect(readSession()).toBeNull()
  })

  it('sends the saved token with each request', async () => {
    setToken('abc')
    let header: unknown
    apiClient.defaults.adapter = async (config) => {
      header = config.headers.get('Authorization')
      return { data: [], status: 200, statusText: 'OK', headers: new AxiosHeaders(), config }
    }
    await organiser.myEvents()
    expect(header).toBe('Bearer abc')
  })
})
