import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { CalendarDays, Check, LucideAngularModule, Mail, MapPin, Pencil, Plus, Search, Trash2, UserCheck, Users } from 'lucide-angular';
import { catchError, finalize, forkJoin, of } from 'rxjs';

import { EventService } from '../../core/api/event.service';
import { HostService } from '../../core/api/host.service';
import { AuthStore } from '../../core/auth/auth.store';
import { Event, Host } from '../../core/models';
import { ButtonComponent } from '../../shared/ui/button/button.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { InputComponent } from '../../shared/ui/input/input.component';
import { ModalComponent } from '../../shared/ui/modal/modal.component';
import { SkeletonComponent } from '../../shared/ui/skeleton/skeleton.component';
import { ListPaginationComponent, slicePage } from '../../shared/ui/list-pagination/list-pagination.component';
import { ToastService } from '../../shared/ui/toast/toast.service';
import { ConfirmDialogService } from '../../shared/ui/confirm-dialog/confirm-dialog.service';

function extractErrorMessage(error: HttpErrorResponse, fallback: string): string {
  const body = error.error as { message?: string } | null;
  return body?.message ?? fallback;
}

@Component({
  selector: 'app-organizer-hosts-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  standalone: true,
  imports: [
    FormsModule,
    ReactiveFormsModule,
    LucideAngularModule,
    ButtonComponent,
    InputComponent,
    ModalComponent,
    SkeletonComponent,
    EmptyStateComponent,
    ListPaginationComponent
  ],
  styles: [
    `
      .host-event-picker {
        display: grid;
        grid-template-columns: repeat(1, minmax(0, 1fr));
        gap: 0.65rem;
        max-height: 16rem;
        overflow-y: auto;
        padding: 0.15rem;
      }

      @media (min-width: 640px) {
        .host-event-picker {
          grid-template-columns: repeat(2, minmax(0, 1fr));
        }
      }

      .host-event-card {
        display: flex;
        align-items: flex-start;
        gap: 0.75rem;
        width: 100%;
        border-radius: 0.95rem;
        border: 1px solid var(--color-hairline);
        background: var(--color-surface-white);
        padding: 0.85rem 0.9rem;
        text-align: left;
        cursor: pointer;
        transition:
          border-color 0.15s ease,
          background-color 0.15s ease,
          box-shadow 0.15s ease,
          transform 0.15s ease;
      }

      .host-event-card:hover {
        border-color: color-mix(in srgb, var(--color-brand-teal) 35%, transparent);
        box-shadow: 0 8px 22px color-mix(in srgb, var(--color-brand-teal) 8%, transparent);
      }

      .host-event-card--selected {
        border-color: color-mix(in srgb, var(--color-brand-teal) 50%, transparent);
        background: color-mix(in srgb, var(--color-brand-teal) 8%, white);
        box-shadow: 0 8px 22px color-mix(in srgb, var(--color-brand-teal) 12%, transparent);
      }

      .host-event-card__icon {
        display: flex;
        height: 2.25rem;
        width: 2.25rem;
        flex-shrink: 0;
        align-items: center;
        justify-content: center;
        border-radius: 0.75rem;
        background: color-mix(in srgb, var(--color-brand-teal) 10%, white);
        color: var(--color-brand-teal-dark);
      }

      .host-event-card--selected .host-event-card__icon {
        background: var(--color-brand-teal);
        color: white;
      }

      .host-event-card__body {
        min-width: 0;
        flex: 1;
      }

      .host-event-card__title {
        font-size: 0.875rem;
        font-weight: 600;
        line-height: 1.35;
        color: var(--color-text-primary);
      }

      .host-event-card__meta {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 0.35rem 0.65rem;
        margin-top: 0.35rem;
        font-size: 0.72rem;
        color: var(--color-text-secondary);
      }

      .host-event-card__meta-item {
        display: inline-flex;
        align-items: center;
        gap: 0.25rem;
      }

      .host-event-status {
        display: inline-flex;
        align-items: center;
        border-radius: 9999px;
        padding: 0.12rem 0.45rem;
        font-size: 0.62rem;
        font-weight: 700;
        letter-spacing: 0.04em;
        text-transform: uppercase;
      }

      .host-event-status--publie {
        background: color-mix(in srgb, var(--color-brand-teal) 14%, white);
        color: var(--color-brand-teal-dark);
      }

      .host-event-status--complet {
        background: color-mix(in srgb, #6366f1 14%, white);
        color: #4338ca;
      }

      .host-event-status--other {
        background: color-mix(in srgb, #f59e0b 16%, white);
        color: #b45309;
      }

      .host-event-card--locked {
        border-style: dashed;
      }

      .host-event-card__hint {
        display: block;
        margin-top: 0.35rem;
        font-size: 0.68rem;
        font-weight: 600;
        color: #b45309;
      }

      .host-event-card__check {
        display: flex;
        height: 1.35rem;
        width: 1.35rem;
        flex-shrink: 0;
        align-items: center;
        justify-content: center;
        border-radius: 9999px;
        border: 1px solid var(--color-hairline);
        background: white;
        color: transparent;
        transition:
          border-color 0.15s ease,
          background-color 0.15s ease,
          color 0.15s ease;
      }

      .host-event-card--selected .host-event-card__check {
        border-color: var(--color-brand-teal);
        background: var(--color-brand-teal);
        color: white;
      }

      .host-assigned-events {
        display: flex;
        flex-wrap: wrap;
        gap: 0.35rem;
        max-width: 18rem;
      }

      .host-assigned-chip {
        display: inline-flex;
        max-width: 100%;
        align-items: center;
        gap: 0.3rem;
        border-radius: 9999px;
        border: 1px solid color-mix(in srgb, var(--color-brand-teal) 22%, transparent);
        background: color-mix(in srgb, var(--color-brand-teal) 8%, white);
        padding: 0.2rem 0.55rem;
        font-size: 0.72rem;
        font-weight: 600;
        color: var(--color-brand-teal-dark);
      }

      .host-assigned-chip span {
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
      }

      .host-picker-toolbar {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        justify-content: space-between;
        gap: 0.75rem;
        margin-bottom: 0.75rem;
      }

      .host-picker-count {
        font-size: 0.75rem;
        font-weight: 600;
        color: var(--color-brand-teal-dark);
      }
    `
  ],
  template: `
    <div class="admin-page flex w-full flex-col gap-8">
      <header class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <div class="page-header-badge mb-3">
            <lucide-angular [img]="icons.Users" [size]="12"></lucide-angular>
            <span>Équipe d'accueil</span>
          </div>
          <h1 class="text-2xl font-bold tracking-tight text-text-primary sm:text-3xl">Hôtes</h1>
          <p class="mt-1 max-w-2xl text-sm text-text-secondary">
            Invitez des hôtes pour valider les billets sur place via l'application mobile.
          </p>
        </div>
        <app-ui-button (clicked)="openCreateModal()">
          <lucide-angular [img]="icons.Plus" [size]="16"></lucide-angular>
          Inviter un hôte
        </app-ui-button>
      </header>

      @if (loading()) {
        <app-ui-skeleton height="360px" rounded="2xl" />
      } @else {
        <section class="admin-bento-tile">
          <div class="mb-4 flex flex-wrap items-end justify-between gap-3">
            <div>
              <p class="admin-bento-eyebrow">Équipe</p>
              <h2 class="admin-bento-title">{{ hosts().length }} hôte(s)</h2>
            </div>
            <app-ui-input
              class="w-full min-w-[220px] sm:w-72"
              type="search"
              placeholder="Rechercher…"
              [leadingIcon]="icons.Search"
              [ngModel]="searchQuery()"
              (ngModelChange)="onSearchChange($event)"
            />
          </div>

          @if (filteredHosts().length === 0) {
            <app-ui-empty-state
              title="Aucun hôte"
              description="Invitez un membre de votre équipe pour scanner les billets le jour J."
            />
          } @else {
            <div class="overflow-x-auto">
              <table class="w-full min-w-[720px] text-left text-sm">
                <thead>
                  <tr class="border-b border-border-subtle text-xs uppercase tracking-wide text-text-secondary">
                    <th class="px-3 py-3 font-semibold">Hôte</th>
                    <th class="px-3 py-3 font-semibold">Statut</th>
                    <th class="px-3 py-3 font-semibold">Événements</th>
                    <th class="px-3 py-3 font-semibold text-right">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  @for (host of pagedHosts(); track host.id) {
                    <tr class="border-b border-border-subtle/60">
                      <td class="px-3 py-4">
                        <p class="font-medium text-text-primary">{{ host.firstName }} {{ host.lastName }}</p>
                        <p class="text-text-secondary">{{ host.email }}</p>
                      </td>
                      <td class="px-3 py-4">
                        @if (host.invitationPending) {
                          <span class="rounded-full bg-amber-100 px-2.5 py-1 text-xs font-medium text-amber-800">
                            Invitation en attente
                          </span>
                        } @else if (host.status === 'ACTIVE') {
                          <span class="rounded-full bg-brand-teal/15 px-2.5 py-1 text-xs font-medium text-brand-teal-dark">
                            Actif
                          </span>
                        } @else {
                          <span class="rounded-full bg-surface-muted px-2.5 py-1 text-xs font-medium text-text-secondary">
                            Inactif
                          </span>
                        }
                      </td>
                      <td class="px-3 py-4">
                        @if (assignedEvents(host).length === 0) {
                          <span class="text-text-secondary">—</span>
                        } @else {
                          <div class="host-assigned-events">
                            @for (event of assignedEvents(host); track event.id) {
                              <span class="host-assigned-chip" [title]="event.title">
                                <lucide-angular [img]="icons.CalendarDays" [size]="11"></lucide-angular>
                                <span>{{ event.title }}</span>
                              </span>
                            }
                          </div>
                        }
                      </td>
                      <td class="px-3 py-4">
                        <div class="flex flex-wrap justify-end gap-2">
                          <app-ui-button size="sm" variant="secondary" (clicked)="openEditModal(host)">
                            <lucide-angular [img]="icons.Pencil" [size]="14"></lucide-angular>
                            Modifier
                          </app-ui-button>
                          <app-ui-button size="sm" variant="secondary" (clicked)="openAssignmentsModal(host)">
                            Événements
                          </app-ui-button>
                          @if (host.invitationPending) {
                            <app-ui-button size="sm" variant="secondary" (clicked)="resendInvitation(host)">
                              <lucide-angular [img]="icons.Mail" [size]="14"></lucide-angular>
                              Renvoyer
                            </app-ui-button>
                          }
                          @if (host.status === 'ACTIVE') {
                            <app-ui-button size="sm" variant="secondary" (clicked)="deactivateHost(host)">
                              Désactiver
                            </app-ui-button>
                          } @else if (!host.invitationPending) {
                            <app-ui-button size="sm" variant="secondary" (clicked)="reactivateHost(host)">
                              Réactiver
                            </app-ui-button>
                          }
                          <app-ui-button size="sm" variant="danger" (clicked)="deleteHost(host)">
                            <lucide-angular [img]="icons.Trash2" [size]="14"></lucide-angular>
                            Supprimer
                          </app-ui-button>
                        </div>
                      </td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
            <app-list-pagination
              [page]="page()"
              [pageSize]="pageSize"
              [total]="filteredHosts().length"
              (pageChange)="page.set($event)"
            />
          }
        </section>
      }
    </div>

    <app-ui-modal [open]="createModalOpen()" title="Inviter un hôte" size="lg" (close)="closeCreateModal()">
      <form [formGroup]="createForm" class="flex flex-col gap-4" (ngSubmit)="submitCreate()">
        <div class="grid gap-4 sm:grid-cols-2">
          <app-ui-input label="Prénom" formControlName="firstName" />
          <app-ui-input label="Nom" formControlName="lastName" />
        </div>
        <app-ui-input label="E-mail" type="email" formControlName="email" />
        <div>
          <div class="host-picker-toolbar">
            <div>
              <p class="text-sm font-medium text-text-primary">Événements assignés</p>
              <p class="mt-1 text-xs text-text-secondary">Seuls les événements publiés ou complets sont éligibles.</p>
            </div>
            @if (selectedCreateEventIds().length > 0) {
              <span class="host-picker-count">
                {{ selectedCreateEventIds().length }} sélectionné(s)
              </span>
            }
          </div>
          @if (assignableEvents().length === 0) {
            <p class="text-sm text-text-secondary">Aucun événement publié disponible.</p>
          } @else {
            <app-ui-input
              class="mb-3"
              type="search"
              placeholder="Filtrer les événements…"
              [leadingIcon]="icons.Search"
              [ngModel]="createEventSearch()"
              (ngModelChange)="createEventSearch.set($event)"
              [ngModelOptions]="{ standalone: true }"
            />
            <div class="host-event-picker">
              @for (event of filteredAssignableEvents(createEventSearch()); track event.id) {
                <button
                  type="button"
                  class="host-event-card"
                  [class.host-event-card--selected]="selectedCreateEventIds().includes(event.id)"
                  (click)="toggleCreateEvent(event.id)"
                >
                  <span class="host-event-card__icon">
                    <lucide-angular [img]="icons.CalendarDays" [size]="16"></lucide-angular>
                  </span>
                  <span class="host-event-card__body">
                    <span class="host-event-card__title">{{ event.title }}</span>
                    <span class="host-event-card__meta">
                      <span class="host-event-card__meta-item">
                        <lucide-angular [img]="icons.MapPin" [size]="11"></lucide-angular>
                        {{ event.city }}
                      </span>
                      <span>{{ formatEventDate(event.startAt) }}</span>
                      <span
                        class="host-event-status"
                        [class.host-event-status--publie]="event.status === 'PUBLIE'"
                        [class.host-event-status--complet]="event.status === 'COMPLET'"
                      >
                        {{ eventStatusLabel(event.status) }}
                      </span>
                    </span>
                  </span>
                  <span class="host-event-card__check">
                    <lucide-angular [img]="icons.Check" [size]="12"></lucide-angular>
                  </span>
                </button>
              }
            </div>
          }
        </div>
        <div class="flex justify-end gap-2 pt-2">
          <app-ui-button type="button" variant="secondary" (clicked)="closeCreateModal()">Annuler</app-ui-button>
          <app-ui-button type="submit" [loading]="saving()" [disabled]="assignableEvents().length === 0">
            Envoyer l'invitation
          </app-ui-button>
        </div>
      </form>
    </app-ui-modal>

    <app-ui-modal [open]="editModalOpen()" title="Modifier l'hôte" (close)="closeEditModal()">
      <form [formGroup]="editForm" class="flex flex-col gap-4" (ngSubmit)="submitEdit()">
        <div class="grid gap-4 sm:grid-cols-2">
          <app-ui-input label="Prénom" formControlName="firstName" />
          <app-ui-input label="Nom" formControlName="lastName" />
        </div>
        <app-ui-input label="E-mail" type="email" formControlName="email" />
        <p class="text-xs text-text-secondary">
          Si l'e-mail change et que l'invitation est encore en attente, un nouveau lien d'activation sera envoyé.
        </p>
        <div class="flex justify-end gap-2 pt-2">
          <app-ui-button type="button" variant="secondary" (clicked)="closeEditModal()">Annuler</app-ui-button>
          <app-ui-button type="submit" [loading]="saving()">Enregistrer</app-ui-button>
        </div>
      </form>
    </app-ui-modal>

    <app-ui-modal
      [open]="assignmentsModalOpen()"
      title="Événements assignés"
      size="lg"
      (close)="closeAssignmentsModal()"
    >
      @if (editingHost(); as host) {
        <p class="mb-4 text-sm text-text-secondary">
          {{ host.firstName }} {{ host.lastName }} — {{ host.email }}
        </p>
        <div class="host-picker-toolbar">
          <p class="text-xs text-text-secondary">Cliquez sur un événement pour l'ajouter ou le retirer.</p>
          <span class="host-picker-count">{{ selectedAssignmentEventIds().length }} sélectionné(s)</span>
        </div>
        <app-ui-input
          class="mb-3"
          type="search"
          placeholder="Filtrer les événements…"
          [leadingIcon]="icons.Search"
          [ngModel]="assignmentEventSearch()"
          (ngModelChange)="assignmentEventSearch.set($event)"
        />
        <div class="host-event-picker">
          @for (event of filteredAssignmentPickerEvents(); track event.id) {
            <button
              type="button"
              class="host-event-card"
              [class.host-event-card--selected]="selectedAssignmentEventIds().includes(event.id)"
              [class.host-event-card--locked]="!isAssignableStatus(event.status)"
              (click)="toggleAssignmentEvent(event.id)"
            >
              <span class="host-event-card__icon">
                <lucide-angular [img]="icons.CalendarDays" [size]="16"></lucide-angular>
              </span>
              <span class="host-event-card__body">
                <span class="host-event-card__title">{{ event.title }}</span>
                <span class="host-event-card__meta">
                  <span class="host-event-card__meta-item">
                    <lucide-angular [img]="icons.MapPin" [size]="11"></lucide-angular>
                    {{ event.city }}
                  </span>
                  <span>{{ formatEventDate(event.startAt) }}</span>
                  <span
                    class="host-event-status"
                    [class.host-event-status--publie]="event.status === 'PUBLIE'"
                    [class.host-event-status--complet]="event.status === 'COMPLET'"
                    [class.host-event-status--other]="!isAssignableStatus(event.status)"
                  >
                    {{ eventStatusLabel(event.status) }}
                  </span>
                </span>
                @if (!isAssignableStatus(event.status)) {
                  <span class="host-event-card__hint">Déjà assigné — décochez pour retirer</span>
                }
              </span>
              <span class="host-event-card__check">
                <lucide-angular [img]="icons.Check" [size]="12"></lucide-angular>
              </span>
            </button>
          }
        </div>
        <div class="mt-4 flex justify-end gap-2">
          <app-ui-button type="button" variant="secondary" (clicked)="closeAssignmentsModal()">Annuler</app-ui-button>
          <app-ui-button [loading]="saving()" (clicked)="submitAssignments()">Enregistrer</app-ui-button>
        </div>
      }
    </app-ui-modal>
  `
})
export class OrganizerHostsPage implements OnInit {
  private readonly hostService = inject(HostService);
  private readonly eventService = inject(EventService);
  private readonly authStore = inject(AuthStore);
  private readonly toast = inject(ToastService);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly fb = inject(FormBuilder);

