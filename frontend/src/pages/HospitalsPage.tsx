import { useEffect, useState } from 'react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';
import type { Hospital } from '../types';

const emptyForm = {
  name: '',
  address: '',
  latitude: 28.6139,
  longitude: 77.209,
  phone: '',
};

export default function HospitalsPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const [hospitals, setHospitals] = useState<Hospital[]>([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  const load = async () => {
    setLoading(true);
    try {
      setHospitals(await api.hospitals.list());
      setError('');
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load hospitals');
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
        await api.hospitals.update(editingId, form);
      } else {
        await api.hospitals.create(form);
      }
      resetForm();
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Save failed');
    }
  };

  const handleEdit = (hospital: Hospital) => {
    setEditingId(hospital.id);
    setForm({
      name: hospital.name,
      address: hospital.address,
      latitude: hospital.latitude,
      longitude: hospital.longitude,
      phone: hospital.phone || '',
    });
  };

  const handleDelete = async (id: number) => {
    if (!confirm('Delete this hospital?')) return;
    try {
      await api.hospitals.delete(id);
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delete failed');
    }
  };

  if (loading) return <div className="loading-screen"><div className="spinner" /><p>Loading hospitals...</p></div>;

  return (
    <div className="page">
      <div className="page-header">
        <h2>
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" style={{ verticalAlign: 'text-bottom', marginRight: '0.5rem' }}>
            <path d="M3 21h18" /><path d="M5 21V7l8-4v18" /><path d="M19 21V11l-6-4" /><path d="M9 9v.01" /><path d="M9 12v.01" /><path d="M9 15v.01" /><path d="M9 18v.01" />
          </svg>
          Hospitals
        </h2>
        <p>Manage hospital locations for patient handover coordination.</p>
      </div>

      {error && <div className="error-banner">{error}</div>}

      <div className="grid-2">
        {isAdmin && (
        <section className="card">
          <h3>{editingId ? 'Edit Hospital' : 'Add Hospital'}</h3>
          <form onSubmit={handleSubmit} className="form">
            <label>
              Name
              <input
                value={form.name}
                onChange={(e) => setForm({ ...form, name: e.target.value })}
                required
              />
            </label>
            <label>
              Address
              <input
                value={form.address}
                onChange={(e) => setForm({ ...form, address: e.target.value })}
                required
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
              Phone
              <input
                value={form.phone}
                onChange={(e) => setForm({ ...form, phone: e.target.value })}
              />
            </label>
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
          <h3>Hospitals ({hospitals.length})</h3>
          {hospitals.length === 0 ? (
            <div className="empty-state">
              <svg width="48" height="48" viewBox="0 0 24 24" fill="none" stroke="var(--text-dim)" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round">
                <path d="M3 21h18" /><path d="M5 21V7l8-4v18" /><path d="M19 21V11l-6-4" /><path d="M9 9v.01" /><path d="M9 12v.01" /><path d="M9 15v.01" /><path d="M9 18v.01" />
              </svg>
              <p>No hospitals yet. Add one to get started.</p>
            </div>
          ) : (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Name</th>
                    <th>Address</th>
                    <th>Location</th>
                    <th>Phone</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {hospitals.map((h) => (
                    <tr key={h.id}>
                      <td>{h.name}</td>
                      <td>{h.address}</td>
                      <td>
                        {h.latitude.toFixed(4)}, {h.longitude.toFixed(4)}
                      </td>
                      <td>{h.phone || '—'}</td>
                      <td className="actions">
                        {isAdmin && (
                          <>
                        <button className="btn small secondary" onClick={() => handleEdit(h)}>
                          Edit
                        </button>
                        <button className="btn small danger" onClick={() => handleDelete(h.id)}>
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
