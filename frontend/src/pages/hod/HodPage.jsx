import { useEffect, useState } from 'react'
import { dashboardApi, auditLogApi } from '../../api/allocation'

export default function HodPage() {
  const [dashboard, setDashboard] = useState(null)
  const [entityType, setEntityType] = useState('ELECTIVE')
  const [entityId, setEntityId] = useState('')
  const [auditResults, setAuditResults] = useState(null)
  const [loading, setLoading] = useState(true)
  const [searching, setSearching] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    dashboardApi
      .admin()
      .then(({ data }) => setDashboard(data))
      .finally(() => setLoading(false))
  }, [])

  async function handleAuditSearch(e) {
    e.preventDefault()
    if (!entityId.trim()) return
    setSearching(true)
    setError(null)
    try {
      const { data } = await auditLogApi.byTarget(entityType, entityId.trim())
      setAuditResults(data)
    } catch {
      setError('Failed to query audit log.')
    } finally {
      setSearching(false)
    }
  }

  if (loading) return <div className="page-loading">Loading...</div>

  return (
    <div className="page">
      <h1>HOD Overview</h1>

      {dashboard && (
        <>
          <div className="stat-grid">
            <div className="stat-card">
              <span className="stat-value">{dashboard.totalElectives}</span>
              <span className="stat-label">Electives</span>
            </div>
            <div className="stat-card">
              <span className="stat-value">{dashboard.totalStudentsRegistered}</span>
              <span className="stat-label">Students</span>
            </div>
            <div className="stat-card">
              <span className="stat-value">{dashboard.totalAllocated}</span>
              <span className="stat-label">Allocated</span>
            </div>
            <div className="stat-card">
              <span className="stat-value">{dashboard.totalWaitlisted}</span>
              <span className="stat-label">Waitlisted</span>
            </div>
          </div>

          <section className="panel">
            <h2>Elective Status</h2>
            <table className="data-table">
              <thead>
                <tr>
                  <th>Elective</th>
                  <th>Capacity</th>
                  <th>Filled</th>
                  <th>Fill Rate</th>
                </tr>
              </thead>
              <tbody>
                {dashboard.electiveStatuses.map((e) => (
                  <tr key={e.electiveId}>
                    <td>{e.title}</td>
                    <td>{e.capacity}</td>
                    <td>{e.filled}</td>
                    <td>{e.fillRatePercent.toFixed(1)}%</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </section>
        </>
      )}

      <section className="panel">
        <h2>Audit Log Query</h2>
        <p className="field-hint">
          FR-19/FR-20: look up every logged action against a specific elective or user.
        </p>
        <form className="inline-form" onSubmit={handleAuditSearch}>
          <label>
            Entity type
            <select value={entityType} onChange={(e) => setEntityType(e.target.value)}>
              <option value="ELECTIVE">Elective</option>
              <option value="USER">User</option>
              <option value="ALLOCATION_RUN">Allocation Run</option>
            </select>
          </label>
          <label>
            Entity ID
            <input value={entityId} onChange={(e) => setEntityId(e.target.value)} placeholder="e.g. 1" />
          </label>
          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={searching}>
              {searching ? 'Searching...' : 'Search'}
            </button>
          </div>
        </form>

        {error && <div className="alert alert-error">{error}</div>}

        {auditResults && (
          <table className="data-table">
            <thead>
              <tr>
                <th>Action</th>
                <th>Actor</th>
                <th>Timestamp</th>
                <th>Details</th>
              </tr>
            </thead>
            <tbody>
              {auditResults.map((log) => (
                <tr key={log.id}>
                  <td>{log.actionType}</td>
                  <td>{log.actorName}</td>
                  <td>{new Date(log.timestamp).toLocaleString()}</td>
                  <td>{log.details}</td>
                </tr>
              ))}
              {auditResults.length === 0 && (
                <tr>
                  <td colSpan={4} className="empty-state">
                    No matching audit entries.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        )}
      </section>
    </div>
  )
}
