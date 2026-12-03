import { ChangeDetectionStrategy, Component, computed, effect, inject, input, output } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Button } from '../../../../shared/ui/atoms/button/button';
import { FieldControl } from '../../../../shared/ui/atoms/field-control/field-control';
import { Alert } from '../../../../shared/ui/molecules/alert/alert';
import { describedBy, FormField } from '../../../../shared/ui/molecules/form-field/form-field';
import { CancellationPolicy } from '../../configuration-api';

/**
 * CR-01: el administrador define con cuántas horas de anticipación se puede cancelar una cita.
 */
@Component({
  selector: 'app-cancellation-policy-form',
  imports: [ReactiveFormsModule, Button, FieldControl, Alert, FormField],
  templateUrl: './cancellation-policy-form.html',
  styleUrl: './cancellation-policy-form.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CancellationPolicyForm {
  readonly policy = input.required<CancellationPolicy>();
  readonly saving = input(false);
  readonly errorMessage = input<string | null>(null);
  readonly successMessage = input<string | null>(null);
  readonly saved = output<number>();

  protected readonly form = inject(NonNullableFormBuilder).group({
    hours: [0, Validators.required],
  });
  protected readonly describedBy = describedBy;

  private readonly hours = toSignal(this.form.controls.hours.valueChanges, { initialValue: 0 });

  /** Explica con un ejemplo qué significa el plazo para el paciente. */
  protected readonly preview = computed(() => {
    const hours = Number(this.hours());
    const { minHours, maxHours } = this.policy();
    if (!Number.isInteger(hours) || hours < minHours || hours > maxHours) {
      return null;
    }
    const unit = hours === 1 ? 'hora' : 'horas';
    const days = hours % 24 === 0 ? ` (${hours / 24} ${hours === 24 ? 'día' : 'días'})` : '';
    return `Con ${hours} ${unit}${days}, los pacientes podrán cancelar en línea hasta ${hours} ${unit} antes de su cita. El cambio aplica de inmediato.`;
  });

  constructor() {
    // Cada vez que llega el plazo guardado, el formulario vuelve a su valor y a sus límites.
    effect(() => {
      const { hours, minHours, maxHours } = this.policy();
      const control = this.form.controls.hours;
      control.setValidators([Validators.required, Validators.min(minHours), Validators.max(maxHours)]);
      control.reset(hours);
    });
  }

  protected error(): string | null {
    const control = this.form.controls.hours;
    if (!control.touched || control.valid) {
      return null;
    }
    if (control.hasError('required')) {
      return 'Escribe el número de horas.';
    }
    return `Escribe un número entre ${this.policy().minHours} y ${this.policy().maxHours}.`;
  }

  protected cancel(): void {
    this.form.controls.hours.reset(this.policy().hours);
  }

  protected submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.saved.emit(Number(this.form.controls.hours.value));
  }
}
