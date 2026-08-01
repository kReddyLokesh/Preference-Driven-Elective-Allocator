import { useAuth } from '../contexts/AuthContext'

export default function StudentProfileHeader() {
  const { user } = useAuth()

  if (!user) return null

  // Compute initials from name
  const initials = user.name
    ? user.name
        .split(' ')
        .map((n) => n[0])
        .join('')
        .toUpperCase()
        .slice(0, 2)
    : 'ST'

  return (
    <div className="student-profile-header">
      <div className="profile-avatar">{initials}</div>
      <div className="profile-info">
        <div style={{ display: 'flex', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
          <h2 className="profile-name">{user.name}</h2>
          <span className="profile-role-badge">STUDENT</span>
        </div>
        <p className="profile-email">{user.email}</p>
        <div className="profile-details">
          {user.department && (
            <span className="profile-pill">
              Dept: <strong>{user.department}</strong>
            </span>
          )}
          <span className="profile-pill">
            Semester: <strong>Sem {user.semester || 5}</strong>
          </span>
          <span className="profile-pill status-pill-active">
            ● Active Registration
          </span>
        </div>
      </div>
    </div>
  )
}
