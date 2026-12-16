const priceFormat = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  maximumFractionDigits: 2,
  minimumFractionDigits: 0,
})

/** 1499 -> "₹1,499" */
export function formatPrice(value: number): string {
  return priceFormat.format(value)
}

/** "Sat, 15 Jan 2027 · 7:00 PM" in the user's local time */
export function formatDateTime(iso: string): string {
  const d = new Date(iso)
  const date = d.toLocaleDateString('en-IN', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' })
  const time = d.toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit', hour12: true })
  return `${date} · ${time.toUpperCase()}`
}

/** "15 Jan 2027" */
export function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' })
}

/** Value for <input type="datetime-local"> from an ISO date. */
export function toDateTimeLocal(iso: string): string {
  const d = new Date(iso)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** Ticket price range for event cards: "₹999 – ₹2,499", or one price if all tickets cost the same. */
export function formatPriceRange(min: number | null, max: number | null): string {
  if (min === null) return 'Tickets coming soon'
  if (max === null || max === min) return formatPrice(min)
  return `${formatPrice(min)} – ${formatPrice(max)}`
}
