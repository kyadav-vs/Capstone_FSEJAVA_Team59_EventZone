import { Route, Routes } from 'react-router-dom'
import Layout from './components/Layout.tsx'
import RequireRole from './components/RequireRole.tsx'

// Public (anyone)
import HomePage from './pages/public/HomePage.tsx'
import EventDetailPage from './pages/public/EventDetailPage.tsx'
import LoginPage from './pages/public/LoginPage.tsx'
import RegisterPage from './pages/public/RegisterPage.tsx'
import NotFoundPage from './pages/public/NotFoundPage.tsx'
// Attendee
import MyBookingsPage from './pages/attendee/MyBookingsPage.tsx'
// Organiser
import OrganiserDashboardPage from './pages/organiser/OrganiserDashboardPage.tsx'
import EventFormPage from './pages/organiser/EventFormPage.tsx'
// Admin
import AdminPanelPage from './pages/admin/AdminPanelPage.tsx'

function App() {
  return (
    <Routes>
      <Route element={<Layout />}>
        {/* Public */}
        <Route path="/" element={<HomePage />} />
        <Route path="/events/:id" element={<EventDetailPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        {/* Attendee only */}
        <Route element={<RequireRole roles={['ATTENDEE']} />}>
          <Route path="/my-bookings" element={<MyBookingsPage />} />
        </Route>

        {/* Organiser only */}
        <Route element={<RequireRole roles={['ORGANISER']} />}>
          <Route path="/organiser" element={<OrganiserDashboardPage />} />
          <Route path="/organiser/events/new" element={<EventFormPage />} />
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
