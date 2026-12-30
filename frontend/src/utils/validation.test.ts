import { describe, expect, it } from 'vitest'
import { validateTicket } from './validation.ts'

const priceError = (price: string) => validateTicket({ name: 'General', price, totalSeats: '100' }).price

describe('validateTicket price', () => {
  it.each(['0', '499', '499.5', '499.50', ' 499 ', '9999999999.99'])('accepts "%s"', (price) => {
    expect(priceError(price)).toBeUndefined()
  })

  it.each([
    ['', 'Enter a price'],
    ['   ', 'Enter a price'],
    ['-5', 'Price cannot be negative'],
    ['abc', 'Enter numbers only, e.g. 499 or 499.50'],
    ['1,000', 'Enter numbers only, e.g. 499 or 499.50'],
    ['1e3', 'Enter numbers only, e.g. 499 or 499.50'],
    ['499.', 'Enter numbers only, e.g. 499 or 499.50'],
    ['499.999', 'Use at most 2 decimals'],
    ['10000000000', 'Price is too large'],
  ])('rejects "%s"', (price, message) => {
    expect(priceError(price)).toBe(message)
  })
})
