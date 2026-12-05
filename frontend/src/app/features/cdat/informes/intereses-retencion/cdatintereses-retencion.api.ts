import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Solicitud, Resultado } from './cdatintereses-retencion.models';
@Injectable({providedIn:'root'})
export class InteresesRetencionApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cdat/informes/intereses-retencion`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  consultar(r: Solicitud) { return this.http.post<Resultado>(`${this.url}/consultar`,r); }
  auditarExcel(solicitud: Solicitud) {
    return this.http.post<void>(`${this.url}/auditar-excel`, solicitud);
  }

  pdf(r: Solicitud) { return this.http.post(`${this.url}/pdf`,r,{responseType:'blob'}); }
}
