import { DestroyRef, Injectable, NgZone, inject } from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { combineLatest, distinctUntilChanged, map } from 'rxjs';

import { environment } from '../../../environments/environment';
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
 * Organizer VIP/VVIP door alerts via Server-Sent Events
 * ({@code GET /api/organizer/vip-checkins/stream}).
 */
@Injectable({ providedIn: 'root' })
export class VipCheckInRealtimeService {
  private readonly authStore = inject(AuthStore);
  private readonly notificationStore = inject(NotificationStore);
  private readonly toast = inject(ToastService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly ngZone = inject(NgZone);

  private started = false;
  private abort: AbortController | null = null;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;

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
          this.connect(token);
        } else {
          this.disconnect();
        }
      });
  }

  private connect(accessToken: string): void {
    this.disconnect();

    const abort = new AbortController();
    this.abort = abort;
    const url = `${environment.apiUrl}/organizer/vip-checkins/stream`;

    void this.readStream(url, accessToken, abort).catch((err: unknown) => {
      if (abort.signal.aborted) {
        return;
      }
      console.warn('[VIP realtime] SSE error', err);
      this.scheduleReconnect(accessToken);
    });
  }

  private async readStream(url: string, accessToken: string, abort: AbortController): Promise<void> {
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        Authorization: `Bearer ${accessToken}`,
        Accept: 'text/event-stream'
      },
      signal: abort.signal,
      cache: 'no-store'
    });

    if (!response.ok || !response.body) {
      throw new Error(`SSE HTTP ${response.status}`);
    }

    console.info('[VIP realtime] SSE connected', url);

    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    let buffer = '';

    while (!abort.signal.aborted) {
      const { done, value } = await reader.read();
      if (done) {
        break;
      }
      buffer += decoder.decode(value, { stream: true });
      buffer = this.consumeSseBuffer(buffer);
    }

    if (!abort.signal.aborted) {
      throw new Error('SSE stream closed');
    }
  }

  /** Parse complete SSE events from the buffer; return the remainder. */
  private consumeSseBuffer(buffer: string): string {
    const parts = buffer.split('\n\n');
    const rest = parts.pop() ?? '';
    for (const raw of parts) {
      const event = parseSseEvent(raw);
      if (event?.event === 'vip-checkin' && event.data) {
        this.onVipPayload(event.data);
      }
    }
    return rest;
  }

  private onVipPayload(rawJson: string): void {
    let payload: VipCheckInNotification;
    try {
      payload = JSON.parse(rawJson) as VipCheckInNotification;
    } catch {
      console.warn('[VIP realtime] invalid SSE payload', rawJson);
      return;
    }

    const name = [payload.participantFirstName, payload.participantLastName]
      .filter(Boolean)
      .join(' ')
      .trim() || 'Participant';
    const kindLabel = payload.kind === 'VVIP' ? 'VVIP' : 'VIP';
    const ticket = payload.ticketTypeName?.trim() || kindLabel;
    const eventTitle = payload.eventTitle?.trim() || 'Événement';

    this.ngZone.run(() => {
      this.toast.vip({
        kind: kindLabel,
        participantName: name,
        ticketTypeName: ticket,
        eventTitle,
        durationMs: 9000
      });
      this.notificationStore.add({
        kind: kindLabel,
        title: `${kindLabel} à l’entrée`,
        message: `${name} · ${ticket} · ${eventTitle}`,
        participantName: name,
        ticketTypeName: ticket,
        eventTitle
      });
    });
  }

  private scheduleReconnect(accessToken: string): void {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
    }
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null;
      if (this.authStore.accessToken() === accessToken && this.authStore.user()?.role === 'ORGANIZER') {
        this.connect(accessToken);
      }
    }, 4000);
  }

  private disconnect(): void {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
      this.reconnectTimer = null;
    }
    if (this.abort) {
      this.abort.abort();
      this.abort = null;
    }
  }
}

function parseSseEvent(raw: string): { event: string; data: string } | null {
  let event = 'message';
  const dataLines: string[] = [];
  for (const line of raw.split('\n')) {
    if (line.startsWith(':') || line.trim() === '') {
      continue;
    }
    if (line.startsWith('event:')) {
      event = line.slice(6).trim();
    } else if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).trim());
    }
  }
  if (dataLines.length === 0) {
    return null;
  }
  return { event, data: dataLines.join('\n') };
}
