import { BadgeTone } from '../ui/badge/badge.component';
import { RegistrationStatus, TicketStatus } from '../../core/models';

export interface StatusBadgeConfig {
  label: string;
  tone: BadgeTone;
}

const REGISTRATION_STATUS_CONFIG: Record<RegistrationStatus, StatusBadgeConfig> = {
  PENDING: { label: 'En attente', tone: 'amber' },
  CONFIRMED: { label: 'Confirmée', tone: 'teal' },
  WAITLIST: { label: "Liste d'attente", tone: 'amber' },
  CANCELLED: { label: 'Annulée', tone: 'gray' },
  ATTENDED: { label: 'Présent', tone: 'green' }
};

const TICKET_STATUS_CONFIG: Record<TicketStatus, StatusBadgeConfig> = {
  VALID: { label: 'Valide', tone: 'teal' },
  USED: { label: 'Utilisé', tone: 'gray' },
  CANCELLED: { label: 'Annulé', tone: 'gray' },
  EXPIRED: { label: 'Expiré', tone: 'red' }
};

export function registrationStatusBadge(status: RegistrationStatus): StatusBadgeConfig {
  return REGISTRATION_STATUS_CONFIG[status];
}

export function ticketStatusBadge(status: TicketStatus): StatusBadgeConfig {
  return TICKET_STATUS_CONFIG[status];
}
