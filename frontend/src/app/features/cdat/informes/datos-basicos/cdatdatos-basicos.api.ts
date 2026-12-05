import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Solicitud, Resultado } from './cdatdatos-basicos.models';

@Injectable({ providedIn: 'root' })
export class CdatDatosBasicosApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cdat/informes/datos-basicos`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  periodos(id: number | null) { return this.http.get<{anio:number;mes:number}[]>(`${this.url}/periodos`, {params: id === null ? {} : {idAgencia: String(id)}}); }
  consultar(r: Solicitud) { return this.http.post<Resultado>(`${this.url}/consultar`, r); }
  auditoriaExcel(r: Solicitud) {
    return this.http.post<void>(`${this.url}/auditoria-excel`, r);
  }
  pdf(r: Solicitud) { return this.http.post(`${this.url}/pdf`, r, { responseType: 'blob' }); }
}
