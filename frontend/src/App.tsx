import { NavLink, Route, Routes, Navigate } from 'react-router-dom';
import ProtectedRoute from './components/ProtectedRoute';
import { useAuth } from './context/AuthContext';
import AmbulancesPage from './pages/AmbulancesPage';
import HospitalsPage from './pages/HospitalsPage';
import IncidentsPage from './pages/IncidentsPage';
import DriverPage from './pages/DriverPage';
import HospitalStaffPage from './pages/HospitalStaffPage';
import LoginPage from './pages/LoginPage';
import type { RoleType } from './types';

function HomeRedirect() {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" />;
  switch (user.role) {
    case 'DRIVER':
      return <Navigate to="/driver" />;
    case 'HOSPITAL_STAFF':
      return <Navigate to="/hospital" />;
    default:
      return <Navigate to="/incidents" />;
  }
}

function NavItem({ to, roles, icon, children }: { to: string; roles: RoleType[]; icon: React.ReactNode; children: React.ReactNode }) {
  const { user } = useAuth();
  if (!user || !roles.includes(user.role)) return null;
  return (
    <NavLink to={to} className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}>
      {icon}
      <span>{children}</span>
    </NavLink>
  );
}

const ROLE_LABELS: Record<RoleType, string> = {
  ADMIN: 'Admin',
  DISPATCHER: 'Dispatcher',
  DRIVER: 'Driver',
  HOSPITAL_STAFF: 'Hospital Staff',
};

function AppLayout() {
  const { user, logout } = useAuth();

  return (
    <div className="app">
      <header className="header">
        <div className="header-accent" />
        <div className="header-inner">
          <div className="header-top">
            <div className="brand">
              <div className="brand-icon">
                <svg width="24" height="24" viewBox="0 0 32 32" fill="none">
                  <circle cx="16" cy="16" r="15" fill="var(--primary)" stroke="var(--primary-hover)" strokeWidth="2"/>
                  <path d="M16 7v18M10 16h12" stroke="#fff" strokeWidth="3" strokeLinecap="round"/>
                </svg>
              </div>
              <div>
                <h1>Emergency Dispatch</h1>
                <p className="subtitle">Real-time Coordination System</p>
              </div>
            </div>
            {user && (
              <div className="user-bar">
                <div className="user-info">
                  <span className="user-name">{user.fullName}</span>
                  <span className="role-badge">{ROLE_LABELS[user.role]}</span>
                </div>
                <button className="btn small secondary" onClick={logout}>
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                    <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
                    <polyline points="16 17 21 12 16 7" />
                    <line x1="21" y1="12" x2="9" y2="12" />
                  </svg>
                  Logout
                </button>
              </div>
            )}
          </div>
          <nav className="nav">
            <NavItem to="/incidents" roles={['ADMIN', 'DISPATCHER']} icon={
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <rect x="3" y="3" width="7" height="7" /><rect x="14" y="3" width="7" height="7" /><rect x="3" y="14" width="7" height="7" /><rect x="14" y="14" width="7" height="7" />
              </svg>
            }>
              Dashboard
            </NavItem>
            <NavItem to="/ambulances" roles={['ADMIN', 'DISPATCHER']} icon={
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M7 17m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0" /><path d="M17 17m-2 0a2 2 0 1 0 4 0a2 2 0 1 0 -4 0" /><path d="M5 17H3v-6l2-5h9l4 5h1a2 2 0 0 1 2 2v4h-2" /><path d="M9 17h6" /><path d="M6 6h4v4H6z" />
              </svg>
            }>
              Ambulances
            </NavItem>
            <NavItem to="/hospitals" roles={['ADMIN', 'DISPATCHER']} icon={
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M3 21h18" /><path d="M5 21V7l8-4v18" /><path d="M19 21V11l-6-4" /><path d="M9 9v.01" /><path d="M9 12v.01" /><path d="M9 15v.01" /><path d="M9 18v.01" />
              </svg>
            }>
              Hospitals
            </NavItem>
            <NavItem to="/driver" roles={['DRIVER']} icon={
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <circle cx="12" cy="12" r="10" /><path d="M12 8v4l3 3" />
              </svg>
            }>
              My Assignment
            </NavItem>
            <NavItem to="/hospital" roles={['HOSPITAL_STAFF']} icon={
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M22 12h-4l-3 9L9 3l-3 9H2" />
              </svg>
            }>
              Patients
            </NavItem>
          </nav>
        </div>
      </header>

      <main className="main">
        <Routes>
          <Route path="/" element={<HomeRedirect />} />
          <Route
            path="/incidents"
            element={
              <ProtectedRoute roles={['ADMIN', 'DISPATCHER']}>
                <IncidentsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/ambulances"
            element={
              <ProtectedRoute roles={['ADMIN', 'DISPATCHER']}>
                <AmbulancesPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/hospitals"
            element={
              <ProtectedRoute roles={['ADMIN', 'DISPATCHER']}>
                <HospitalsPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/driver"
            element={
              <ProtectedRoute roles={['DRIVER']}>
                <DriverPage />
              </ProtectedRoute>
            }
          />
          <Route
            path="/hospital"
            element={
              <ProtectedRoute roles={['HOSPITAL_STAFF']}>
                <HospitalStaffPage />
              </ProtectedRoute>
            }
          />
        </Routes>
      </main>
    </div>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route
        path="/*"
        element={
          <ProtectedRoute>
            <AppLayout />
          </ProtectedRoute>
        }
      />
    </Routes>
  );
}
