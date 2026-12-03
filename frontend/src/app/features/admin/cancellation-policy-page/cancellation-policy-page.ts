import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { finalize } from 'rxjs';
import { toApiError } from '../../../core/http/api-error';
import { Alert } from '../../../shared/ui/molecules/alert/alert';
import { PageHeader } from '../../../shared/ui/molecules/page-header/page-header';
import { CancellationPolicy, ConfigurationApi } from '../configuration-api';
import { CancellationPolicyForm } from '../organisms/cancellation-policy-form/cancellation-policy-form';

/**
 * CR-01: el administrador cambia el plazo de cancelación sin pedir cambios al equipo de desarrollo.
 */
@Component({
  selector: 'app-cancellation-policy-page',
  imports: [Alert, PageHeader, CancellationPolicyForm],
  template: `
    <app-page-header
      heading="Plazo de cancelación"
      description="Define con cuántas horas de anticipación pueden los pacientes cancelar una cita."
      [breadcrumbs]="breadcrumbs"
    />
    <section class="card">
      @if (policy(); as current) {
        <app-cancellation-policy-form
          [policy]="current"
          [saving]="saving()"
          [errorMessage]="errorMessage()"
          [successMessage]="successMessage()"
          (saved)="save($event)"
        />
      } @else if (loadError()) {
        <app-alert type="error">{{ loadError() }}</app-alert>
      } @else {
        <p>Cargando la configuración…</p>
      }
    </section>
  `,
  styles: `
    :host {
      display: flex;
      flex-direction: column;
      gap: 1.5rem;
      max-width: 44rem;
    }

    .card {
      padding: 2rem;
      background: var(--pz-color-surface);
      border-radius: var(--pz-radius-lg);
      box-shadow: var(--pz-shadow-card);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CancellationPolicyPage {
  private readonly api = inject(ConfigurationApi);

  protected readonly breadcrumbs = [
    { label: 'Configuración', link: '/admin/configuration' },
    { label: 'Plazo de cancelación' },
  ];
  protected readonly policy = signal<CancellationPolicy | null>(null);
  protected readonly loadError = signal<string | null>(null);
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly successMessage = signal<string | null>(null);

  constructor() {
    this.api.getCancellationPolicy().subscribe({
      next: (policy) => this.policy.set(policy),
      error: (error: unknown) => this.loadError.set(toApiError(error).message),
    });
  }

  protected save(hours: number): void {
    this.saving.set(true);
    this.errorMessage.set(null);
    this.successMessage.set(null);
    this.api
      .updateCancellationPolicy(hours)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (policy) => {
          this.policy.set(policy);
          this.successMessage.set(
            `Configuración guardada. Desde ahora, las citas se cancelan con mínimo ${policy.hours} ${policy.hours === 1 ? 'hora' : 'horas'} de anticipación.`,
          );
        },
        error: (error: unknown) => this.errorMessage.set(toApiError(error).message),
      });
  }
}
