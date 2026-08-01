import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom'
import { AuthProvider, useAuth } from './contexts/AuthContext'
import ProtectedRoute from './components/ProtectedRoute'
import NavBar from './components/NavBar'
import FloatingField from './components/FloatingField'

import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import ElectiveManagerPage from './pages/ElectiveManagerPage'
import ElectiveFormPage from './pages/ElectiveFormPage'
import StudentElectivesPage from './pages/student/StudentElectivesPage'
import StudentStatusPage from './pages/student/StudentStatusPage'
import AdminDashboardPage from './pages/admin/AdminDashboardPage'
import AdminAllocationPage from './pages/admin/AdminAllocationPage'
import FacultyRosterPage from './pages/faculty/FacultyRosterPage'
import HodPage from './pages/hod/HodPage'

function HomeRedirect() {
  return <Navigate to="/login" replace />
}

function AppRoutes() {
  return (
    <BrowserRouter>
      {/* Mounted once here, not per-page, so the drifting-tile motif is a
          consistent app-wide signature rather than a one-off hero effect. */}
      <FloatingField />
      <NavBar />
      <Routes>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />

        {/* Student routes (FR-1 through FR-4, FR-13/14/15, FR-21) */}
        <Route
          path="/student"
          element={
            <ProtectedRoute allowedRoles={['STUDENT']}>
              <StudentElectivesPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/student/status"
          element={
            <ProtectedRoute allowedRoles={['STUDENT']}>
              <StudentStatusPage />
            </ProtectedRoute>
          }
        />

        {/* Admin routes (FR-5 through FR-12, FR-18) */}
        <Route
          path="/admin"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']}>
              <AdminDashboardPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/electives"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']}>
              <ElectiveManagerPage role="ADMIN" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/electives/new"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']}>
              <ElectiveFormPage role="ADMIN" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/electives/edit/:id"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']}>
              <ElectiveFormPage role="ADMIN" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/allocation"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']}>
              <AdminAllocationPage />
            </ProtectedRoute>
          }
        />

        {/* Faculty routes (FR-5 self-publish, FR-16/FR-17) */}
        <Route
          path="/faculty"
          element={
            <ProtectedRoute allowedRoles={['FACULTY']}>
              <FacultyRosterPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/faculty/electives"
          element={
            <ProtectedRoute allowedRoles={['FACULTY']}>
              <ElectiveManagerPage role="FACULTY" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/faculty/electives/new"
          element={
            <ProtectedRoute allowedRoles={['FACULTY']}>
              <ElectiveFormPage role="FACULTY" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/faculty/electives/edit/:id"
          element={
            <ProtectedRoute allowedRoles={['FACULTY']}>
              <ElectiveFormPage role="FACULTY" />
            </ProtectedRoute>
          }
        />

        {/* HOD route (FR-19/FR-20 audit, read-only summaries) */}
        <Route
          path="/hod"
          element={
            <ProtectedRoute allowedRoles={['HOD']}>
              <HodPage />
            </ProtectedRoute>
          }
        />

        <Route path="/" element={<HomeRedirect />} />
        <Route path="*" element={<HomeRedirect />} />
      </Routes>
    </BrowserRouter>
  )
}

export default function App() {
  return (
    <AuthProvider>
      <AppRoutes />
    </AuthProvider>
  )
}
