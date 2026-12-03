import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  ElementRef,
  inject,
  input,
  output,
  signal,
  untracked,
  viewChild,
} from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { toApiError } from '../../../../core/http/api-error';
import { formatTime, formatWeekdayDate, parseIsoDate } from '../../../../shared/format/date-time-format';
import { Button } from '../../../../shared/ui/atoms/button/button';
import { FieldControl } from '../../../../shared/ui/atoms/field-control/field-control';
import { Alert } from '../../../../shared/ui/molecules/alert/alert';
import { ChoiceButton } from '../../../../shared/ui/molecules/choice-button/choice-button';
import { describedBy, FormField } from '../../../../shared/ui/molecules/form-field/form-field';
import {
  CANCELLATION_RULES,
  CancellationCategory,
  CancellationOptions,
  hoursLabel,
  MyAppointment,
  MyAppointmentsApi,
} from '../../my-appointments-api';

/**
 * RF6 y CR-01: confirma la cancelación de una cita y pide elegir el motivo de una lista; solo con
 * «Otro» hay que escribirlo. Usa el diálogo nativo del navegador, que mantiene el foco dentro y se
 * cierra con Escape.
 */
@Component({
  selector: 'app-cancel-dialog',
  imports: [ReactiveFormsModule, Alert, Button, ChoiceButton, FieldControl, FormField],
  template: `
    <dialog #dialog aria-labelledby="cancel-title" (close)="closed.emit()">
      <h2 id="cancel-title">Cancelar cita</h2>
      @if (appointment(); as current) {
        <p class="summary">
          {{ current.specialtyName }} con {{ current.professionalName }}, el {{ when() }}.
        </p>
      }
      <p class="note">
        Al cancelar, el horario queda libre para otro paciente. Esta acción no se puede deshacer.
      </p>

      <form novalidate (submit)="submit($event)">
        <fieldset aria-describedby="cancel-category-error">
          <legend>¿Por qué cancelas la cita? <span class="required" aria-hidden="true">*</span></legend>
          @if (deadline()) {
            <p class="hint">Recuerda que las citas se cancelan con mínimo {{ deadline() }} de anticipación.</p>
          }
          <div class="reasons">
            @for (option of options()?.reasons ?? []; track option.code) {
              <button
                appChoice
                type="button"
                [label]="option.label"
                [selected]="category() === option.code"
                (click)="choose(option.code)"
              ></button>
            }
          </div>
          <p class="error" id="cancel-category-error" aria-live="polite">{{ categoryError() }}</p>
        </fieldset>

        @if (requiresWrittenReason()) {
          <app-form-field
            label="Escribe el motivo"
            fieldId="cancel-reason"
            required
            [hint]="hint"
            [error]="reasonError()"
          >
            <textarea
              appFieldControl
              id="cancel-reason"
              rows="4"
              [attr.maxlength]="rules.reasonMaxLength"
              [formControl]="reason"
              [invalid]="!!reasonError()"
              [describedBy]="describedBy('cancel-reason', true)"
            ></textarea>
          </app-form-field>
          <p class="counter" aria-live="polite">{{ length() }} / {{ rules.reasonMaxLength }}</p>
        }

        @if (errorMessage()) {
          <app-alert type="error">{{ errorMessage() }}</app-alert>
        }

        <div class="actions">
          <button appButton variant="secondary" type="button" [disabled]="saving()" (click)="dialog.close()">
            Volver
          </button>
          <button appButton variant="danger" type="submit" [loading]="saving()" [disabled]="saving()">
            Cancelar cita
          </button>
        </div>
      </form>
    </dialog>
  `,
  styles: `
    dialog {
      width: min(34rem, calc(100% - 2rem));
      padding: 2rem;
      border: none;
      border-radius: var(--pz-radius-lg);
      box-shadow: var(--pz-shadow-card);

      &::backdrop {
        background: rgb(15 23 42 / 45%);
      }
    }

    h2 {
      margin-bottom: 0.75rem;
      font-size: 1.5rem;
    }

    .summary {
      font-weight: 600;
    }

    .note,
    .counter {
      color: var(--pz-color-text-muted);
    }

    .note {
      margin: 0.5rem 0 1.25rem;
    }

    fieldset {
      margin: 0 0 1rem;
      padding: 0;
      border: none;
    }

    legend {
      margin-bottom: 0.5rem;
      font-weight: 600;
    }

    .required,
    .error {
      color: var(--pz-color-danger);
    }

    .hint {
      margin-bottom: 0.75rem;
      color: var(--pz-color-text-muted);
    }

    .reasons {
      display: grid;
      grid-template-columns: repeat(2, minmax(0, 1fr));
      gap: 0.75rem;
    }

    .error {
      min-height: 1.25rem;
      margin-top: 0.5rem;
    }

    textarea {
      min-height: 7rem;
      padding: 0.75rem 1rem;
      resize: vertical;
    }

    .counter {
      margin-top: -0.5rem;
      font-size: 0.85rem;
      text-align: right;
    }

    .actions {
      display: flex;
      flex-wrap: wrap;
      gap: 1rem;
      justify-content: flex-end;
      margin-top: 1.25rem;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CancelDialog {
  private readonly api = inject(MyAppointmentsApi);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');

  /** La cita que se cancela; al recibir una, el diálogo se abre. */
  readonly appointment = input<MyAppointment | null>(null);
  /** Plazo vigente y motivos de la lista, que vienen del backend. */
  readonly options = input<CancellationOptions | null>(null);
  readonly cancelled = output<MyAppointment>();
  readonly closed = output<void>();

  protected readonly rules = CANCELLATION_RULES;
  protected readonly describedBy = describedBy;
  protected readonly hint = `Escribe al menos ${CANCELLATION_RULES.reasonMinLength} caracteres. Lo verá la clínica.`;
  protected readonly category = signal<CancellationCategory | null>(null);
  protected readonly reason = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.maxLength(CANCELLATION_RULES.reasonMaxLength)],
  });
  private readonly reasonValue = toSignal(this.reason.valueChanges, { initialValue: '' });

  protected readonly submitted = signal(false);
  protected readonly saving = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  /** Errores que devolvió el servidor para cada campo, si los hay. */
  private readonly serverReasonError = signal<string | null>(null);
  private readonly serverCategoryError = signal<string | null>(null);

  protected readonly length = computed(() => this.reasonValue().length);
  protected readonly deadline = computed(() => {
    const options = this.options();
    return options ? hoursLabel(options.minHoursBefore) : null;
  });
  protected readonly requiresWrittenReason = computed(
    () => this.options()?.reasons.find((option) => option.code === this.category())?.requiresWrittenReason ?? false,
  );
  protected readonly categoryError = computed(() => {
    const server = this.serverCategoryError();
    if (server) {
      return server;
    }
    return this.submitted() && !this.category() ? 'Elige el motivo de la cancelación.' : null;
  });
  protected readonly when = computed(() => {
    const appointment = this.appointment();
    return appointment
      ? `${formatWeekdayDate(parseIsoDate(appointment.date))} a las ${formatTime(appointment.time)}`
      : '';
  });
  protected readonly reasonError = computed(() => {
    const server = this.serverReasonError();
    if (server) {
      return server;
    }
    if (!this.submitted() || !this.requiresWrittenReason()) {
      return null;
    }
    const text = this.reasonValue().trim();
    if (!text) {
      return 'Escribe el motivo de la cancelación.';
    }
    return text.length < CANCELLATION_RULES.reasonMinLength
      ? `Cuéntanos un poco más: el motivo debe tener al menos ${CANCELLATION_RULES.reasonMinLength} caracteres.`
      : null;
  });

  constructor() {
    effect(() => {
      const appointment = this.appointment();
      const dialog = this.dialog().nativeElement;
      if (appointment && !dialog.open) {
        untracked(() => this.reset());
        dialog.showModal();
      }
    });
  }

  protected choose(category: CancellationCategory): void {
    this.category.set(category);
    this.serverCategoryError.set(null);
    this.serverReasonError.set(null);
  }

  // El formulario no usa [formGroup], así que Angular no intercepta el envío: sin preventDefault el
  // navegador recargaría la página.
  protected submit(event: Event): void {
    event.preventDefault();
    this.confirm();
  }

  private confirm(): void {
    const appointment = this.appointment();
    this.submitted.set(true);
    this.serverReasonError.set(null);
    this.serverCategoryError.set(null);
    const category = this.category();
    if (!appointment || !category || this.reasonError()) {
      return;
    }
    this.saving.set(true);
    this.errorMessage.set(null);
    this.api
      .cancel(appointment.id, category, this.requiresWrittenReason() ? this.reason.value.trim() : null)
      .pipe(finalize(() => this.saving.set(false)))
      .subscribe({
        next: (result) => {
          this.cancelled.emit(result);
          this.dialog().nativeElement.close();
        },
        error: (error: unknown) => {
          const apiError = toApiError(error);
          if (apiError.fieldErrors['reason']) {
            this.serverReasonError.set(apiError.fieldErrors['reason']);
          } else if (apiError.fieldErrors['category']) {
            this.serverCategoryError.set(apiError.fieldErrors['category']);
          } else {
            this.errorMessage.set(apiError.message);
          }
        },
      });
  }

  private reset(): void {
    this.reason.reset('');
    this.category.set(null);
    this.submitted.set(false);
    this.serverCategoryError.set(null);
    this.errorMessage.set(null);
    this.serverReasonError.set(null);
  }
}
