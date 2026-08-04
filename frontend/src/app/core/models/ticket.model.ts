export type TicketTypeKind = 'STANDARD' | 'VIP' | 'VVIP' | 'GRATUIT' | 'EARLY_BIRD' | 'GROUPE';

export interface TicketType {
  id: string;
  eventId: string;
  name: string;
  kind: TicketTypeKind;
  price: number;
  currency: string;
  quantityTotal: number;
  quantitySold: number;
  saleStartAt?: string;
  saleEndAt?: string;
  maxPerOrder?: number;
  description?: string;
}

export type TicketStatus = 'VALID' | 'USED' | 'CANCELLED' | 'EXPIRED';

export interface Ticket {
  id: string;
  ticketTypeId: string;
  registrationId: string;
  eventId: string;
  accessToken: string;
  participantFirstName: string;
  participantLastName: string;
  participantEmail: string;
  status: TicketStatus;
  qrCode: string;
  /** Deep-link encoded into QR images for participant read-only view. */
  publicQrUrl?: string;
  seatLabel?: string;
  issuedAt: string;
  usedAt?: string;
}

export interface EventScanStats {
  eventId: string;
  scanned: number;
  /** Places vendues (sum of ticket-type quantitySold — same as organizer web occupancy). */
  issued: number;
  capacity: number;
  registeredQuantity?: number;
  registeredCount?: number;
  /** Occupied / capacity in 0–1 (e.g. 0.06 = 6%). */
  occupancyRate?: number;
}
