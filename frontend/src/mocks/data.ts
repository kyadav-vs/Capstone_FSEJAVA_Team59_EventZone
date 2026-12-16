import type { Role } from '../types/user.ts'
import type { BookingStatus } from '../types/booking.ts'

/**
 * MOCK DATA - used until the frontend is connected to the Spring Boot API.
 * Shapes follow the database tables (users, event_category, event, ticket_category, booking).
 */

export interface DbUser {
  id: string
  name: string
  email: string
  /** Demo only. The real backend stores a BCrypt hash, never the password. */
  password: string
  role: Role
  /** false = deactivated by an admin. Older saved demo data may not have it: treat missing as active. */
  active?: boolean
  createdAt: string
}

export interface DbCategory {
  id: string
  name: string
}

export interface DbEvent {
  id: string
  organiserId: string
  categoryId: string
  title: string
  description: string
  eventDate: string
  venue: string
  coverImageUrl: string | null
  active: boolean
  createdAt: string
}

export interface DbTicket {
  id: string
  eventId: string
  name: string
  price: number
  totalSeats: number
  availableSeats: number
}

export interface DbBooking {
  id: string
  userId: string
  ticketCategoryId: string
  bookingRef: string
  quantity: number
  status: BookingStatus
  createdAt: string
}

export interface MockDb {
  users: DbUser[]
  categories: DbCategory[]
  events: DbEvent[]
  tickets: DbTicket[]
  bookings: DbBooking[]
}

export const DEMO_PASSWORD = 'Password@123'

export const DEMO_ACCOUNTS = [
  { label: 'Attendee', email: 'user1@eventzone.com' },
  { label: 'Organiser', email: 'org1@eventzone.com' },
  { label: 'Admin', email: 'admin@eventzone.com' },
] as const

const created = '2026-12-01T10:00:00.000Z'
const img = (seed: string) => `https://picsum.photos/seed/${seed}/800/450`

type SeedEvent = Omit<DbEvent, 'active' | 'createdAt'> & { tickets: [string, number, number][] }

const seedEvents: SeedEvent[] = [
  {
    id: 'e1', organiserId: 'u-org1', categoryId: 'c-concert', title: 'Rock Night 2027',
    description: "An electric evening with the country's top rock bands, a full light show and food stalls. Gates open at 5 PM.",
    eventDate: '2027-01-15T13:30:00.000Z', venue: 'HICC, Hyderabad', coverImageUrl: img('rocknight'),
    tickets: [['General', 999, 200], ['VIP', 2499, 50]],
  },
  {
    id: 'e2', organiserId: 'u-org1', categoryId: 'c-concert', title: 'Sufi Under the Stars',
    description: 'An open-air evening of Sufi and qawwali music. Bring a blanket and enjoy the music under the night sky.',
    eventDate: '2027-02-06T13:00:00.000Z', venue: 'Jawaharlal Nehru Stadium, Delhi', coverImageUrl: img('sufistars'),
    tickets: [['Early Bird', 599, 100], ['General', 899, 300], ['VIP Lounge', 2999, 40]],
  },
  {
    id: 'e3', organiserId: 'u-org2', categoryId: 'c-sports', title: 'City Marathon 2027',
    description: 'Run 5K, 10K or the full 42K through the heart of the city. Includes timing chip, medal and refreshments.',
    eventDate: '2027-01-24T01:00:00.000Z', venue: 'Marine Drive, Mumbai', coverImageUrl: img('marathon'),
    tickets: [['5K Fun Run', 499, 500], ['10K', 899, 300], ['Full Marathon', 1499, 150]],
  },
  {
    id: 'e4', organiserId: 'u-org2', categoryId: 'c-sports', title: 'Premier Football Finals',
    description: 'Watch the two best teams of the season fight for the trophy. Family-friendly stands available.',
    eventDate: '2027-03-12T13:30:00.000Z', venue: 'Salt Lake Stadium, Kolkata', coverImageUrl: img('football'),
    tickets: [['East Stand', 750, 1000], ['West Stand', 1200, 600]],
  },
  {
    id: 'e5', organiserId: 'u-org1', categoryId: 'c-workshop', title: 'React for Beginners',
    description: 'A hands-on, full-day workshop. Build your first React app with hooks, routing and context. Laptop required.',
    eventDate: '2027-01-30T04:30:00.000Z', venue: 'WeWork Koramangala, Bengaluru', coverImageUrl: img('reactws'),
    tickets: [['Standard', 1999, 40], ['With Mentoring', 3499, 10]],
  },
  {
    id: 'e6', organiserId: 'u-org2', categoryId: 'c-workshop', title: 'Pottery & Clay Weekend',
    description: 'Learn wheel throwing and hand building from expert potters. All materials included; take home your pieces.',
    eventDate: '2027-02-20T05:00:00.000Z', venue: 'Art Village, Pune', coverImageUrl: img('pottery'),
    tickets: [['Single Day', 1500, 20], ['Full Weekend', 2600, 15]],
  },
  {
    id: 'e7', organiserId: 'u-org1', categoryId: 'c-conference', title: 'Cloud & AI Summit',
    description: 'Two days of talks and demos on cloud platforms, AI in production and developer productivity.',
    eventDate: '2027-03-04T03:30:00.000Z', venue: 'Bangalore International Exhibition Centre', coverImageUrl: img('aisummit'),
    tickets: [['Student', 999, 150], ['Professional', 4999, 400], ['All Access', 9999, 60]],
  },
  {
    id: 'e8', organiserId: 'u-org2', categoryId: 'c-conference', title: 'Startup Founders Meet',
    description: 'Pitch sessions, investor panels and networking for early-stage founders.',
    eventDate: '2027-04-10T04:00:00.000Z', venue: 'The Leela, Chennai', coverImageUrl: img('founders'),
    tickets: [['Visitor', 1499, 200], ['Founder Pass', 3999, 80]],
  },
  {
    id: 'e9', organiserId: 'u-org1', categoryId: 'c-concert', title: 'Jazz by the Bay',
    description: 'Smooth jazz and soul from international artists by the seaside.',
    eventDate: '2027-02-27T13:00:00.000Z', venue: 'Bandstand, Mumbai', coverImageUrl: img('jazzbay'),
    tickets: [['General', 1299, 250], ['Front Row', 3499, 30]],
  },
]

