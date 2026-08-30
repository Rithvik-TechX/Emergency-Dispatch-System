import type {
  Ambulance,
  Assignment,
  Capability,
  DispatchRecommendation,
  Hospital,
  Incident,
  LoginResponse,
  User,
} from './types';

const BASE = '/api';
const TOKEN_KEY = 'dispatch_token';

export function getToken(): string | null {
  return localStorage.getItem(TOKEN_KEY);
}

export function setToken(token: string | null) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  } else {
    localStorage.removeItem(TOKEN_KEY);
  }
}

async function request<T>(url: string, options?: RequestInit): Promise<T> {
  const token = getToken();
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options?.headers as Record<string, string>),
  };
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const response = await fetch(`${BASE}${url}`, { ...options, headers });

  if (response.status === 401) {
    setToken(null);
    window.location.href = '/login';
    throw new Error('Session expired');
  }

  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new Error(body.message || `Request failed (${response.status})`);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json();
}

export const api = {
  auth: {
    login: (username: string, password: string) =>
      request<LoginResponse>('/auth/login', {
        method: 'POST',
        body: JSON.stringify({ username, password }),
      }),
    me: () => request<User>('/auth/me'),
  },

  capabilities: {
    list: () => request<Capability[]>('/capabilities'),
  },

  ambulances: {
    list: () => request<Ambulance[]>('/ambulances'),
    create: (data: Omit<Ambulance, 'id' | 'capabilities'> & { capabilityIds: number[] }) =>
      request<Ambulance>('/ambulances', { method: 'POST', body: JSON.stringify(data) }),
    update: (id: number, data: Omit<Ambulance, 'id' | 'capabilities'> & { capabilityIds: number[] }) =>
      request<Ambulance>(`/ambulances/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
    delete: (id: number) => request<void>(`/ambulances/${id}`, { method: 'DELETE' }),
  },

  hospitals: {
    list: () => request<Hospital[]>('/hospitals'),
    create: (data: Omit<Hospital, 'id'>) =>
      request<Hospital>('/hospitals', { method: 'POST', body: JSON.stringify(data) }),
    update: (id: number, data: Omit<Hospital, 'id'>) =>
      request<Hospital>(`/hospitals/${id}`, { method: 'PUT', body: JSON.stringify(data) }),
    delete: (id: number) => request<void>(`/hospitals/${id}`, { method: 'DELETE' }),
  },

  incidents: {
    list: () => request<Incident[]>('/incidents'),
    get: (id: number) => request<Incident>(`/incidents/${id}`),
    create: (data: {
      description: string;
      callerName?: string;
      callerPhone?: string;
      latitude: number;
      longitude: number;
      requiredCapabilityId: number;
    }) => request<Incident>('/incidents', { method: 'POST', body: JSON.stringify(data) }),
    updateStatus: (id: number, data: { status: string; notes?: string; changedBy?: string }) =>
      request<Incident>(`/incidents/${id}/status`, { method: 'PATCH', body: JSON.stringify(data) }),
    recommendation: (id: number) => request<DispatchRecommendation>(`/incidents/${id}/recommendation`),
    assign: (id: number, data?: { ambulanceId?: number; notes?: string }) =>
      request<Assignment>(`/incidents/${id}/assign`, { method: 'POST', body: JSON.stringify(data ?? {}) }),
    selectHospital: (id: number, hospitalId: number) =>
      request<Incident>(`/incidents/${id}/hospital`, {
        method: 'PATCH',
        body: JSON.stringify({ hospitalId }),
      }),
    notifyHospital: (id: number) =>
      request<Incident>(`/incidents/${id}/notify-hospital`, { method: 'POST' }),
  },

  driver: {
    assignments: () => request<Assignment[]>('/driver/assignments'),
    current: () => request<Assignment>('/driver/assignments/current'),
    getIncident: (assignmentId: number) =>
      request<Incident>(`/driver/assignments/${assignmentId}/incident`),
    accept: (id: number) => request<Assignment>(`/driver/assignments/${id}/accept`, { method: 'POST' }),
    reject: (id: number, notes?: string) =>
      request<Assignment>(`/driver/assignments/${id}/reject`, {
        method: 'POST',
        body: JSON.stringify(notes ? { notes } : {}),
      }),
    progress: (id: number, status: string, notes?: string) =>
      request<Incident>(`/driver/assignments/${id}/incident-status`, {
        method: 'PATCH',
        body: JSON.stringify({ status, notes }),
      }),
    updateLocation: (latitude: number, longitude: number) =>
      request<Ambulance>('/driver/location', {
        method: 'PATCH',
        body: JSON.stringify({ latitude, longitude }),
      }),
  },

  hospitalStaff: {
    myHospital: () => request<Hospital>('/hospital-staff/me/hospital'),
    myIncidents: () => request<Incident[]>('/hospital-staff/me/incidents'),
    acceptIncoming: (incidentId: number) =>
      request<Incident>(`/hospital-staff/incidents/${incidentId}/accept`, { method: 'POST' }),
    confirmHandover: (incidentId: number) =>
      request<Incident>(`/hospital-staff/incidents/${incidentId}/handover`, { method: 'POST' }),
  },
};
