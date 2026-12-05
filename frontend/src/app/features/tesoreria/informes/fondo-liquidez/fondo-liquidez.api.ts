import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import {
  AgenciaFondoLiquidez,
  AuxiliarFondoLiquidez,
  FondoLiquidezRequest,
  FondoLiquidezResponse
} from './fondo-liquidez.models';

@Injectable({ providedIn: 'root' })
export class FondoLiquidezApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/tesoreria/informes/fondo-liquidez`;

  agencias() {
    return this.http.get<AgenciaFondoLiquidez[]>(`${this.url}/agencias`);
  }

  consultar(filtro: FondoLiquidezRequest) {
    return this.http.post<FondoLiquidezResponse>(`${this.url}/consultar`, filtro);
  }
  auxiliar(idAgencia: number, idCatalogoCuenta: number, fechaCorte: string) {
    return this.http.get<AuxiliarFondoLiquidez>(`${this.url}/auxiliar`, {
      params: { idAgencia, idCatalogoCuenta, fechaCorte }
    });
  }
  exportarExcel(filtro: FondoLiquidezRequest) {
    return this.http.post(`${this.url}/exportar/excel`, filtro, { responseType: 'blob' });
  }

  exportarAuxiliaresExcel(filtro: FondoLiquidezRequest) {
    return this.http.post(`${this.url}/auxiliares/exportar/excel`, filtro, { responseType: 'blob' });
  }

  exportarAuxiliarExcel(idAgencia: number, idCatalogoCuenta: number, fechaCorte: string) {
    return this.http.get(`${this.url}/auxiliar/exportar/excel`, {
      params: { idAgencia, idCatalogoCuenta, fechaCorte },
      responseType: 'blob'
    });
  }
}
