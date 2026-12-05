import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Solicitud, Resultado } from './cdatnuevos-vencer.models';

@Injectable({ providedIn: 'root' })
export class CdatNuevosVencerApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cdat/informes/nuevos-vencer`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  consultar(r: Solicitud) { return this.http.post<Resultado>(`${this.url}/consultar`, r); }
  auditarExcel(r: Solicitud) { return this.http.post<void>(`${this.url}/auditar-excel`, r); }
  pdf(r: Solicitud) { return this.http.post(`${this.url}/pdf`, r, { responseType: 'blob' }); }
}
