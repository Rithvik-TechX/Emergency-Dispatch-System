import { useState } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

const DEMO_USERS = [
  { username: 'dispatcher', password: 'dispatch123', role: 'Dispatcher', desc: 'Manage incidents & dispatch', icon: '📡' },
  { username: 'driver1', password: 'driver123', role: 'Driver', desc: 'Accept & respond to calls', icon: '🚑' },
  { username: 'hospital1', password: 'hospital123', role: 'Hospital Staff', desc: 'Receive patients', icon: '🏥' },
  { username: 'admin', password: 'admin123', role: 'Admin', desc: 'Full system access', icon: '⚙️' },
];

export default function LoginPage() {
  const { login, isAuthenticated } = useAuth();
  const location = useLocation();
  const [username, setUsername] = useState('dispatcher');
  const [password, setPassword] = useState('dispatch123');
  const [error, setError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const from = (location.state as { from?: { pathname: string } })?.from?.pathname || '/';

  if (isAuthenticated) {
    return <Navigate to={from} replace />;
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError('');
    try {
      await login(username, password);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed');
    } finally {
      setSubmitting(false);
    }
  };

  const quickLogin = async (u: string, p: string) => {
    setUsername(u);
    setPassword(p);
    setSubmitting(true);
    setError('');
    try {
      await login(u, p);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Login failed');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-page">
      <div className="login-card card">
        <div className="login-brand">
          <div className="login-brand-icon">
            <svg width="40" height="40" viewBox="0 0 32 32" fill="none">
              <circle cx="16" cy="16" r="15" fill="var(--primary)" stroke="var(--primary-hover)" strokeWidth="2"/>
              <path d="M16 7v18M10 16h12" stroke="#fff" strokeWidth="3" strokeLinecap="round"/>
            </svg>
          </div>
          <h2>Emergency Dispatch</h2>
          <p className="subtitle">Sign in to access the coordination system</p>
        </div>

        {error && <div className="error-banner">{error}</div>}

        <form onSubmit={handleSubmit} className="form">
          <label>
            Username
            <input value={username} onChange={(e) => setUsername(e.target.value)} required autoFocus />
          </label>
          <label>
            Password
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
          </label>
          <button type="submit" className={`btn primary w-full ${submitting ? 'loading' : ''}`} disabled={submitting}>
            {submitting ? 'Signing in...' : 'Sign In'}
          </button>
        </form>

        <div className="demo-users">
          <p>Quick access — Demo accounts</p>
          <div className="demo-grid">
            {DEMO_USERS.map((u) => (
              <button
                key={u.username}
                type="button"
                className="demo-card"
                onClick={() => quickLogin(u.username, u.password)}
                disabled={submitting}
              >
                <span className="demo-icon">{u.icon}</span>
                <span className="demo-role">{u.role}</span>
                <span className="demo-desc">{u.desc}</span>
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
