import { describe, expect, it } from 'vitest'
import { formatPriceRange } from './format.ts'

describe('formatPriceRange', () => {
  it('shows a range when ticket prices differ', () => {
    expect(formatPriceRange(999, 2499)).toBe('₹999 – ₹2,499')
  })

  it('shows one price when all tickets cost the same', () => {
    expect(formatPriceRange(499, 499)).toBe('₹499')
  })

  it('says tickets are coming soon when there are no tickets', () => {
    expect(formatPriceRange(null, null)).toBe('Tickets coming soon')
  })
})
