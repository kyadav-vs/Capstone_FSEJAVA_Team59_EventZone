import { useParams } from 'react-router-dom'

// Sprint 3 (ORGANISER): create / edit an event and its ticket categories
// Used by /organiser/events/new and /organiser/events/:id/edit
// API: POST /api/events, PUT /api/events/{id}, POST /api/events/{id}/ticket-categories
function EventFormPage() {
  const { id } = useParams()
  const isEdit = Boolean(id)

  return (
    <section>
      <h1>{isEdit ? 'Edit Event' : 'Create Event'}</h1>
      <p>Event form coming in Sprint 3.</p>
    </section>
  )
}

export default EventFormPage
