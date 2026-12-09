import { Link } from 'react-router-dom'

// Sprint 3 (ORGANISER): My Events table + total bookings per ticket category
function OrganiserDashboardPage() {
  return (
    <section>
      <h1>Organiser Dashboard</h1>
      <p>Your events will appear here.</p>
      <Link to="/organiser/events/new">+ Create event</Link>
    </section>
  )
}

export default OrganiserDashboardPage
