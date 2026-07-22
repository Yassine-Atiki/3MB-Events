# 3MB Events — Frontend API Contract

> **Audit date:** 2026-07-13  
> **Source of truth:** Angular frontend (`src/app/core/api/*`, models, mocks, guards).  
> **Base URL (dev):** `/api`  
> **Base URL (prod):** `https://api.3mbevents.com/api`  
> Paths include the `/api` prefix.

Auth header: `Authorization: Bearer <accessToken>`.

## Error body (`ApiError`)

```ts
interface ApiError {
  status: number;
  message: string;
  code?: string;
  errors?: Record<string, string>;
  timestamp?: string;
}
```

UI surfaces `error.error.message`. Does not branch on specific status codes except success vs error (and auth redirect).

---

## Enums

```ts
type UserRole = 'PARTICIPANT' | 'ORGANIZER' | 'ADMIN';
type UserStatus = 'ACTIVE' | 'INACTIVE' | 'SUSPENDED' | 'PENDING_VERIFICATION';
type EventStatus = 'BROUILLON' | 'EN_REVISION' | 'PUBLIE' | 'COMPLET' | 'ANNULE' | 'ARCHIVE';
type EventVisibility = 'PUBLIC' | 'PRIVATE' | 'UNLISTED';
type RegistrationStatus = 'PENDING' | 'CONFIRMED' | 'WAITLIST' | 'CANCELLED' | 'ATTENDED' | 'REFUNDED';
type TicketTypeKind = 'STANDARD' | 'VIP' | 'GRATUIT' | 'EARLY_BIRD' | 'GROUPE';
type TicketStatus = 'VALID' | 'USED' | 'CANCELLED' | 'EXPIRED' | 'REFUNDED';
type PaymentIntentStatus = 'REQUIRES_PAYMENT' | 'PROCESSING' | 'SUCCEEDED' | 'FAILED' | 'CANCELLED';
type RefundStatus = 'REQUESTED' | 'APPROVED' | 'REJECTED' | 'PROCESSED';
```

No `PaymentStatus` — use `PaymentIntentStatus`.

---

## Pagination

```ts
interface PageRequest {
  page: number;
  size: number;
  sort?: string;
}

interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  page: number;
  size: number;
}
```

---

## Domain entities

```ts
interface User {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  role: UserRole;
  status: UserStatus;
  organization?: string;
  phone?: string;
  avatarUrl?: string;
  createdAt: string;
  lastLoginAt?: string;
}

interface Event {
  id: string;
  slug: string;
  title: string;
  description: string;
  shortDescription: string;
  coverImageUrl: string;
  status: EventStatus;
  categoryId: string;
  venueId: string;
  organizerId: string;
  organizerName: string;
  startAt: string;
  endAt: string;
  city: string;
  capacity: number;
  visibility: EventVisibility;
  priceFrom: number;
  isFree: boolean;
  createdAt: string;
  updatedAt: string;
}

interface Category {
  id: string;
  name: string;
  slug: string;
  icon?: string;
  description?: string;
  eventCount?: number;
}

interface Venue {
  id: string;
  name: string;
  address: string;
  city: string;
  postalCode?: string;
  country: string;
  latitude?: number;
  longitude?: number;
  capacity?: number;
  description?: string;
}

interface Registration {
  id: string;
  eventId: string;
  userId: string;
  ticketTypeId: string;
  status: RegistrationStatus;
  quantity: number;
  totalPrice: number;
  currency: string;
  createdAt: string;
  updatedAt: string;
  checkedInAt?: string;
}

interface TicketType {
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

interface Ticket {
  id: string;
  ticketTypeId: string;
  registrationId: string;
  eventId: string;
  ownerUserId: string;
  status: TicketStatus;
  qrCode: string;
  seatLabel?: string;
  issuedAt: string;
  usedAt?: string;
}

interface PaymentIntent {
  id: string;
  registrationId: string;
  amount: number;
  currency: string;
  status: PaymentIntentStatus;
  clientSecret?: string;
  createdAt: string;
}

interface RefundRequest {
  id: string;
  registrationId: string;
  userId: string;
  eventId: string;
  amount: number;
  currency: string;
  reason: string;
  status: RefundStatus;
  requestedAt: string;
  processedAt?: string;
  adminNote?: string;
}

interface AuditLogEntry {
  id: string;
  actorUserId: string;
  actorName: string;
  action: string;
  targetType: string;
  targetId: string;
  metadata?: Record<string, unknown>;
  createdAt: string;
}

interface ChartPoint {
  label: string;
  value: number;
}

interface OrganizerStats {
  totalEvents: number;
  totalRegistrations: number;
  totalRevenue: number;
  totalTicketsSold: number;
  registrationsOverTime: ChartPoint[];
  revenueOverTime: ChartPoint[];
  topEvents: { eventId: string; title: string; registrations: number }[];
}

interface AdminStats {
  totalUsers: number;
  totalOrganizers: number;
  totalEvents: number;
  totalRevenue: number;
  usersOverTime: ChartPoint[];
  eventsByCategory: ChartPoint[];
  eventsByStatus: ChartPoint[];
}
```

