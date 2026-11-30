import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../../environments/environment';

export interface AgenciaInforme {
  idAgencia: number;
  codigoAgencia: string;
  nombreAgencia: string;
}

export interface ConvenioInforme {
  idConvenio: number;
  codigoConvenio: string;
  nombreConvenio: string;
}

export interface MovimientosRecaudosConveniosRequest {
  idAgencia: number;
  fechaDesde: string;
  fechaHasta: string;
  idConvenio?: number;
}

export interface MovimientosRecaudosConveniosItem {
  idRecaudoConvenio: number;
  fechaRecaudo: string;
  numeroFactura: string;
  codigoConvenio: string;
  nombreConvenio: string;
  codigoCuenta: string;
  tipoComprobante: string;
  numeroComprobante: string;
  estadoRecaudo: string;
  valorRecaudo: number;
}

export interface MovimientosRecaudosConveniosPreview {
  cantidadProcesados: number;
  cantidadRecibidos: number;
  valorProcesado: number;
  valorRecibido: number;
  cantidadRecaudos: number;
  valorTotal: number;
  items: MovimientosRecaudosConveniosItem[];
}

@Injectable({ providedIn: 'root' })
export class MovimientosRecaudosConveniosApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/cajas/informes/movimientos-recaudos-convenios`;

  agencias(): Observable<AgenciaInforme[]> {
    return this.http.get<AgenciaInforme[]>(`${this.baseUrl}/agencias`);
  }

  convenios(idAgencia: number): Observable<ConvenioInforme[]> {
    return this.http.get<ConvenioInforme[]>(`${this.baseUrl}/convenios`, {
      params: new HttpParams().set('idAgencia', idAgencia)
    });
  }

  exportarExcel(request: MovimientosRecaudosConveniosRequest): Observable<Blob> {
    return this.http.post(`${this.baseUrl}/excel`, request, { responseType: 'blob' });
  }

  consultar(request: MovimientosRecaudosConveniosRequest): Observable<MovimientosRecaudosConveniosPreview> {
    return this.http.post<MovimientosRecaudosConveniosPreview>(`${this.baseUrl}/consultar`, request);
  }
}