  protected readonly icons = { Users, Plus, Search, Mail, CalendarDays, UserCheck, MapPin, Check, Pencil, Trash2 };

  protected readonly loading = signal(true);
  protected readonly saving = signal(false);
  protected readonly hosts = signal<Host[]>([]);
  protected readonly events = signal<Event[]>([]);
  protected readonly searchQuery = signal('');
  protected readonly page = signal(0);
  protected readonly pageSize = 10;
  protected readonly createEventSearch = signal('');
  protected readonly assignmentEventSearch = signal('');

  protected readonly createModalOpen = signal(false);
  protected readonly editModalOpen = signal(false);
  protected readonly assignmentsModalOpen = signal(false);
  protected readonly editingHost = signal<Host | null>(null);
  protected readonly profileHost = signal<Host | null>(null);
  protected readonly selectedCreateEventIds = signal<string[]>([]);
  protected readonly selectedAssignmentEventIds = signal<string[]>([]);

  protected readonly createForm = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]]
  });

  protected readonly editForm = this.fb.nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]]
  });

  protected readonly assignableEvents = computed(() =>
    this.events().filter((e) => e.status === 'PUBLIE' || e.status === 'COMPLET')
  );

  /** Assignable events + currently selected assigned events (even if status changed). */
  protected readonly assignmentPickerEvents = computed(() => {
    const assignable = this.assignableEvents();
    const assignableIds = new Set(assignable.map((e) => e.id));
    const extras = this.selectedAssignmentEventIds()
      .filter((id) => !assignableIds.has(id))
      .map((id) => this.events().find((e) => e.id === id))
      .filter((event): event is Event => event != null);
    return [...extras, ...assignable];
  });

  protected filteredAssignmentPickerEvents(): Event[] {
    const q = this.assignmentEventSearch().trim().toLowerCase();
    const events = this.assignmentPickerEvents();
    if (!q) return events;
    return events.filter(
      (event) =>
        event.title.toLowerCase().includes(q) ||
        event.city.toLowerCase().includes(q) ||
        this.eventStatusLabel(event.status).toLowerCase().includes(q)
    );
  }

  protected isAssignableStatus(status: Event['status']): boolean {
    return status === 'PUBLIE' || status === 'COMPLET';
  }

  protected readonly filteredHosts = computed(() => {
    const q = this.searchQuery().trim().toLowerCase();
    if (!q) return this.hosts();
    return this.hosts().filter(
      (h) =>
        h.firstName.toLowerCase().includes(q) ||
        h.lastName.toLowerCase().includes(q) ||
        h.email.toLowerCase().includes(q)
    );
  });

  protected readonly pagedHosts = computed(() =>
    slicePage(this.filteredHosts(), this.page(), this.pageSize)
  );

  ngOnInit(): void {
    this.loadData();
  }

  protected onSearchChange(value: string): void {
    this.searchQuery.set(value);
    this.page.set(0);
  }

  protected assignedEvents(host: Host): Event[] {
    return host.assignedEventIds
      .map((id) => this.events().find((e) => e.id === id))
      .filter((event): event is Event => event != null);
  }

  protected filteredAssignableEvents(query: string): Event[] {
    const q = query.trim().toLowerCase();
    const events = this.assignableEvents();
    if (!q) return events;
    return events.filter(
      (event) =>
        event.title.toLowerCase().includes(q) ||
        event.city.toLowerCase().includes(q) ||
        this.eventStatusLabel(event.status).toLowerCase().includes(q)
    );
  }

  protected formatEventDate(iso: string): string {
    return new Date(iso).toLocaleDateString('fr-FR', {
      day: '2-digit',
      month: 'short',
      year: 'numeric'
    });
  }

  protected eventStatusLabel(status: Event['status']): string {
    switch (status) {
      case 'PUBLIE':
        return 'Publié';
      case 'COMPLET':
        return 'Complet';
      case 'BROUILLON':
        return 'Brouillon';
      case 'EN_REVISION':
        return 'En révision';
      case 'ANNULE':
        return 'Annulé';
      case 'ARCHIVE':
        return 'Archivé';
      default:
        return status;
    }
  }

  protected openCreateModal(): void {
    this.createForm.reset({ firstName: '', lastName: '', email: '' });
    this.selectedCreateEventIds.set([]);
    this.createEventSearch.set('');
    this.createModalOpen.set(true);
  }

  protected closeCreateModal(): void {
    this.createModalOpen.set(false);
  }

  protected openEditModal(host: Host): void {
    this.profileHost.set(host);
    this.editForm.reset({
      firstName: host.firstName,
      lastName: host.lastName,
      email: host.email
    });
    this.editModalOpen.set(true);
  }

  protected closeEditModal(): void {
    this.editModalOpen.set(false);
    this.profileHost.set(null);
  }

  protected openAssignmentsModal(host: Host): void {
    this.editingHost.set(host);
    this.selectedAssignmentEventIds.set([...host.assignedEventIds]);
    this.assignmentEventSearch.set('');
    this.assignmentsModalOpen.set(true);
    this.ensureAssignedEventsLoaded(host.assignedEventIds);
  }

  /** Load assigned events missing from the organizer page so they appear for unassign. */
  private ensureAssignedEventsLoaded(assignedIds: string[]): void {
    const known = new Set(this.events().map((e) => e.id));
    const missing = assignedIds.filter((id) => !known.has(id));
    if (missing.length === 0) return;

    forkJoin(
      missing.map((id) =>
        this.eventService.getById(id).pipe(catchError(() => of(null)))
      )
    ).subscribe((fetched) => {
      const extras = fetched.filter((event): event is Event => event != null);
      if (extras.length === 0) return;
      this.events.update((list) => {
        const ids = new Set(list.map((e) => e.id));
        return [...list, ...extras.filter((e) => !ids.has(e.id))];
      });
    });
  }

  protected closeAssignmentsModal(): void {
    this.assignmentsModalOpen.set(false);
    this.editingHost.set(null);
  }

  protected toggleCreateEvent(eventId: string): void {
    const current = this.selectedCreateEventIds();
    this.selectedCreateEventIds.set(
      current.includes(eventId) ? current.filter((id) => id !== eventId) : [...current, eventId]
    );
  }

  protected toggleAssignmentEvent(eventId: string): void {
    const current = this.selectedAssignmentEventIds();
    this.selectedAssignmentEventIds.set(
      current.includes(eventId) ? current.filter((id) => id !== eventId) : [...current, eventId]
    );
  }

  protected submitCreate(): void {
    this.createForm.markAllAsTouched();
    if (this.createForm.invalid) return;
    if (this.selectedCreateEventIds().length === 0) {
      this.toast.error('Sélectionnez au moins un événement.');
      return;
    }

    this.saving.set(true);
    const value = this.createForm.getRawValue();
    this.hostService
      .create({
        firstName: value.firstName.trim(),
        lastName: value.lastName.trim(),
        email: value.email.trim(),
        eventIds: this.selectedCreateEventIds()
      })
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (host) => {
          this.hosts.update((list) => [host, ...list]);
          this.closeCreateModal();
          this.toast.success('Invitation envoyée par e-mail.');
        },
        error: (error: HttpErrorResponse) => {
          this.toast.error(extractErrorMessage(error, "Impossible d'inviter cet hôte."));
        }
      });
  }

  protected submitEdit(): void {
    this.editForm.markAllAsTouched();
    if (this.editForm.invalid) return;
    const host = this.profileHost();
    if (!host) return;

    this.saving.set(true);
    const value = this.editForm.getRawValue();
    this.hostService
      .update(host.id, {
        firstName: value.firstName.trim(),
        lastName: value.lastName.trim(),
        email: value.email.trim()
      })
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (updated) => {
          this.hosts.update((list) => list.map((h) => (h.id === updated.id ? updated : h)));
          this.closeEditModal();
          this.toast.success('Informations mises à jour.');
        },
        error: (error: HttpErrorResponse) => {
          this.toast.error(extractErrorMessage(error, 'Impossible de modifier cet hôte.'));
        }
      });
  }

  protected submitAssignments(): void {
    const host = this.editingHost();
    if (!host) return;

    this.saving.set(true);
    this.hostService
      .updateAssignments(host.id, { eventIds: this.selectedAssignmentEventIds() })
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (updated) => {
          this.hosts.update((list) => list.map((h) => (h.id === updated.id ? updated : h)));
          this.closeAssignmentsModal();
          this.toast.success('Assignations mises à jour.');
        },
        error: (error: HttpErrorResponse) => {
          this.toast.error(extractErrorMessage(error, 'Impossible de mettre à jour les assignations.'));
        }
      });
  }

  protected resendInvitation(host: Host): void {
    this.hostService.resendInvitation(host.id).subscribe({
      next: () => this.toast.success('Invitation renvoyée.'),
      error: (error: HttpErrorResponse) => {
        this.toast.error(extractErrorMessage(error, "Impossible de renvoyer l'invitation."));
      }
    });
  }

  protected deleteHost(host: Host): void {
    void this.confirmDialog
      .confirm({
        title: 'Supprimer cet hôte ?',
        message: `${host.firstName} ${host.lastName} sera définitivement retiré de votre équipe. Cette action est irréversible.`,
        confirmLabel: 'Supprimer',
        tone: 'danger'
      })
      .then((ok) => {
        if (!ok) return;
        this.hostService.delete(host.id).subscribe({
          next: () => {
            this.hosts.update((list) => list.filter((h) => h.id !== host.id));
            this.toast.success('Hôte supprimé.');
          },
          error: (error: HttpErrorResponse) => {
            this.toast.error(extractErrorMessage(error, 'Impossible de supprimer cet hôte.'));
          }
        });
      });
  }

  protected deactivateHost(host: Host): void {
    void this.confirmDialog
      .confirm({
        title: 'Désactiver cet hôte ?',
        message: `${host.firstName} ${host.lastName} ne pourra plus se connecter ni scanner de billets.`,
        confirmLabel: 'Désactiver',
        tone: 'danger'
      })
      .then((ok) => {
        if (!ok) return;
        this.hostService.updateStatus(host.id, { status: 'INACTIVE' }).subscribe({
          next: (updated) => {
            this.hosts.update((list) => list.map((h) => (h.id === updated.id ? updated : h)));
            this.toast.success('Hôte désactivé.');
          },
          error: (error: HttpErrorResponse) => {
            this.toast.error(extractErrorMessage(error, 'Impossible de désactiver cet hôte.'));
          }
        });
      });
  }

  protected reactivateHost(host: Host): void {
    this.hostService.updateStatus(host.id, { status: 'ACTIVE' }).subscribe({
      next: (updated) => {
        this.hosts.update((list) => list.map((h) => (h.id === updated.id ? updated : h)));
        this.toast.success('Hôte réactivé.');
      },
      error: (error: HttpErrorResponse) => {
        this.toast.error(extractErrorMessage(error, 'Impossible de réactiver cet hôte.'));
      }
    });
  }

  private loadData(): void {
    const organizerId = this.authStore.user()?.id;
    if (!organizerId) {
      this.loading.set(false);
      return;
    }

    this.loading.set(true);
    this.eventService.getByOrganizer(organizerId, { page: 0, size: 100 }).subscribe({
      next: (page) => this.events.set(page.content),
      error: () => this.events.set([])
    });

    this.hostService
      .list()
      .pipe(finalize(() => this.loading.set(false)))
      .subscribe({
        next: (hosts) => this.hosts.set(hosts),
        error: (error: HttpErrorResponse) => {
          this.toast.error(extractErrorMessage(error, 'Impossible de charger les hôtes.'));
          this.hosts.set([]);
        }
      });
  }
}