const seedBookings: Omit<DbBooking, 'createdAt' | 'status'>[] = [
  { id: 'b1', userId: 'u-att1', ticketCategoryId: 't-e1-1', bookingRef: 'EZ-7KQ2MX', quantity: 2 },
  { id: 'b2', userId: 'u-att1', ticketCategoryId: 't-e5-1', bookingRef: 'EZ-P4W9TA', quantity: 1 },
  { id: 'b3', userId: 'u-att2', ticketCategoryId: 't-e1-2', bookingRef: 'EZ-3HD8RC', quantity: 4 },
  { id: 'b4', userId: 'u-att2', ticketCategoryId: 't-e7-2', bookingRef: 'EZ-N6V1LZ', quantity: 3 },
]

/** Builds a fresh copy of the demo data. */
export function createSeedData(): MockDb {
  const users: DbUser[] = [
    { id: 'u-admin', name: 'Admin', email: 'admin@eventzone.com', password: DEMO_PASSWORD, role: 'ADMIN', active: true, createdAt: created },
    { id: 'u-org1', name: 'Arjun Events', email: 'org1@eventzone.com', password: DEMO_PASSWORD, role: 'ORGANISER', active: true, createdAt: created },
    { id: 'u-org2', name: 'Meera Live', email: 'org2@eventzone.com', password: DEMO_PASSWORD, role: 'ORGANISER', active: true, createdAt: created },
    { id: 'u-att1', name: 'Divya', email: 'user1@eventzone.com', password: DEMO_PASSWORD, role: 'ATTENDEE', active: true, createdAt: created },
    { id: 'u-att2', name: 'Rahul', email: 'user2@eventzone.com', password: DEMO_PASSWORD, role: 'ATTENDEE', active: true, createdAt: created },
  ]
  const categories: DbCategory[] = [
    { id: 'c-concert', name: 'Concert' },
    { id: 'c-sports', name: 'Sports' },
    { id: 'c-workshop', name: 'Workshop' },
    { id: 'c-conference', name: 'Conference' },
  ]
  const events: DbEvent[] = seedEvents.map((seed) => ({
    id: seed.id,
    organiserId: seed.organiserId,
    categoryId: seed.categoryId,
    title: seed.title,
    description: seed.description,
    eventDate: seed.eventDate,
    venue: seed.venue,
    coverImageUrl: seed.coverImageUrl,
    active: true,
    createdAt: created,
  }))
  const tickets: DbTicket[] = seedEvents.flatMap((e) =>
    e.tickets.map(([name, price, seats], i) => ({
      id: `t-${e.id}-${i + 1}`, eventId: e.id, name, price, totalSeats: seats, availableSeats: seats,
    })),
  )
  const bookings: DbBooking[] = seedBookings.map((b) => ({ ...b, status: 'CONFIRMED', createdAt: created }))
  for (const b of bookings) {
    const t = tickets.find((x) => x.id === b.ticketCategoryId)
    if (t) t.availableSeats -= b.quantity
  }
  return { users, categories, events, tickets, bookings }
}
