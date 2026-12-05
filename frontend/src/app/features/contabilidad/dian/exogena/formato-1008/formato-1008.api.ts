import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface Concepto {
  codigo_concepto: string;
  nombre_concepto: string;
}

export interface Solicitud {
  idAgencia: number;
  anoGravable: number;
  concepto: string;
}

export type Modalidad = 'FORMATO' | 'SOPORTE' | 'INCONSISTENCIAS';
export type Fila = Record<string, string | number | null>;

export interface Resultado {
  agencia: string;
  filas: Fila[];
  registros: number;
  saldosDisponibles: boolean;
  totales: Record<string, number>;
  alertas: number;
}

@Injectable({ providedIn: 'root' })
export class Formato1008Api {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/dian/formatos/formato1008`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  conceptos(anoGravable: number) {
    return this.http.get<Concepto[]>(`${this.url}/conceptos`, {
      params: { anoGravable }
    });
  }

  consultar(filtro: Solicitud) {
    return this.http.post<Resultado>(`${this.url}/consultar`, filtro);
  }

  exportar(filtro: Solicitud, modalidad: Modalidad) {
    return this.http.post(`${this.url}/exportar`, filtro, {
      params: { modalidad },
      responseType: 'blob',
      observe: 'response'
    });
  }
}
