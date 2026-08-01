import { useState, useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { electiveApi } from '../api/electives'
import { useAuth } from '../contexts/AuthContext'

const EMPTY_FORM = {
  title: '',
  description: '',
  department: '',
  courseCode: '',
  oeSet: 'OE-1',
  capacity: 60,
  facultyId: '',
  electiveType: 'OE',
  semester: 5,
}

export default function ElectiveFormPage({ role }) {
  const { id } = useParams()
  const navigate = useNavigate()
  const { user } = useAuth()
  const isAdmin = role === 'ADMIN'
  const isEditing = Boolean(id)

  const [form, setForm] = useState(EMPTY_FORM)
  const [loading, setLoading] = useState(isEditing)
  const [saving, setSaving] = useState(false)
  const [message, setMessage] = useState(null)

  // Department Quotas state (Admin view)
  const [quotaRows, setQuotaRows] = useState([])
  const [loadingQuotas, setLoadingQuotas] = useState(false)

  const listPath = isAdmin ? '/admin/electives' : '/faculty/electives'

  useEffect(() => {
    if (isEditing) {
      async function loadElectiveData() {
        try {
          const { data } = await electiveApi.getById(id)
          setForm({
            title: data.title || '',
            description: data.description || '',
            department: data.department || '',
            courseCode: data.courseCode || '',
            oeSet: data.oeSet || 'OE-1',
            capacity: data.capacity || 60,
            facultyId: data.facultyId || '',
            electiveType: data.electiveType || 'OE',
            semester: data.semester || 5,
          })

          if (isAdmin) {
            setLoadingQuotas(true)
            try {
              const quotasRes = await electiveApi.getQuotas(id)
              setQuotaRows(quotasRes.data || [])
            } catch {
              console.error('Could not load quotas for elective')
            } finally {
              setLoadingQuotas(false)
            }
          }
        } catch {
          setMessage({ type: 'error', text: 'Failed to load elective details.' })
        } finally {
          setLoading(false)
        }
      }
      loadElectiveData()
    }
  }, [id, isEditing, isAdmin])

  function update(field, value) {
    setForm((prev) => {
      const next = { ...prev, [field]: value }
      // Auto adjust set default prefix if type changes
      if (field === 'electiveType') {
        if (value === 'PE' && next.oeSet.startsWith('OE')) {
          next.oeSet = 'PE-1'
        } else if (value === 'OE' && next.oeSet.startsWith('PE')) {
          next.oeSet = 'OE-1'
        }
      }
      return next
    })
  }

  async function handleSubmit(e) {
    e.preventDefault()
    setMessage(null)
    setSaving(true)

    const payload = {
      title: form.title,
      description: form.description || null,
      department: form.department,
      courseCode: form.courseCode,
      oeSet: form.oeSet,
      capacity: Number(form.capacity),
      facultyId: isAdmin && form.facultyId !== '' ? Number(form.facultyId) : null,
      electiveType: form.electiveType,
      semester: Number(form.semester),
    }

    try {
      let electiveId = id
      if (isEditing) {
        await electiveApi.update(id, payload)
      } else {
        const createRes = await electiveApi.create(payload)
        electiveId = createRes.data?.id
      }

      // Save Quotas if admin configured them
      if (isAdmin && electiveId && quotaRows.length > 0) {
        const quotaPayload = quotaRows
          .filter((q) => q.department.trim() !== '')
          .map((q) => ({
            department: q.department.trim().toUpperCase(),
            maxSeats: q.maxSeats !== '' && q.maxSeats !== null ? Number(q.maxSeats) : null,
            maxPercentage: q.maxPercentage !== '' && q.maxPercentage !== null ? Number(q.maxPercentage) : null,
          }))
        if (quotaPayload.length > 0) {
          await electiveApi.setQuotas(electiveId, quotaPayload)
        }
      }

      navigate(listPath, {
        state: {
          notification: `Elective "${form.title}" successfully ${isEditing ? 'updated' : 'published'}!`,
        },
      })
    } catch (err) {
      setMessage({ type: 'error', text: err.response?.data?.message || 'Failed to save elective.' })
      setSaving(false)
    }
  }

  // Quota Management Handlers
  function addQuotaRow() {
    setQuotaRows((prev) => [...prev, { department: '', maxSeats: '', maxPercentage: '' }])
  }

  function updateQuotaRow(index, field, value) {
    setQuotaRows((prev) => {
      const copy = [...prev]
      copy[index] = { ...copy[index], [field]: value }
      return copy
    })
  }

  function removeQuotaRow(index) {
    setQuotaRows((prev) => prev.filter((_, i) => i !== index))
  }

  if (loading) {
    return <div className="page-loading">Loading elective details...</div>
  }

  return (
    <div className="page" style={{ maxWidth: '800px', margin: '0 auto' }}>
      {/* Header with Back button */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: '16px',
          marginBottom: '24px',
          borderBottom: '1px solid var(--hairline)',
          paddingBottom: '16px',
        }}
      >
        <button
          className="btn btn-ghost"
          onClick={() => navigate(listPath)}
          style={{ fontSize: '1.2rem', padding: '6px 12px' }}
        >
          ← Back
        </button>
        <div>
          <h1 style={{ margin: 0, fontSize: '1.8rem' }}>
            {isEditing ? 'Modify Elective' : 'Add New Elective'}
          </h1>
          <p className="field-hint" style={{ margin: 0, marginTop: '4px' }}>
            {isEditing
              ? `Update details and quota allocations for ${form.courseCode || 'elective'}`
              : 'Publish an Open Elective (OE) or Professional Elective (PE) for student allocation.'}
          </p>
        </div>
      </div>

      {message && <div className={`alert alert-${message.type}`}>{message.text}</div>}

      <form onSubmit={handleSubmit} className="panel" style={{ background: 'var(--panel-bg)', display: 'flex', flexDirection: 'column', gap: '20px' }}>
        {/* Elective Type Selection (OE vs PE) */}
        <div>
          <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '8px' }}>
            Elective Type
          </label>
          <div style={{ display: 'flex', gap: '12px' }}>
            <button
              type="button"
              className={`type-toggle-btn ${form.electiveType === 'OE' ? 'active-oe' : ''}`}
              onClick={() => update('electiveType', 'OE')}
            >
              <span className="type-dot oe-dot" />
              Open Elective (OE)
            </button>
            <button
              type="button"
              className={`type-toggle-btn ${form.electiveType === 'PE' ? 'active-pe' : ''}`}
              onClick={() => update('electiveType', 'PE')}
            >
              <span className="type-dot pe-dot" />
              Professional Elective (PE)
            </button>
          </div>
        </div>

        {/* Title & Course Code */}
        <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr', gap: '16px' }}>
          <div>
            <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
              Course Title <span style={{ color: '#ef4444' }}>*</span>
            </label>
            <input
              type="text"
              placeholder="e.g. Cloud Computing & Distributed Systems"
              value={form.title}
              onChange={(e) => update('title', e.target.value)}
              required
              style={{ width: '100%', padding: '10px 14px' }}
            />
          </div>

          <div>
            <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
              Course Code <span style={{ color: '#ef4444' }}>*</span>
            </label>
            <input
              type="text"
              placeholder="e.g. CS501"
              value={form.courseCode}
              onChange={(e) => update('courseCode', e.target.value)}
              required
              style={{ width: '100%', padding: '10px 14px' }}
            />
          </div>
        </div>

        {/* Department & Set / Category */}
        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: '16px' }}>
          <div>
            <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
              Offering Dept <span style={{ color: '#ef4444' }}>*</span>
            </label>
            <input
              type="text"
              placeholder="e.g. CSE"
              value={form.department}
              onChange={(e) => update('department', e.target.value)}
              required
              style={{ width: '100%', padding: '10px 14px' }}
            />
          </div>

          <div>
            <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
              Category / Set <span style={{ color: '#ef4444' }}>*</span>
            </label>
            <input
              type="text"
              placeholder={form.electiveType === 'PE' ? 'e.g. PE-1' : 'e.g. OE-1'}
              value={form.oeSet}
              onChange={(e) => update('oeSet', e.target.value)}
              required
              style={{ width: '100%', padding: '10px 14px' }}
            />
          </div>

          <div>
            <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
              Total Capacity <span style={{ color: '#ef4444' }}>*</span>
            </label>
            <input
              type="number"
              min="1"
              max="500"
              placeholder="60"
              value={form.capacity}
              onChange={(e) => update('capacity', e.target.value)}
              required
              style={{ width: '100%', padding: '10px 14px' }}
            />
          </div>
        </div>

        {/* Semester Selection */}
        <div>
          <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
            Semester Offered <span style={{ color: '#ef4444' }}>*</span>
          </label>
          <div className="semester-pill-group">
            {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
              <button
                key={sem}
                type="button"
                className={`sem-pill ${Number(form.semester) === sem ? 'selected' : ''}`}
                onClick={() => update('semester', sem)}
              >
                Sem {sem}
              </button>
            ))}
          </div>
        </div>

        {/* Description */}
        <div>
          <label style={{ fontWeight: 'bold', display: 'block', marginBottom: '6px' }}>
            Course Description
          </label>
          <textarea
            rows="3"
            placeholder="Brief overview of course objectives, syllabus modules, or topics covered..."
            value={form.description}
            onChange={(e) => update('description', e.target.value)}
            style={{
              width: '100%',
              padding: '10px 14px',
              background: 'var(--bg)',
              color: 'var(--paper-white)',
              border: '1px solid var(--hairline)',
              borderRadius: 'var(--radius-sm)',
              resize: 'vertical',
            }}
          />
        </div>

        {/* Department Quotas Section (Admin View) */}
        {isAdmin && (
          <div
            style={{
              marginTop: '10px',
              paddingTop: '20px',
              borderTop: '1px dashed var(--hairline)',
            }}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '12px' }}>
              <div>
                <h3 style={{ margin: 0, fontSize: '1.1rem' }}>Department Quota Restrictions (Optional)</h3>
                <p className="field-hint" style={{ margin: 0, marginTop: '2px' }}>
                  Limit seats allocated to specific student departments.
                </p>
              </div>
              <button type="button" className="btn btn-secondary btn-small" onClick={addQuotaRow}>
                + Add Quota
              </button>
            </div>

            {loadingQuotas ? (
              <div className="field-hint">Loading quota configuration...</div>
            ) : quotaRows.length === 0 ? (
              <p className="field-hint" style={{ fontStyle: 'italic' }}>
                No department quotas configured. All eligible departments can enroll up to total capacity.
              </p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                {quotaRows.map((row, idx) => (
                  <div
                    key={idx}
                    style={{
                      display: 'grid',
                      gridTemplateColumns: '2fr 1.5fr 1.5fr auto',
                      gap: '10px',
                      alignItems: 'center',
                    }}
                  >
                    <input
                      placeholder="Dept (e.g. ECE)"
                      value={row.department || ''}
                      onChange={(e) => updateQuotaRow(idx, 'department', e.target.value)}
                      style={{ padding: '8px 12px' }}
                    />
                    <input
                      type="number"
                      placeholder="Max seats"
                      value={row.maxSeats ?? ''}
                      onChange={(e) => updateQuotaRow(idx, 'maxSeats', e.target.value)}
                      style={{ padding: '8px 12px' }}
                    />
                    <input
                      type="number"
                      placeholder="Max %"
                      value={row.maxPercentage ?? ''}
                      onChange={(e) => updateQuotaRow(idx, 'maxPercentage', e.target.value)}
                      style={{ padding: '8px 12px' }}
                    />
                    <button
                      type="button"
                      className="btn btn-small btn-danger-outline"
                      onClick={() => removeQuotaRow(idx)}
                    >
                      ✕
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        {/* Submit Actions */}
        <div
          style={{
            display: 'flex',
            justifyContent: 'flex-end',
            gap: '12px',
            marginTop: '16px',
            paddingTop: '16px',
            borderTop: '1px solid var(--hairline)',
          }}
        >
          <button type="button" className="btn btn-ghost" onClick={() => navigate(listPath)}>
            Cancel
          </button>
          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving ? 'Saving...' : isEditing ? 'Save Changes' : 'Publish Elective'}
          </button>
        </div>
      </form>
    </div>
  )
}
