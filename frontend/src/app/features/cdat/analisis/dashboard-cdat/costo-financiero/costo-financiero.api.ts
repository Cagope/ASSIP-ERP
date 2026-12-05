import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface Filtros {
  idAgencia: number;
  fechaCorte: string;
  meses: number;
}

export interface Periodo {
  agencia: string;
  fecha: string;
  capital: number | null;
  capitalPromedio: number | null;
  tasaNominal: number | null;
  intereses: number | null;
  costoMensual: number | null;
  costoAnualizado: number | null;
  fuente: string;
}

export interface Respuesta {
  agencia: string;
  fechaCorte: string;
  periodos: Periodo[];
  agencias: Periodo[];
}

@Injectable({ providedIn: 'root' })
export class CdatCostoApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cdat/analisis/dashboard-cdat/costo-financiero`;

  consultar(filtros: Filtros) {
    return this.http.post<Respuesta>(this.url, filtros);
  }

  excel(filtros: Filtros) {
    return this.http.post(`${this.url}/excel`, filtros, { responseType: 'blob' });
  }
}
