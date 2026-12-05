import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface Filtros {
  idAgencia: number;
  fechaCorte: string;
  horizonteDias: number;
}

export interface Grupo {
  concepto: string;
  cantidad: number;
  capital: number;
  participacion: number;
}

export interface Certificado {
  codigoCdat: string;
  agencia: string;
  titular: number | null;
  documento: string | null;
  nombreCompleto: string | null;
  fechaVencimiento: string;
  diasParaVencer: number;
  saldoActual: number;
}

export interface Respuesta {
  agencia: string;
  fechaCorte: string;
  fuente: string;
  horizonteDias: number;
  resumen: {
    capitalTotal: number;
    capitalVencido: number;
    capitalHoy: number;
    capitalSinFecha: number;
    capital7Dias: number;
    capital30Dias: number;
    capital60Dias: number;
    capital90Dias: number;
    cantidad: number;
    depositantes: number;
    participacion: number;
  };
  horizontes: Grupo[];
  agencias: Grupo[];
  mensual: Grupo[];
  detalle: Certificado[];
}

@Injectable({ providedIn: 'root' })
export class CdatVencimientosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cdat/analisis/dashboard-cdat/vencimientos`;

  consultar(filtros: Filtros) {
    return this.http.post<Respuesta>(this.url, filtros);
  }

  excel(filtros: Filtros) {
    return this.http.post(`${this.url}/excel`, filtros, { responseType: 'blob' });
  }
}
