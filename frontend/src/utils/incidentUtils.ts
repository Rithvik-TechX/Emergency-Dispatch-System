import type { IncidentStatus } from '../types';

const TERMINAL_STATUSES: IncidentStatus[] = ['COMPLETED', 'CANCELLED'];

export function isActiveIncident(status: IncidentStatus): boolean {
  return !TERMINAL_STATUSES.includes(status);
}

const DRIVER_NEXT_STATUS: Partial<Record<IncidentStatus, IncidentStatus>> = {
  DRIVER_ACCEPTED: 'EN_ROUTE_TO_SCENE',
  EN_ROUTE_TO_SCENE: 'ARRIVED_AT_SCENE',
  ARRIVED_AT_SCENE: 'PATIENT_PICKED_UP',
  PATIENT_PICKED_UP: 'EN_ROUTE_TO_HOSPITAL',
  EN_ROUTE_TO_HOSPITAL: 'ARRIVED_AT_HOSPITAL',
};

const DRIVER_STATUS_LABELS: Record<IncidentStatus, string> = {
  REPORTED: 'Reported',
  ASSIGNED: 'Assigned',
  DRIVER_ACCEPTED: 'Driver Accepted',
  EN_ROUTE_TO_SCENE: 'En Route to Scene',
  ARRIVED_AT_SCENE: 'Arrived at Scene',
  PATIENT_PICKED_UP: 'Patient Picked Up',
  EN_ROUTE_TO_HOSPITAL: 'En Route to Hospital',
  ARRIVED_AT_HOSPITAL: 'Arrived at Hospital',
  PATIENT_HANDED_OVER: 'Patient Handed Over',
  COMPLETED: 'Completed',
  CANCELLED: 'Cancelled',
  REJECTED: 'Rejected',
  REASSIGNED: 'Reassigned',
};

export function getNextDriverStatus(current: IncidentStatus): IncidentStatus | null {
  return DRIVER_NEXT_STATUS[current] ?? null;
}

export function getDriverStatusLabel(status: IncidentStatus): string {
  return DRIVER_STATUS_LABELS[status] ?? status;
}
