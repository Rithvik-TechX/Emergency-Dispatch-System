import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import { useWebSocket } from '../hooks/useWebSocket';
import type { Hospital, Incident } from '../types';

export default function HospitalStaffPage() {
  const [hospital, setHospital] = useState<Hospital | null>(null);
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [actionLoading, setActionLoading] = useState(false);

  const load = useCallback(async () => {
    try {
      const [h, i] = await Promise.all([
        api.hospitalStaff.myHospital(),
        api.hospitalStaff.myIncidents(),
      ]);
      setHospital(h);
      setIncidents(i);
      setError('');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load data');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const { connected } = useWebSocket([
    {
      topic: '/topic/incidents',
      callback: () => load(),
    },
    ...(hospital
      ? [{
          topic: `/topic/hospital/${hospital.id}`,
          callback: () => load(),
        }]
      : []),
  ]);

  const handleAccept = async (incidentId: number) => {
    setActionLoading(true);
    try {
      await api.hospitalStaff.acceptIncoming(incidentId);
      await load();
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Accept failed');
    } finally {
      setActionLoading(false);
    }
  };

  const handleHandover = async (incidentId: number) => {
    setActionLoading(true);
    try {
      await api.hospitalStaff.confirmHandover(incidentId);
      await load();
      setSelectedId(null);
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Handover failed');
    } finally {
      setActionLoading(false);
    }
  };

  const selected = incidents.find((i) => i.id === selectedId) || null;

  if (loading) return <p className="loading">Loading...</p>;

  return (
    <div className="page">
      <div className="page-header">
        <div className="page-header-row">
          <div>
            <h2 style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M12 2v20"/><path d="M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"/><path d="M18 2h-4"/><path d="M18 22h-4"/></svg>
              Hospital Dashboard
            </h2>
            <p>Coordinate incoming patients and confirm handovers.</p>
          </div>
          <span className={`live-badge ${connected ? 'live' : ''}`}>
            {connected ? '● Live' : '○ Offline'}
          </span>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}

      {hospital && (
        <section className="card">
          <h3>{hospital.name}</h3>
          <dl className="detail-list">
            <dt>Address</dt>
            <dd>{hospital.address}</dd>
            <dt>Phone</dt>
            <dd>{hospital.phone || '—'}</dd>
            <dt>Location</dt>
            <dd>
              {hospital.latitude}, {hospital.longitude}
            </dd>
          </dl>
        </section>
      )}

      <section className="card mt-section">
        <h3>Incoming Patients ({incidents.length})</h3>
        {incidents.length === 0 ? (
          <p className="empty">No incidents linked to your hospital yet.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Status</th>
                  <th>Description</th>
                  <th>Ambulance</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {incidents.map((inc) => (
                  <tr
                    key={inc.id}
                    onClick={() => setSelectedId(inc.id === selectedId ? null : inc.id)}
                    className={`selectable-row ${selectedId === inc.id ? 'selected-row' : ''}`}
                  >
                    <td>#{inc.id}</td>
                    <td>
                      <span className={`badge status-${inc.status.toLowerCase()}`}>
                        {inc.status}
                      </span>
                    </td>
                    <td>{inc.description}</td>
                    <td>{inc.currentAssignment?.ambulance.vehicleNumber || '—'}</td>
                    <td className="actions">
                      {(inc.status === 'EN_ROUTE_TO_HOSPITAL' ||
                        inc.status === 'ARRIVED_AT_HOSPITAL') && (
                        <button
                          className="btn small secondary"
                          onClick={(e) => { e.stopPropagation(); handleAccept(inc.id); }}
                          disabled={actionLoading}
                        >
                          Accept
                        </button>
                      )}
                      {inc.status === 'ARRIVED_AT_HOSPITAL' && (
                        <button
                          className="btn small primary"
                          onClick={(e) => { e.stopPropagation(); handleHandover(inc.id); }}
                          disabled={actionLoading}
                        >
                          Confirm Handover
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {selected && (
        <section className="card mt-section">
          <h3>Incident #{selected.id} Details</h3>
          <dl className="detail-list">
            <dt>Status</dt>
            <dd>
              <span className={`badge status-${selected.status.toLowerCase()}`}>
                {selected.status}
              </span>
            </dd>
            <dt>Description</dt>
            <dd>{selected.description}</dd>
            <dt>Caller</dt>
            <dd>
              {selected.callerName || '—'}
              {selected.callerPhone ? ` (${selected.callerPhone})` : ''}
            </dd>
            <dt>Location</dt>
            <dd>
              {selected.latitude}, {selected.longitude}
            </dd>
            <dt>Required Capability</dt>
            <dd>{selected.requiredCapability.name}</dd>
            {selected.currentAssignment && (
              <>
                <dt>Ambulance</dt>
                <dd>
                  {selected.currentAssignment.ambulance.vehicleNumber} (
                  {selected.currentAssignment.status})
                </dd>
              </>
            )}
            <dt>Reported At</dt>
            <dd>{new Date(selected.createdAt).toLocaleString()}</dd>
          </dl>

          {selected.statusHistory && selected.statusHistory.length > 0 && (
            <div className="assignment-section">
              <h4>Status History</h4>
              <ol className="timeline">
                {selected.statusHistory.map((h) => (
                  <li key={h.id}>
                    <div className="timeline-status">
                      {h.fromStatus ? `${h.fromStatus} → ` : ''}
                      <strong>{h.toStatus}</strong>
                    </div>
                    <div className="timeline-meta">
                      {new Date(h.changedAt).toLocaleString()}
                      {h.changedBy ? ` · ${h.changedBy}` : ''}
                    </div>
                    {h.notes && <p className="timeline-notes">{h.notes}</p>}
                  </li>
                ))}
              </ol>
            </div>
          )}
        </section>
      )}
    </div>
  );
}

