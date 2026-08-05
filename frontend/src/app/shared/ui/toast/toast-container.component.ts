import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Crown, LucideAngularModule, X } from 'lucide-angular';

import { ToastService, ToastType } from './toast.service';

@Component({
  selector: 'app-ui-toast-container',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [LucideAngularModule],
  templateUrl: './toast-container.component.html'
})
export class ToastContainerComponent {
  private readonly toastService = inject(ToastService);

  protected readonly toasts = this.toastService.toasts;
  protected readonly icons = { Crown, X };

  protected dismiss(id: number): void {
    this.toastService.dismiss(id);
  }

  protected toastClasses(type: ToastType): string {
    switch (type) {
      case 'success':
        return 'ui-toast ui-toast--success';
      case 'error':
        return 'ui-toast ui-toast--error';
      case 'vip':
        return 'ui-toast ui-toast--vip';
      default:
        return 'ui-toast ui-toast--info';
    }
  }
}
