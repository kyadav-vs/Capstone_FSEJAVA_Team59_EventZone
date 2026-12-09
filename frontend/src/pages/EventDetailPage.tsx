import { useParams } from 'react-router-dom'

// US-09: Event details page. Placeholder for now.
// Data shape to use: EventDetail in src/types/event.ts
function EventDetailPage() {
  const { id } = useParams()

  return (
    <section>
      <h1>Event Details</h1>
      <p>Details for event {id} coming soon.</p>
    </section>
  )
}

export default EventDetailPage
