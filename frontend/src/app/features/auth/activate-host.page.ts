import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, input, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { finalize } from 'rxjs';

import { AuthService } from '../../core/api/auth.service';
import { HostActivationInfo } from '../../core/models';
import { ButtonComponent } from '../../shared/ui/button/button.component';
import { InputComponent } from '../../shared/ui/input/input.component';
import { SkeletonComponent } from '../../shared/ui/skeleton/skeleton.component';
import { ToastService } from '../../shared/ui/toast/toast.service';
import { passwordsMatchValidator } from '../../shared/utils/validators';

@Component({
  selector: 'app-activate-host-page',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, ButtonComponent, InputComponent, SkeletonComponent],
  template: `
    <div class="mb-7 text-center">
      <h1 class="text-2xl font-bold tracking-tight text-text-primary">Activer votre compte hôte</h1>
      <p class="mt-2 text-sm text-text-secondary">
        Définissez votre mot de passe pour accéder à l'application mobile 3MB Events.
      </p>
    </div>

    @if (loadingInfo()) {
      <app-ui-skeleton height="180px" rounded="2xl" />
    } @else if (infoError()) {
      <div class="rounded-2xl border border-status-cancelled/20 bg-status-cancelled/8 p-5 text-center text-sm text-status-cancelled">
        {{ infoError() }}
      </div>
      <a routerLink="/auth/connexion" class="mt-6 block text-center text-sm text-brand-teal hover:underline">
        Retour à la connexion
      </a>
    } @else if (done()) {
      <div class="rounded-2xl border border-brand-teal/20 bg-brand-teal/8 p-5 text-center text-sm font-medium text-brand-teal-dark shadow-card">
        Compte activé avec succès. Connectez-vous sur l'application mobile avec votre e-mail et ce mot de passe.
      </div>
      <a routerLink="/auth/connexion" class="mt-6 block">
        <app-ui-button class="w-full">Aller à la connexion web</app-ui-button>
      </a>
    } @else if (info(); as hostInfo) {
      <div class="mb-5 rounded-2xl border border-border-subtle bg-surface-elevated p-4 text-sm">
        <p class="font-medium text-text-primary">{{ hostInfo.firstName }} {{ hostInfo.lastName }}</p>
        <p class="mt-1 text-text-secondary">{{ hostInfo.email }}</p>
        <p class="mt-2 text-text-secondary">Organisation : {{ hostInfo.organizationName }}</p>
      </div>

      <form [formGroup]="form" (ngSubmit)="submit()" class="flex flex-col gap-4">
        <app-ui-input
          label="Mot de passe"
          type="password"
          formControlName="password"
          [error]="form.controls.password.invalid && form.controls.password.touched ? '8 caractères minimum.' : undefined"
        />
        <app-ui-input
          label="Confirmer le mot de passe"
          type="password"
          formControlName="confirmPassword"
          [error]="form.errors?.['passwordsMismatch'] && form.controls.confirmPassword.touched ? 'Les mots de passe ne correspondent pas.' : undefined"
        />
        <app-ui-button type="submit" [loading]="submitting()" class="mt-2">Activer mon compte</app-ui-button>
      </form>
    }
  `
})
export class ActivateHostPage implements OnInit {
  readonly token = input<string>('');

  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly toast = inject(ToastService);
  private readonly router = inject(Router);

  protected readonly loadingInfo = signal(true);
  protected readonly submitting = signal(false);
  protected readonly done = signal(false);
  protected readonly info = signal<HostActivationInfo | null>(null);
  protected readonly infoError = signal<string | null>(null);

  protected readonly form = this.fb.nonNullable.group(
    {
      password: ['', [Validators.required, Validators.minLength(8)]],
      confirmPassword: ['', [Validators.required]]
    },
    { validators: passwordsMatchValidator('password', 'confirmPassword') }
  );

  ngOnInit(): void {
    this.authService.getHostActivationInfo(this.token()).subscribe({
      next: (data) => {
        this.info.set(data);
        this.loadingInfo.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.infoError.set(
          (error.error as { message?: string } | null)?.message ?? 'Lien invalide ou expiré.'
        );
        this.loadingInfo.set(false);
      }
    });
  }

  protected submit(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid) return;

    this.submitting.set(true);
    this.authService
      .activateHost(this.token(), this.form.getRawValue().password)
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: () => {
          this.done.set(true);
          setTimeout(() => this.router.navigate(['/auth/connexion']), 3000);
        },
        error: (error: HttpErrorResponse) => {
          this.toast.error(
            (error.error as { message?: string } | null)?.message ?? "Impossible d'activer le compte."
          );
        }
      });
  }
}
