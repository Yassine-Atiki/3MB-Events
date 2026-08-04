import { ChangeDetectionStrategy, Component, computed, inject, OnDestroy, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import {
  Activity,
  ArrowUpRight,
  Banknote,
  Bell,
  CalendarDays,
  ChevronRight,
  LucideAngularModule,
  Plus,
  Ticket,
  TrendingUp,
  Trophy,
  Users
} from 'lucide-angular';
import { forkJoin, of, Subject, switchMap, timer } from 'rxjs';
import { catchError, takeUntil } from 'rxjs/operators';

import { EventService } from '../../core/api/event.service';
import { StatsService } from '../../core/api/stats.service';
import { TicketService } from '../../core/api/ticket.service';
import { AuthStore } from '../../core/auth/auth.store';
import { Event, OrganizerStats } from '../../core/models';
import { AdminAreaChartComponent } from '../../shared/admin/admin-area-chart.component';
import { ButtonComponent } from '../../shared/ui/button/button.component';
import { EmptyStateComponent } from '../../shared/ui/empty-state/empty-state.component';
import { SkeletonComponent } from '../../shared/ui/skeleton/skeleton.component';
import { MonoCounterComponent } from '../../shared/organizer/mono-counter.component';
import { OccupancyArcComponent } from '../../shared/organizer/occupancy-arc.component';
import { OccupancyService } from '../../shared/organizer/occupancy.service';
import { ProgramRowComponent } from '../../shared/organizer/program-row.component';
import { SparklineComponent } from '../../shared/organizer/sparkline.component';
import { buildUrgencyList } from '../../shared/organizer/urgency.util';

@Component({
  selector: 'app-organizer-dashboard-page',
  changeDetection: ChangeDetectionStrategy.OnPush,
  standalone: true,
  imports: [
    RouterLink,
    LucideAngularModule,
    ButtonComponent,
    EmptyStateComponent,
    SkeletonComponent,
    OccupancyArcComponent,
    SparklineComponent,
    ProgramRowComponent,
    MonoCounterComponent,
    AdminAreaChartComponent
  ],
  template: `
    <div class="organizer-page flex w-full flex-col gap-8">
      <header class="flex flex-col gap-4 xl:flex-row xl:items-end xl:justify-between">
        <div>
          <div class="organizer-studio-badge mb-3">
            <lucide-angular [img]="icons.CalendarDays" [size]="12"></lucide-angular>
            <span>Studio organisateur</span>
          </div>
          <h1 class="text-2xl font-bold tracking-tight text-text-primary sm:text-3xl">
            Bonjour, {{ authStore.user()?.firstName }}
          </h1>
          <p class="mt-1 max-w-2xl text-sm text-text-secondary">
            Votre journée événementielle — occupation live, revenus et programme priorisé.
          </p>
        </div>
        <div class="flex flex-wrap items-center gap-2">
          <a routerLink="/organisateur/evenements" class="organizer-quick-chip">
            Mes événements
            <lucide-angular [img]="icons.ArrowUpRight" [size]="14"></lucide-angular>
          </a>
          <a routerLink="/organisateur/evenements/nouveau">
            <app-ui-button>
              <lucide-angular [img]="icons.Plus" [size]="16"></lucide-angular>
              Nouvel événement
            </app-ui-button>
          </a>
        </div>
      </header>

      @if (loading()) {
        <div class="grid gap-4 xl:grid-cols-12">
          <app-ui-skeleton class="xl:col-span-12" height="120px" rounded="2xl" />
          <app-ui-skeleton class="xl:col-span-7" height="340px" rounded="2xl" />
          <app-ui-skeleton class="xl:col-span-5" height="340px" rounded="2xl" />
          <app-ui-skeleton class="xl:col-span-4" height="200px" rounded="2xl" />
          <app-ui-skeleton class="xl:col-span-4" height="200px" rounded="2xl" />
          <app-ui-skeleton class="xl:col-span-4" height="200px" rounded="2xl" />
        </div>
      } @else if (stats(); as s) {
        <section class="organizer-studio-hero">
          <div class="organizer-studio-hero-grid">
            <article class="organizer-studio-metric">
              <div class="organizer-studio-metric-icon">
                <lucide-angular [img]="icons.Banknote" [size]="17"></lucide-angular>
              </div>
              <div class="min-w-0">
                <p class="organizer-studio-metric-label">Revenus cumulés</p>
                <p class="organizer-studio-metric-value">{{ formatAmount(s.totalRevenue) }}</p>
                <p class="organizer-studio-metric-chip">MAD · {{ revenueGrowthLabel() }}</p>
              </div>
            </article>

            <article class="organizer-studio-metric">
              <div class="organizer-studio-metric-icon">
                <lucide-angular [img]="icons.Users" [size]="17"></lucide-angular>
              </div>
              <div class="min-w-0">
                <p class="organizer-studio-metric-label">Inscriptions</p>
                <p class="organizer-studio-metric-value">{{ s.totalRegistrations }}</p>
                <p class="organizer-studio-metric-chip">{{ s.totalEvents }} événements</p>
              </div>
            </article>

            <article class="organizer-studio-metric">
              <div class="organizer-studio-metric-icon">
                <lucide-angular [img]="icons.Ticket" [size]="17"></lucide-angular>
              </div>
              <div class="min-w-0">
                <p class="organizer-studio-metric-label">Billets vendus</p>
                <p class="organizer-studio-metric-value">{{ s.totalTicketsSold }}</p>
                <p class="organizer-studio-metric-chip">inscriptions payées</p>
              </div>
            </article>

            <article class="organizer-studio-metric">
              <div class="organizer-studio-metric-icon">
                <lucide-angular [img]="icons.CalendarDays" [size]="17"></lucide-angular>
              </div>
              <div class="min-w-0">
                <p class="organizer-studio-metric-label">À venir</p>
                <p class="organizer-studio-metric-value">{{ upcomingCount() }}</p>
                <p class="organizer-studio-metric-chip">programmés</p>
              </div>
            </article>
          </div>
        </section>

        <div class="grid gap-4 xl:grid-cols-12">
          @if (todayEvent(); as event) {
            <section class="organizer-live-stage xl:col-span-7">
              @if (event.coverImageUrl) {
                <div class="organizer-live-stage-cover" [style.background-image]="'url(' + event.coverImageUrl + ')'"></div>
              }
              <div class="organizer-live-stage-scrim"></div>
              <div class="organizer-live-stage-body">
                <div class="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    @if (isLiveNow()) {
                      <span class="organizer-live-badge">
                        <span class="organizer-live-badge-dot" aria-hidden="true"></span>
                        Aujourd'hui · En direct
                      </span>
                    } @else {
                      <span class="organizer-live-badge organizer-live-badge--idle">
                        Aujourd'hui
                      </span>
                    }
                    <h2 class="mt-3 text-xl font-bold tracking-tight sm:text-2xl">{{ event.title }}</h2>
                    <p class="mt-1 text-sm text-white/75">
                      {{ formatTime(event.startAt) }} · {{ event.city }}
                    </p>
                  </div>
                </div>

                <div class="mt-auto flex flex-col items-center gap-5 pt-8 sm:flex-row sm:justify-center sm:gap-10">
                  <app-occupancy-arc
                    [current]="liveScanned()"
                    [max]="liveEntryMax()"
                    [size]="188"
                    [strokeWidth]="11"
                    [showRatio]="true"
                    label="Entrées validées"
                    accent="#7BDAC2"
                    track="rgba(255,255,255,0.14)"
                  />
                  <div class="text-center sm:text-left">
                    <app-mono-counter [value]="liveScanned()" size="xl" />
                    <p class="mt-1 font-mono text-sm tabular-nums text-white/70">
                      / {{ liveEntryMax() }} entrées validées
                    </p>
                    <p class="mt-3 max-w-xs text-xs leading-relaxed text-white/55">
                      Compteur mis à jour automatiquement — validation des entrées via l'app mobile organisateur.
                    </p>
                  </div>
                </div>
              </div>
            </section>
          } @else {
            <section class="organizer-live-stage-empty xl:col-span-7">
              <div class="flex h-14 w-14 items-center justify-center rounded-2xl bg-brand-teal/10 text-brand-teal-dark">
                <lucide-angular [img]="icons.CalendarDays" [size]="24"></lucide-angular>
              </div>
              <p class="mt-4 text-base font-semibold text-text-primary">Aucun événement aujourd'hui</p>
              <p class="mt-1 max-w-md text-sm text-text-secondary">
                Le plateau live s'active automatiquement le jour J. En attendant, consultez votre programme ou créez un
                nouvel événement.
              </p>
              <a routerLink="/organisateur/evenements/nouveau" class="mt-5">
                <app-ui-button size="sm">Planifier un événement</app-ui-button>
              </a>
            </section>
          }

          <section class="organizer-panel organizer-panel--chart xl:col-span-5">
            <div class="flex items-start justify-between gap-3">
              <div>
                <p class="organizer-panel-eyebrow">Performance</p>
                <h2 class="organizer-panel-title">Courbe des revenus</h2>
                <p class="organizer-panel-subtitle">6 derniers mois</p>
              </div>
              <app-sparkline [values]="revenueSparkline()" [width]="88" [height]="32" color="#53B29A" />
            </div>
            <div class="mt-5 h-52">
              <app-admin-area-chart
                [points]="s.revenueOverTime"
                [showLabels]="true"
                color="#53B29A"
                valueSuffix="MAD"
                ariaLabel="Évolution des revenus sur 6 mois"
              />
            </div>
            <div class="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-3 lg:grid-cols-6">
              @for (point of s.revenueOverTime; track point.label) {
                <div class="rounded-lg border border-hairline bg-organizer-bg px-2 py-1.5 text-center">
                  <p class="font-mono text-xs font-semibold tabular-nums text-text-primary">{{ formatCompact(point.value) }}</p>
                  <p class="mt-0.5 text-[10px] font-semibold tracking-wide text-text-secondary">{{ point.label }}</p>
                </div>
              }
            </div>
          </section>

          <section class="organizer-panel organizer-insight-panel xl:col-span-4">
            <div class="flex items-start justify-between gap-3">
              <div>
                <p class="organizer-panel-eyebrow">Alertes</p>
                <h2 class="organizer-panel-title">À traiter</h2>
                <p class="organizer-panel-subtitle">Signal fort du mois</p>
              </div>
              <span class="organizer-insight-icon" aria-hidden="true">
                <lucide-angular [img]="icons.Bell" [size]="16"></lucide-angular>
              </span>
            </div>

            <div class="organizer-insight-hero mt-5">
              <div class="min-w-0">
                <p class="organizer-insight-kicker">Inscriptions récentes</p>
                <app-mono-counter class="mt-2 block" [value]="recentRegistrations()" size="xl" />
                <p class="mt-2 text-xs text-text-secondary">sur le mois en cours</p>
              </div>
              <app-sparkline
                class="shrink-0 self-end"
                [values]="registrationSparkline()"
                [width]="96"
                [height]="40"
                color="#2B8A72"
                ariaLabel="Tendance inscriptions"
              />
            </div>

            <div class="organizer-insight-meta mt-4">
              <div class="organizer-insight-chip">
                <span class="organizer-insight-chip-label">vs mois précédent</span>
                <span
                  class="organizer-insight-chip-value"
                  [class.organizer-insight-chip-value--up]="registrationGrowthDelta() > 0"
                  [class.organizer-insight-chip-value--down]="registrationGrowthDelta() < 0"
                >
                  {{ registrationGrowthLabel() }}
                </span>
              </div>
              <div class="organizer-insight-chip">
                <span class="organizer-insight-chip-label">Pic {{ peakRegistrationMonth() }}</span>
                <span class="organizer-insight-chip-value">{{ peakRegistrationValue() }}</span>
              </div>
            </div>

            <a routerLink="/organisateur/evenements" class="organizer-insight-link mt-auto">
              Voir les événements
              <lucide-angular [img]="icons.ChevronRight" [size]="14"></lucide-angular>
            </a>
          </section>

          <section class="organizer-panel organizer-insight-panel organizer-insight-panel--bars organizer-panel--chart xl:col-span-4">
            <div class="flex items-start justify-between gap-3">
              <div>
                <p class="organizer-panel-eyebrow">Tendance</p>
                <h2 class="organizer-panel-title">Inscriptions</h2>
                <p class="organizer-panel-subtitle">Flux mensuel · histogramme</p>
              </div>
              <span class="organizer-insight-icon organizer-insight-icon--bars" aria-hidden="true">
                <lucide-angular [img]="icons.Activity" [size]="16"></lucide-angular>
              </span>
            </div>

            <div class="organizer-insight-statline mt-4">
              <div>
                <p class="organizer-insight-kicker">Ce mois</p>
                <p class="organizer-insight-statline-value">{{ recentRegistrations() }}</p>
              </div>
              <span
                class="organizer-insight-growth organizer-insight-growth--bars"
                [class.organizer-insight-growth--up]="registrationGrowthDelta() > 0"
                [class.organizer-insight-growth--down]="registrationGrowthDelta() < 0"
              >
                <lucide-angular [img]="icons.TrendingUp" [size]="13"></lucide-angular>
                {{ registrationGrowthLabel() }}
              </span>
            </div>

            <div
              class="organizer-bar-chart mt-4"
              role="img"
              aria-label="Histogramme des inscriptions sur 6 mois"
              [style.--bar-count]="registrationBars().length || 1"
              (mouseleave)="hoveredBarLabel.set(null)"
              (pointerleave)="hoveredBarLabel.set(null)"
            >
              @for (bar of registrationBars(); track bar.label) {
                <div
                  class="organizer-bar-chart-col"
                  [class.organizer-bar-chart-col--active]="hoveredBarLabel() === bar.label"
                  (mouseenter)="hoveredBarLabel.set(bar.label)"
                  (mouseleave)="hoveredBarLabel.set(null)"
                  (pointerenter)="hoveredBarLabel.set(bar.label)"
                  (pointerleave)="hoveredBarLabel.set(null)"
                  (focus)="hoveredBarLabel.set(bar.label)"
                  (blur)="hoveredBarLabel.set(null)"
                  tabindex="0"
                  role="button"
                  [attr.aria-label]="bar.label + ' : ' + bar.value + ' inscriptions'"
                >
                  <span class="organizer-bar-chart-value">{{ bar.value }}</span>
                  <div class="organizer-bar-chart-track">
                    <div
                      class="organizer-bar-chart-fill"
                      [class.organizer-bar-chart-fill--peak]="bar.isPeak"
                      [class.organizer-bar-chart-fill--current]="bar.isCurrent"
                      [style.height.%]="bar.heightPct"
                    ></div>
                    @if (hoveredBarLabel() === bar.label) {
                      <div class="organizer-bar-chart-tooltip">
                        <p class="organizer-bar-chart-tooltip-label">{{ bar.label }}</p>
                        <p class="organizer-bar-chart-tooltip-value">{{ bar.value }} inscriptions</p>
                      </div>
                    }
                  </div>
                  <span class="organizer-bar-chart-label">{{ bar.shortLabel }}</span>
                </div>
              }
            </div>
          </section>

          <section class="organizer-panel organizer-insight-panel organizer-leaderboard xl:col-span-4">
            <div class="flex items-start justify-between gap-3">
              <div>
                <p class="organizer-panel-eyebrow">Classement</p>
                <h2 class="organizer-panel-title">Top événements</h2>
                <p class="organizer-panel-subtitle">Par inscriptions</p>
              </div>
              <span class="organizer-leaderboard-badge" aria-hidden="true">
                <lucide-angular [img]="icons.Trophy" [size]="15"></lucide-angular>
              </span>
            </div>

            @if (s.topEvents.length === 0) {
              <p class="mt-4 text-sm text-text-secondary">Aucune donnée pour l'instant.</p>
            } @else {
              <ol class="organizer-lb-list">
                @for (item of s.topEvents.slice(0, 3); track item.eventId; let i = $index) {
                  <li>
                    <a
                      class="organizer-lb-row"
                      [class.organizer-lb-row--lead]="i === 0"
                      [routerLink]="['/organisateur/evenements', item.eventId, 'statistiques']"
                    >
                      <span
                        class="organizer-lb-medal"
                        [class.organizer-lb-medal--gold]="i === 0"
                        [class.organizer-lb-medal--silver]="i === 1"
                        [class.organizer-lb-medal--bronze]="i === 2"
                      >{{ i + 1 }}</span>
                      <div class="organizer-lb-main">
                        <div class="organizer-lb-line">
                          <p class="organizer-lb-title" [title]="item.title">{{ item.title }}</p>
                          <span class="organizer-lb-count">{{ item.registrations }}</span>
                        </div>
                        <div class="organizer-lb-track">
                          <div
                            class="organizer-lb-fill"
                            [style.width.%]="topEventWidth(item.registrations)"
                          ></div>
                        </div>
                      </div>
                    </a>
                  </li>
                }
              </ol>
            }
          </section>
        </div>

        <section class="min-w-0">
          <div class="mb-4 flex flex-wrap items-end justify-between gap-3">
            <div>
              <p class="organizer-panel-eyebrow">Agenda</p>
              <h2 class="organizer-panel-title">Programme priorisé</h2>
              <p class="organizer-panel-subtitle">Les dates les plus urgentes et les taux de remplissage les plus bas</p>
            </div>
            <a
              routerLink="/organisateur/evenements"
              class="organizer-quick-chip"
            >
              Tous les événements
              <lucide-angular [img]="icons.ChevronRight" [size]="14"></lucide-angular>
            </a>
          </div>

          @if (timelineEvents().length === 0) {
            <app-ui-empty-state
              title="Aucun événement"
              description="Créez votre premier événement pour le voir apparaître ici."
            >
              <lucide-angular icon [img]="icons.TrendingUp" [size]="22"></lucide-angular>
            </app-ui-empty-state>
          } @else {
            <div class="organizer-program-track">
              @for (event of timelineEvents(); track event.id) {
                <app-program-row
                  [title]="event.title"
                  [subtitle]="event.city"
                  [dateIso]="event.startAt"
                  [status]="event.status"
                  [occupied]="occupancyFor(event.id)"
                  [capacity]="event.capacity"
                  [link]="['/organisateur/evenements', event.id, 'modifier']"
                />
              }
            </div>
          }
        </section>
      }
    </div>
  `
})
export class OrganizerDashboardPage implements OnDestroy {
  private readonly eventService = inject(EventService);
  private readonly statsService = inject(StatsService);
  private readonly occupancyService = inject(OccupancyService);
  private readonly ticketService = inject(TicketService);
  protected readonly authStore = inject(AuthStore);

  protected readonly icons = {
    Plus,
    CalendarDays,
    TrendingUp,
    ChevronRight,
    ArrowUpRight,
    Banknote,
    Users,
    Ticket,
    Bell,
    Activity,
    Trophy
  };

  protected readonly loading = signal(true);
  protected readonly stats = signal<OrganizerStats | null>(null);
  protected readonly events = signal<Event[]>([]);
  protected readonly occupancyByEvent = signal<Record<string, number>>({});
  protected readonly liveScanned = signal(0);
  protected readonly liveIssued = signal(0);
  protected readonly hoveredBarLabel = signal<string | null>(null);

  private readonly destroy$ = new Subject<void>();

  protected readonly revenueSparkline = computed(() =>
    (this.stats()?.revenueOverTime ?? []).map((point) => point.value)
  );

  protected readonly registrationSparkline = computed(() =>
    (this.stats()?.registrationsOverTime ?? []).map((point) => point.value)
  );

  protected readonly registrationBars = computed(() => {
    const points = this.stats()?.registrationsOverTime ?? [];
    if (points.length === 0) return [];
    const max = Math.max(1, ...points.map((p) => p.value));
    const peakValue = Math.max(...points.map((p) => p.value));
    const lastIndex = points.length - 1;
    return points.map((point, index) => {
      const parts = point.label.trim().split(/\s+/);
      const shortLabel =
        parts.length >= 2 && /^\d{4}$/.test(parts[parts.length - 1])
          ? parts.slice(0, -1).join(' ')
          : point.label;
      return {
        label: point.label,
        shortLabel,
        value: point.value,
        heightPct: Math.max(8, Math.round((point.value / max) * 100)),
        isPeak: point.value === peakValue && peakValue > 0,
        isCurrent: index === lastIndex
      };
    });
  });

  protected readonly registrationGrowthDelta = computed(() => {
    const points = this.stats()?.registrationsOverTime ?? [];
    if (points.length < 2) return 0;
    const prev = points[points.length - 2].value;
    const last = points[points.length - 1].value;
    if (prev === 0) return last > 0 ? 100 : 0;
    return Math.round(((last - prev) / prev) * 100);
  });

  protected readonly peakRegistration = computed(() => {
    const points = this.stats()?.registrationsOverTime ?? [];
    if (points.length === 0) return { label: '—', value: 0 };
    return points.reduce((best, point) => (point.value > best.value ? point : best), points[0]);
  });

  protected readonly upcomingCount = computed(() => {
    const now = Date.now();
    return this.events().filter(
      (event) => new Date(event.startAt).getTime() >= now && event.status !== 'ANNULE'
    ).length;
  });

  protected readonly todayEvent = computed(() => this.findTodayEvent(this.events()));

  protected readonly liveEntryMax = computed(() => {
    const event = this.todayEvent();
    if (!event) return 100;
    const issued = this.liveIssued();
    return Math.max(event.capacity || 0, issued, 1);
  });

  protected readonly isLiveNow = computed(() => {
    const event = this.todayEvent();
    if (!event) return false;
    const now = Date.now();
    const start = new Date(event.startAt).getTime();
    const end = new Date(event.endAt).getTime();
    return now >= start && now <= end;
  });

  protected readonly timelineEvents = computed(() =>
    buildUrgencyList(
      this.events().filter((e) => e.status !== 'ARCHIVE' && e.status !== 'ANNULE'),
      this.occupancyByEvent()
    ).map((item) => item.event)
  );

  protected readonly topEventMax = computed(() => {
    const top = this.stats()?.topEvents ?? [];
    return Math.max(1, ...top.map((item) => item.registrations));
  });


  constructor() {
    const organizerId = this.authStore.user()?.id;
    if (!organizerId) {
      this.loading.set(false);
      return;
    }

    forkJoin({
      stats: this.statsService.getOrganizerStats(organizerId),
      events: this.eventService.getByOrganizer(organizerId, { page: 0, size: 100 })
    }).subscribe({
      next: ({ stats, events }) => {
        this.stats.set(stats);
        this.events.set(events.content);

        this.occupancyService.forEvents(events.content.map((e) => e.id)).subscribe((occupancy) => {
          this.occupancyByEvent.set(occupancy);
        });

        const today = this.findTodayEvent(events.content);
        if (today) {
          this.startScanStatsPolling(today.id);
        }

        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }

  ngOnDestroy(): void {
    this.destroy$.next();
    this.destroy$.complete();
  }

  protected occupancyFor(eventId: string): number {
    return this.occupancyByEvent()[eventId] ?? 0;
  }

  protected topEventWidth(registrations: number): number {
    return Math.round((registrations / this.topEventMax()) * 100);
  }


  protected recentRegistrations(): number {
    const points = this.stats()?.registrationsOverTime ?? [];
    return points[points.length - 1]?.value ?? 0;
  }

  protected registrationGrowthLabel(): string {
    const delta = this.registrationGrowthDelta();
    if (delta === 0) return 'stable';
    return delta > 0 ? `+${delta} %` : `${delta} %`;
  }

  protected peakRegistrationMonth(): string {
    return this.peakRegistration().label;
  }

  protected peakRegistrationValue(): number {
    return this.peakRegistration().value;
  }

  protected revenueGrowthLabel(): string {
    const points = this.stats()?.revenueOverTime ?? [];
    if (points.length < 2) return 'stable';
    const prev = points[points.length - 2].value;
    const last = points[points.length - 1].value;
    if (prev === 0) return last > 0 ? '+100 %' : 'stable';
    const delta = Math.round(((last - prev) / prev) * 100);
    if (delta === 0) return 'stable';
    return delta > 0 ? `+${delta} %` : `${delta} %`;
  }

  protected formatTime(iso: string): string {
    return new Intl.DateTimeFormat('fr-FR', { hour: '2-digit', minute: '2-digit' }).format(new Date(iso));
  }

  protected formatAmount(amount: number): string {
    return new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 }).format(amount);
  }

  protected formatCompact(amount: number): string {
    if (amount >= 1000) return `${Math.round(amount / 1000)}k`;
    return String(amount);
  }

  private findTodayEvent(events: Event[]): Event | null {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const tomorrow = new Date(today);
    tomorrow.setDate(tomorrow.getDate() + 1);
    const eligible = events.filter(
      (event) => event.status !== 'ANNULE' && event.status !== 'ARCHIVE'
    );

    const liveNow = eligible.find((event) => {
      const start = new Date(event.startAt).getTime();
      const end = new Date(event.endAt).getTime();
      const now = Date.now();
      return now >= start && now <= end;
    });
    if (liveNow) return liveNow;

    return (
      eligible.find((event) => {
        const start = new Date(event.startAt);
        return start >= today && start < tomorrow;
      }) ?? null
    );
  }

  private startScanStatsPolling(eventId: string): void {
    timer(0, 10_000)
      .pipe(
        takeUntil(this.destroy$),
        switchMap(() =>
          this.ticketService.getScanStats(eventId).pipe(
            catchError(() => of(null))
          )
        )
      )
      .subscribe((stats) => {
        if (!stats) return;
        this.liveScanned.set(stats.scanned);
        this.liveIssued.set(stats.issued);
      });
  }
}