---

## Request / response DTOs

```ts
interface LoginRequest {
  email: string;
  password: string;
}

interface RegisterRequest {
  email: string;
  password: string;
  firstName: string;
  lastName: string;
  role?: UserRole;
  organization?: string;
  phone?: string;
}

interface AuthResponse {
  user: User;
  accessToken: string;
  refreshToken: string;
}

interface RefreshTokenRequest {
  refreshToken: string;
}

interface UpdateProfileRequest {
  firstName?: string;
  lastName?: string;
  phone?: string;
  organization?: string;
  avatarUrl?: string; // empty string clears avatar
}

interface UserSearchParams extends PageRequest {
  query?: string;
  role?: UserRole;
  status?: UserStatus;
}

interface EventSearchParams extends PageRequest {
  query?: string;
  categoryId?: string;
  city?: string;
  status?: EventStatus;
  organizerId?: string;
  from?: string;
  to?: string;
  isFree?: boolean;
}

interface CreateEventRequest {
  title: string;
  description: string;
  shortDescription: string;
  coverImageUrl?: string;
  categoryId: string;
  venueId: string;
  startAt: string;
  endAt: string;
  city: string;
  capacity: number;
  visibility: EventVisibility;
  isFree: boolean;
  priceFrom?: number;
}

type UpdateEventRequest = Partial<CreateEventRequest>;
type CreateCategoryRequest = Omit<Category, 'id' | 'eventCount'>;
type UpdateCategoryRequest = Partial<CreateCategoryRequest>;
type CreateVenueRequest = Omit<Venue, 'id'>;
type UpdateVenueRequest = Partial<CreateVenueRequest>;

interface CreateRegistrationRequest {
  eventId: string;
  ticketTypeId: string;
  quantity: number;
}

interface RegistrationSearchParams extends PageRequest {
  eventId?: string;
  userId?: string;
  status?: RegistrationStatus;
}

type CreateTicketTypeRequest = Omit<TicketType, 'id' | 'quantitySold'>;
type UpdateTicketTypeRequest = Partial<CreateTicketTypeRequest>;

interface CreatePaymentIntentRequest {
  registrationId: string;
  amount: number;
  currency: string;
}

interface CreateRefundRequest {
  registrationId: string;
  reason: string;
}

interface RefundSearchParams extends PageRequest {
  status?: RefundStatus;
  eventId?: string;
}

interface AuditLogSearchParams extends PageRequest {
  actorUserId?: string;
  targetType?: string;
  from?: string;
  to?: string;
}
```

---

## Auth — refresh-token strategy

```ts
interface RefreshTokenRow {
  id: string;
  userId: string;
  tokenHash: string; // never store plaintext
  expiresAt: string;
  revoked: boolean;
  createdAt: string;
}
```

| Rule | Detail |
|------|--------|
| Refresh type | Opaque random string (not JWT) |
| Storage | Hash only |
| Access token | JWT ~15 min |
| Login / register | Generate opaque refresh → hash + insert → return plaintext once in `AuthResponse` |
| Refresh | Lookup by hash; `revoked === false` and not expired; new access (+ echo refresh for FE) |
| Logout | Revoke matching row; body `{ refreshToken? }`; if omitted but Bearer present, revoke all for user |
| User suspend | Revoke all refresh rows for that user |

### Endpoints

