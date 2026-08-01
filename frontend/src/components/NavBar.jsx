import { Link, useNavigate, useLocation } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'
import AppLogo from './AppLogo'

const ROLE_HOME = {
  STUDENT: '/student',
  FACULTY: '/faculty',
  ADMIN: '/admin',
  HOD: '/hod',
}

const ROLE_LINKS = {
  STUDENT: [
    { to: '/student', label: 'Rank Electives' },
    { to: '/student/status', label: 'My Status' },
  ],
  ADMIN: [
    { to: '/admin', label: 'Dashboard' },
    { to: '/admin/electives', label: 'Manage Electives' },
    { to: '/admin/allocation', label: 'Run Allocation' },
  ],
  FACULTY: [
    { to: '/faculty', label: 'My Roster' },
    { to: '/faculty/electives', label: 'My Electives' },
  ],
  HOD: [{ to: '/hod', label: 'Overview' }],
}

export default function NavBar() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()

  if (!user) return null

  function handleLogout() {
    logout()
    navigate('/login')
  }

  const links = ROLE_LINKS[user.role] || []

  return (
    <nav className="navbar">
      <Link to={ROLE_HOME[user.role] || '/'} className="navbar-brand-link">
        <AppLogo />
      </Link>

      <div className="navbar-links">
        {links.map((link) => {
          const isActive = location.pathname === link.to
          return (
            <Link
              key={link.to}
              to={link.to}
              className={`navbar-link ${isActive ? 'active' : ''}`}
            >
              {link.label}
            </Link>
          )
        })}
      </div>

      <div className="navbar-right">
        <div className="navbar-user-chip">
          <span className="navbar-user-name">{user.name}</span>
          <span className={`role-badge role-${user.role.toLowerCase()}`}>
            {user.role}
          </span>
        </div>

        <button onClick={handleLogout} className="btn btn-ghost btn-small">
          Log out
        </button>
      </div>
    </nav>
  )
}
