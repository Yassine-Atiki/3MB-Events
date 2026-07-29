import { Injectable, signal } from '@angular/core';

/**
 * Global page spinner for route transitions (content not yet ready).
 * Reference-counted; hide is immediate when the last show() is released.
 */
@Injectable({ providedIn: 'root' })
export class PageLoaderService {
  private readonly depth = signal(0);

  readonly visible = signal(false);

  show(): void {
    this.depth.update((n) => n + 1);
    this.visible.set(true);
  }

  hide(): void {
    this.depth.update((n) => Math.max(0, n - 1));
    if (this.depth() === 0) {
      this.visible.set(false);
    }
  }

  /** Force-hide (navigation cancelled / error). */
  reset(): void {
    this.depth.set(0);
    this.visible.set(false);
  }
}
