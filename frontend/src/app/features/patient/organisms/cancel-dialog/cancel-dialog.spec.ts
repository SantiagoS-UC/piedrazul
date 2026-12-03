import { registerLocaleData } from '@angular/common';
import localeEsCo from '@angular/common/locales/es-CO';
import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { CancellationOptions, MyAppointment, MyAppointmentsApi } from '../../my-appointments-api';
import { CancelDialog } from './cancel-dialog';

const APPOINTMENT: MyAppointment = {
  id: 'cita-1',
  date: '2026-09-30',
  time: '10:00',
  durationMinutes: 20,
  professionalName: 'Laura Martínez',
  specialtyName: 'Medicina general',
  status: 'UPCOMING',
  cancellable: true,
  cancellationReason: null,
};

const OPTIONS: CancellationOptions = {
  minHoursBefore: 48,
  reasons: [
    { code: 'TRAVEL', label: 'Viaje', requiresWrittenReason: false },
    { code: 'HEALTH', label: 'Salud', requiresWrittenReason: false },
    { code: 'WORK', label: 'Trabajo', requiresWrittenReason: false },
    { code: 'OTHER', label: 'Otro', requiresWrittenReason: true },
  ],
};

describe('CancelDialog', () => {
  const cancel = vi.fn((_id: string, _category: string, _reason: string | null) =>
    of({ ...APPOINTMENT, status: 'CANCELLED' as const, cancellable: false }),
  );

  beforeAll(() => {
    registerLocaleData(localeEsCo);
    // jsdom no siempre implementa el diálogo modal nativo.
    HTMLDialogElement.prototype.showModal ??= function (this: HTMLDialogElement) {
      this.setAttribute('open', '');
    };
    HTMLDialogElement.prototype.close ??= function (this: HTMLDialogElement) {
      this.removeAttribute('open');
    };
  });

  beforeEach(() => {
    cancel.mockClear();
    TestBed.configureTestingModule({ providers: [{ provide: MyAppointmentsApi, useValue: { cancel } }] });
  });

  function render() {
    const fixture = TestBed.createComponent(CancelDialog);
    fixture.componentRef.setInput('options', OPTIONS);
    fixture.componentRef.setInput('appointment', APPOINTMENT);
    fixture.detectChanges();
    return fixture;
  }

  function choose(fixture: ReturnType<typeof render>, label: string): void {
    const element = fixture.nativeElement as HTMLElement;
    const button = Array.from(element.querySelectorAll<HTMLButtonElement>('button[appChoice]')).find((candidate) =>
      candidate.textContent?.includes(label),
    )!;
    button.click();
    fixture.detectChanges();
  }

  function submit(element: HTMLElement): Event {
    const event = new Event('submit', { cancelable: true });
    element.querySelector('form')!.dispatchEvent(event);
    return event;
  }

  it('muestra el plazo vigente y los motivos de la lista', () => {
    const element = render().nativeElement as HTMLElement;

    expect(element.textContent).toContain('mínimo 48 horas de anticipación');
    expect(element.querySelectorAll('button[appChoice]').length).toBe(4);
    expect(element.querySelector('textarea')).toBeNull();
  });

  it('envía el motivo elegido de la lista sin pedir texto ni recargar la página', () => {
    const fixture = render();
    choose(fixture, 'Salud');

    const event = submit(fixture.nativeElement as HTMLElement);

    expect(event.defaultPrevented).toBe(true);
    expect(cancel).toHaveBeenCalledWith('cita-1', 'HEALTH', null);
  });

  it('con «Otro» pide escribir el motivo y lo envía sin espacios sobrantes', () => {
    const fixture = render();
    choose(fixture, 'Otro');
    const element = fixture.nativeElement as HTMLElement;
    const textarea = element.querySelector('textarea')!;
    textarea.value = '  Tengo una diligencia familiar  ';
    textarea.dispatchEvent(new Event('input'));

    submit(element);

    expect(cancel).toHaveBeenCalledWith('cita-1', 'OTHER', 'Tengo una diligencia familiar');
  });

  it('no envía nada si no se eligió un motivo', () => {
    const fixture = render();
    const element = fixture.nativeElement as HTMLElement;

    submit(element);
    fixture.detectChanges();

    expect(cancel).not.toHaveBeenCalled();
    expect(element.textContent).toContain('Elige el motivo de la cancelación.');
  });

  it('con «Otro» no envía nada si el motivo es muy corto', () => {
    const fixture = render();
    choose(fixture, 'Otro');
    const element = fixture.nativeElement as HTMLElement;
    const textarea = element.querySelector('textarea')!;
    textarea.value = 'No puedo';
    textarea.dispatchEvent(new Event('input'));

    submit(element);
    fixture.detectChanges();

    expect(cancel).not.toHaveBeenCalled();
    expect(element.textContent).toContain('al menos 10 caracteres');
  });
});
