import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface BaseSocialFiltros {
  idAgencia: number;
  modalidad: 'ANUAL' | 'MENSUAL';
  ano: number;
  mes: number;
}

export interface Punto {
  fecha: string;
  asociados: number;
  saldoAportes: number;
  aportePromedio: number;
  ingresos: number;
  reingresos: number;
  salidas: number;
}

export interface BaseSocialRespuesta {
  fechaInicial: string;
  fechaFinal: string;
  modalidad: string;
  agencia: string;
  inicial: Punto;
  cierre: Punto;
  ingresos: number;
  reingresos: number;
  salidas: number;
  crecimientoNeto: number;
  variacionAportes: number;
  crecimientoPorcentual: number;
  evolucion: Punto[];
}

@Injectable({ providedIn: 'root' })
export class BaseSocialApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/depositos/analisis/dashboard-depositos/base-social`;

  consultar(filtros: BaseSocialFiltros) {
    return this.http.post<BaseSocialRespuesta>(this.url, filtros);
  }

  excel(filtros: BaseSocialFiltros) {
    return this.http.post(`${this.url}/excel`, filtros, { responseType: 'blob' });
  }
}
