import { Link } from 'react-router-dom'
import EmptyState from '../../components/EmptyState.tsx'

function NotFoundPage() {
  return (
    <section>
      <EmptyState
        icon="🧭"
        title="Page not found"
        message="The page you are looking for does not exist."
        action={
          <Link to="/" className="btn btn-primary">
            Back to events
          </Link>
        }
      />
    </section>
  )
}

export default NotFoundPage
