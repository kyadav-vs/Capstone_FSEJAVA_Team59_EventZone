import { Link, Outlet } from 'react-router-dom'

// Basic shell. Owner of US-10 (Layout & Navigation) will improve this.
function Layout() {
  return (
    <>
      <header className="app-header">
        <Link to="/">
          <strong>EventZone</strong>
        </Link>
        <nav>
          <Link to="/">Events</Link>
          {/* Login / Register links come in Sprint 2 */}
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
