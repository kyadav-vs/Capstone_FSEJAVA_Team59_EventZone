import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import type { EventSummary } from '../types/event.ts'
import { formatDateTime, formatPrice } from '../utils/format.ts'
import './HeroCarousel.css'

const SLIDE_MS = 5000

/** Banner with featured events: slides by itself, with dots and arrows. */
function HeroCarousel({ events }: { events: EventSummary[] }) {
  const [index, setIndex] = useState(0)
  const [paused, setPaused] = useState(false)
  const count = events.length

  useEffect(() => {
    if (count < 2 || paused) return
    const timer = setInterval(() => setIndex((i) => (i + 1) % count), SLIDE_MS)
    return () => clearInterval(timer)
  }, [count, paused])

  if (count === 0) return null
  const current = events[Math.min(index, count - 1)]
  const go = (step: number) => setIndex((i) => (i + step + count) % count)

  return (
    <section
      className="hero"
      aria-roledescription="carousel"
      aria-label="Featured events"
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
    >
      <img key={current.id} className="hero-image" src={current.coverImageUrl} alt="" />
      <div className="hero-overlay">
        <span className="chip">{current.categoryName}</span>
        <h2 className="hero-title">{current.title}</h2>
        <p className="hero-meta">
          {formatDateTime(current.eventDate)} · {current.venue}
        </p>
        <div className="hero-actions">
          <Link to={`/events/${current.id}`} className="btn btn-accent">
            Book now{current.minPrice !== null && ` · from ${formatPrice(current.minPrice)}`}
          </Link>
        </div>
      </div>
      {count > 1 && (
        <>
          <button type="button" className="hero-arrow hero-prev" aria-label="Previous event" onClick={() => go(-1)}>
            ‹
          </button>
          <button type="button" className="hero-arrow hero-next" aria-label="Next event" onClick={() => go(1)}>
            ›
          </button>
          <div className="hero-dots">
            {events.map((e, i) => (
              <button
                key={e.id}
                type="button"
                className={`hero-dot${i === index ? ' active' : ''}`}
                aria-label={`Show ${e.title}`}
                aria-current={i === index}
                onClick={() => setIndex(i)}
              />
            ))}
          </div>
        </>
      )}
    </section>
  )
}

export default HeroCarousel
