import type { EventCategory } from '../types/event.ts'

interface CategoryTabsProps {
  categories: EventCategory[]
  /** Selected category id; '' means All. */
  value: string
  onChange: (categoryId: string) => void
}

function CategoryTabs({ categories, value, onChange }: CategoryTabsProps) {
  const tabs = [{ id: '', name: 'All' }, ...categories]
  return (
    <div className="tabs" role="tablist" aria-label="Event categories">
      {tabs.map((c) => (
        <button
          key={c.id || 'all'}
          type="button"
          role="tab"
          aria-selected={value === c.id}
          className={`tab${value === c.id ? ' active' : ''}`}
          onClick={() => onChange(c.id)}
        >
          {c.name}
        </button>
      ))}
    </div>
  )
}

export default CategoryTabs
