import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

export type MyAppointmentStatus = 'UPCOMING' | 'PAST' | 'CANCELLED';

export interface MyAppointment {
  id: string;
  /** aaaa-mm-dd */
  date: string;
  /** HH:mm */
  time: string;
  durationMinutes: number;
  professionalName: string;
  specialtyName: string;
  status: MyAppointmentStatus;
  /** Si todavía se puede cancelar, según el plazo que configuró el administrador. */
  cancellable: boolean;
  cancellationReason: string | null;
}

/** CR-01: motivos de la lista. Con OTHER el paciente escribe el motivo. */
export type CancellationCategory = 'TRAVEL' | 'HEALTH' | 'WORK' | 'OTHER';

export interface CancellationReasonOption {
  code: CancellationCategory;
  label: string;
  requiresWrittenReason: boolean;
}

/** Plazo vigente y motivos, tal como los define el backend. */
export interface CancellationOptions {
  minHoursBefore: number;
  reasons: CancellationReasonOption[];
}

/** Mismas reglas que Appointment en el backend para el motivo escrito. */
export const CANCELLATION_RULES = {
  reasonMinLength: 10,
  reasonMaxLength: 500,
};

/** "1 hora", "48 horas". */
export function hoursLabel(hours: number): string {
  return hours === 1 ? '1 hora' : `${hours} horas`;
}

@Injectable({ providedIn: 'root' })
export class MyAppointmentsApi {
  private readonly http = inject(HttpClient);

  /** De la más reciente a la más antigua, incluidas las canceladas. */
  getMine(): Observable<MyAppointment[]> {
    return this.http.get<MyAppointment[]>('/api/appointments/mine');
  }

  /** Plazo de cancelación vigente y motivos de la lista. */
  getCancellationOptions(): Observable<CancellationOptions> {
    return this.http.get<CancellationOptions>('/api/appointments/mine/cancellation-options');
  }

  /** @param reason lo que escribió el paciente; solo se envía con el motivo OTHER */
  cancel(appointmentId: string, category: CancellationCategory, reason: string | null): Observable<MyAppointment> {
    return this.http.post<MyAppointment>(`/api/appointments/mine/${appointmentId}/cancel`, { category, reason });
  }
}

/**
 * Próximas primero y de la más cercana a la más lejana; el resto (pasadas y canceladas) de la más
 * reciente a la más antigua, como las entrega la API.
 */
export function splitAppointments(appointments: MyAppointment[]): {
  upcoming: MyAppointment[];
  others: MyAppointment[];
} {
  const upcoming = appointments
    .filter((appointment) => appointment.status === 'UPCOMING')
    .sort((a, b) => `${a.date} ${a.time}`.localeCompare(`${b.date} ${b.time}`));
  const others = appointments.filter((appointment) => appointment.status !== 'UPCOMING');
  return { upcoming, others };
}
