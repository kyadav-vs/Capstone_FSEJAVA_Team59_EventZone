type Tone = 'success' | 'danger' | 'warning' | 'neutral' | 'brand'

const TONES: Record<string, Tone> = {
  CONFIRMED: 'success',
  CANCELLED: 'danger',
  ACTIVE: 'success',
  INACTIVE: 'neutral',
  ADMIN: 'danger',
  ORGANISER: 'brand',
  ATTENDEE: 'neutral',
}

/** Coloured pill for statuses and roles, e.g. <StatusBadge value="CONFIRMED" />. */
function StatusBadge({ value, tone }: { value: string; tone?: Tone }) {
  const t = tone ?? TONES[value] ?? 'neutral'
  const label = value.charAt(0) + value.slice(1).toLowerCase()
  return <span className={`badge badge-${t}`}>{label}</span>
}

export default StatusBadge
