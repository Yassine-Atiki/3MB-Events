import { DestroyRef, Injectable, NgZone, inject } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { Client, IMessage } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { combineLatest, distinctUntilChanged, map } from 'rxjs';

import { AuthStore } from '../auth/auth.store';
import { NotificationStore } from '../auth/notification.store';
import { ToastService } from '../../shared/ui/toast/toast.service';

export interface VipCheckInNotification {
  eventId: string;
  eventTitle: string;
  participantFirstName: string;
  participantLastName: string;
  ticketTypeName: string;
  kind: 'VIP' | 'VVIP';
  checkedInAt: string;
}

/**
 * Keeps an authenticated STOMP connection for organizers and surfaces VIP/VVIP
 * door check-ins as toasts + bell notifications.
 *
 * Uses SockJS so production still works when the host TLS proxy strips WebSocket
 * Upgrade headers (native wss://…/ws → HTTP 400).
 */
@Injectable({ providedIn: 'root' })
export class VipCheckInRealtimeService {
  private readonly authStore = inject(AuthStore);
  private readonly notificationStore = inject(NotificationStore);
  private readonly toast = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly ngZone = inject(NgZone);

  private client: Client | null = null;
  private started = false;

  /** Call once from the organizer/admin shell. */
  start(): void {
    if (this.started) {
      return;
    }
    this.started = true;

    combineLatest([
      toObservable(this.authStore.sessionReady),
      toObservable(this.authStore.user),
      toObservable(this.authStore.accessToken)
    ])
      .pipe(
        map(([ready, user, token]) => ({
          ready,
          token,
          userId: user?.id ?? null,
          role: user?.role ?? null
        })),
        distinctUntilChanged(
          (a, b) =>
            a.ready === b.ready && a.token === b.token && a.userId === b.userId && a.role === b.role
        ),
        takeUntilDestroyed(this.destroyRef)
      )
      .subscribe(({ ready, token, userId, role }) => {
        if (ready && token && userId && role === 'ORGANIZER') {
          this.connect(token, userId);
        } else {
          this.disconnect();
        }
      });
  }

  private connect(accessToken: string, organizerId: string): void {
    this.disconnect();

    const sockJsUrl = resolveSockJsUrl();
    const client = new Client({
      // SockJS: try WebSocket, then HTTP xhr (skip iframe — blocked by X-Frame-Options: DENY).
      webSocketFactory: () =>
        new SockJS(sockJsUrl, undefined, {
          transports: ['websocket', 'xhr-streaming', 'xhr-polling']
        }) as WebSocket,
      connectHeaders: {
        Authorization: `Bearer ${accessToken}`
      },
      reconnectDelay: 4000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        const destination = `/topic/organizer.${organizerId}.vip-checkins`;
        client.subscribe(destination, (message) => this.onMessage(message));
        console.info('[VIP realtime] connected', sockJsUrl, '→', destination);
      },
      onStompError: (frame) => {
        console.warn('[VIP realtime] STOMP error', frame.headers['message'], frame.body);
      },
      onWebSocketError: (event) => {
        console.warn('[VIP realtime] WebSocket error', event);
      },
      onDisconnect: () => {
        console.info('[VIP realtime] disconnected');
      }
    });

    this.client = client;
    client.activate();
  }

  private disconnect(): void {
    if (!this.client) {
      return;
    }
    try {
      void this.client.deactivate();
    } catch {
      /* ignore */
    }
    this.client = null;
  }

  private onMessage(message: IMessage): void {
    if (!message.body) {
      return;
    }
    let payload: VipCheckInNotification;
    try {
      payload = JSON.parse(message.body) as VipCheckInNotification;
    } catch {
      console.warn('[VIP realtime] invalid payload', message.body);
      return;
    }

    const name = [payload.participantFirstName, payload.participantLastName]
      .filter(Boolean)
      .join(' ')
      .trim() || 'Participant';
    const kindLabel = payload.kind === 'VVIP' ? 'VVIP' : 'VIP';
    const title = `${kindLabel} présent`;
    const detail = `${name} · ${payload.ticketTypeName || kindLabel} · ${payload.eventTitle}`;

    // STOMP callbacks run outside Angular; force UI updates for toast + bell.
    this.ngZone.run(() => {
      this.toast.info(`${title} — ${detail}`, 8000);
      this.notificationStore.add({
        title,
        message: detail
      });
    });
  }
}

/** HTTP(S) base URL for SockJS (not ws://). Proxied by Angular / nginx as /ws. */
function resolveSockJsUrl(): string {
  if (typeof window === 'undefined') {
    return 'http://localhost:8080/ws';
  }
  return `${window.location.protocol}//${window.location.host}/ws`;
}
