import { ChangeDetectionStrategy, Component, computed, input, output } from '@angular/core';
import { ChevronLeft, ChevronRight, LucideAngularModule } from 'lucide-angular';

import { ButtonComponent } from '../button/button.component';

@Component({
  selector: 'app-list-pagination',
  changeDetection: ChangeDetectionStrategy.OnPush,
  standalone: true,
  imports: [LucideAngularModule, ButtonComponent],
  template: `
    @if (totalPages() > 1) {
      <div class="mt-3 flex flex-wrap items-center justify-between gap-3 text-sm text-text-secondary">
        <span>
          {{ rangeLabel() }}
          · {{ total() }} au total
        </span>
        <div class="flex items-center gap-2">
          <app-ui-button
            size="sm"
            variant="secondary"
            [disabled]="page() <= 0"
            (clicked)="goTo(page() - 1)"
          >
            <lucide-angular [img]="icons.ChevronLeft" [size]="14"></lucide-angular>
            Précédent
          </app-ui-button>
          <span class="font-mono text-xs tabular-nums text-text-primary">
            {{ page() + 1 }} / {{ totalPages() }}
          </span>
          <app-ui-button
            size="sm"
            variant="secondary"
            [disabled]="page() + 1 >= totalPages()"
            (clicked)="goTo(page() + 1)"
          >
            Suivant
            <lucide-angular [img]="icons.ChevronRight" [size]="14"></lucide-angular>
          </app-ui-button>
        </div>
      </div>
    }
  `
})
export class ListPaginationComponent {
  readonly page = input(0);
  readonly pageSize = input(10);
  readonly total = input(0);
  readonly pageChange = output<number>();

  protected readonly icons = { ChevronLeft, ChevronRight };

  protected readonly totalPages = computed(() => {
    const total = this.total();
    const size = Math.max(1, this.pageSize());
    return total === 0 ? 0 : Math.ceil(total / size);
  });

  protected readonly rangeLabel = computed(() => {
    const total = this.total();
    if (total === 0) return '0';
    const size = Math.max(1, this.pageSize());
    const start = this.page() * size + 1;
    const end = Math.min(total, (this.page() + 1) * size);
    return `${start}–${end}`;
  });

  protected goTo(page: number): void {
    const max = Math.max(0, this.totalPages() - 1);
    const next = Math.min(Math.max(0, page), max);
    if (next !== this.page()) this.pageChange.emit(next);
  }
}

/** Slice a list for 0-based page index. */
export function slicePage<T>(items: T[], page: number, pageSize: number): T[] {
  const size = Math.max(1, pageSize);
  const start = Math.max(0, page) * size;
  return items.slice(start, start + size);
}
