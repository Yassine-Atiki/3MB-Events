import { ChangeDetectionStrategy, Component, inject } from '@angular/core';

import { PageLoaderService } from './page-loader.service';

@Component({
  selector: 'app-page-loader',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (loader.visible()) {
      <div class="page-spinner" role="status" aria-live="polite" aria-busy="true" aria-label="Chargement">
        <div class="page-spinner-backdrop"></div>
        <div class="page-spinner-ring" aria-hidden="true"></div>
      </div>
    }
  `,
  styles: `
    .page-spinner {
      position: fixed;
      inset: 0;
      z-index: 9999;
      display: grid;
      place-items: center;
      pointer-events: none;
    }

    .page-spinner-backdrop {
      position: absolute;
      inset: 0;
      background: color-mix(in srgb, var(--color-surface-light, #f4f7f9) 78%, white);
      backdrop-filter: blur(3px);
      -webkit-backdrop-filter: blur(3px);
      pointer-events: all;
    }

    .page-spinner-ring {
      position: relative;
      z-index: 1;
      width: 2.75rem;
      height: 2.75rem;
      border-radius: 999px;
      border: 3px solid color-mix(in srgb, var(--color-brand-teal, #53b29a) 22%, transparent);
      border-top-color: var(--color-brand-teal, #53b29a);
      border-right-color: var(--color-brand-teal-dark, #2b8a72);
      animation: page-spinner-rotate 0.7s linear infinite;
    }

    @keyframes page-spinner-rotate {
      to {
        transform: rotate(360deg);
      }
    }

    @media (prefers-reduced-motion: reduce) {
      .page-spinner-ring {
        animation-duration: 1.6s;
      }
    }
  `
})
export class PageLoaderComponent {
  protected readonly loader = inject(PageLoaderService);
}
