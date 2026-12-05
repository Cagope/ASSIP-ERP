import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface EstabilidadFiltros {
  idAgencia: number;
  fechaCorte: string;
  meses: number;
  codigoForma: string;
}

export interface Punto {
  fecha: string;
  saldo: number;
  entradas: number;
  salidas: number;
  movimientos: number;
}

export interface Mes extends Punto {
  inicial: number;
  variacion: number;
  variacionPorcentaje: number | null;
}

export interface Serie {
  codigo: string;
  nombre: string;
  dias: number;
  saldoInicial: number;
  saldoFinal: number;
  promedio: number;
  minimo: number;
  maximo: number;
  desviacion: number;
  volatilidad: number | null;
  estabilidad: number | null;
  variacion: number;
  crecimiento: number | null;
  entradas: number;
  salidas: number;
  mayorCaidaMensual: number | null;
  mesesDisminucion: number;
  mensual: Mes[];
  diario: Punto[];
}

export interface EstabilidadRespuesta {
  agencia: string;
  fechaInicial: string;
  fechaFinal: string;
  codigoForma: string;
  grupos: Serie[];
  formas: Serie[];
}

@Injectable({ providedIn: 'root' })
export class EstabilidadApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/depositos/analisis/dashboard-depositos/estabilidad`;

  consultar(filtros: EstabilidadFiltros) {
    return this.http.post<EstabilidadRespuesta>(this.url, filtros);
  }

  excel(filtros: EstabilidadFiltros) {
    return this.http.post(`${this.url}/excel`, filtros, { responseType: 'blob' });
  }
}
