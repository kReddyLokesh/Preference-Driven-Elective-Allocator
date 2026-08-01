import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../contexts/AuthContext'

const ROLE_HOME = {
  STUDENT: '/student',
  FACULTY: '/faculty',
  ADMIN: '/admin',
  HOD: '/hod',
}

export default function RegisterPage() {
  const { register, loading, error } = useAuth()
  const navigate = useNavigate()

  const [form, setForm] = useState({
    name: '',
    email: '',
    password: '',
    role: 'STUDENT',
    department: '',
    semester: 5,
  })

  function update(field, value) {
    setForm((prev) => ({ ...prev, [field]: value }))
  }

  async function handleSubmit(e) {
    e.preventDefault()
    try {
      const payload = {
        ...form,
        semester: form.role === 'STUDENT' ? Number(form.semester) : null,
      }
      const data = await register(payload)
      navigate(ROLE_HOME[data.role] || '/')
    } catch {
      // error state is already surfaced via useAuth()'s `error`
    }
  }

  return (
    <div className="auth-page">
      <form className="auth-form" onSubmit={handleSubmit}>
        <h1>Register</h1>
        <p className="auth-subtitle">Elective Allocation Optimizer</p>

        {error && <div className="alert alert-error">{error}</div>}

        <label>
          Full name
          <input value={form.name} onChange={(e) => update('name', e.target.value)} required />
        </label>

        <label>
          Email
          <input
            type="email"
            value={form.email}
            onChange={(e) => update('email', e.target.value)}
            required
          />
        </label>

        <label>
          Password
          <input
            type="password"
            value={form.password}
            onChange={(e) => update('password', e.target.value)}
            required
            minLength={8}
          />
          <span className="field-hint">At least 8 characters</span>
        </label>

        <label>
          Role
          <select value={form.role} onChange={(e) => update('role', e.target.value)}>
            <option value="STUDENT">Student</option>
            <option value="FACULTY">Faculty</option>
            <option value="ADMIN">Admin</option>
            <option value="HOD">HOD</option>
          </select>
        </label>

        <label>
          Department
          <input
            value={form.department}
            onChange={(e) => update('department', e.target.value)}
            placeholder="e.g. CSE, ECE, MECH"
          />
        </label>

        {form.role === 'STUDENT' && (
          <label>
            Semester
            <select
              value={form.semester}
              onChange={(e) => update('semester', Number(e.target.value))}
            >
              {[1, 2, 3, 4, 5, 6, 7, 8].map((sem) => (
                <option key={sem} value={sem}>
                  Semester {sem}
                </option>
              ))}
            </select>
          </label>
        )}

        <button type="submit" className="btn btn-primary" disabled={loading}>
          {loading ? 'Registering...' : 'Register'}
        </button>

        <p className="auth-switch">
          Already have an account? <Link to="/login">Log in</Link>
        </p>
      </form>
    </div>
  )
}
