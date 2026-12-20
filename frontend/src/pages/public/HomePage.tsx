import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import CategoryTabs from '../../components/CategoryTabs.tsx'
import EmptyState from '../../components/EmptyState.tsx'
import EventCard, { EventCardSkeleton } from '../../components/EventCard.tsx'
import HeroCarousel from '../../components/HeroCarousel.tsx'
import { useAsync } from '../../hooks/useAsync.ts'
import { listCategories } from '../../services/categoryService.ts'
import { listEvents, type EventSort } from '../../services/eventService.ts'
import type { EventSummary } from '../../types/event.ts'
import './HomePage.css'

/** Event list: featured banner, category tabs, search (from the top bar) and event cards. */
function HomePage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const search = searchParams.get('q') ?? ''
  const [categoryId, setCategoryId] = useState('')
  const [sort, setSort] = useState<EventSort>('date')
  const [featured, setFeatured] = useState<EventSummary[]>([])

  const categories = useAsync(listCategories, [])
  const events = useAsync(() => listEvents({ categoryId, search, sort }), [categoryId, search, sort])

  // Banner: the next 3 events, loaded once.
  useEffect(() => {
    listEvents()
      .then((list) => setFeatured(list.slice(0, 3)))
      .catch(() => setFeatured([]))
  }, [])

  const showBanner = !search && featured.length > 0

  return (
    <section>
      {showBanner && <HeroCarousel events={featured} />}

      <div className="page-header">
        <div>
          <h1>Upcoming Events</h1>
          {search ? (
            <p className="muted">
              Results for “{search}”{' '}
              <button type="button" className="link-btn" onClick={() => setSearchParams({})}>
                Clear search
              </button>
            </p>
          ) : (
            <p className="muted">Concerts, sports, workshops and conferences near you.</p>
          )}
        </div>
        <label className="sort-select">
          <span className="muted">Sort by</span>
          <select className="input" value={sort} onChange={(e) => setSort(e.target.value as EventSort)}>
            <option value="date">Date</option>
            <option value="price-low">Price: low to high</option>
            <option value="price-high">Price: high to low</option>
          </select>
        </label>
      </div>

      <CategoryTabs categories={categories.data ?? []} value={categoryId} onChange={setCategoryId} />

      {events.error && <div className="alert alert-error">{events.error}</div>}

      {events.loading ? (
        <div className="event-grid">
          {Array.from({ length: 6 }, (_, i) => (
            <EventCardSkeleton key={i} />
          ))}
        </div>
      ) : events.data && events.data.length > 0 ? (
        <div className="event-grid">
          {events.data.map((e) => (
            <EventCard key={e.id} event={e} />
          ))}
        </div>
      ) : (
        !events.error && (
          <EmptyState
            icon="🔍"
            title="No events found"
            message="Try another category or search word."
            action={
              <button
                type="button"
                className="btn btn-outline"
                onClick={() => {
                  setCategoryId('')
                  setSearchParams({})
                }}
              >
                Show all events
              </button>
            }
          />
        )
      )}
    </section>
  )
}

export default HomePage
