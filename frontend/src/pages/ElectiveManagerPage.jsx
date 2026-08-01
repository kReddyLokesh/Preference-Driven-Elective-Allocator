import { useEffect, useState, useCallback } from 'react'
import { useNavigate, useLocation } from 'react-router-dom'
import { electiveApi } from '../api/electives'
import { useAuth } from '../contexts/AuthContext'

export default function ElectiveManagerPage({ role }) {
  const { user } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const isAdmin = role === 'ADMIN'

  const [electives, setElectives] = useState([])
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState(null)

  // 2-Step Filters: Semester -> Category
  const [selectedSemester, setSelectedSemester] = useState('ALL') // 'ALL' or 1..8
  const [selectedCategory, setSelectedCategory] = useState('ALL') // 'ALL' or 'OE-1', 'PE-1'
  const [selectedType, setSelectedType] = useState('ALL') // 'ALL', 'OE', 'PE'
  const [searchQuery, setSearchQuery] = useState('')

  // Handle flash notification state from form navigation
  useEffect(() => {
    if (location.state?.notification) {
      setMessage({ type: 'success', text: location.state.notification })
      window.history.replaceState({}, document.title)
    }
  }, [location])

  const loadElectives = useCallback(async () => {
    setLoading(true)
    try {
      const { data } = await electiveApi.listAll()
      const visible = isAdmin ? data : data.filter((e) => e.facultyName === user.name)
      setElectives(visible)
    } catch {
      setMessage({ type: 'error', text: 'Failed to load electives.' })
    } finally {
      setLoading(false)
    }
  }, [isAdmin, user.name])

  useEffect(() => {
    loadElectives()
  }, [loadElectives])

  async function handleDelete(e, id, title) {
    e.stopPropagation() // Prevent card click navigation
    if (!window.confirm(`Are you sure you want to delete "${title}"? This cannot be undone.`)) return
    try {
      await electiveApi.remove(id)
      setMessage({ type: 'success', text: `Deleted "${title}".` })
      await loadElectives()
    } catch (err) {
      setMessage({ type: 'error', text: err.response?.data?.message || 'Failed to delete elective.' })
    }
  }

  // 1. Electives filtered by Semester and Type
  const semFilteredElectives = electives.filter((e) => {
    if (selectedSemester !== 'ALL' && Number(e.semester || 5) !== Number(selectedSemester)) {
      return false
    }
    if (selectedType !== 'ALL' && (e.electiveType || 'OE') !== selectedType) {
      return false
    }
    return true
  })

  // 2. Derive Categories available in selected Semester (only categories with electives in this scope)
  const setFromElectives = semFilteredElectives.map((e) => e.oeSet).filter(Boolean)
  const categoryList = [...new Set(setFromElectives)].sort()

  // 3. Final Courses list filtered by Category & Search
  const displayCourses = semFilteredElectives.filter((item) => {
    if (selectedCategory !== 'ALL' && item.oeSet !== selectedCategory) {
      return false
    }
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase()
      const matchTitle = item.title?.toLowerCase().includes(q)
      const matchCode = item.courseCode?.toLowerCase().includes(q)
      const matchDept = item.department?.toLowerCase().includes(q)
      const matchFaculty = item.facultyName?.toLowerCase().includes(q)
      if (!matchTitle && !matchCode && !matchDept && !matchFaculty) {
        return false
      }
    }
    return true
  })

  const newPath = isAdmin ? '/admin/electives/new' : '/faculty/electives/new'
  const editPathPrefix = isAdmin ? '/admin/electives/edit' : '/faculty/electives/edit'

  if (loading) return <div className="page-loading">Loading electives...</div>

  return (
    <div className="page">
      {/* Top Header */}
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
          <h1 style={{ margin: 0, fontSize: '1.8rem' }}>{isAdmin ? 'Electives Management' : 'My Electives'}</h1>
          <p className="field-hint" style={{ margin: '4px 0 0 0' }}>
            Select a Semester, choose an OE or PE Category, and view or modify courses within it.
          </p>
        </div>

        <button
          className="btn btn-primary"
          onClick={() => navigate(newPath)}
          style={{
            fontWeight: 'bold',
            padding: '10px 20px',
            fontSize: '0.95rem',
            display: 'flex',
            alignItems: 'center',
            gap: '8px',
            boxShadow: '0 4px 14px rgba(99, 102, 241, 0.3)',
          }}
        >
          <span style={{ fontSize: '1.2rem', lineHeight: 1 }}>+</span> Add New Elective (OE / PE)
        </button>
      </div>

      {message && <div className={`alert alert-${message.type}`}>{message.text}</div>}

      {/* STEP 1: Semester Selector Bar */}
      <div
        className="panel"
        style={{
          marginBottom: '28px',
          padding: '20px',
          background: 'linear-gradient(160deg, rgba(255, 255, 255, 0.03), rgba(255, 255, 255, 0.01))',
          display: 'flex',
          flexDirection: 'column',
          gap: '16px',
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <span style={{ fontSize: '0.85rem', fontWeight: 'bold', color: 'var(--muted)', textTransform: 'uppercase', letterSpacing: '0.05em' }}>
            Step 1: Select Semester
          </span>
          {selectedSemester !== 'ALL' && (
            <button
              className="btn btn-ghost"
              onClick={() => {
                setSelectedSemester('ALL')
                setSelectedCategory('ALL')
              }}
              style={{ fontSize: '0.75rem', padding: '2px 8px' }}
            >
              Reset to All Semesters
            </button>
          )}
        </div>

        <div className="semester-pill-group">
          <button
            className={`sem-pill ${selectedSemester === 'ALL' ? 'selected' : ''}`}
            onClick={() => {
              setSelectedSemester('ALL')
              setSelectedCategory('ALL')
            }}
          >
            All Semesters
            <span className="sem-count-badge">{electives.length}</span>
          </button>
          {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => {
            const semCount = electives.filter((e) => Number(e.semester || 5) === sem).length
            return (
              <button
                key={sem}
                className={`sem-pill ${Number(selectedSemester) === sem ? 'selected' : ''}`}
                onClick={() => {
                  setSelectedSemester(sem)
                  setSelectedCategory('ALL')
                }}
              >
                Sem {sem}
                <span className="sem-count-badge">{semCount}</span>
              </button>
            )
          })}
        </div>
      </div>

      {/* STEP 2: Categories Cards Section */}
      <div style={{ marginBottom: '32px' }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '16px' }}>
          <h2 style={{ margin: 0, fontSize: '1.3rem', display: 'flex', alignItems: 'center', gap: '8px' }}>
            <span>Step 2: Categories in {selectedSemester === 'ALL' ? 'All Semesters' : `Semester ${selectedSemester}`}</span>
          </h2>
          <div style={{ display: 'flex', gap: '8px' }}>
            <button
              className={`type-tab-btn ${selectedType === 'ALL' ? 'active' : ''}`}
              onClick={() => setSelectedType('ALL')}
            >
              All Types
            </button>
            <button
              className={`type-tab-btn oe-tab ${selectedType === 'OE' ? 'active' : ''}`}
              onClick={() => setSelectedType('OE')}
            >
              <span className="type-dot oe-dot" /> OE Only
            </button>
            <button
              className={`type-tab-btn pe-tab ${selectedType === 'PE' ? 'active' : ''}`}
              onClick={() => setSelectedType('PE')}
            >
              <span className="type-dot pe-dot" /> PE Only
            </button>
          </div>
        </div>

        {/* Categories Grid */}
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(auto-fit, minmax(240px, 1fr))',
            gap: '16px',
          }}
        >
          {/* "All Categories" summary card */}
          <div
            onClick={() => setSelectedCategory('ALL')}
            className={`category-summary-card ${selectedCategory === 'ALL' ? 'active' : ''}`}
            style={{
              cursor: 'pointer',
              padding: '18px 20px',
              borderRadius: 'var(--radius-md)',
              border: selectedCategory === 'ALL' ? '2px solid var(--primary)' : '1px solid var(--hairline)',
              background: selectedCategory === 'ALL'
                ? 'linear-gradient(160deg, rgba(99, 102, 241, 0.15), rgba(255, 255, 255, 0.02))'
                : 'linear-gradient(160deg, rgba(255, 255, 255, 0.03), rgba(255, 255, 255, 0.01))',
              boxShadow: selectedCategory === 'ALL' ? '0 8px 25px rgba(99, 102, 241, 0.2)' : 'none',
              transition: 'all 0.2s ease',
            }}
          >
            <div style={{ fontSize: '0.75rem', fontWeight: 'bold', color: 'var(--muted)', textTransform: 'uppercase' }}>
              Overview
            </div>
            <h3 style={{ margin: '6px 0 8px 0', fontSize: '1.4rem' }}>All Categories</h3>
            <div style={{ fontSize: '0.85rem', color: 'var(--paper-dim)' }}>
              <strong>{semFilteredElectives.length}</strong> total courses offered
            </div>
          </div>

          {/* Category Cards (OE-1, OE-2, PE-1, etc.) */}
          {categoryList.map((catName) => {
            const catCourses = semFilteredElectives.filter((e) => e.oeSet === catName)
            const isPE = catName.toUpperCase().startsWith('PE')
            const isSelected = selectedCategory === catName
            const totalCap = catCourses.reduce((sum, e) => sum + (e.capacity || 0), 0)
            const totalFilled = catCourses.reduce((sum, e) => sum + (e.slotsFilled || 0), 0)

            return (
              <div
                key={catName}
                onClick={() => setSelectedCategory(catName)}
                className={`category-summary-card ${isSelected ? 'active' : ''}`}
                style={{
                  cursor: 'pointer',
                  padding: '18px 20px',
                  borderRadius: 'var(--radius-md)',
                  border: isSelected ? '2px solid var(--primary)' : '1px solid var(--hairline)',
                  background: isSelected
                    ? 'linear-gradient(160deg, rgba(99, 102, 241, 0.18), rgba(255, 255, 255, 0.02))'
                    : 'linear-gradient(160deg, rgba(255, 255, 255, 0.03), rgba(255, 255, 255, 0.01))',
                  boxShadow: isSelected ? '0 8px 25px rgba(99, 102, 241, 0.2)' : 'none',
                  position: 'relative',
                  overflow: 'hidden',
                  transition: 'all 0.2s ease',
                }}
              >
                <span
                  style={{
                    position: 'absolute',
                    top: '14px',
                    right: '16px',
                    fontSize: '0.7rem',
                    fontWeight: 'bold',
                    padding: '2px 8px',
                    borderRadius: '4px',
                    background: isPE ? 'rgba(245, 158, 11, 0.15)' : 'rgba(99, 102, 241, 0.15)',
                    color: isPE ? '#fcd34d' : '#a5b4fc',
                    border: isPE ? '1px solid rgba(245, 158, 11, 0.3)' : '1px solid rgba(99, 102, 241, 0.3)',
                  }}
                >
                  {isPE ? 'Professional (PE)' : 'Open (OE)'}
                </span>

                <h3 style={{ margin: '0 0 6px 0', fontSize: '1.4rem' }}>{catName}</h3>

                <div style={{ fontSize: '0.85rem', display: 'flex', flexDirection: 'column', gap: '4px', color: 'var(--paper-dim)' }}>
                  <span>
                    <strong style={{ color: 'var(--paper-white)', fontSize: '1rem' }}>{catCourses.length}</strong> {catCourses.length === 1 ? 'course' : 'courses'}
                  </span>
                  <span>
                    Slots filled: <strong>{totalFilled} / {totalCap || '—'}</strong>
                  </span>
                </div>
              </div>
            )
          })}
        </div>
      </div>

      {/* STEP 3: Courses List in Selected Category */}
      <div style={{ borderTop: '1px solid var(--hairline)', paddingTop: '24px' }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            flexWrap: 'wrap',
            gap: '12px',
            marginBottom: '20px',
          }}
        >
          <div>
            <h2 style={{ margin: 0, fontSize: '1.4rem' }}>
              Step 3: Courses in {selectedCategory === 'ALL' ? 'All Categories' : `Category ${selectedCategory}`}
              {selectedSemester !== 'ALL' ? ` (${selectedSemester === 'ALL' ? 'All Semesters' : `Sem ${selectedSemester}`})` : ''}
            </h2>
            <span style={{ fontSize: '0.85rem', color: 'var(--muted)' }}>
              Showing {displayCourses.length} course {displayCourses.length === 1 ? 'card' : 'cards'}. Click any course card to modify.
            </span>
          </div>

          {/* Search Box */}
          <input
            type="text"
            placeholder="Search course title, code, dept..."
            value={searchQuery}
            onChange={(e) => setSearchQuery(e.target.value)}
            style={{
              width: '240px',
              padding: '8px 14px',
              fontSize: '0.85rem',
            }}
          />
        </div>

        {/* Course Cards Grid */}
        {displayCourses.length === 0 ? (
          <div className="panel" style={{ textAlign: 'center', padding: '40px 24px' }}>
            <h3 style={{ margin: '0 0 8px 0', color: 'var(--paper-white)' }}>No Courses in this Category</h3>
            <p className="field-hint" style={{ marginBottom: '20px' }}>
              No electives have been published for {selectedCategory === 'ALL' ? 'the selected filter' : selectedCategory} yet.
            </p>
            <button className="btn btn-secondary" onClick={() => navigate(newPath)}>
              + Add Course in {selectedCategory === 'ALL' ? 'OE / PE' : selectedCategory}
            </button>
          </div>
        ) : (
          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fill, minmax(320px, 1fr))',
              gap: '20px',
            }}
          >
            {displayCourses.map((item) => {
              const isPE = (item.electiveType || 'OE') === 'PE'
              const filled = item.slotsFilled || 0
              const cap = item.capacity || 1
              const fillPct = Math.min(100, Math.round((filled / cap) * 100))

              return (
                <div
                  key={item.id}
                  className="elective-card"
                  onClick={() => navigate(`${editPathPrefix}/${item.id}`)}
                  style={{
                    cursor: 'pointer',
                    border: '1px solid var(--hairline)',
                    borderRadius: 'var(--radius-md)',
                    background: 'linear-gradient(160deg, rgba(255, 255, 255, 0.03), rgba(255, 255, 255, 0.01))',
                    padding: '20px',
                    display: 'flex',
                    flexDirection: 'column',
                    justifyContent: 'space-between',
                    gap: '16px',
                    transition: 'all 0.25s cubic-bezier(0.16, 1, 0.3, 1)',
                    position: 'relative',
                    overflow: 'hidden',
                  }}
                >
                  {/* Top Color Accent line */}
                  <div
                    style={{
                      position: 'absolute',
                      top: 0,
                      left: 0,
                      right: 0,
                      height: '3px',
                      background: isPE
                        ? 'linear-gradient(90deg, #f59e0b, #ec4899)'
                        : 'linear-gradient(90deg, #6366f1, #06b6d4)',
                    }}
                  />

                  {/* Header: Badges & Course Code */}
                  <div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
                      <div style={{ display: 'flex', gap: '6px', alignItems: 'center' }}>
                        <span className={`badge ${isPE ? 'badge-pe' : 'badge-oe'}`}>
                          {isPE ? 'PE' : 'OE'}
                        </span>
                        <span className="badge badge-sem">
                          Sem {item.semester || 5}
                        </span>
                        <span className="badge badge-set">
                          {item.oeSet}
                        </span>
                      </div>
                      <span style={{ fontSize: '0.85rem', fontWeight: 'bold', color: 'var(--primary)', fontFamily: 'monospace' }}>
                        {item.courseCode}
                      </span>
                    </div>

                    {/* Course Title */}
                    <h3
                      style={{
                        margin: '0 0 8px 0',
                        fontSize: '1.25rem',
                        fontWeight: 600,
                        lineHeight: 1.3,
                        color: 'var(--paper-white)',
                      }}
                    >
                      {item.title}
                    </h3>

                    {/* Dept & Instructor */}
                    <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', fontSize: '0.85rem', color: 'var(--muted)' }}>
                      <span>
                        Dept: <strong style={{ color: 'var(--paper-white)' }}>{item.department}</strong>
                      </span>
                      {item.facultyName && (
                        <span>
                          Instructor: <strong style={{ color: 'var(--paper-white)' }}>{item.facultyName}</strong>
                        </span>
                      )}
                    </div>
                  </div>

                  {/* Bottom: Capacity Bar & Click to Edit */}
                  <div>
                    <div style={{ marginBottom: '16px' }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.8rem', marginBottom: '6px' }}>
                        <span>Capacity</span>
                        <strong style={{ color: fillPct >= 90 ? '#ef4444' : 'var(--paper-white)' }}>
                          {filled} / {cap} ({fillPct}%)
                        </strong>
                      </div>
                      <div
                        style={{
                          height: '6px',
                          width: '100%',
                          background: 'rgba(255, 255, 255, 0.08)',
                          borderRadius: '3px',
                          overflow: 'hidden',
                        }}
                      >
                        <div
                          style={{
                            height: '100%',
                            width: `${fillPct}%`,
                            background: isPE
                              ? 'linear-gradient(90deg, #f59e0b, #d97706)'
                              : 'linear-gradient(90deg, #6366f1, #4f46e5)',
                            borderRadius: '3px',
                            transition: 'width 0.4s ease',
                          }}
                        />
                      </div>
                    </div>

                    <div
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        borderTop: '1px solid var(--hairline)',
                        paddingTop: '12px',
                      }}
                    >
                      <span className="card-click-hint">
                        Click to modify course →
                      </span>
                      <button
                        className="btn btn-small btn-danger-outline"
                        onClick={(e) => handleDelete(e, item.id, item.title)}
                        title="Delete course"
                      >
                        Delete
                      </button>
                    </div>
                  </div>
                </div>
              )
            })}
          </div>
        )}
      </div>
    </div>
  )
}
