import { Shield01 } from '@untitledui/icons'
import { useState, type FormEvent } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'

import { ApiError } from '../../api/apiError'
import { useAuth } from '../hooks/useAuth'
import './LoginPage.css'

type LocationState = { from?: string }

/** EN: Sign-in screen matching the public landing brand. ES: Login con la identidad visual de la landing. */
export function LoginPage() {
  const { login, isAuthenticated, isLoading } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [tenantCode, setTenantCode] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const [isSubmitting, setIsSubmitting] = useState(false)

  // EN: Keep public marketing separate from the authenticated application.
  // ES: La landing permanece pública; los usuarios autenticados entran al dashboard.
  if (isLoading) {
    return <div className="gca-loading" role="status">Loading your workspace…</div>
  }
  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (isSubmitting) return
    setError(null)
    setIsSubmitting(true)
    try {
      await login({
        tenantCode: tenantCode.trim().toUpperCase(),
        email: email.trim().toLowerCase(),
        password,
      })
      const state = location.state as LocationState | null
      const from = state?.from
      // EN: Only restore internal, non-login routes to avoid open redirects.
      // ES: Solo restaurar rutas internas válidas para evitar redirecciones externas.
      const destination = from?.startsWith('/') && !from.startsWith('//') && from !== '/login' && from !== '/'
        ? from
        : '/dashboard'
      navigate(destination, { replace: true })
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.message : 'Unable to sign in. Please try again.')
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <div className="gca-page">
      <main className="gca-form-side">
        <header className="gca-topbar">
          <Link to="/" className="gca-brand" aria-label="GuardCommand home">
            <span className="gca-brand-mark">G<span>✦</span></span>
            <span className="gca-brand-name">Guard<span>Command</span><small>SECURITY OPERATIONS PLATFORM</small></span>
          </Link>
          <Link to="/" className="gca-back">← Back to website</Link>
        </header>

        <div className="gca-form-wrap">
          <div className="gca-eyebrow"><span /> SECURE WORKSPACE ACCESS</div>
          <h1>Welcome <em>back.</em></h1>
          <p className="gca-lead">Sign in to your GuardCommand workspace and take control of your operations.</p>

          {error && <div className="gca-error" role="alert"><strong>Sign in failed</strong><p>{error}</p></div>}

          <form onSubmit={handleSubmit} className="gca-form">
            <div className="gca-field">
              <label htmlFor="tenantCode">Organization code</label>
              <input id="tenantCode" name="tenantCode" value={tenantCode}
                onChange={event => setTenantCode(event.target.value.toUpperCase().replace(/[^A-Z0-9]/g, ''))}
                placeholder="ACME" autoComplete="organization" minLength={4} maxLength={12} required autoFocus />
              <p>Enter the code provided by your organization.</p>
            </div>
            <div className="gca-field">
              <label htmlFor="email">Email</label>
              <input id="email" name="email" type="email" value={email}
                onChange={event => setEmail(event.target.value)} placeholder="you@company.com"
                autoComplete="email" required />
            </div>
            <div className="gca-field">
              <label htmlFor="password">Password</label>
              <div className="gca-password-wrap">
                <input id="password" name="password" type={showPassword ? 'text' : 'password'} value={password}
                  onChange={event => setPassword(event.target.value)} placeholder="Enter your password"
                  autoComplete="current-password" required />
                <button type="button" onClick={() => setShowPassword(!showPassword)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'} aria-pressed={showPassword}>
                  {showPassword ? 'Hide' : 'Show'}
                </button>
              </div>
            </div>
            <button className="gca-submit" type="submit" disabled={isSubmitting}>
              {isSubmitting ? 'Signing in…' : 'Sign in to workspace'} <span aria-hidden="true">→</span>
            </button>
          </form>
          <div className="gca-footnote"><span>◈</span> Your organization's secure operations workspace</div>
        </div>
        <footer className="gca-form-footer"><span>© {new Date().getFullYear()} GuardCommand</span><span>Security operations, under command.</span></footer>
      </main>

      <aside className="gca-showcase" aria-label="GuardCommand platform overview">
        <div className="gca-grid" aria-hidden="true" />
        <div className="gca-showcase-top"><span className="gca-live-dot" /> BUILT FOR MODERN SECURITY TEAMS</div>
        <div className="gca-showcase-content">
          <span className="gca-kicker">ONE CONNECTED PLATFORM</span>
          <h2>Every shift.<br />Every site.<br /><em>Under command.</em></h2>
          <p>Coordinate people, schedules and field operations with the clarity your business deserves.</p>
          <div className="gca-preview">
            <div className="gca-preview-header"><span className="gca-preview-symbol">G</span><div><strong>Operations overview</strong><small>Illustrative workspace preview</small></div><span className="gca-preview-pill"><i /> Overview</span></div>
            <div className="gca-preview-metrics">
              <div><small>WORKFORCE</small><strong>Connected</strong><span>Teams & schedules</span></div>
              <div><small>OPERATIONS</small><strong>Visible</strong><span>Sites & activities</span></div>
            </div>
            <div className="gca-preview-rows"><div><span>01</span> Schedule & coverage <b>→</b></div><div><span>02</span> Field operations <b>→</b></div><div><span>03</span> Reporting & insights <b>→</b></div></div>
          </div>
        </div>
        <div className="gca-showcase-footer">WORKFORCE <i /> OPERATIONS <i /> COMPLIANCE <i /> BUSINESS</div>
      </aside>
    </div>
  )
}
