export type RoleType = 'ADMIN' | 'DISPATCHER' | 'DRIVER' | 'HOSPITAL_STAFF';

export type AmbulanceStatus = 'AVAILABLE' | 'BUSY' | 'OUT_OF_SERVICE';

export type AssignmentStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'COMPLETED';

export type IncidentStatus =
  | 'REPORTED'
  | 'ASSIGNED'
  | 'DRIVER_ACCEPTED'
  | 'EN_ROUTE_TO_SCENE'
  | 'ARRIVED_AT_SCENE'
  | 'PATIENT_PICKED_UP'
  | 'EN_ROUTE_TO_HOSPITAL'
  | 'ARRIVED_AT_HOSPITAL'
  | 'PATIENT_HANDED_OVER'
  | 'COMPLETED'
  | 'CANCELLED'
  | 'REJECTED'
  | 'REASSIGNED';

export interface User {
  id: number;
  username: string;
  fullName: string;
  role: RoleType;
  hospitalId?: number;
  ambulanceId?: number;
}

export interface LoginResponse {
  token: string;
  user: User;
}

export interface Capability {
  id: number;
  code: string;
  name: string;
  description?: string;
}

export interface Ambulance {
  id: number;
  vehicleNumber: string;
  status: AmbulanceStatus;
  latitude: number;
  longitude: number;
  capabilities: Capability[];
}

export interface Hospital {
  id: number;
  name: string;
  address: string;
  latitude: number;
  longitude: number;
  phone?: string;
}

export interface Assignment {
  id: number;
  incidentId: number;
  ambulance: Ambulance;
  status: AssignmentStatus;
  assignedAt: string;
  assignedBy?: string;
  notes?: string;
}

export interface StatusHistory {
  id: number;
  fromStatus: IncidentStatus | null;
  toStatus: IncidentStatus;
  changedAt: string;
  changedBy?: string;
  notes?: string;
}

export interface Incident {
  id: number;
  description: string;
  callerName?: string;
  callerPhone?: string;
  latitude: number;
  longitude: number;
  status: IncidentStatus;
  requiredCapability: Capability;
  hospital?: Hospital;
  createdAt: string;
  updatedAt: string;
  statusHistory?: StatusHistory[];
  currentAssignment?: Assignment;
}

export interface RankedAmbulance {
  ambulance: Ambulance;
  distanceKm: number;
  rank: number;
}

export interface DispatchRecommendation {
  incidentId: number;
  requiredCapability: Capability;
  recommendedAmbulance: Ambulance;
  distanceKm: number;
  rankedAlternatives: RankedAmbulance[];
}
