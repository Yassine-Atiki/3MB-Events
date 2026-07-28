import { UserStatus } from './user.model';

export interface Host {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  status: UserStatus;
  invitationPending: boolean;
  assignedEventIds: string[];
  createdAt: string;
}

export interface HostActivationInfo {
  email: string;
  firstName: string;
  lastName: string;
  organizationName: string;
}

export interface CreateHostRequest {
  firstName: string;
  lastName: string;
  email: string;
  eventIds: string[];
}

export interface UpdateHostRequest {
  firstName: string;
  lastName: string;
  email: string;
}

export interface UpdateHostAssignmentsRequest {
  eventIds: string[];
}

export interface UpdateHostStatusRequest {
  status: 'ACTIVE' | 'INACTIVE';
}

export interface ActivateHostRequest {
  token: string;
  password: string;
}
