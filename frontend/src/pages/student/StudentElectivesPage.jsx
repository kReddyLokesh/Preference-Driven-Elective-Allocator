import { useEffect, useState, useCallback } from 'react'
import { electiveApi } from '../../api/electives'
import { preferenceApi } from '../../api/preferences'
import TiltCard from '../../components/TiltCard'
import StudentProfileHeader from '../../components/StudentProfileHeader'
import { useAuth } from '../../contexts/AuthContext'

export default function StudentElectivesPage() {
  const { user } = useAuth()
  const [electives, setElectives] = useState([])
  const [ranked, setRanked] = useState([]) // ordered array of elective objects
  const [windowOpen, setWindowOpen] = useState(true)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [message, setMessage] = useState(null)
  const [selectedCategory, setSelectedCategory] = useState(null)

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const [electivesRes, prefsRes, windowRes] = await Promise.all([
        electiveApi.listAll(),
        preferenceApi.getMine(),
        preferenceApi.windowStatus(),
      ])

      const studentSemester = user?.semester || 5
      const eligibleElectives = electivesRes.data.filter((e) => (e.semester || 5) === studentSemester)

      setElectives(eligibleElectives)
      setWindowOpen(windowRes.data.open)

      // Pre-populate the ranked list from any existing submission (FR-4: editable).
      if (prefsRes.data.length > 0) {
        const oeSets = [...new Set(eligibleElectives.map((e) => e.oeSet).filter(Boolean))].sort()
        const combinedRanked = []
        oeSets.forEach((setName) => {
          const categoryPrefs = prefsRes.data.filter((p) => {
            const el = eligibleElectives.find((e) => e.id === p.electiveId)
            return el && el.oeSet === setName
          })
          categoryPrefs.sort((a, b) => a.rank - b.rank)
          categoryPrefs.forEach((p) => {
            const el = eligibleElectives.find((e) => e.id === p.electiveId)
            if (el) combinedRanked.push(el)
          })
        })
        setRanked(combinedRanked)
      }
    } catch (err) {
      setMessage({ type: 'error', text: 'Failed to load electives. Please refresh.' })
    } finally {
      setLoading(false)
    }
  }, [user?.semester])

  useEffect(() => {
    loadData()
  }, [loadData])

  // Derive categories list (ONLY include categories that actually have electives in this student's semester)
  const categories = [...new Set(electives.map((e) => e.oeSet).filter(Boolean))].sort()

  // Auto-select first category card
  useEffect(() => {
    if (categories.length > 0 && !selectedCategory) {
      setSelectedCategory(categories[0])
    }
  }, [categories, selectedCategory])

  function addToRanking(elective) {
    if (ranked.some((e) => e.id === elective.id)) return
    setRanked((prev) => [...prev, elective])
  }

  function removeFromRanking(electiveId) {
    setRanked((prev) => prev.filter((e) => e.id !== electiveId))
  }

  function moveUp(electiveId) {
    setRanked((prev) => {
      const copy = [...prev]
      const index = copy.findIndex((e) => e.id === electiveId)
      if (index === -1) return prev
      const current = copy[index]
      let prevIndex = -1
      for (let i = index - 1; i >= 0; i--) {
        if (copy[i].oeSet === current.oeSet) {
          prevIndex = i
          break
        }
      }
      if (prevIndex === -1) return prev
      ;[copy[prevIndex], copy[index]] = [copy[index], copy[prevIndex]]
      return copy
    })
  }

  function moveDown(electiveId) {
    setRanked((prev) => {
      const copy = [...prev]
      const index = copy.findIndex((e) => e.id === electiveId)
      if (index === -1) return prev
      const current = copy[index]
      let nextIndex = -1
      for (let i = index + 1; i < copy.length; i++) {
        if (copy[i].oeSet === current.oeSet) {
          nextIndex = i
          break
        }
      }
      if (nextIndex === -1) return prev
      ;[copy[index], copy[nextIndex]] = [copy[nextIndex], copy[index]]
      return copy
    })
  }

  async function handleSubmit() {
    if (ranked.length === 0) {
      setMessage({ type: 'error', text: 'Rank at least one elective before submitting.' })
      return
    }

    setSubmitting(true)
    setMessage(null)

    // Calculate rank per category (oeSet)
    const oeSets = [...new Set(electives.map((e) => e.oeSet).filter(Boolean))].sort()
    const rankedElectives = []
    oeSets.forEach((setName) => {
      const list = ranked.filter((e) => e.oeSet === setName)
      list.forEach((e, idx) => {
        rankedElectives.push({ electiveId: e.id, rank: idx + 1 })
      })
    })

    try {
      await preferenceApi.submit(rankedElectives, false)
      setMessage({ type: 'success', text: 'Your preferences were submitted successfully.' })
    } catch (err) {
      setMessage({
        type: 'error',
        text: err.response?.data?.message || 'Failed to submit preferences.',
      })
    } finally {
      setSubmitting(false)
    }
  }

  if (loading) return <div className="page-loading">Loading electives...</div>

  // Filter lists by selected category
  const activeUnranked = electives.filter((e) => e.oeSet === selectedCategory && !ranked.some((r) => r.id === e.id))
  const activeRanked = ranked.filter((e) => e.oeSet === selectedCategory)

  return (
    <div className="page">
      <StudentProfileHeader />

      <h1 style={{ marginTop: '24px' }}>Rank Your Electives</h1>
      <p className="field-hint" style={{ marginBottom: '24px' }}>
        Configure and submit your preferred choices. Select a category card below to rank electives.
      </p>

      {!windowOpen && (
        <div className="alert alert-warning">
          The preference registration window is closed. Allocation has already been finalized.
        </div>
      )}

      {message && <div className={`alert alert-${message.type}`}>{message.text}</div>}

      {/* Side-by-Side Category Cards Grid */}
      <div
        className="category-grid"
        style={{
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))',
          gap: '20px',
          marginBottom: '32px',
        }}
      >
        {categories.map((catName) => {
          const catElectives = electives.filter((e) => e.oeSet === catName)
          const catRanked = ranked.filter((e) => e.oeSet === catName)
          const isSelected = selectedCategory === catName
          const isPE = catName.toUpperCase().startsWith('PE')
          const typeLabel = isPE ? 'Professional (PE)' : 'Open (OE)'

          return (
            <div
              key={catName}
              onClick={() => setSelectedCategory(catName)}
              style={{
                cursor: 'pointer',
                border: isSelected ? '2px solid var(--primary)' : '1px solid var(--hairline)',
                borderRadius: 'var(--radius-md)',
                padding: '20px 24px',
                background: isSelected
                  ? 'linear-gradient(160deg, #6366f112, #ffffff01)'
                  : 'linear-gradient(160deg, #ffffff04, #ffffff01)',
                boxShadow: isSelected ? '0 8px 30px #6366f10c' : 'none',
                transition: 'all 0.2s ease',
                position: 'relative',
              }}
              className="category-card"
            >
              <span
                style={{
                  position: 'absolute',
                  top: '14px',
                  right: '16px',
                  fontSize: '0.7rem',
                  color: isPE ? '#f59e0b' : 'var(--primary)',
                  fontWeight: 'bold',
                  textTransform: 'uppercase',
                }}
              >
                {typeLabel}
              </span>
              <h2 style={{ marginTop: 0, marginBottom: '8px', fontSize: '1.6rem' }}>{catName}</h2>
              <div style={{ display: 'flex', flexDirection: 'column', gap: '4px', fontSize: '0.9rem' }}>
                <span>
                  <strong>{catRanked.length} / {catElectives.length}</strong> Choices ranked
                </span>
              </div>
            </div>
          )
        })}
      </div>

      {/* Two-Column Selection Panel for active category */}
      {selectedCategory && (
        <div className="two-column">
          {/* Left Column: Available Electives in active category */}
          <section className="panel">
            <h2>Available Electives in {selectedCategory}</h2>
            <div className="elective-list">
              {activeUnranked.map((elective) => (
                <TiltCard key={elective.id} className="elective-card">
                  <div className="elective-card-header">
                    <h3>{elective.title}</h3>
                    {elective.slotsRemaining === 0 && <span className="badge badge-warning">Full</span>}
                  </div>
                  <div className="elective-meta" style={{ marginTop: '8px' }}>
                    <span>
                      {elective.department} &middot; {elective.courseCode} &middot; {elective.oeSet}
                    </span>
                    <span>{elective.slotsRemaining} of {elective.capacity} slots available</span>
                    {elective.facultyName && <span>Faculty: {elective.facultyName}</span>}
                  </div>
                  <button
                    className="btn btn-primary btn-small"
                    onClick={() => addToRanking(elective)}
                    disabled={!windowOpen}
                    style={{
                      display: 'block',
                      width: '100%',
                      marginTop: '14px',
                      position: 'relative',
                      zIndex: 10,
                    }}
                  >
                    Add to ranking
                  </button>
                </TiltCard>
              ))}
              {activeUnranked.length === 0 && (
                <p className="empty-state">No unranked electives in this category.</p>
              )}
            </div>
          </section>

          {/* Right Column: Ranked Choices in active category */}
          <section className="panel">
            <h2>Your {selectedCategory} Preferences</h2>
            {activeRanked.length === 0 ? (
              <p className="empty-state">Add electives from the left to build your ranked list.</p>
            ) : (
              <ol className="ranked-list" style={{ listStyle: 'none', padding: 0, margin: 0 }}>
                {activeRanked.map((elective, idx) => (
                  <li
                    key={elective.id}
                    className="ranked-item"
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      padding: '12px',
                      border: '1px solid var(--hairline)',
                      borderRadius: 'var(--radius-sm)',
                      marginBottom: '10px',
                      background: '#ffffff03',
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: '12px' }}>
                      <span
                        className="rank-number"
                        style={{
                          display: 'inline-flex',
                          alignItems: 'center',
                          justifyContent: 'center',
                          width: '24px',
                          height: '24px',
                          background: 'var(--primary)',
                          color: 'white',
                          borderRadius: '50%',
                          fontSize: '0.85rem',
                          fontWeight: 'bold',
                        }}
                      >
                        {idx + 1}
                      </span>
                      <span className="ranked-title" style={{ fontWeight: 500 }}>
                        {elective.title}
                      </span>
                    </div>
                    <div className="ranked-actions" style={{ display: 'flex', gap: '6px' }}>
                      <button
                        className="btn btn-ghost btn-small"
                        onClick={() => moveUp(elective.id)}
                        disabled={idx === 0}
                        style={{ padding: '4px 8px' }}
                        aria-label="Move up"
                      >
                        ↑
                      </button>
                      <button
                        className="btn btn-ghost btn-small"
                        onClick={() => moveDown(elective.id)}
                        disabled={idx === activeRanked.length - 1}
                        style={{ padding: '4px 8px' }}
                        aria-label="Move down"
                      >
                        ↓
                      </button>
                      <button
                        className="btn btn-ghost btn-small"
                        onClick={() => removeFromRanking(elective.id)}
                        style={{ padding: '4px 8px', color: 'var(--danger)' }}
                        aria-label="Remove"
                      >
                        ✕
                      </button>
                    </div>
                  </li>
                ))}
              </ol>
            )}

            {ranked.length > 0 && windowOpen && (
              <button
                className="btn btn-primary"
                onClick={() => handleSubmit()}
                disabled={submitting}
                style={{ width: '100%', marginTop: '20px' }}
              >
                {submitting ? 'Submitting...' : 'Submit Preferences'}
              </button>
            )}
          </section>
        </div>
      )}
    </div>
  )
}
