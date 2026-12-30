import type { EventRequest } from '../types/event.ts'

/** Form checks shown under each field. The backend repeats these checks. */

export const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
export const DESCRIPTION_MAX = 5000

export interface RegisterValues {
  name: string
  email: string
  password: string
  confirm: string
}

export function validateRegister(v: RegisterValues): Partial<Record<keyof RegisterValues, string>> {
  const errors: Partial<Record<keyof RegisterValues, string>> = {}
  if (!v.name.trim()) errors.name = 'Name is required'
  else if (v.name.trim().length > 150) errors.name = 'Name must be 150 characters or less'
  if (!v.email.trim()) errors.email = 'Email is required'
  else if (!EMAIL_PATTERN.test(v.email.trim())) errors.email = 'Enter a valid email'
  if (!v.password) errors.password = 'Password is required'
  else if (v.password.length < 8 || !/\d/.test(v.password)) {
    errors.password = 'Use at least 8 characters with at least 1 number'
  }
  if (!v.confirm) errors.confirm = 'Please confirm your password'
  else if (v.confirm !== v.password) errors.confirm = 'Passwords do not match'
  return errors
}

export function validateEvent(v: EventRequest): Partial<Record<keyof EventRequest, string>> {
  const errors: Partial<Record<keyof EventRequest, string>> = {}
  if (!v.title.trim()) errors.title = 'Title is required'
  else if (v.title.trim().length > 200) errors.title = 'Title must be 200 characters or less'
  if (!v.description.trim()) errors.description = 'Description is required'
  else if (v.description.length > DESCRIPTION_MAX) errors.description = `Use ${DESCRIPTION_MAX} characters or less`
  if (!v.eventDate) errors.eventDate = 'Date and time are required'
  else if (new Date(v.eventDate).getTime() <= Date.now()) errors.eventDate = 'Choose a date in the future'
  if (!v.venue.trim()) errors.venue = 'Venue is required'
  if (!v.categoryId) errors.categoryId = 'Choose a category'
  if (v.coverImageUrl.trim() && !/^https?:\/\/.+/.test(v.coverImageUrl.trim())) {
    errors.coverImageUrl = 'Must start with http:// or https://'
  }
  return errors
}

export interface TicketFormValues {
  name: string
  price: string
  totalSeats: string
}

export function validateTicket(v: TicketFormValues): Partial<Record<keyof TicketFormValues, string>> {
  const errors: Partial<Record<keyof TicketFormValues, string>> = {}
  if (!v.name.trim()) errors.name = 'Name is required'
  else if (v.name.trim().length > 100) errors.name = 'Name must be 100 characters or less'
  // The price is a plain text box, so letters, commas and "1e3" must be rejected here.
  const price = v.price.trim()
  if (price === '') errors.price = 'Enter a price'
  else if (/^-\d+(\.\d+)?$/.test(price)) errors.price = 'Price cannot be negative'
  else if (!/^\d+(\.\d+)?$/.test(price)) errors.price = 'Enter numbers only, e.g. 499 or 499.50'
  else if (!/^\d+(\.\d{1,2})?$/.test(price)) errors.price = 'Use at most 2 decimals'
  else if (!/^0*\d{1,10}(\.|$)/.test(price)) errors.price = 'Price is too large'
  const seats = Number(v.totalSeats)
  if (v.totalSeats.trim() === '' || !Number.isInteger(seats)) errors.totalSeats = 'Enter a whole number'
  else if (seats < 1) errors.totalSeats = 'At least 1 seat'
  else if (seats > 100000) errors.totalSeats = 'At most 100000 seats'
  return errors
}