| Method | Path | Roles | Request | Response | Codes |
|--------|------|-------|---------|----------|-------|
| POST | `/api/auth/login` | Public | `LoginRequest` | `AuthResponse` 200 | 401 `INVALID_CREDENTIALS`, 403 `ACCOUNT_DISABLED` |
| POST | `/api/auth/register` | Public | `RegisterRequest` | `AuthResponse` 201 | 400 `VALIDATION_ERROR`, 409 `EMAIL_TAKEN` |
| POST | `/api/auth/logout` | Auth or body refresh | `{ refreshToken? }` | void 200 | 200 always for FE |
| GET | `/api/auth/me` | Auth | — | `User` | 401 `UNAUTHORIZED` |
| POST | `/api/auth/refresh` | Public + valid refresh | `RefreshTokenRequest` | access (+ optional refresh/user) | 401 `INVALID_REFRESH_TOKEN` |
| POST | `/api/auth/forgot-password` | Public | `{ email }` | void 200 | 200 |
| POST | `/api/auth/reset-password` | Public | `{ token, newPassword }` | void | 200, 400 |
| POST | `/api/auth/change-password` | Auth | `{ currentPassword, newPassword }` | void | 200, 400 `INVALID_PASSWORD`, 401 |

---

## Users

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/users` | ADMIN | `UserSearchParams` → `PageResponse<User>` | 200, 401/403 |
| GET | `/api/users/:id` | ORGANIZER/ADMIN consumers | `User` | 200, 404 |
| PATCH | `/api/users/:id` | Auth (self profile) | `UpdateProfileRequest` → `User` | 200, 404 |
| PATCH | `/api/users/:id/status` | ADMIN | `{ status }` — prefer admin suspend endpoints in UI | 200, 401/403, 404 |
| PATCH | `/api/users/:id/role` | ADMIN | `{ role }` | 200, 401/403, 404 |
| DELETE | `/api/users/:id` | ADMIN | void — unused by UI | 200, 401/403, 404 |

---

## Events

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/events` | Public | `EventSearchParams` → `PageResponse<Event>` | 200 |
| GET | `/api/events/:id` | Public | `Event` | 200, 404 |
| GET | `/api/events/slug/:slug` | Public | `Event` | 200, 404 |
| GET | `/api/events/organizer/:organizerId` | ORGANIZER (own) | paginated | 200 |
| POST | `/api/events` | ORGANIZER, ADMIN | `CreateEventRequest` → 201 | 201, 401/403 |
| PATCH | `/api/events/:id` | Owner or ADMIN | `UpdateEventRequest` | 200, 401/403, 404 |
| PATCH | `/api/events/:id/status` | Owner or ADMIN | `{ status }` | 200, 401/403, 404 |
| DELETE | `/api/events/:id` | Owner or ADMIN | void | 200, 401/403, 404 |
| POST | `/api/events/:id/duplicate` | Owner or ADMIN | `{}` → draft 201 | 201, 401/403, 404 |

---

## Categories

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/categories` | Public | `Category[]` | 200 |
| GET | `/api/categories/:id` | Public | `Category` | 200, 404 |
| POST | `/api/categories` | ADMIN | create 201 | 201, 401/403 |
| PATCH | `/api/categories/:id` | ADMIN | update | 200, 401/403, 404 |
| DELETE | `/api/categories/:id` | ADMIN | void | 200, 401/403, 404 |

---

## Venues

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/venues` | Public | optional `?city=` → `Venue[]` | 200 |
| GET | `/api/venues/:id` | Public | `Venue` | 200, 404 |
| POST | `/api/venues` | ADMIN, ORGANIZER | 201 | 201, 401/403 |
| PATCH | `/api/venues/:id` | ADMIN, ORGANIZER | update | 200, 401/403, 404 |
| DELETE | `/api/venues/:id` | ADMIN only | void | 200, 401/403, 404 |

---

