import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';

import { ChartPoint } from '../../core/models';

interface ChartNode {
  label: string;
  shortLabel: string;
  value: number;
  x: number;
  y: number;
}

@Component({
  selector: 'app-admin-area-chart',
  changeDetection: ChangeDetectionStrategy.OnPush,
  standalone: true,
  host: { class: 'admin-area-chart-host block h-full w-full' },
  template: `
    <div
      class="admin-area-chart-root"
      (mouseleave)="clearHover()"
      (pointerleave)="clearHover()"
    >
      <svg
        class="block h-full w-full"
        [attr.viewBox]="'0 0 ' + width + ' ' + height"
        preserveAspectRatio="xMidYMid meet"
        role="img"
        [attr.aria-label]="ariaLabel()"
        (mouseleave)="clearHover()"
      >
        <defs>
          <linearGradient [attr.id]="gradientId" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" [attr.stop-color]="color()" stop-opacity="0.42" />
            <stop offset="100%" [attr.stop-color]="color()" stop-opacity="0.02" />
          </linearGradient>
          <linearGradient [attr.id]="lineGradientId" x1="0" y1="0" x2="1" y2="0">
            <stop offset="0%" [attr.stop-color]="color()" stop-opacity="0.55" />
            <stop offset="100%" [attr.stop-color]="color()" stop-opacity="1" />
          </linearGradient>
        </defs>

        @if (areaPath()) {
          <path [attr.d]="areaPath()!" [attr.fill]="'url(#' + gradientId + ')'" />
          <path
            [attr.d]="linePath()!"
            fill="none"
            [attr.stroke]="'url(#' + lineGradientId + ')'"
            stroke-width="2.5"
            stroke-linecap="round"
            stroke-linejoin="round"
          />

          @if (activeNode(); as active) {
            <line
              [attr.x1]="active.x"
              [attr.x2]="active.x"
              [attr.y1]="padY"
              [attr.y2]="baselineY()"
              [attr.stroke]="color()"
              stroke-width="1.25"
              stroke-dasharray="3 4"
              opacity="0.45"
              pointer-events="none"
            />
          }

          @for (node of nodes(); track node.label) {
            <circle
              [attr.cx]="node.x"
              [attr.cy]="node.y"
              [attr.r]="activeLabel() === node.label ? 6 : 4"
              fill="white"
              [attr.stroke]="color()"
              [attr.stroke-width]="activeLabel() === node.label ? 2.5 : 2"
              pointer-events="none"
            />
            @if (showLabels()) {
              <text
                [attr.x]="node.x"
                [attr.y]="height - 6"
                text-anchor="middle"
                class="admin-area-chart-label"
                [class.admin-area-chart-label--active]="activeLabel() === node.label"
              >
                {{ node.shortLabel }}
              </text>
            }
            <!-- Larger invisible hit target for easier hover -->
            <circle
              [attr.cx]="node.x"
              [attr.cy]="node.y"
              r="16"
              fill="transparent"
              class="admin-area-chart-hit"
              (mouseenter)="setHover(node)"
              (mouseleave)="clearHover()"
              (pointerenter)="setHover(node)"
              (pointerleave)="clearHover()"
              (focus)="setHover(node)"
              (blur)="clearHover()"
              tabindex="0"
              role="button"
              [attr.aria-label]="tooltipText(node)"
            />
          }
        }
      </svg>

      @if (activeNode(); as tip) {
        <div
          class="admin-area-chart-tooltip"
          [class.admin-area-chart-tooltip--below]="tip.y < 48"
          [style.left.%]="(tip.x / width) * 100"
          [style.top.%]="(tip.y / height) * 100"
          [style.--tip-accent]="color()"
        >
          <p class="admin-area-chart-tooltip-label">{{ tip.label }}</p>
          <p class="admin-area-chart-tooltip-value">{{ formatValue(tip.value) }}</p>
        </div>
      }
    </div>
  `
})
export class AdminAreaChartComponent {
  readonly points = input<ChartPoint[]>([]);
  readonly color = input('#53B29A');
  readonly ariaLabel = input('Courbe de tendance');
  /** When true, draws short month/period labels on the X-axis. */
  readonly showLabels = input(false);
  /** Optional unit suffix shown in the tooltip (e.g. MAD). */
  readonly valueSuffix = input('');

