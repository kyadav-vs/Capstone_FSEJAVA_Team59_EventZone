import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout.tsx'
import RequireRole from './components/RequireRole.tsx'

// Public (anyone). Login and Register are dialogs, not pages (see AuthDialog).
import HomePage from './pages/public/HomePage.tsx'
import EventDetailPage from './pages/public/EventDetailPage.tsx'
import AuthShortcutPage from './pages/public/AuthShortcutPage.tsx'
import NotFoundPage from './pages/public/NotFoundPage.tsx'
// Any logged-in user
import ProfilePage from './pages/account/ProfilePage.tsx'
// Attendee
import MyBookingsPage from './pages/attendee/MyBookingsPage.tsx'
import BookingConfirmationPage from './pages/attendee/BookingConfirmationPage.tsx'
// Organiser
import OrganiserDashboardPage from './pages/organiser/OrganiserDashboardPage.tsx'
import EventFormPage from './pages/organiser/EventFormPage.tsx'
import ManageTicketsPage from './pages/organiser/ManageTicketsPage.tsx'
// Admin
import AdminPanelPage from './pages/admin/AdminPanelPage.tsx'

function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        {/* Public */}
        <Route path="/" element={<HomePage />} />
        <Route path="/events/:id" element={<EventDetailPage />} />
        <Route path="/login" element={<AuthShortcutPage mode="login" />} />
        <Route path="/register" element={<AuthShortcutPage mode="register" />} />

        {/* Any logged-in user */}
        <Route element={<RequireRole roles={['ATTENDEE', 'ORGANISER', 'ADMIN']} />}>
          <Route path="/profile" element={<ProfilePage />} />
        </Route>

        {/* Attendee only */}
        <Route element={<RequireRole roles={['ATTENDEE']} />}>
          <Route path="/my-bookings" element={<MyBookingsPage />} />
          <Route path="/bookings/:id/confirmation" element={<BookingConfirmationPage />} />
        </Route>

        {/* Organiser only */}
        <Route element={<RequireRole roles={['ORGANISER']} />}>
          <Route path="/organiser" element={<OrganiserDashboardPage />} />
          <Route path="/organiser/events/new" element={<EventFormPage />} />
          <Route path="/organiser/events/:id/tickets" element={<ManageTicketsPage />} />
        </Route>

        {/* Organiser (own events) or admin (any event) */}
        <Route element={<RequireRole roles={['ORGANISER', 'ADMIN']} />}>
          <Route path="/organiser/events/:id/edit" element={<EventFormPage />} />
        </Route>

        {/* Admin only */}
        <Route element={<RequireRole roles={['ADMIN']} />}>
          <Route path="/admin" element={<AdminPanelPage />} />
        </Route>

        <Route path="*" element={<NotFoundPage />} />
      </Route>
    </Routes>
  )
}

export default App
