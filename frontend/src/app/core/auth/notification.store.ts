import { computed } from '@angular/core';
import { patchState, signalStore, withComputed, withMethods, withState } from '@ngrx/signals';

export type NotificationKind = 'VIP' | 'VVIP' | 'INFO';

export interface Notification {
  id: string;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
  kind?: NotificationKind;
  participantName?: string;
  eventTitle?: string;
  ticketTypeName?: string;
}

export type AddNotificationInput = Pick<Notification, 'title' | 'message'> &
  Partial<
    Pick<
      Notification,
      'id' | 'read' | 'createdAt' | 'kind' | 'participantName' | 'eventTitle' | 'ticketTypeName'
    >
  >;

interface NotificationState {
  notifications: Notification[];
}

const initialState: NotificationState = {
  notifications: []
};

export const NotificationStore = signalStore(
  { providedIn: 'root' },
  withState(initialState),
  withComputed(({ notifications }) => ({
    unreadCount: computed(() => notifications().filter((notification) => !notification.read).length)
  })),
  withMethods((store) => ({
    add(input: AddNotificationInput): void {
      const notification: Notification = {
        id: input.id ?? crypto.randomUUID(),
        title: input.title,
        message: input.message,
        read: input.read ?? false,
        createdAt: input.createdAt ?? new Date().toISOString(),
        kind: input.kind,
        participantName: input.participantName,
        eventTitle: input.eventTitle,
        ticketTypeName: input.ticketTypeName
      };
      patchState(store, { notifications: [notification, ...store.notifications()].slice(0, 40) });
    },
    markRead(id: string): void {
      patchState(store, {
        notifications: store.notifications().map((notification) =>
          notification.id === id ? { ...notification, read: true } : notification
        )
      });
    },
    markAllRead(): void {
      patchState(store, {
        notifications: store.notifications().map((notification) => ({ ...notification, read: true }))
      });
    },
    remove(id: string): void {
      patchState(store, {
        notifications: store.notifications().filter((notification) => notification.id !== id)
      });
    },
    clear(): void {
      patchState(store, { notifications: [] });
    }
  }))
);