  protected readonly width = 560;
  protected readonly height = 180;
  protected readonly padX = 28;
  protected readonly padY = 16;
  protected readonly labelBand = 28;

  private static nextId = 0;
  protected readonly gradientId = `admin-area-fill-${AdminAreaChartComponent.nextId}`;
  protected readonly lineGradientId = `admin-area-line-${AdminAreaChartComponent.nextId++}`;

  protected readonly activeLabel = signal<string | null>(null);

  private readonly normalized = computed(() => {
    const pts = this.points();
    if (pts.length === 0) return [] as ChartNode[];
    const max = Math.max(1, ...pts.map((p) => p.value));
    const min = Math.min(...pts.map((p) => p.value));
    const range = max - min || 1;
    const bottomPad = this.showLabels() ? this.padY + this.labelBand : this.padY;
    const innerW = this.width - this.padX * 2;
    const innerH = this.height - this.padY - bottomPad;
    const step = pts.length <= 1 ? 0 : innerW / (pts.length - 1);

    return pts.map((point, index) => ({
      label: point.label,
      shortLabel: shortenAxisLabel(point.label),
      value: point.value,
      x: this.padX + index * step,
      y: this.padY + innerH - ((point.value - min) / range) * innerH
    }));
  });

  protected readonly nodes = computed(() => this.normalized());

  protected readonly activeNode = computed(() => {
    const label = this.activeLabel();
    if (!label) return null;
    return this.normalized().find((node) => node.label === label) ?? null;
  });

  protected readonly baselineY = computed(() =>
    this.height - (this.showLabels() ? this.padY + this.labelBand : this.padY)
  );

  protected readonly linePath = computed(() => this.buildLine(this.normalized(), false));
  protected readonly areaPath = computed(() => {
    const nodes = this.normalized();
    if (nodes.length === 0) return null;
    const baseline = this.baselineY();
    const line = this.buildLine(nodes, false);
    const last = nodes[nodes.length - 1];
    const first = nodes[0];
    return `${line} L ${last.x} ${baseline} L ${first.x} ${baseline} Z`;
  });

  protected setHover(node: ChartNode): void {
    this.activeLabel.set(node.label);
  }

  protected clearHover(): void {
    this.activeLabel.set(null);
  }

  protected formatValue(value: number): string {
    const formatted = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 }).format(value);
    const suffix = this.valueSuffix().trim();
    return suffix ? `${formatted} ${suffix}` : formatted;
  }

  protected tooltipText(node: ChartNode): string {
    return `${node.label} : ${this.formatValue(node.value)}`;
  }

  private buildLine(nodes: Array<{ x: number; y: number }>, closed: boolean): string {
    if (nodes.length === 0) return '';
    if (nodes.length === 1) return `M ${nodes[0].x} ${nodes[0].y}`;

    let path = `M ${nodes[0].x} ${nodes[0].y}`;
    for (let i = 1; i < nodes.length; i++) {
      const prev = nodes[i - 1];
      const curr = nodes[i];
      const cx = (prev.x + curr.x) / 2;
      path += ` C ${cx} ${prev.y}, ${cx} ${curr.y}, ${curr.x} ${curr.y}`;
    }
    return closed ? `${path} Z` : path;
  }
}

/** Prefer month token for axis: "Févr. 2026" → "Févr." */
function shortenAxisLabel(label: string): string {
  const trimmed = label.trim();
  if (!trimmed) return trimmed;
  const parts = trimmed.split(/\s+/);
  if (parts.length >= 2 && /^\d{4}$/.test(parts[parts.length - 1])) {
    return parts.slice(0, -1).join(' ');
  }
  return trimmed.length > 8 ? `${trimmed.slice(0, 7)}…` : trimmed;
}
