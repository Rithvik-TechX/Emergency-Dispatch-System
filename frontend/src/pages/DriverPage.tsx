import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import { useWebSocket } from '../hooks/useWebSocket';
import { getDriverStatusLabel, getNextDriverStatus } from '../utils/incidentUtils';
import type { Assignment, Incident, IncidentStatus } from '../types';

export default function DriverPage() {
  const [assignment, setAssignment] = useState<Assignment | null>(null);
  const [incident, setIncident] = useState<Incident | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [rejectNotes, setRejectNotes] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const current = await api.driver.current();
      setAssignment(current);
      const inc = await api.driver.getIncident(current.id);
      setIncident(inc);
      setError('');
    } catch {
      setAssignment(null);
      setIncident(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const ambulanceId = assignment?.ambulance.id;

  const { connected } = useWebSocket([
    {
      topic: '/topic/incidents',
      callback: () => load(),
    },
    ...(ambulanceId
      ? [{
          topic: `/topic/driver/${ambulanceId}`,
          callback: () => load(),
        }]
      : []),
  ]);

  const handleAccept = async () => {
    if (!assignment) return;
    try {
      await api.driver.accept(assignment.id);
      await load();
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Accept failed');
    }
  };

  const handleReject = async () => {
    if (!assignment) return;
    try {
      await api.driver.reject(assignment.id, rejectNotes || undefined);
      setAssignment(null);
      setIncident(null);
      setRejectNotes('');
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Reject failed');
    }
  };

  const handleProgress = async (status: IncidentStatus) => {
    if (!assignment) return;
    try {
      const updated = await api.driver.progress(assignment.id, status);
      setIncident(updated);
      await load();
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Status update failed');
    }
  };

  const nextStatus = incident ? getNextDriverStatus(incident.status) : null;

  if (loading) return <p className="loading">Loading assignment...</p>;

  return (
    <div className="page">
      <div className="page-header">
        <div className="page-header-row">
          <div>
            <h2 style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M10 10H6"/><path d="M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11h2"/><path d="M19 18h2a2 2 0 0 0 2-2v-3.28a2 2 0 0 0-.68-1.5l-3.6-2.72A2 2 0 0 0 15.52 8H14"/><circle cx="8" cy="18" r="2"/><circle cx="16" cy="18" r="2"/></svg>
              Driver Dashboard
            </h2>
            <p>Accept assignments and progress through scene and hospital statuses.</p>
          </div>
          <span className={`live-badge ${connected ? 'live' : ''}`}>
            {connected ? '● Live' : '○ Offline'}
          </span>
        </div>
      </div>

      {assignment && incident && (
        <div className="progress-steps">
          {['REPORTED', 'ASSIGNED', 'DRIVER_ACCEPTED', 'EN_ROUTE_TO_SCENE', 'ARRIVED_AT_SCENE', 'PATIENT_PICKED_UP', 'EN_ROUTE_TO_HOSPITAL', 'ARRIVED_AT_HOSPITAL', 'PATIENT_HANDED_OVER', 'COMPLETED'].map((step, idx, arr) => {
            const currentIdx = arr.indexOf(incident.status);
            const isCompleted = idx < currentIdx;
            const isActive = idx === currentIdx;
            const isFuture = idx > currentIdx;
            
            let stepClass = 'progress-step';
            if (isActive) stepClass += ' active';
            if (isCompleted) stepClass += ' completed';
            if (isFuture) stepClass += ' future';
            
            return (
              <div key={step} className={stepClass}>
                <div className="step-indicator"></div>
                <span className="step-label">{step.replace(/_/g, ' ')}</span>
              </div>
            );
          })}
        </div>
      )}

      {error && <div className="error-banner">{error}</div>}

      {!assignment ? (
        <section className="card empty-state" style={{ textAlign: 'center', padding: '3rem' }}>
          <svg xmlns="http://www.w3.org/2000/svg" width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1" strokeLinecap="round" strokeLinejoin="round" style={{ opacity: 0.5, marginBottom: '1rem' }}><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>
          <h3>No Active Assignment</h3>
          <p className="empty" style={{ marginTop: '0.5rem' }}>Waiting for dispatch. You will be notified when an ambulance is assigned to you.</p>
        </section>
      ) : (
        <div className="grid-2">
          <section className="card">
            <h3>Current Assignment</h3>
            <dl className="detail-list">
              <dt>Assignment ID</dt>
              <dd>{assignment.id}</dd>
              <dt>Status</dt>
              <dd>
                <span className={`badge status-${assignment.status.toLowerCase()}`}>
                  {assignment.status}
                </span>
              </dd>
              <dt>Vehicle</dt>
              <dd>{assignment.ambulance.vehicleNumber}</dd>
              <dt>Location</dt>
              <dd>
                {assignment.ambulance.latitude.toFixed(4)}, {assignment.ambulance.longitude.toFixed(4)}
              </dd>
              <dt>Assigned By</dt>
              <dd>{assignment.assignedBy || '—'}</dd>
              <dt>Assigned At</dt>
              <dd>{new Date(assignment.assignedAt).toLocaleString()}</dd>
            </dl>

            {assignment.status === 'PENDING' && (
              <div className="driver-actions">
                <button className="btn primary" onClick={handleAccept}>
                  Accept Assignment
                </button>
                <div className="reject-form">
                  <input
                    placeholder="Rejection reason (optional)"
                    value={rejectNotes}
                    onChange={(e) => setRejectNotes(e.target.value)}
                  />
                  <button className="btn danger" onClick={handleReject}>
                    Reject
                  </button>
                </div>
              </div>
            )}
          </section>

          {incident && (
            <section className="card">
              <h3>Incident #{incident.id}</h3>
              <dl className="detail-list">
                <dt>Status</dt>
                <dd>
                  <span className={`badge status-${incident.status.toLowerCase()}`}>
                    {incident.status}
                  </span>
                </dd>
                <dt>Description</dt>
                <dd>{incident.description}</dd>
                <dt>Location</dt>
                <dd>
                  {incident.latitude}, {incident.longitude}
                </dd>
                <dt>Caller</dt>
                <dd>
                  {incident.callerName || '—'}
                  {incident.callerPhone ? ` (${incident.callerPhone})` : ''}
                </dd>
                {incident.hospital && (
                  <>
                    <dt>Hospital</dt>
                    <dd>{incident.hospital.name}</dd>
                  </>
                )}
              </dl>

              {assignment.status === 'ACCEPTED' && nextStatus && (
                <div className="driver-actions">
                  <h4>Next Step</h4>
                  <button
                    className="btn primary"
                    onClick={() => handleProgress(nextStatus)}
                  >
                    {getDriverStatusLabel(nextStatus)}
                  </button>
                  {!incident.hospital && nextStatus === 'EN_ROUTE_TO_HOSPITAL' && (
                    <p className="hint">Waiting for dispatcher to assign a hospital.</p>
                  )}
                </div>
              )}

              {assignment.status === 'ACCEPTED' && !nextStatus && (
                <p className="hint">Awaiting hospital handover to complete this incident.</p>
              )}
            </section>
          )}
        </div>
      )}
    </div>
  );
}
