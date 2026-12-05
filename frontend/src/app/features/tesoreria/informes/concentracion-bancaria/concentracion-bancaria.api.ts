import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import {
  AgenciaConcentracionBancaria,
  AuxiliarConcentracionBancaria,
  ConcentracionBancariaRequest,
  ConcentracionBancariaResponse
} from './concentracion-bancaria.models';

@Injectable({ providedIn: 'root' })
export class ConcentracionBancariaApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/tesoreria/informes/concentracion-bancaria`;

  agencias() {
    return this.http.get<AgenciaConcentracionBancaria[]>(`${this.url}/agencias`);
  }

  consultar(filtro: ConcentracionBancariaRequest) {
    return this.http.post<ConcentracionBancariaResponse>(`${this.url}/consultar`, filtro);
  }
  auxiliar(idAgencia: number, idCatalogoCuenta: number, fechaCorte: string) {
    return this.http.get<AuxiliarConcentracionBancaria>(`${this.url}/auxiliar`, {
      params: { idAgencia, idCatalogoCuenta, fechaCorte }
    });
  }
  exportarExcel(filtro: ConcentracionBancariaRequest) {
    return this.http.post(`${this.url}/exportar/excel`, filtro, { responseType: 'blob' });
  }

  exportarAuxiliaresExcel(filtro: ConcentracionBancariaRequest) {
    return this.http.post(`${this.url}/auxiliares/exportar/excel`, filtro, { responseType: 'blob' });
  }

  exportarAuxiliarExcel(idAgencia: number, idCatalogoCuenta: number, fechaCorte: string) {
    return this.http.get(`${this.url}/auxiliar/exportar/excel`, {
      params: { idAgencia, idCatalogoCuenta, fechaCorte },
      responseType: 'blob'
    });
  }
}
