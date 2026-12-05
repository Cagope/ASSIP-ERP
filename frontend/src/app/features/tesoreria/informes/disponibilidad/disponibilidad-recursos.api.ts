import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import {
  AgenciaDisponibilidad,
  AuxiliarDisponibilidad,
  DisponibilidadRequest,
  DisponibilidadResponse
} from './disponibilidad-recursos.models';

@Injectable({ providedIn: 'root' })
export class DisponibilidadRecursosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/tesoreria/informes/disponibilidad`;

  agencias() {
    return this.http.get<AgenciaDisponibilidad[]>(`${this.url}/agencias`);
  }

  consultar(filtro: DisponibilidadRequest) {
    return this.http.post<DisponibilidadResponse>(`${this.url}/consultar`, filtro);
  }
  auxiliar(idAgencia: number, idCatalogoCuenta: number, fechaCorte: string) {
    return this.http.get<AuxiliarDisponibilidad>(`${this.url}/auxiliar`, {
      params: { idAgencia, idCatalogoCuenta, fechaCorte }
    });
  }
  exportarExcel(filtro: DisponibilidadRequest) {
    return this.http.post(`${this.url}/exportar/excel`, filtro, { responseType: 'blob' });
  }

  exportarAuxiliaresExcel(filtro: DisponibilidadRequest) {
    return this.http.post(`${this.url}/auxiliares/exportar/excel`, filtro, { responseType: 'blob' });
  }

  exportarAuxiliarExcel(idAgencia: number, idCatalogoCuenta: number, fechaCorte: string) {
    return this.http.get(`${this.url}/auxiliar/exportar/excel`, {
      params: { idAgencia, idCatalogoCuenta, fechaCorte },
      responseType: 'blob'
    });
  }
}
