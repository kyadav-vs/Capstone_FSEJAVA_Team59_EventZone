import { Link } from 'react-router-dom'
import StatusBadge from '../../components/StatusBadge.tsx'
import { useAuth } from '../../hooks/useAuth.ts'

const ROLE_HELP = {
  ATTENDEE: { text: 'You can browse events, book tickets and manage your bookings.', link: '/my-bookings', label: 'My Bookings' },
  ORGANISER: { text: 'You can create events and manage their ticket categories.', link: '/organiser', label: 'Organiser Dashboard' },
  ADMIN: { text: 'You can manage event categories, events and users.', link: '/admin', label: 'Admin Panel' },
} as const

/** Read-only account details for any logged-in user. */
function ProfilePage() {
  const { user } = useAuth()
  if (!user) return null
  const help = ROLE_HELP[user.role]

  return (
    <section className="card" style={{ maxWidth: 520, margin: '20px auto' }}>
      <h1>My profile</h1>
      <dl className="confirmation-details" style={{ marginTop: 16 }}>
        <dt>Name</dt>
        <dd>{user.name}</dd>
        <dt>Email</dt>
        <dd>{user.email}</dd>
        <dt>Role</dt>
        <dd>
          <StatusBadge value={user.role} />
        </dd>
      </dl>
      <p className="muted">{help.text}</p>
      <Link to={help.link} className="btn btn-primary">
        Go to {help.label}
      </Link>
    </section>
  )
}

export default ProfilePage
