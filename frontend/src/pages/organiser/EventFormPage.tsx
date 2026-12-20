import { useEffect, useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import FormField from '../../components/FormField.tsx'
import Spinner, { PageLoading } from '../../components/Spinner.tsx'
import { useAsync } from '../../hooks/useAsync.ts'
import { useAuth } from '../../hooks/useAuth.ts'
import { useToast } from '../../hooks/useToast.ts'
import { getErrorMessage } from '../../services/apiClient.ts'
import { listCategories } from '../../services/categoryService.ts'
import { createEvent, getMyEvent, updateEvent } from '../../services/organiserService.ts'
import type { EventRequest } from '../../types/event.ts'
import { toDateTimeLocal } from '../../utils/format.ts'
import { DESCRIPTION_MAX, validateEvent } from '../../utils/validation.ts'
import './EventFormPage.css'

type Errors = Partial<Record<keyof EventRequest, string>>

const EMPTY: EventRequest = { title: '', description: '', eventDate: '', venue: '', coverImageUrl: '', categoryId: '' }

/** Create a new event, or edit one (organiser owner or admin). */
function EventFormPage() {
  const { id } = useParams()
  const isEdit = Boolean(id)
  const { user } = useAuth()
  const navigate = useNavigate()
  const toast = useToast()
  const categories = useAsync(listCategories, [])
  const [values, setValues] = useState<EventRequest>(EMPTY)
  const [errors, setErrors] = useState<Errors>({})
  const [formError, setFormError] = useState('')
  const [loading, setLoading] = useState(isEdit)
  const [busy, setBusy] = useState(false)
  const [imageOk, setImageOk] = useState(true)

  useEffect(() => {
    if (!id) return
    getMyEvent(id)
      .then((e) =>
        setValues({
          title: e.title,
          description: e.description,
          eventDate: toDateTimeLocal(e.eventDate),
          venue: e.venue,
          coverImageUrl: e.coverImageUrl ?? '',
          categoryId: e.categoryId,
        }),
      )
      .catch((err: unknown) => setFormError(getErrorMessage(err)))
      .finally(() => setLoading(false))
  }, [id])

  const backTo = user?.role === 'ADMIN' ? '/admin' : '/organiser'
  const set = (field: keyof EventRequest) => (e: { target: { value: string } }) => {
    setValues((v) => ({ ...v, [field]: e.target.value }))
    if (field === 'coverImageUrl') setImageOk(true)
  }

  async function submit(e: FormEvent) {
    e.preventDefault()
    const next = validateEvent(values)
    setErrors(next)
    setFormError('')
    if (Object.keys(next).length > 0) return
    setBusy(true)
    try {
      if (id) {
        await updateEvent(id, values)
        toast.success('Event updated')
        navigate(backTo)
      } else {
        const created = await createEvent(values)
        toast.success('Event created. Now add ticket categories.')
        navigate(`/organiser/events/${created.id}/tickets`)
      }
    } catch (err) {
      setFormError(getErrorMessage(err))
      setBusy(false)
    }
  }

  if (loading) return <PageLoading label="Loading event" />

  return (
    <section className="event-form-page">
      <Link to={backTo} className="back-link">
        ← Back to dashboard
      </Link>
      <h1>{isEdit ? 'Edit Event' : 'Create Event'}</h1>
      <p className="muted">
        {isEdit ? 'Update the event details.' : 'Fill in the details. You can add ticket categories on the next step.'}
      </p>

      <div className="event-form-layout">
        <form className="card" onSubmit={submit} noValidate>
          {formError && (
            <div className="alert alert-error" role="alert">
              {formError}
            </div>
          )}
          <div className="form-grid">
            <FormField label="Title" error={errors.title} className="span-2">
              <input value={values.title} onChange={set('title')} maxLength={200} placeholder="e.g. Rock Night 2027" />
            </FormField>
            <FormField
              label="Description"
              error={errors.description}
              hint={`${values.description.length} / ${DESCRIPTION_MAX}`}
              className="span-2"
            >
              <textarea value={values.description} onChange={set('description')} maxLength={DESCRIPTION_MAX} />
            </FormField>
            <FormField label="Date and time" error={errors.eventDate}>
              <input type="datetime-local" value={values.eventDate} onChange={set('eventDate')} />
            </FormField>
            <FormField label="Category" error={errors.categoryId}>
              <select value={values.categoryId} onChange={set('categoryId')}>
                <option value="">Choose a category</option>
                {(categories.data ?? []).map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.name}
                  </option>
                ))}
              </select>
            </FormField>
            <FormField label="Venue" error={errors.venue} className="span-2">
              <input value={values.venue} onChange={set('venue')} maxLength={255} placeholder="e.g. HICC, Hyderabad" />
            </FormField>
            <FormField
              label="Cover image URL (optional)"
              error={errors.coverImageUrl}
              hint="Tip: https://picsum.photos/seed/anyword/800/450"
              className="span-2"
            >
              <input value={values.coverImageUrl} onChange={set('coverImageUrl')} placeholder="https://…" />
            </FormField>
          </div>
          <div className="form-actions">
            <Link to={backTo} className="btn btn-ghost">
              Cancel
            </Link>
            <button type="submit" className="btn btn-primary" disabled={busy}>
              {busy && <Spinner />}
              {isEdit ? 'Save changes' : 'Create event'}
            </button>
          </div>
        </form>

        <aside className="card event-preview">
          <span className="muted">Cover preview</span>
          {values.coverImageUrl && imageOk ? (
            <img src={values.coverImageUrl} alt="Cover preview" onError={() => setImageOk(false)} />
          ) : (
            <div className="event-preview-empty">{values.coverImageUrl ? 'Image could not be loaded' : 'No image yet'}</div>
          )}
          <strong>{values.title || 'Event title'}</strong>
          <span className="muted">{values.venue || 'Venue'}</span>
        </aside>
      </div>
    </section>
  )
}

export default EventFormPage
