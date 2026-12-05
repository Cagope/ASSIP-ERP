import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface Filtros {
  idAgencia: number;
  fechaCorte: string;
  meses: number;
}

export interface Grupo {
  concepto: string;
  cantidad: number;
  capital: number;
  tasaNominalPonderada: number | null;
  participacion: number | null;
}

export interface Punto {
  fecha: string;
  estado: string;
  cantidad: number | null;
  capital: number | null;
}

export interface Respuesta {
  agencia: string;
  fechaCorte: string;
  fuente: string;
  resumen: {
    cantidad: number;
    depositantes: number;
    capital: number;
    tasaNominalPonderada: number | null;
    plazoPromedio: number | null;
    valorPromedio: number | null;
  };
  agencias: Grupo[];
  plazos: Grupo[];
  tasas: Grupo[];
  vencimientos: Grupo[];
  tendencia: Punto[];
}

@Injectable({ providedIn: 'root' })
export class CdatGeneralApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cdat/analisis/dashboard-cdat/general`;

  consultar(filtros: Filtros) {
    return this.http.post<Respuesta>(this.url, filtros);
  }

  excel(filtros: Filtros) {
    return this.http.post(`${this.url}/excel`, filtros, { responseType: 'blob' });
  }
}
