import { Link, Outlet } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth.ts'

// Basic shell. Owner of US-10 (Layout & Navigation) will improve this.
// Links change based on the logged-in user's role.
function Layout() {
  const { user, logout } = useAuth()

  return (
    <>
      <header className="app-header">
        <Link to="/">
          <strong>EventZone</strong>
        </Link>
        <nav>
          <Link to="/">Events</Link>
          {user?.role === 'ATTENDEE' && <Link to="/my-bookings">My Bookings</Link>}
          {user?.role === 'ORGANISER' && <Link to="/organiser">Dashboard</Link>}
          {user?.role === 'ADMIN' && <Link to="/admin">Admin</Link>}
          {user ? (
            <button type="button" className="link-button" onClick={logout}>
              Logout
            </button>
          ) : (
            <>
              <Link to="/login">Login</Link>
              <Link to="/register">Register</Link>
            </>
          )}
        </nav>
      </header>
      <main className="app-main">
        <Outlet />
      </main>
      <footer className="app-footer">© EventZone - Team 59</footer>
    </>
  )
}

export default Layout
