import { useEffect, useRef, useState, type FormEvent } from 'react'
import { Link, NavLink, Outlet, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth.ts'
import { useAuthDialog } from '../hooks/useAuthDialog.ts'
import { useToast } from '../hooks/useToast.ts'
import { resetDb } from '../mocks/db.ts'
import { logout as logoutRequest } from '../services/authService.ts'
import ConfirmDialog from './ConfirmDialog.tsx'
import StatusBadge from './StatusBadge.tsx'
import './Layout.css'

/** Page shell: sticky top bar (logo, search, role-based links, user menu) and footer. */
function Layout() {
  const { user, logout } = useAuth()
  const { openLogin, openRegister } = useAuthDialog()
  const toast = useToast()
  const navigate = useNavigate()
  const location = useLocation()
  const [searchParams] = useSearchParams()
  const [search, setSearch] = useState(searchParams.get('q') ?? '')
  const [menuOpen, setMenuOpen] = useState(false)
  const [navOpen, setNavOpen] = useState(false)
  const [confirmLogout, setConfirmLogout] = useState(false)
  const [confirmReset, setConfirmReset] = useState(false)
  const menuRef = useRef<HTMLDivElement>(null)

  // Keep the search box in step with the address bar (?q=...) and close menus when the page changes.
  const urlQuery = searchParams.get('q') ?? ''
  const pageKey = `${location.pathname}?${urlQuery}`
  const [lastPageKey, setLastPageKey] = useState(pageKey)
  if (pageKey !== lastPageKey) {
    setLastPageKey(pageKey)
    setSearch(urlQuery)
    setMenuOpen(false)
    setNavOpen(false)
  }

  // Close the user menu when clicking anywhere else.
  useEffect(() => {
    if (!menuOpen) return
    const onClick = (e: MouseEvent) => {
      if (menuRef.current && !menuRef.current.contains(e.target as Node)) setMenuOpen(false)
    }
    document.addEventListener('mousedown', onClick)
    return () => document.removeEventListener('mousedown', onClick)
  }, [menuOpen])

  function submitSearch(e: FormEvent) {
    e.preventDefault()
    const q = search.trim()
    navigate(q ? `/?q=${encodeURIComponent(q)}` : '/')
  }

  async function doLogout() {
    setConfirmLogout(false)
    await logoutRequest()
    navigate('/')
    logout()
    toast.success('Logged out')
  }

  function doReset() {
    resetDb()
    setConfirmReset(false)
    navigate('/')
    logout()
    toast.success('Demo data has been reset')
  }

  return (
    <>
      <header className="app-header">
        <div className="header-inner">
          <Link to="/" className="logo" aria-label="EventZone home">
            <span className="logo-mark" aria-hidden="true">
              EZ
            </span>
            <span className="logo-text">
              Event<span>Zone</span>
            </span>
          </Link>

          <form className="header-search" role="search" onSubmit={submitSearch}>
            <input
              type="search"
              className="input"
              placeholder="Search events or venues"
              aria-label="Search events or venues"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </form>

          <button
            type="button"
            className="icon-btn nav-toggle"
            aria-label="Menu"
            aria-expanded={navOpen}
            onClick={() => setNavOpen((o) => !o)}
          >
            ☰
          </button>

          <nav className={`header-nav${navOpen ? ' open' : ''}`} aria-label="Main">
            <NavLink to="/" end>
              Events
            </NavLink>
            {user?.role === 'ATTENDEE' && <NavLink to="/my-bookings">My Bookings</NavLink>}
            {user?.role === 'ORGANISER' && <NavLink to="/organiser">Dashboard</NavLink>}
            {user?.role === 'ADMIN' && <NavLink to="/admin">Admin</NavLink>}

            {user ? (
              <div className="user-menu" ref={menuRef}>
                <button
                  type="button"
                  className="user-menu-btn"
                  aria-haspopup="menu"
                  aria-expanded={menuOpen}
                  onClick={() => setMenuOpen((o) => !o)}
                >
                  <span className="avatar" aria-hidden="true">
                    {user.name.charAt(0).toUpperCase()}
                  </span>
                  <span className="user-name">{user.name}</span>
                  <span aria-hidden="true">▾</span>
                </button>
                {menuOpen && (
                  <div className="user-dropdown" role="menu">
                    <div className="user-dropdown-head">
                      <strong>{user.name}</strong>
                      <span className="muted">{user.email}</span>
                      <StatusBadge value={user.role} />
                    </div>
                    <Link to="/profile" role="menuitem">
                      My profile
                    </Link>
                    <button type="button" role="menuitem" onClick={() => setConfirmLogout(true)}>
                      Logout
                    </button>
                  </div>
                )}
              </div>
            ) : (
              <div className="auth-buttons">
                <button type="button" className="btn btn-ghost btn-sm" onClick={() => openLogin()}>
                  Login
                </button>
                <button type="button" className="btn btn-primary btn-sm" onClick={openRegister}>
                  Register
                </button>
              </div>
            )}
          </nav>
        </div>
      </header>

      <main className="app-main">
        <Outlet />
      </main>

      <footer className="app-footer">
        <span>© EventZone - Team 59 · Demo mode (mock data)</span>
        <button type="button" className="link-btn footer-reset" onClick={() => setConfirmReset(true)}>
          Reset demo data
        </button>
      </footer>

      {confirmLogout && (
        <ConfirmDialog
          title="Log out"
          message="Log out of EventZone?"
          confirmLabel="Logout"
          onConfirm={doLogout}
          onCancel={() => setConfirmLogout(false)}
        />
      )}
      {confirmReset && (
        <ConfirmDialog
          title="Reset demo data"
          message="This removes every change you made (new users, events, bookings) and logs you out."
          confirmLabel="Reset"
          danger
          onConfirm={doReset}
          onCancel={() => setConfirmReset(false)}
        />
      )}
    </>
  )
}

export default Layout
