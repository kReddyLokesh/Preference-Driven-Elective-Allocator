import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { dashboardApi } from '../../api/allocation'

export default function AdminDashboardPage() {
  const navigate = useNavigate()
  const [dashboard, setDashboard] = useState(null)
  const [loading, setLoading] = useState(true)

  // Filters & View state
  const [viewMode, setViewMode] = useState('grid') // 'grid' or 'table'
  const [searchQuery, setSearchQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL') // 'ALL', 'FULL', 'VACANT', 'DROPS'
  const [typeFilter, setTypeFilter] = useState('ALL') // 'ALL', 'OE', 'PE'
  const [semesterFilter, setSemesterFilter] = useState('ALL') // 'ALL', 1..8

  useEffect(() => {
    dashboardApi
      .admin()
      .then(({ data }) => setDashboard(data))
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <div className="page-loading">Loading dashboard insights...</div>
  if (!dashboard) return <div className="page">Failed to load dashboard. Please refresh.</div>

  const totalElectives = dashboard.totalElectives || 0
  const totalStudents = dashboard.totalStudentsRegistered || 0
  const totalAllocated = dashboard.totalAllocated || 0
  const totalWaitlisted = dashboard.totalWaitlisted || 0
  const pendingOffers = dashboard.pendingReallocationOffers || 0

  const allocationSuccessRate = totalStudents > 0
    ? Math.round((totalAllocated / totalStudents) * 100)
    : 0

  // Filter elective statuses
  const filteredStatuses = dashboard.electiveStatuses.filter((e) => {
    // Search query
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase()
      const matchTitle = e.title?.toLowerCase().includes(q)
      const matchCode = e.courseCode?.toLowerCase().includes(q)
      const matchDept = e.department?.toLowerCase().includes(q)
      if (!matchTitle && !matchCode && !matchDept) return false
    }
    // Type filter
    if (typeFilter !== 'ALL' && (e.electiveType || 'OE') !== typeFilter) {
      return false
    }
    // Semester filter
    if (semesterFilter !== 'ALL' && Number(e.semester || 5) !== Number(semesterFilter)) {
      return false
    }
    // Status filter
    if (statusFilter === 'FULL' && (e.fillRatePercent || 0) < 100) return false
    if (statusFilter === 'VACANT' && (e.fillRatePercent || 0) >= 100) return false
    if (statusFilter === 'DROPS' && (e.pendingDrops || 0) === 0) return false

    return true
  })

  // Elective breakdown counts
  const oeCount = dashboard.electiveStatuses.filter((e) => (e.electiveType || 'OE') === 'OE').length
  const peCount = dashboard.electiveStatuses.filter((e) => (e.electiveType || 'OE') === 'PE').length

  return (
    <div className="page">
      {/* Top Header & System State */}
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          alignItems: 'center',
          flexWrap: 'wrap',
          gap: '16px',
          marginBottom: '24px',
          borderBottom: '1px solid var(--hairline)',
          paddingBottom: '16px',
        }}
      >
        <div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '12px', marginBottom: '6px' }}>
            <h1 style={{ margin: 0, fontSize: '2rem' }}>Admin Dashboard</h1>
            <span
              className={`system-status-pill ${
                dashboard.hasActiveAllocation ? 'status-active' : 'status-warning'
              }`}
            >
              <span className="status-dot-pulse" />
              {dashboard.hasActiveAllocation ? 'Final Allocation Active' : 'Allocation Pending'}
            </span>
          </div>
          <p className="field-hint" style={{ margin: 0 }}>
            Real-time operational summary, student allocation statistics, and course fill rates.
          </p>
        </div>

        {/* Quick Action Navigation */}
        <div style={{ display: 'flex', gap: '10px', flexWrap: 'wrap' }}>
          <button
            className="btn btn-secondary"
            onClick={() => navigate('/admin/electives/new')}
            style={{ fontWeight: 'bold' }}
          >
            + Add Elective (OE/PE)
          </button>
          <button
            className="btn btn-primary"
            onClick={() => navigate('/admin/allocation')}
            style={{ fontWeight: 'bold' }}
          >
            🚀 Run / Finalize Allocation
          </button>
        </div>
      </div>

      {/* Warning banner if no active allocation */}
      {!dashboard.hasActiveAllocation && (
        <div
          className="alert alert-warning"
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            marginBottom: '28px',
          }}
        >
          <span>
            ⚠️ <strong>No final allocation active.</strong> Run a simulation or finalize student choices to enable rosters and reallocation.
          </span>
          <button className="btn btn-small btn-primary" onClick={() => navigate('/admin/allocation')}>
            Run Allocation Now
          </button>
        </div>
      )}

      {/* 5 Glassmorphic Stat Cards */}
      <div className="dashboard-stat-grid" style={{ marginBottom: '28px' }}>
        {/* Total Electives */}
        <div className="dash-stat-card">
          <div className="dash-stat-header">
            <span className="dash-stat-label">Total Electives</span>
            <span className="dash-stat-icon">📚</span>
          </div>
          <div className="dash-stat-value">{totalElectives}</div>
          <div className="dash-stat-footer">
            <span style={{ color: '#a5b4fc' }}>{oeCount} Open (OE)</span>
            {' • '}
            <span style={{ color: '#fcd34d' }}>{peCount} Professional (PE)</span>
          </div>
        </div>

        {/* Students Registered */}
        <div className="dash-stat-card">
          <div className="dash-stat-header">
            <span className="dash-stat-label">Students Registered</span>
            <span className="dash-stat-icon">🎓</span>
          </div>
          <div className="dash-stat-value">{totalStudents}</div>
          <div className="dash-stat-footer">Across all departments</div>
        </div>

        {/* Total Allocated */}
        <div className="dash-stat-card">
          <div className="dash-stat-header">
            <span className="dash-stat-label">Allocated Students</span>
            <span className="dash-stat-icon">✅</span>
          </div>
          <div className="dash-stat-value" style={{ color: '#10b981' }}>
            {totalAllocated}
          </div>
          <div className="dash-stat-footer" style={{ color: '#10b981' }}>
            {allocationSuccessRate}% success rate
          </div>
        </div>

        {/* Waitlisted */}
        <div className="dash-stat-card">
          <div className="dash-stat-header">
            <span className="dash-stat-label">Waitlisted Students</span>
            <span className="dash-stat-icon">⏳</span>
          </div>
          <div className="dash-stat-value" style={{ color: totalWaitlisted > 0 ? '#f59e0b' : 'var(--paper-white)' }}>
            {totalWaitlisted}
          </div>
          <div className="dash-stat-footer">
            {totalWaitlisted === 0 ? 'All students allocated' : 'Awaiting open seats'}
          </div>
        </div>

        {/* Pending Reallocation Offers */}
        <div className="dash-stat-card">
          <div className="dash-stat-header">
            <span className="dash-stat-label">Pending Offers</span>
            <span className="dash-stat-icon">🔄</span>
          </div>
          <div className="dash-stat-value" style={{ color: pendingOffers > 0 ? '#ec4899' : 'var(--paper-white)' }}>
            {pendingOffers}
          </div>
          <div className="dash-stat-footer">
            {pendingOffers > 0 ? 'Active reallocation' : 'No active offers'}
          </div>
        </div>
      </div>

      {/* Allocation Distribution Visualizer Bar */}
      {totalStudents > 0 && (
        <section className="panel" style={{ marginBottom: '32px', padding: '20px 24px' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '10px' }}>
            <h3 style={{ margin: 0, fontSize: '1.1rem' }}>Overall Allocation Distribution</h3>
            <span style={{ fontSize: '0.85rem', color: 'var(--muted)' }}>
              {totalAllocated} of {totalStudents} students allocated ({allocationSuccessRate}%)
            </span>
          </div>

          <div
            style={{
              height: '12px',
              width: '100%',
              background: 'rgba(255, 255, 255, 0.08)',
              borderRadius: '6px',
              overflow: 'hidden',
              display: 'flex',
            }}
          >
            <div
              style={{
                width: `${(totalAllocated / totalStudents) * 100}%`,
                background: 'linear-gradient(90deg, #10b981, #059669)',
                transition: 'width 0.5s ease',
              }}
              title={`Allocated: ${totalAllocated}`}
            />
            <div
              style={{
                width: `${(totalWaitlisted / totalStudents) * 100}%`,
                background: 'linear-gradient(90deg, #f59e0b, #d97706)',
                transition: 'width 0.5s ease',
              }}
              title={`Waitlisted: ${totalWaitlisted}`}
            />
          </div>

          <div style={{ display: 'flex', gap: '20px', marginTop: '10px', fontSize: '0.82rem' }}>
            <span style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
              <span style={{ width: '10px', height: '10px', borderRadius: '2px', background: '#10b981' }} />
              Allocated ({totalAllocated})
            </span>
            <span style={{ display: 'flex', alignItems: 'center', gap: '6px' }}>
              <span style={{ width: '10px', height: '10px', borderRadius: '2px', background: '#f59e0b' }} />
              Waitlisted ({totalWaitlisted})
            </span>
          </div>
        </section>
      )}

      {/* Elective Statuses Section */}
      <section className="panel">
        {/* Controls Bar: Title, Search, Filters & View Mode Toggle */}
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: '16px',
            marginBottom: '20px',
            borderBottom: '1px solid var(--hairline)',
            paddingBottom: '16px',
          }}
        >
          <div>
            <h2 style={{ margin: 0, fontSize: '1.4rem' }}>Elective Fill Statuses</h2>
            <span className="field-hint">
              Track real-time capacity utilization and pending seat reallocations per course.
            </span>
          </div>

          {/* View Mode Toggle */}
          <div style={{ display: 'flex', gap: '4px', background: 'rgba(255, 255, 255, 0.05)', padding: '4px', borderRadius: 'var(--radius-sm)', border: '1px solid var(--hairline)' }}>
            <button
              className={`btn btn-small ${viewMode === 'grid' ? 'btn-primary' : 'btn-ghost'}`}
              onClick={() => setViewMode('grid')}
            >
              Grid View
            </button>
            <button
              className={`btn btn-small ${viewMode === 'table' ? 'btn-primary' : 'btn-ghost'}`}
              onClick={() => setViewMode('table')}
            >
              Table View
            </button>
          </div>
        </div>

        {/* Filter Controls Row */}
        <div
          style={{
            display: 'flex',
            flexWrap: 'wrap',
            gap: '12px',
            alignItems: 'center',
            marginBottom: '24px',
          }}
        >
          {/* Search Box */}
          <input
            type="text"
            placeholder="Search by title, code, dept..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            style={{
              flex: '1 1 200px',
              minWidth: '180px',
              padding: '8px 12px',
              fontSize: '0.85rem',
            }}
          />

          {/* Semester Filter */}
          <select
            value={semesterFilter}
            onChange={(e) => setSemesterFilter(e.target.value)}
            style={{
              padding: '8px 12px',
              fontSize: '0.85rem',
              minWidth: '140px',
            }}
          >
            <option value="ALL">All Semesters</option>
            {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
              <option key={sem} value={sem}>
                Semester {sem}
              </option>
            ))}
          </select>

          {/* Type Filter */}
          <select
            value={typeFilter}
            onChange={(e) => setTypeFilter(e.target.value)}
            style={{
              padding: '8px 12px',
              fontSize: '0.85rem',
              minWidth: '140px',
            }}
          >
            <option value="ALL">All Types (OE & PE)</option>
            <option value="OE">Open Elective (OE)</option>
            <option value="PE">Professional Elective (PE)</option>
          </select>

          {/* Fill Status Filter */}
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            style={{
              padding: '8px 12px',
              fontSize: '0.85rem',
              minWidth: '150px',
            }}
          >
            <option value="ALL">All Capacity States</option>
            <option value="FULL">Fully Enrolled (100%)</option>
            <option value="VACANT">Slots Vacant (&lt;100%)</option>
            <option value="DROPS">Pending Drops</option>
          </select>
        </div>

        {/* Content: Grid View or Table View */}
        {filteredStatuses.length === 0 ? (
          <p className="empty-state">No electives match the selected dashboard filters.</p>
        ) : viewMode === 'grid' ? (
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))',
              gap: '20px',
            }}
          >
            {filteredStatuses.map((e) => {
              const isPE = (e.electiveType || 'OE') === 'PE'
              const fillPct = Math.round(e.fillRatePercent || 0)
              const isFull = fillPct >= 100

              return (
                <div
                  key={e.electiveId}
                  className="dash-elective-card"
                  onClick={() => navigate(`/admin/electives/edit/${e.electiveId}`)}
                  style={{
                    cursor: 'pointer',
                    border: '1px solid var(--hairline)',
                    borderRadius: 'var(--radius-md)',
                    background: 'linear-gradient(160deg, rgba(255, 255, 255, 0.03), rgba(255, 255, 255, 0.01))',
                    padding: '18px',
                    display: 'flex',
                    flexDirection: 'column',
                    justifyContent: 'space-between',
                    gap: '14px',
                    transition: 'all 0.2s ease',
                  }}
                >
                  {/* Card Badges */}
                  <div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '10px' }}>
                      <div style={{ display: 'flex', gap: '6px' }}>
                        <span className={`badge ${isPE ? 'badge-pe' : 'badge-oe'}`}>
                          {isPE ? 'PE' : 'OE'}
                        </span>
                        <span className="badge badge-sem">
                          Sem {e.semester || 5}
                        </span>
                        {e.oeSet && <span className="badge badge-set">{e.oeSet}</span>}
                      </div>
                      <span style={{ fontSize: '0.8rem', fontWeight: 'bold', color: 'var(--primary)', fontFamily: 'monospace' }}>
                        {e.courseCode}
                      </span>
                    </div>

                    {/* Course Title */}
                    <h3 style={{ margin: '0 0 6px 0', fontSize: '1.2rem', color: 'var(--paper-white)' }}>
                      {e.title}
                    </h3>
                    <span style={{ fontSize: '0.82rem', color: 'var(--muted)' }}>
                      Dept: <strong style={{ color: 'var(--paper-white)' }}>{e.department || '—'}</strong>
                    </span>
                  </div>

                  {/* Fill Progress & Drops Indicator */}
                  <div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.8rem', marginBottom: '6px' }}>
                      <span>Seats Filled</span>
                      <strong style={{ color: isFull ? '#ef4444' : '#10b981' }}>
                        {e.filled} / {e.capacity} ({fillPct}%)
                      </strong>
                    </div>

                    <div
                      style={{
                        height: '6px',
                        width: '100%',
                        background: 'rgba(255, 255, 255, 0.08)',
                        borderRadius: '3px',
                        overflow: 'hidden',
                        marginBottom: '10px',
                      }}
                    >
                      <div
                        style={{
                          height: '100%',
                          width: `${Math.min(100, fillPct)}%`,
                          background: isFull
                            ? 'linear-gradient(90deg, #ef4444, #dc2626)'
                            : isPE
                            ? 'linear-gradient(90deg, #f59e0b, #d97706)'
                            : 'linear-gradient(90deg, #6366f1, #4f46e5)',
                          borderRadius: '3px',
                        }}
                      />
                    </div>

                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: '0.8rem' }}>
                      {e.pendingDrops > 0 ? (
                        <span style={{ color: '#ec4899', fontWeight: 'bold', display: 'flex', alignItems: 'center', gap: '4px' }}>
                          <span className="status-dot-pulse" style={{ background: '#ec4899' }} />
                          {e.pendingDrops} pending drop {e.pendingDrops === 1 ? 'offer' : 'offers'}
                        </span>
                      ) : (
                        <span className="field-hint">No active drops</span>
                      )}
                      <span className="card-click-hint">Edit →</span>
                    </div>
                  </div>
                </div>
              )
            })}
          </div>
        ) : (
          <table className="data-table">
            <thead>
              <tr>
                <th>Code</th>
                <th>Elective</th>
                <th>Dept</th>
                <th>Type</th>
                <th>Sem</th>
                <th>Capacity</th>
                <th>Filled</th>
                <th>Fill Rate</th>
                <th>Pending Drops</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {filteredStatuses.map((e) => (
                <tr key={e.electiveId}>
                  <td style={{ fontFamily: 'monospace', fontWeight: 'bold' }}>{e.courseCode || '—'}</td>
                  <td style={{ fontWeight: 600 }}>{e.title}</td>
                  <td>{e.department || '—'}</td>
                  <td>
                    <span className={`badge ${(e.electiveType || 'OE') === 'PE' ? 'badge-pe' : 'badge-oe'}`}>
                      {e.electiveType || 'OE'}
                    </span>
                  </td>
                  <td>Sem {e.semester || 5}</td>
                  <td>{e.capacity}</td>
                  <td>{e.filled}</td>
                  <td>
                    <strong style={{ color: e.fillRatePercent >= 100 ? '#ef4444' : 'var(--paper-white)' }}>
                      {e.fillRatePercent.toFixed(1)}%
                    </strong>
                  </td>
                  <td>
                    {e.pendingDrops > 0 ? (
                      <span style={{ color: '#ec4899', fontWeight: 'bold' }}>
                        {e.pendingDrops}
                      </span>
                    ) : (
                      '—'
                    )}
                  </td>
                  <td>
                    <button
                      className="btn btn-small btn-secondary"
                      onClick={() => navigate(`/admin/electives/edit/${e.electiveId}`)}
                    >
                      Edit
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </div>
  )
}
