import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Solicitud, Resultado } from './cdatmovimientos-por-valor.models';
@Injectable({ providedIn: 'root' })
export class MovimientosPorValorApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cdat/informes/movimientos-por-valor`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  consultar(r: Solicitud) { return this.http.post<Resultado>(`${this.url}/consultar`,r); }
  pdf(r: Solicitud) { return this.http.post(`${this.url}/pdf`,r,{responseType:'blob'}); }
  auditarExcel(solicitud: Solicitud) {
    return this.http.post<void>(`${this.url}/auditoria-excel`, solicitud);
  }
}
