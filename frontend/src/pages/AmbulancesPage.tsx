import { useEffect, useState } from 'react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';
import type { Ambulance, AmbulanceStatus, Capability } from '../types';

const emptyForm = {
  vehicleNumber: '',
  status: 'AVAILABLE' as AmbulanceStatus,
  latitude: 28.6139,
  longitude: 77.209,
  capabilityIds: [] as number[],
};

export default function AmbulancesPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const [ambulances, setAmbulances] = useState<Ambulance[]>([]);
  const [capabilities, setCapabilities] = useState<Capability[]>([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      const [ambulanceData, capabilityData] = await Promise.all([
        api.ambulances.list(),
        api.capabilities.list(),
      ]);
      setAmbulances(ambulanceData);
      setCapabilities(capabilityData);
      setError('');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load ambulances');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      if (editingId) {
        await api.ambulances.update(editingId, form);
      } else {
        await api.ambulances.create(form);
      }
      resetForm();
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Save failed');
    }
  };

  const handleEdit = (ambulance: Ambulance) => {
    setEditingId(ambulance.id);
    setForm({
      vehicleNumber: ambulance.vehicleNumber,
      status: ambulance.status,
      latitude: ambulance.latitude,
      longitude: ambulance.longitude,
      capabilityIds: ambulance.capabilities.map((c) => c.id),
    });
  };

  const handleDelete = async (id: number) => {
    if (!confirm('Delete this ambulance?')) return;
    try {
      await api.ambulances.delete(id);
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delete failed');
    }
  };

  const toggleCapability = (id: number) => {
    setForm((prev) => ({
      ...prev,
      capabilityIds: prev.capabilityIds.includes(id)
        ? prev.capabilityIds.filter((c) => c !== id)
        : [...prev.capabilityIds, id],
    }));
  };

  if (loading) return <p className="loading">Loading ambulances...</p>;

  return (
    <div className="page">
      <div className="page-header">
        <h2 style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M10 10H6"/><path d="M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11h2"/><path d="M19 18h2a2 2 0 0 0 2-2v-3.28a2 2 0 0 0-.68-1.5l-3.6-2.72A2 2 0 0 0 15.52 8H14"/><circle cx="8" cy="18" r="2"/><circle cx="16" cy="18" r="2"/></svg>
          Ambulances
        </h2>
        <p>Manage fleet vehicles, capabilities, and availability.</p>
      </div>

      {error && <div className="error-banner">{error}</div>}

      <div className="grid-2">
        {isAdmin && (
        <section className="card">
          <h3>{editingId ? 'Edit Ambulance' : 'Add Ambulance'}</h3>
          <form onSubmit={handleSubmit} className="form">
            <label>
              Vehicle Number
              <input
                value={form.vehicleNumber}
                onChange={(e) => setForm({ ...form, vehicleNumber: e.target.value })}
                required
              />
            </label>
            <label>
              Status
              <select
                value={form.status}
                onChange={(e) => setForm({ ...form, status: e.target.value as AmbulanceStatus })}
              >
                <option value="AVAILABLE">Available</option>
                <option value="BUSY">Busy</option>
                <option value="OUT_OF_SERVICE">Out of Service</option>
              </select>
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
            <fieldset>
              <legend>Capabilities</legend>
              {capabilities.map((cap) => (
                <label key={cap.id} className="checkbox-label">
                  <input
                    type="checkbox"
                    checked={form.capabilityIds.includes(cap.id)}
                    onChange={() => toggleCapability(cap.id)}
                  />
                  {cap.code} — {cap.name}
                </label>
              ))}
            </fieldset>
            <div className="form-actions">
              <button type="submit" className="btn primary">
                {editingId ? 'Update' : 'Create'}
              </button>
              {editingId && (
                <button type="button" className="btn secondary" onClick={resetForm}>
                  Cancel
                </button>
              )}
            </div>
          </form>
        </section>
        )}

        <section className="card">
          <h3>Fleet ({ambulances.length})</h3>
          {ambulances.length === 0 ? (
            <p className="empty">No ambulances yet. Add one to get started.</p>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Vehicle</th>
                    <th>Status</th>
                    <th>Location</th>
                    <th>Capabilities</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {ambulances.map((a) => (
                    <tr key={a.id}>
                      <td>{a.vehicleNumber}</td>
                      <td>
                        <span className={`badge status-${a.status.toLowerCase()}`}>{a.status}</span>
                      </td>
                      <td>
                        {a.latitude.toFixed(4)}, {a.longitude.toFixed(4)}
                      </td>
                      <td>{a.capabilities.map((c) => c.code).join(', ')}</td>
                      <td className="actions">
                        {isAdmin && (
                          <>
                        <button className="btn small" onClick={() => handleEdit(a)}>
                          Edit
                        </button>
                        <button className="btn small danger" onClick={() => handleDelete(a.id)}>
                          Delete
                        </button>
                          </>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
