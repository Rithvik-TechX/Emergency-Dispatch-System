import { useCallback, useEffect, useState } from 'react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';
import { useWebSocket } from '../hooks/useWebSocket';
import { isActiveIncident } from '../utils/incidentUtils';
import type { Ambulance, Capability, DispatchRecommendation, Hospital, Incident, IncidentStatus } from '../types';

const STATUS_OPTIONS: IncidentStatus[] = [
  'ASSIGNED',
  'DRIVER_ACCEPTED',
  'EN_ROUTE_TO_SCENE',
  'ARRIVED_AT_SCENE',
  'PATIENT_PICKED_UP',
  'EN_ROUTE_TO_HOSPITAL',
  'ARRIVED_AT_HOSPITAL',
  'PATIENT_HANDED_OVER',
  'COMPLETED',
  'CANCELLED',
  'REJECTED',
  'REASSIGNED',
];

const emptyForm = {
  description: '',
  callerName: '',
  callerPhone: '',
  latitude: 28.6139,
  longitude: 77.209,
  requiredCapabilityId: 0,
};

export default function IncidentsPage() {
  const { user } = useAuth();
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [capabilities, setCapabilities] = useState<Capability[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [selectedIncident, setSelectedIncident] = useState<Incident | null>(null);
  const [recommendation, setRecommendation] = useState<DispatchRecommendation | null>(null);
  const [ambulances, setAmbulances] = useState<Ambulance[]>([]);
  const [overrideAmbulanceId, setOverrideAmbulanceId] = useState<number>(0);
  const [assignNotes, setAssignNotes] = useState('');
  const [form, setForm] = useState(emptyForm);
  const [statusUpdate, setStatusUpdate] = useState<IncidentStatus>('ASSIGNED');
  const [statusNotes, setStatusNotes] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);
  const [hospitals, setHospitals] = useState<Hospital[]>([]);
  const [selectedHospitalId, setSelectedHospitalId] = useState<number>(0);
  const [showActiveOnly, setShowActiveOnly] = useState(true);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const [incidentData, capabilityData, ambulanceData, hospitalData] = await Promise.all([
        api.incidents.list(),
        api.capabilities.list(),
        api.ambulances.list(),
        api.hospitals.list(),
      ]);
      setIncidents(incidentData);
      setCapabilities(capabilityData);
      setAmbulances(ambulanceData);
      setHospitals(hospitalData);
      if (capabilityData.length > 0) {
        setForm((f) => f.requiredCapabilityId === 0
          ? { ...f, requiredCapabilityId: capabilityData[0].id }
          : f);
      }
      setError('');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load incidents');
    } finally {
      setLoading(false);
    }
  }, []);

  const refreshSelected = useCallback(async (id: number) => {
    try {
      const incident = await api.incidents.get(id);
      setSelectedIncident(incident);
    } catch {
      // ignore refresh errors during live updates
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const { connected } = useWebSocket([
    {
      topic: '/topic/incidents',
      callback: (body) => {
        const updated = body as Incident;
        setIncidents((prev) => prev.map((i) => (i.id === updated.id ? { ...i, ...updated } : i)));
        if (selectedId === updated.id) {
          refreshSelected(updated.id);
        } else {
          load();
        }
      },
    },
    {
      topic: '/topic/ambulances',
      callback: (body) => {
        const updated = body as Ambulance;
        setAmbulances((prev) => prev.map((a) => (a.id === updated.id ? updated : a)));
      },
    },
  ]);

  const selectIncident = async (id: number) => {
    setSelectedId(id);
    setRecommendation(null);
    try {
      const incident = await api.incidents.get(id);
      setSelectedIncident(incident);
      setError('');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load incident');
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await api.incidents.create(form);
      setForm((f) => ({ ...emptyForm, requiredCapabilityId: f.requiredCapabilityId }));
      await load();
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create failed');
    }
  };

  const handleStatusUpdate = async () => {
    if (!selectedId) return;
    try {
      const updated = await api.incidents.updateStatus(selectedId, {
        status: statusUpdate,
        notes: statusNotes || undefined,
        changedBy: user?.fullName || user?.username || 'dispatcher',
      });
      setSelectedIncident(updated);
      await load();
      setStatusNotes('');
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Status update failed');
    }
  };

  const handleAssign = async (useRecommendation: boolean) => {
    if (!selectedId) return;
    try {
      await api.incidents.assign(selectedId, {
        ambulanceId: useRecommendation ? undefined : overrideAmbulanceId || undefined,
        notes: assignNotes || undefined,
      });
      const updated = await api.incidents.get(selectedId);
      setSelectedIncident(updated);
      await load();
      setAssignNotes('');
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Assignment failed');
    }
  };

  const handleNotifyHospital = async () => {
    if (!selectedId) return;
    try {
      await api.incidents.notifyHospital(selectedId);
      const updated = await api.incidents.get(selectedId);
      setSelectedIncident(updated);
      await load();
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Hospital notification failed');
    }
  };

  const handleSelectHospital = async () => {
    if (!selectedId || !selectedHospitalId) return;
    try {
      await api.incidents.selectHospital(selectedId, selectedHospitalId);
      const updated = await api.incidents.get(selectedId);
      setSelectedIncident(updated);
      await load();
      setError('');
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Hospital selection failed');
    }
  };

  const handleRecommendation = async () => {
    if (!selectedId) return;
    try {
      const rec = await api.incidents.recommendation(selectedId);
      setRecommendation(rec);
      setError('');
    } catch (err) {
      setRecommendation(null);
      setError(err instanceof Error ? err.message : 'Recommendation failed');
    }
  };

  const displayedIncidents = showActiveOnly
    ? incidents.filter((i) => isActiveIncident(i.status))
    : incidents;

  if (loading) return <p className="loading">Loading dispatcher dashboard...</p>;

  return (
    <div className="page">
      <div className="page-header">
        <div className="page-header-row">
          <div>
            <h2 style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
              <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z"/><path d="M19 10v2a7 7 0 0 1-14 0v-2"/><line x1="12" x2="12" y1="19" y2="22"/></svg>
              Dispatcher Dashboard
            </h2>
            <p>Report incidents, assign ambulances, select hospitals, and track the full lifecycle.</p>
          </div>
          <span className={`live-badge ${connected ? 'live' : ''}`}>
            {connected ? '● Live' : '○ Offline'}
          </span>
        </div>
      </div>

      {error && <div className="error-banner">{error}</div>}

      <section className="card fleet-panel">
        <h3>Ambulance Fleet ({ambulances.length})</h3>
        <div className="fleet-grid">
          {ambulances.map((a) => (
            <div key={a.id} className="fleet-card">
              <strong>{a.vehicleNumber}</strong>
              <span className={`badge status-${a.status.toLowerCase()}`}>{a.status}</span>
              <small>
                {a.latitude.toFixed(4)}, {a.longitude.toFixed(4)}
              </small>
              <small>{a.capabilities.map((c) => c.code).join(', ')}</small>
            </div>
          ))}
        </div>
      </section>

      <div className="grid-2">
        <section className="card">
          <h3>Report New Incident</h3>
          <form onSubmit={handleCreate} className="form">
            <label>
              Description
              <textarea
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                required
                rows={3}
              />
            </label>
            <label>
              Caller Name
              <input
                value={form.callerName}
                onChange={(e) => setForm({ ...form, callerName: e.target.value })}
              />
            </label>
            <label>
              Caller Phone
              <input
                value={form.callerPhone}
                onChange={(e) => setForm({ ...form, callerPhone: e.target.value })}
              />
            </label>
            <div className="form-row">
              <label>
                Latitude
                <input
                  type="number"
                  step="any"
                  value={form.latitude}
                  onChange={(e) => setForm({ ...form, latitude: Number(e.target.value) })}
                  required
                />
              </label>
              <label>
                Longitude
                <input
                  type="number"
                  step="any"
                  value={form.longitude}
                  onChange={(e) => setForm({ ...form, longitude: Number(e.target.value) })}
                  required
                />
              </label>
            </div>
            <label>
              Required Capability
              <select
                value={form.requiredCapabilityId}
                onChange={(e) =>
                  setForm({ ...form, requiredCapabilityId: Number(e.target.value) })
                }
              >
                {capabilities.map((cap) => (
                  <option key={cap.id} value={cap.id}>
                    {cap.code} — {cap.name}
                  </option>
                ))}
              </select>
            </label>
            <button type="submit" className="btn primary">
              Report Incident
            </button>
          </form>
        </section>

        <section className="card">
          <div className="card-header-row">
            <h3>
              {showActiveOnly ? 'Active' : 'All'} Incidents ({displayedIncidents.length})
            </h3>
            <label className="toggle-label">
              <input
                type="checkbox"
                checked={showActiveOnly}
                onChange={(e) => setShowActiveOnly(e.target.checked)}
              />
              Active only
            </label>
          </div>
          {displayedIncidents.length === 0 ? (
            <p className="empty">No incidents to show.</p>
          ) : (
            <div className="incident-list">
              {displayedIncidents.map((inc) => (
                <button
                  key={inc.id}
                  className={`incident-item ${selectedId === inc.id ? 'selected' : ''}`}
                  onClick={() => selectIncident(inc.id)}
                >
                  <div className="incident-item-header">
                    <strong>#{inc.id}</strong>
                    <span className={`badge status-${inc.status.toLowerCase()}`}>
                      {inc.status}
                    </span>
                  </div>
                  <p>{inc.description}</p>
                  <small>
                    {inc.requiredCapability.code} · {inc.latitude.toFixed(4)},{' '}
                    {inc.longitude.toFixed(4)}
                  </small>
                </button>
              ))}
            </div>
          )}
        </section>
      </div>

      {selectedIncident && (
        <div className="grid-2 detail-section">
          <section className="card">
            <h3>Incident #{selectedIncident.id} Details</h3>
            <dl className="detail-list">
              <dt>Status</dt>
              <dd>
                <span className={`badge status-${selectedIncident.status.toLowerCase()}`}>
                  {selectedIncident.status}
                </span>
              </dd>
              <dt>Description</dt>
              <dd>{selectedIncident.description}</dd>
              <dt>Caller</dt>
              <dd>
                {selectedIncident.callerName || '—'}
                {selectedIncident.callerPhone ? ` (${selectedIncident.callerPhone})` : ''}
              </dd>
              <dt>Location</dt>
              <dd>
                {selectedIncident.latitude}, {selectedIncident.longitude}
              </dd>
              <dt>Required Capability</dt>
              <dd>{selectedIncident.requiredCapability.name}</dd>
              <dt>Reported At</dt>
              <dd>{new Date(selectedIncident.createdAt).toLocaleString()}</dd>
              {selectedIncident.currentAssignment && (
                <>
                  <dt>Assignment</dt>
                  <dd>
                    {selectedIncident.currentAssignment.ambulance.vehicleNumber} (
                    {selectedIncident.currentAssignment.status})
                  </dd>
                </>
              )}
            </dl>

            {(selectedIncident.status === 'REPORTED' ||
              selectedIncident.status === 'REASSIGNED') && (
              <div className="assignment-section">
                <h4>Assign Ambulance</h4>
                <div className="form-row">
                  <button className="btn primary" onClick={() => handleAssign(true)}>
                    Assign Recommended
                  </button>
                </div>
                <div className="form-row mt-sm">
                  <select
                    value={overrideAmbulanceId}
                    onChange={(e) => setOverrideAmbulanceId(Number(e.target.value))}
                  >
                    <option value={0}>Manual override — select ambulance</option>
                    {ambulances
                      .filter((a) => a.status === 'AVAILABLE')
                      .map((a) => (
                        <option key={a.id} value={a.id}>
                          {a.vehicleNumber} ({a.capabilities.map((c) => c.code).join(', ')})
                        </option>
                      ))}
                  </select>
                  <button
                    className="btn secondary"
                    onClick={() => handleAssign(false)}
                    disabled={!overrideAmbulanceId}
                  >
                    Assign Override
                  </button>
                </div>
                <input
                  placeholder="Assignment notes (optional)"
                  value={assignNotes}
                  onChange={(e) => setAssignNotes(e.target.value)}
                  className="assign-notes-input form"
                />
              </div>
            )}

            {selectedIncident && !selectedIncident.hospital &&
             ['ASSIGNED','DRIVER_ACCEPTED','EN_ROUTE_TO_SCENE','ARRIVED_AT_SCENE','PATIENT_PICKED_UP'].includes(selectedIncident.status) && (
              <div className="assignment-section">
                <h4>Select Hospital</h4>
                <div className="form-row">
                  <select value={selectedHospitalId} onChange={(e) => setSelectedHospitalId(Number(e.target.value))}>
                    <option value={0}>Choose hospital...</option>
                    {hospitals.map((h) => (
                      <option key={h.id} value={h.id}>{h.name} — {h.address}</option>
                    ))}
                  </select>
                  <button className="btn primary" onClick={handleSelectHospital} disabled={!selectedHospitalId}>Assign Hospital</button>
                </div>
              </div>
            )}
            {selectedIncident?.hospital && (
              <div className="assignment-section">
                <h4>Assigned Hospital</h4>
                <p className="hospital-info">{selectedIncident.hospital.name} — {selectedIncident.hospital.address}</p>
                {!['COMPLETED', 'CANCELLED'].includes(selectedIncident.status) && (
                  <button className="btn secondary mt-sm" onClick={handleNotifyHospital}>
                    Notify Hospital
                  </button>
                )}
              </div>
            )}

            <div className="recommendation-section">
              <h4>Dispatch Recommendation</h4>
              <button className="btn secondary" onClick={handleRecommendation}>
                Get Nearest Ambulance
              </button>
              {recommendation && (
                <div className="recommendation-result">
                  <p>
                    <strong>Recommended:</strong>{' '}
                    {recommendation.recommendedAmbulance.vehicleNumber} (
                    {recommendation.distanceKm} km away)
                  </p>
                  <table>
                    <thead>
                      <tr>
                        <th>Rank</th>
                        <th>Vehicle</th>
                        <th>Distance (km)</th>
                        <th>Capabilities</th>
                      </tr>
                    </thead>
                    <tbody>
                      {recommendation.rankedAlternatives.map((r) => (
                        <tr key={r.ambulance.id}>
                          <td>{r.rank}</td>
                          <td>{r.ambulance.vehicleNumber}</td>
                          <td>{r.distanceKm}</td>
                          <td>{r.ambulance.capabilities.map((c) => c.code).join(', ')}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>

            <div className="status-update">
              <h4>Manual Status Override</h4>
              <div className="form-row">
                <select
                  value={statusUpdate}
                  onChange={(e) => setStatusUpdate(e.target.value as IncidentStatus)}
                >
                  {STATUS_OPTIONS.map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))}
                </select>
                <input
                  placeholder="Notes (optional)"
                  value={statusNotes}
                  onChange={(e) => setStatusNotes(e.target.value)}
                />
              </div>
              <button className="btn primary" onClick={handleStatusUpdate}>
                Apply Transition
              </button>
            </div>
          </section>

          <section className="card">
            <h3>Status History</h3>
            {!selectedIncident.statusHistory?.length ? (
              <p className="empty">No history yet.</p>
            ) : (
              <ol className="timeline">
                {selectedIncident.statusHistory.map((h) => (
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
            )}
          </section>
        </div>
      )}
    </div>
  );
}
