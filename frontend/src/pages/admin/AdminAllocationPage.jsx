import { useState, useEffect } from 'react'
import { allocationApi } from '../../api/allocation'
import { electiveApi } from '../../api/electives'
import * as XLSX from 'xlsx'

export default function AdminAllocationPage() {
  const [result, setResult] = useState(null)
  const [running, setRunning] = useState(false)
  const [message, setMessage] = useState(null)
  const [confirmingFinalize, setConfirmingFinalize] = useState(false)
  const [electivesMap, setElectivesMap] = useState({})
  const [availableSets, setAvailableSets] = useState([])

  // Scope selection state for allocation run
  const [scopeSemester, setScopeSemester] = useState('ALL') // 'ALL' or 1..8
  const [scopeType, setScopeType] = useState('ALL') // 'ALL', 'OE', 'PE'
  const [scopeCategory, setScopeCategory] = useState('ALL') // 'ALL' or 'OE-1', 'PE-1'

  // Filters for per-student results view
  const [resultActiveTab, setResultActiveTab] = useState('')
  const [searchQuery, setSearchQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')

  // Load electives metadata lookup map and available category sets
  useEffect(() => {
    electiveApi
      .listAll()
      .then(({ data }) => {
        const map = {}
        const sets = new Set()
        data.forEach((e) => {
          map[e.id] = e
          if (e.oeSet) sets.add(e.oeSet)
        })
        setElectivesMap(map)
        setAvailableSets([...sets].sort())
      })
      .catch(() => {})
  }, [])

  // Auto-initialize active result tab when results load
  useEffect(() => {
    if (result && result.results && result.results.length > 0) {
      const cats = [...new Set(result.results.map((r) => r.oeSet).filter(Boolean))].sort()
      if (cats.length > 0 && !cats.includes(resultActiveTab)) {
        setResultActiveTab(cats[0])
      }
    }
  }, [result, resultActiveTab])

  function buildPayload() {
    return {
      semester: scopeSemester === 'ALL' ? null : Number(scopeSemester),
      category: scopeCategory === 'ALL' ? null : scopeCategory,
      electiveType: scopeType === 'ALL' ? null : scopeType,
    }
  }

  async function handleSimulate() {
    setRunning(true)
    setMessage(null)
    try {
      const payload = buildPayload()
      const { data } = await allocationApi.simulate(payload)
      setResult(data)
      setMessage({ type: 'success', text: 'Simulation complete for the selected scope. Review the results below before finalizing.' })
    } catch (err) {
      setMessage({ type: 'error', text: err.response?.data?.message || 'Simulation failed.' })
    } finally {
      setRunning(false)
    }
  }

  async function handleFinalize() {
    setRunning(true)
    setMessage(null)
    try {
      const payload = buildPayload()
      const { data } = await allocationApi.finalize(payload)
      setResult(data)
      setConfirmingFinalize(false)
      setMessage({
        type: 'success',
        text: 'Allocation finalized for the selected scope! Students have been notified.',
      })
    } catch (err) {
      setMessage({ type: 'error', text: err.response?.data?.message || 'Finalization failed.' })
      setConfirmingFinalize(false)
    } finally {
      setRunning(false)
    }
  }

  // Export results helper (groups by category and generates multi-sheet Excel file)
  function exportToExcel(results, typeFilter, filename) {
    const filtered = results.filter((r) => {
      const isPE = r.oeSet && r.oeSet.toUpperCase().startsWith('PE')
      return typeFilter === 'PE' ? isPE : !isPE
    })

    const grouped = {}
    filtered.forEach((r) => {
      const cat = r.oeSet || 'Default'
      if (!grouped[cat]) grouped[cat] = []
      grouped[cat].push(r)
    })

    const wb = XLSX.utils.book_new()
    Object.keys(grouped)
      .sort()
      .forEach((catName) => {
        const catResults = grouped[catName]
        const dataRows = catResults.map((r) => {
          const elective = electivesMap[r.electiveId] || {}
          return {
            'Student Name': r.studentName,
            'Student ID': r.studentId,
            'Course Code': elective.courseCode || '—',
            'Elective Title': r.electiveTitle || '—',
            Category: r.oeSet || '—',
            Semester: elective.semester ? `Semester ${elective.semester}` : '—',
            'Rank Received': r.rankReceived || '—',
            Status: r.status,
          }
        })
        const ws = XLSX.utils.json_to_sheet(dataRows)
        XLSX.utils.book_append_sheet(wb, ws, catName)
      })

    XLSX.writeFile(wb, filename)
  }

  const resultCategories = result
    ? [...new Set(result.results.map((r) => r.oeSet).filter(Boolean))].sort()
    : []

  const filteredResults = result
    ? result.results.filter((r) => {
        const matchesCategory = r.oeSet === resultActiveTab
        const matchesSearch = r.studentName.toLowerCase().includes(searchQuery.toLowerCase())
        const matchesStatus = statusFilter === 'ALL' || r.status === statusFilter
        return matchesCategory && matchesSearch && matchesStatus
      })
    : []

  return (
    <div className="page">
      <h1>Run & Finalize Allocation</h1>

      {message && <div className={`alert alert-${message.type}`}>{message.text}</div>}

      {/* Scope Selector Controls */}
      <div
        className="panel"
        style={{
          marginBottom: '24px',
          background: 'linear-gradient(160deg, rgba(255, 255, 255, 0.03), rgba(255, 255, 255, 0.01))',
          display: 'flex',
          flexDirection: 'column',
          gap: '16px',
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <h2 style={{ margin: 0, fontSize: '1.2rem' }}>1. Select Allocation Scope</h2>
          <span className="field-hint">
            Target specific semester, elective type, or category set for run & finalization.
          </span>
        </div>

        {/* Semester Selection */}
        <div>
          <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '8px' }}>
            Target Semester
          </label>
          <div className="semester-pill-group">
            <button
              className={`sem-pill ${scopeSemester === 'ALL' ? 'selected' : ''}`}
              onClick={() => setScopeSemester('ALL')}
            >
              All Semesters
            </button>
            {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
              <button
                key={sem}
                className={`sem-pill ${Number(scopeSemester) === sem ? 'selected' : ''}`}
                onClick={() => setScopeSemester(sem)}
              >
                Sem {sem}
              </button>
            ))}
          </div>
        </div>

        {/* Elective Type & Category Selection */}
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: '20px', alignItems: 'center' }}>
          {/* Type Tabs */}
          <div>
            <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
              Elective Type
            </label>
            <div style={{ display: 'flex', gap: '8px' }}>
              <button
                className={`type-tab-btn ${scopeType === 'ALL' ? 'active' : ''}`}
                onClick={() => setScopeType('ALL')}
              >
                All Types
              </button>
              <button
                className={`type-tab-btn oe-tab ${scopeType === 'OE' ? 'active' : ''}`}
                onClick={() => setScopeType('OE')}
              >
                <span className="type-dot oe-dot" /> Open Electives (OE)
              </button>
              <button
                className={`type-tab-btn pe-tab ${scopeType === 'PE' ? 'active' : ''}`}
                onClick={() => setScopeType('PE')}
              >
                <span className="type-dot pe-dot" /> Professional Electives (PE)
              </button>
            </div>
          </div>

          {/* Category Dropdown */}
          <div>
            <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
              Category / Set
            </label>
            <select
              value={scopeCategory}
              onChange={(e) => setScopeCategory(e.target.value)}
              style={{
                background: 'var(--bg)',
                color: 'var(--paper-white)',
                border: '1px solid var(--hairline)',
                borderRadius: 'var(--radius-sm)',
                padding: '8px 14px',
                minWidth: '180px',
              }}
            >
              <option value="ALL">All Categories</option>
              {availableSets.map((s) => (
                <option key={s} value={s}>
                  Category: {s}
                </option>
              ))}
            </select>
          </div>
        </div>

        {/* Scope Summary Indicator */}
        <div
          style={{
            padding: '10px 14px',
            background: 'rgba(99, 102, 241, 0.08)',
            border: '1px solid rgba(99, 102, 241, 0.2)',
            borderRadius: 'var(--radius-sm)',
            fontSize: '0.88rem',
            color: '#a5b4fc',
          }}
        >
          🎯 Selected Scope: <strong>Semester: {scopeSemester === 'ALL' ? 'All' : `Sem ${scopeSemester}`}</strong>
          {' • '}
          <strong>Type: {scopeType === 'ALL' ? 'All (OE & PE)' : scopeType}</strong>
          {' • '}
          <strong>Category: {scopeCategory}</strong>
        </div>
      </div>

      {/* Action Buttons Panel */}
      <div className="panel action-panel">
        <h2>2. Execute Simulation or Finalize</h2>
        <p>
          Run a simulation first to preview outcomes without locking data. Finalizing locks in
          the allocation for the targeted scope, notifies students by email, and enables reallocation.
        </p>
        <div className="form-actions" style={{ justifyContent: 'center' }}>
          <button className="btn btn-secondary" onClick={handleSimulate} disabled={running}>
            {running ? 'Running Simulation...' : 'Run Simulation for Selected Scope'}
          </button>

          {!confirmingFinalize ? (
            <button
              className="btn btn-primary"
              onClick={() => setConfirmingFinalize(true)}
              disabled={running}
            >
              Finalize Allocation for Selected Scope
            </button>
          ) : (
            <div className="confirm-box">
              <p>
                <strong>This is final for {scopeSemester === 'ALL' ? 'All Semesters' : `Semester ${scopeSemester}`}.</strong> It will lock allocations for the selected scope and notify students. Proceed?
              </p>
              <button className="btn btn-primary" onClick={handleFinalize} disabled={running}>
                Yes, finalize scope
              </button>
              <button className="btn btn-ghost" onClick={() => setConfirmingFinalize(false)}>
                Cancel
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Results View */}
      {result && (
        <>
          <section className="panel">
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                marginBottom: '20px',
                flexWrap: 'wrap',
                gap: '15px',
              }}
            >
              <h2 style={{ margin: 0 }}>Summary — {result.type === 'FINAL' ? 'Finalized' : 'Simulation'} Run</h2>
              {result.type === 'FINAL' && (
                <div style={{ display: 'flex', gap: '10px' }}>
                  <button
                    className="btn btn-secondary"
                    onClick={() => exportToExcel(result.results, 'OE', 'OE_Allocations.xlsx')}
                    style={{ fontWeight: 'bold' }}
                  >
                    📥 Export OE Allocations
                  </button>
                  <button
                    className="btn btn-secondary"
                    onClick={() => exportToExcel(result.results, 'PE', 'PE_Allocations.xlsx')}
                    style={{ fontWeight: 'bold' }}
                  >
                    📥 Export PE Allocations
                  </button>
                </div>
              )}
            </div>
            <div className="stat-grid">
              <div className="stat-card">
                <span className="stat-value">{result.totalStudents}</span>
                <span className="stat-label">Total students</span>
              </div>
              <div className="stat-card">
                <span className="stat-value">{result.totalAllocated}</span>
                <span className="stat-label">Allocated</span>
              </div>
              <div className="stat-card">
                <span className="stat-value">{result.totalWaitlisted}</span>
                <span className="stat-label">Waitlisted</span>
              </div>
            </div>
          </section>

          <section className="panel">
            <h2>Preference Rank Distribution</h2>
            <p className="field-hint">How many students received each ranked choice.</p>
            <table className="data-table">
              <thead>
                <tr>
                  <th>Outcome</th>
                  <th>Students</th>
                </tr>
              </thead>
              <tbody>
                {Object.entries(result.preferenceRankDistribution).map(([key, count]) => (
                  <tr key={key}>
                    <td>{formatRankKey(key)}</td>
                    <td>{count}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </section>

          <section className="panel">
            <h2>Elective Fill Rates</h2>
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
                {result.electiveFillSummaries.map((s) => (
                  <tr key={s.electiveId}>
                    <td>{s.electiveTitle}</td>
                    <td>{s.capacity}</td>
                    <td>{s.filled}</td>
                    <td>{s.fillRatePercent.toFixed(1)}%</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </section>

          {/* Segmented Per-Student Results */}
          <section className="panel">
            <h2>Per-Student Results</h2>
            <p className="field-hint" style={{ marginBottom: '20px' }}>
              Outcomes grouped by Open/Professional Elective category.
            </p>

            {/* Category Tabs */}
            {resultCategories.length > 0 && (
              <div
                className="tabs-container"
                style={{
                  display: 'flex',
                  gap: '8px',
                  marginBottom: '20px',
                  flexWrap: 'wrap',
                  borderBottom: '1px solid var(--hairline)',
                  paddingBottom: '12px',
                }}
              >
                {resultCategories.map((catName) => (
                  <button
                    key={catName}
                    className={`btn btn-small ${
                      resultActiveTab === catName ? 'btn-primary' : 'btn-secondary'
                    }`}
                    onClick={() => setResultActiveTab(catName)}
                    style={{ minWidth: '100px' }}
                  >
                    {catName}
                  </button>
                ))}
              </div>
            )}

            {/* Filters Row */}
            <div
              style={{
                display: 'flex',
                gap: '15px',
                marginBottom: '20px',
                flexWrap: 'wrap',
                alignItems: 'center',
              }}
            >
              <input
                type="text"
                placeholder="Search student by name..."
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                style={{
                  flex: 1,
                  minWidth: '220px',
                  background: 'var(--bg)',
                  color: 'var(--paper-white)',
                  border: '1px solid var(--hairline)',
                  borderRadius: 'var(--radius-sm)',
                  padding: '8px 12px',
                }}
              />
              <select
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
                style={{
                  background: 'var(--bg)',
                  color: 'var(--paper-white)',
                  border: '1px solid var(--hairline)',
                  borderRadius: 'var(--radius-sm)',
                  padding: '8px 12px',
                  minWidth: '160px',
                }}
              >
                <option value="ALL">All Outcomes</option>
                <option value="ALLOCATED">Only Allocated</option>
                <option value="WAITLISTED">Only Waitlisted</option>
              </select>
            </div>

            {/* Outcomes Table */}
            {filteredResults.length === 0 ? (
              <p className="empty-state">No student results match the active filters.</p>
            ) : (
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Student</th>
                    <th>Elective</th>
                    <th>Rank Received</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredResults.map((r, idx) => (
                    <tr key={`${r.studentId}-${r.oeSet || idx}`}>
                      <td>{r.studentName}</td>
                      <td style={{ fontWeight: r.status === 'ALLOCATED' ? 'bold' : 'normal' }}>
                        {r.electiveTitle ?? '—'}
                      </td>
                      <td>{r.rankReceived ?? '—'}</td>
                      <td>
                        <span
                          className={`badge badge-${r.status === 'ALLOCATED' ? 'success' : 'warning'}`}
                        >
                          {r.status}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </section>
        </>
      )}
    </div>
  )
}

function formatRankKey(key) {
  if (key === 'waitlisted') return 'Waitlisted'
  const rankNum = key.replace('rank_', '')
  return `Received choice #${rankNum}`
}
