import { ChangeDetectionStrategy, Component, computed, DestroyRef, ElementRef, HostListener, NgZone, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs/operators';
import {
  Bell,
  Building2,
  CalendarDays,
  ChartColumn,
  ChevronDown,
  Crown,
  FolderTree,
  LayoutDashboard,
  LogOut,
  LucideAngularModule,
  Menu,
  ScrollText,
  Settings,
  UserCheck,
  Users
} from 'lucide-angular';

import { AuthStore } from '../../../core/auth/auth.store';
import { NotificationStore } from '../../../core/auth/notification.store';
import { VipCheckInRealtimeService } from '../../../core/realtime/vip-checkin-realtime.service';
import { AvatarComponent } from '../../ui/avatar/avatar.component';
import { ConfirmDialogComponent } from '../../ui/confirm-dialog/confirm-dialog.component';
import { ConfirmDialogService } from '../../ui/confirm-dialog/confirm-dialog.service';
import { ToastContainerComponent } from '../../ui/toast/toast-container.component';
import { IconRailComponent, ICON_RAIL_COLLAPSED_W, ICON_RAIL_EXPANDED_W, NavItem } from '../icon-rail/icon-rail.component';

const ROLE_HOME: Record<string, string> = {
  ORGANIZER: '/organisateur/tableau-de-bord',
  ADMIN: '/admin/tableau-de-bord'
};

@Component({
  selector: 'app-app-shell',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    RouterOutlet,
    RouterLink,
    LucideAngularModule,
    AvatarComponent,
    ToastContainerComponent,
    ConfirmDialogComponent,
    IconRailComponent
  ],
  templateUrl: './app-shell.component.html',
  styles: [
    `
      .app-shell-main {
        padding-left: 0;
      }
      @media (min-width: 1024px) {
        .app-shell-main {
          padding-left: var(--rail-reserve, 92px);
        }
      }
    `
  ]
})
export class AppShellComponent {
  protected readonly authStore = inject(AuthStore);
  protected readonly notificationStore = inject(NotificationStore);
  private readonly vipCheckInRealtime = inject(VipCheckInRealtimeService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private readonly ngZone = inject(NgZone);
  private readonly confirmDialog = inject(ConfirmDialogService);
  private readonly notificationsMenuRef = viewChild<ElementRef<HTMLElement>>('notificationsMenu');
  private readonly userMenuRef = viewChild<ElementRef<HTMLElement>>('userMenu');

  protected readonly notifOpen = signal(false);
  protected readonly userMenuOpen = signal(false);
  protected readonly mobileNavOpen = signal(false);
  protected readonly headerScrolled = signal(false);
  protected readonly currentUrl = signal(this.router.url);
  protected readonly railReserveWidth = signal(
    typeof localStorage !== 'undefined' && localStorage.getItem('3mb-icon-rail-pinned') === 'true'
      ? ICON_RAIL_EXPANDED_W
      : ICON_RAIL_COLLAPSED_W
  );

  protected readonly icons = { Bell, Crown, LogOut, Settings, Menu, ChevronDown };

  protected readonly user = this.authStore.user;

  protected readonly roleHome = computed(() => ROLE_HOME[this.user()?.role ?? ''] ?? '/');

  protected readonly roleLabel = computed(() => {
    switch (this.user()?.role) {
      case 'ORGANIZER':
        return 'Organisateur';
      case 'ADMIN':
        return 'Administrateur';
      default:
        return 'Compte';
    }
  });

  protected readonly profileLink = computed(() => {
    switch (this.user()?.role) {
      case 'ORGANIZER':
        return '/organisateur/profil';
      case 'ADMIN':
        return '/admin/profil';
      default:
        return '/403';
    }
  });

  /** VIP/VVIP door alerts — organizers only. */
  protected readonly showNotifications = computed(() => this.user()?.role === 'ORGANIZER');

  protected readonly navItems = computed<NavItem[]>(() => {
    switch (this.user()?.role) {
      case 'ORGANIZER':
        return [
          { label: 'Tableau de bord', path: '/organisateur/tableau-de-bord', icon: LayoutDashboard },
          { label: 'Mes événements', path: '/organisateur/evenements', icon: CalendarDays },
          { label: 'Hôtes', path: '/organisateur/hotes', icon: UserCheck },
          { label: 'Lieux', path: '/organisateur/lieux', icon: Building2 },
          { label: 'Catégories', path: '/organisateur/categories', icon: FolderTree }
        ];
      case 'ADMIN':
        return [
          { label: 'Tableau de bord', path: '/admin/tableau-de-bord', icon: LayoutDashboard },
          { label: 'Utilisateurs', path: '/admin/utilisateurs', icon: Users },
          { label: 'Journal', path: '/admin/journal', icon: ScrollText },
          { label: 'Rapports', path: '/admin/rapports', icon: ChartColumn }
        ];
      default:
        return [];
    }
  });

  protected readonly contextTitle = computed(() => {
    const url = this.currentUrl();
    const items = [...this.navItems()].sort((a, b) => b.path.length - a.path.length);
    const match = items.find((item) => url === item.path || url.startsWith(item.path + '/'));
    return match?.label ?? this.roleLabel();
  });

  constructor() {
    this.vipCheckInRealtime.start();

    this.router.events
      .pipe(
        filter((e) => e instanceof NavigationEnd),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe((e) => {
        this.currentUrl.set((e as NavigationEnd).urlAfterRedirects);
      });

    this.ngZone.runOutsideAngular(() => {
      let ticking = false;
      const onScroll = (): void => {
        if (ticking) return;
        ticking = true;
        requestAnimationFrame(() => {
          ticking = false;
          const scrolled = window.scrollY > 16;
          if (this.headerScrolled() === scrolled) return;
          this.ngZone.run(() => this.headerScrolled.set(scrolled));
        });
      };

      onScroll();
      window.addEventListener('scroll', onScroll, { passive: true });
      this.destroyRef.onDestroy(() => window.removeEventListener('scroll', onScroll));
    });
  }

  protected toggleMobileNav(): void {
    this.mobileNavOpen.update((open) => !open);
    this.userMenuOpen.set(false);
    this.notifOpen.set(false);
  }

  protected closeMobileNav(): void {
    this.mobileNavOpen.set(false);
  }

  protected onRailReserveWidth(width: number): void {
    this.railReserveWidth.set(width);
  }

  protected toggleNotifications(): void {
    this.notifOpen.update((open) => !open);
    this.userMenuOpen.set(false);
  }

  protected formatNotifTime(iso: string): string {
    const then = Date.parse(iso);
    if (!Number.isFinite(then)) return '';
    const deltaSec = Math.max(0, Math.round((Date.now() - then) / 1000));
    if (deltaSec < 45) return 'à l’instant';
    if (deltaSec < 3600) return `il y a ${Math.max(1, Math.round(deltaSec / 60))} min`;
    if (deltaSec < 86400) return `il y a ${Math.max(1, Math.round(deltaSec / 3600))} h`;
    return new Date(then).toLocaleDateString('fr-FR', { day: 'numeric', month: 'short' });
  }

  protected toggleUserMenu(): void {
    this.userMenuOpen.update((open) => !open);
    this.notifOpen.set(false);
  }

  protected closeUserMenu(): void {
    this.userMenuOpen.set(false);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as Node;

    if (this.userMenuOpen()) {
      const userMenu = this.userMenuRef()?.nativeElement;
      if (userMenu && !userMenu.contains(target)) {
        this.userMenuOpen.set(false);
      }
    }

    if (this.notifOpen()) {
      const notificationsMenu = this.notificationsMenuRef()?.nativeElement;
      if (notificationsMenu && !notificationsMenu.contains(target)) {
        this.notifOpen.set(false);
      }
    }
  }

  protected async logout(): Promise<void> {
    this.userMenuOpen.set(false);
    const confirmed = await this.confirmDialog.confirm({
      title: 'Se déconnecter ?',
      message: 'Vous allez quitter votre espace 3MB Events. Vous pourrez vous reconnecter à tout moment.',
      confirmLabel: 'Se déconnecter',
      cancelLabel: 'Rester connecté',
      tone: 'neutral'
    });
    if (!confirmed) return;

    this.authStore.logout();
    this.router.navigate(['/auth/connexion']);
  }
}
