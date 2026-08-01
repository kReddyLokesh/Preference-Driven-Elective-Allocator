import { useEffect, useState } from 'react'
import { electiveApi } from '../../api/electives'
import { dashboardApi } from '../../api/allocation'
import { useAuth } from '../../contexts/AuthContext'

export default function FacultyRosterPage() {
  const { user } = useAuth()
  const [myElectives, setMyElectives] = useState([])
  const [selectedId, setSelectedId] = useState(null)
  const [roster, setRoster] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    electiveApi
      .listAll()
      .then(({ data }) => {
        // FR-16/FR-17: a faculty member only sees electives assigned to them.
        // ElectiveResponse exposes facultyName, not facultyId, so match on name
        // as a pragmatic client-side filter -- the backend's own authorization
        // check (DashboardController.facultyRoster) is the real boundary here
        // in case of a name collision.
        const mine = data.filter((e) => e.facultyName === user.name)
        setMyElectives(mine)
        if (mine.length > 0) setSelectedId(mine[0].id)
      })
      .finally(() => setLoading(false))
  }, [user.name])

  useEffect(() => {
    if (!selectedId) return
    setError(null)
    dashboardApi
      .facultyRoster(selectedId)
      .then(({ data }) => setRoster(data))
      .catch((err) => setError(err.response?.data?.message || 'Failed to load roster.'))
  }, [selectedId])

  if (loading) return <div className="page-loading">Loading...</div>

  return (
    <div className="page">
      <h1>My Elective Roster</h1>

      {myElectives.length === 0 && (
        <div className="panel">
          <p className="empty-state">You are not currently assigned to any elective.</p>
        </div>
      )}

      {myElectives.length > 0 && (
        <>
          <div className="panel">
            <label>
              Select elective
              <select value={selectedId ?? ''} onChange={(e) => setSelectedId(Number(e.target.value))}>
                {myElectives.map((e) => (
                  <option key={e.id} value={e.id}>
                    {e.title}
                  </option>
                ))}
              </select>
            </label>
          </div>

          {error && <div className="alert alert-error">{error}</div>}

          {roster && (
            <section className="panel">
              <h2>Finalized Roster ({roster.length} students)</h2>
              {roster.length === 0 ? (
                <p className="empty-state">No students have been allocated to this elective yet.</p>
              ) : (
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Student Name</th>
                      <th>Email</th>
                      <th>Rank Received</th>
                    </tr>
                  </thead>
                  <tbody>
                    {roster.map((r, index) => (
                      <tr key={index}>
                        <td>{r.studentName}</td>
                        <td>{r.studentEmail}</td>
                        <td>{r.rankReceived}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </section>
          )}
        </>
      )}
    </div>
  )
}
