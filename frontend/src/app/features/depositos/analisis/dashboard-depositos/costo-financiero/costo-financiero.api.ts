import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface CostoFinancieroFiltros {
  idAgencia: number;
  fechaCorte: string;
  meses: number;
  codigoForma: string;
}

export interface Indicador {
  codigo: string;
  nombre: string;
  desde: string;
  hasta: string;
  dias: number;
  saldoPromedio: number;
  intereses: number;
  retencion: number;
  costoAnualizado: number | null;
  costoPorMillon: number | null;
  participacionCosto: number | null;
}

export interface CostoFinancieroRespuesta {
  agencia: string;
  fechaInicial: string;
  fechaFinal: string;
  codigoForma: string;
  resumen: Indicador;
  mensual: Indicador[];
  formas: Indicador[];
  detalleMensual: Indicador[];
  catalogo: { codigo: string; nombre: string }[];
  costoUltimoMes: number | null;
  variacionCostoPuntos: number | null;
}

@Injectable({ providedIn: 'root' })
export class CostoFinancieroApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/depositos/analisis/dashboard-depositos/costo-financiero`;

  consultar(filtros: CostoFinancieroFiltros) {
    return this.http.post<CostoFinancieroRespuesta>(this.url, filtros);
  }

  excel(filtros: CostoFinancieroFiltros) {
    return this.http.post(`${this.url}/excel`, filtros, { responseType: 'blob' });
  }
}
