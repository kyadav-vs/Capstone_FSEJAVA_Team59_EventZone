import { Link } from 'react-router-dom'
import type { EventSummary } from '../types/event.ts'
import { formatDateTime, formatPrice } from '../utils/format.ts'
import './EventCard.css'

const FALLBACK_IMAGE = 'https://picsum.photos/seed/eventzone/800/450'

function EventCard({ event }: { event: EventSummary }) {
  return (
    <Link to={`/events/${event.id}`} className="event-card">
      <div className="event-card-image">
        <img src={event.coverImageUrl || FALLBACK_IMAGE} alt={event.title} loading="lazy" />
        <span className="chip event-card-chip">{event.categoryName}</span>
      </div>
      <div className="event-card-body">
        <h3>{event.title}</h3>
        <p className="event-card-meta">📅 {formatDateTime(event.eventDate)}</p>
        <p className="event-card-meta">📍 {event.venue}</p>
        <p className="event-card-price">
          {event.minPrice === null ? 'Tickets coming soon' : <>From {formatPrice(event.minPrice)}</>}
        </p>
      </div>
    </Link>
  )
}

export function EventCardSkeleton() {
  return (
    <div className="event-card" aria-hidden="true">
      <div className="event-card-image skeleton" />
      <div className="event-card-body">
        <div className="skeleton" style={{ height: 20, width: '80%', marginBottom: 10 }} />
        <div className="skeleton" style={{ height: 14, width: '60%', marginBottom: 6 }} />
        <div className="skeleton" style={{ height: 14, width: '50%' }} />
      </div>
    </div>
  )
}

export default EventCard
