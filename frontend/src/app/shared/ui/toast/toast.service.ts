import { Injectable, signal } from '@angular/core';

export type ToastType = 'success' | 'error' | 'info' | 'vip';

export interface ToastMessage {
  id: number;
  type: ToastType;
  message: string;
  durationMs: number;
  /** Structured VIP/VVIP door alert (optional). */
  title?: string;
  detail?: string;
  kind?: 'VIP' | 'VVIP';
  participantName?: string;
  eventTitle?: string;
  ticketTypeName?: string;
}

export interface VipToastInput {
  kind: 'VIP' | 'VVIP';
  participantName: string;
  eventTitle: string;
  ticketTypeName: string;
  durationMs?: number;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  private readonly lastId = signal(0);
  private readonly _toasts = signal<ToastMessage[]>([]);

  readonly toasts = this._toasts.asReadonly();

  success(message: string, durationMs = 4000): number {
    return this.push({ type: 'success', message, durationMs });
  }

  error(message: string, durationMs = 5000): number {
    return this.push({ type: 'error', message, durationMs });
  }

  info(message: string, durationMs = 4000): number {
    return this.push({ type: 'info', message, durationMs });
  }

  /** Door VIP/VVIP check-in — rich toast for the organizer shell. */
  vip(input: VipToastInput): number {
    const kind = input.kind === 'VVIP' ? 'VVIP' : 'VIP';
    const name = input.participantName.trim() || 'Participant';
    const ticket = input.ticketTypeName.trim() || kind;
    const eventTitle = input.eventTitle.trim() || 'Événement';
    return this.push({
      type: 'vip',
      kind,
      title: `${kind} à l’entrée`,
      participantName: name,
      ticketTypeName: ticket,
      eventTitle,
      detail: `${name} · ${ticket} · ${eventTitle}`,
      message: `${kind} — ${name}`,
      durationMs: input.durationMs ?? 9000
    });
  }

  dismiss(id: number): void {
    this._toasts.update((toasts) => toasts.filter((toast) => toast.id !== id));
  }

  clear(): void {
    this._toasts.set([]);
  }

  private push(
    input: Omit<ToastMessage, 'id' | 'message'> & { message: string; type: ToastType }
  ): number {
    const id = this.lastId() + 1;
    this.lastId.set(id);
    const toast: ToastMessage = {
      ...input,
      id,
      message: sanitizeToastMessage(input.message)
    };
    this._toasts.update((toasts) => [...toasts, toast]);

    if (toast.durationMs > 0) {
      setTimeout(() => this.dismiss(id), toast.durationMs);
    }

    return id;
  }
}

/** Strip decorative leading/trailing symbols (✓ ✗ ✕ …) so toasts show plain text only. */
function sanitizeToastMessage(message: string): string {
  return message
    .replace(/^[\s✓✔✅✗✘✖✕×•·ℹℹ️]+/u, '')
    .replace(/[\s✓✔✅✗✘✖✕×•·ℹℹ️]+$/u, '')
    .replace(/\s{2,}/g, ' ')
    .trim();
}