## Registrations

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/registrations` | ORGANIZER, ADMIN | search params | 200, 401/403 |
| GET | `/api/registrations/me` | Auth | `Registration[]` | 200, 401 |
| GET | `/api/registrations/:id` | Auth; PARTICIPANT if owner | | 200, 401/403, 404 |
| POST | `/api/registrations` | Auth PARTICIPANT | 201 | 201, 401, 404, 409 `SOLD_OUT` |
| PATCH | `/api/registrations/:id/cancel` | Owner | `{}` | 200, 401/403, 404 |
| PATCH | `/api/registrations/:id/check-in` | ORGANIZER, ADMIN | `{}` | 200, 401/403, 404 |
| PATCH | `/api/registrations/:id/status` | ORGANIZER, ADMIN | `{ status }` | 200, 401/403, 404 |

---

## Tickets

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/tickets/me` | Auth | `Ticket[]` | 200, 401 |
| GET | `/api/tickets/:id` | Auth; PARTICIPANT if owner | | 200, 401/403, 404 |
| POST | `/api/tickets/validate` | ORGANIZER, ADMIN | `{ qrCode }` | 200, 400/404 `INVALID_TICKET`, 409 `ALREADY_SCANNED` |

---

## Ticket types

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/events/:eventId/ticket-types` | Public | `TicketType[]` | 200 |
| POST | `/api/events/:eventId/ticket-types` | Owner or ADMIN | body includes `eventId` too; 201 | 201, 401/403, 404 |
| PATCH | `/api/tickets/types/:id` | Owner or ADMIN | | 200, 401/403, 404 |
| DELETE | `/api/tickets/types/:id` | Owner or ADMIN | void | 200, 401/403, 404 |

---

## Payments

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| POST | `/api/payments/intents` | Auth PARTICIPANT | `CreatePaymentIntentRequest` 201 | 201, 401, 404 |
| GET | `/api/payments/intents/:id` | Auth recommended | | 200, 404 |
| POST | `/api/payments/intents/:id/confirm` | reservation flow | `{}` may confirm registration | 200, 404 |

---

## Refunds

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| POST | `/api/refunds` | Auth owner | 201 | 201, 401/403, 404 |
| GET | `/api/refunds/me` | Auth | `RefundRequest[]` | 200, 401 |
| GET | `/api/refunds` | ADMIN, ORGANIZER | ORGANIZER scoped to own events | 200, 401/403 |
| PATCH | `/api/refunds/:id/approve` | **ADMIN only** | `{ adminNote? }` | 200, 401/403, 404 |
| PATCH | `/api/refunds/:id/reject` | **ADMIN only** | `{ adminNote? }` | 200, 401/403, 404 |

---

## Admin

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/admin/audit-logs` | ADMIN | `AuditLogSearchParams` | 200, 401/403 |
| POST | `/api/admin/impersonate/:userId` | ADMIN | `{ accessToken }` — unused by UI | 200, 401/403, 404 |
| PATCH | `/api/admin/users/:userId/suspend` | ADMIN | `{ reason }` — preferred UI path | 200, 401/403, 404 |
| PATCH | `/api/admin/users/:userId/reactivate` | ADMIN | `{}` | 200, 401/403, 404 |

---

## Stats

| Method | Path | Roles | Notes | Codes |
|--------|------|-------|-------|-------|
| GET | `/api/stats/organizer/:organizerId` | ORGANIZER, ADMIN | `OrganizerStats` | 200, 401/403 |
| GET | `/api/stats/admin` | ADMIN | `AdminStats` | 200, 401/403 |
| GET | `/api/stats/events/:eventId` | Owner or ADMIN | `OrganizerStats` shape | 200, 401/403, 404 |

---

## Inventory

| Domain | Count |
|--------|------:|
| Auth | 8 |
| Users | 6 |
| Events | 9 |
| Categories | 5 |
| Venues | 5 |
| Registrations | 7 |
| Tickets | 3 |
| Ticket Types | 4 |
| Payments | 3 |
| Refunds | 5 |
| Admin | 4 |
| Stats | 3 |
| **Total** | **62** |

---

## Implementation notes (FE deviations / product rules)

1. No dedicated avatar upload — `avatarUrl` via `PATCH /api/users/:id`.
2. Dual suspension: prefer `PATCH /api/admin/users/:userId/suspend|reactivate`; also keep `PATCH /api/users/:id/status`.
3. `DELETE /api/users/:id` and impersonate exist but unused by UI — still implement.
4. FE silent refresh on 401 via `/auth/refresh` (single-flight).
5. Payments use `PaymentIntent` / `PaymentIntentStatus` only.
6. Prefer production ownership checks even where mock was loose.
7. Refund approve/reject = ADMIN only.
8. `CreateTicketTypeRequest` includes redundant `eventId` (also in path).
9. Create routes often return **201**.
10. REST only — no GraphQL.
