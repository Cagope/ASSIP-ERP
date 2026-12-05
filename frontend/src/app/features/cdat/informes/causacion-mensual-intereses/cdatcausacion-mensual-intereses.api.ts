import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Periodo, Solicitud, Resultado } from './cdatcausacion-mensual-intereses.models';
@Injectable({providedIn:'root'})
export class CausacionMensualInteresesApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cdat/informes/causacion-mensual-intereses`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  periodos(id: number|null) { return this.http.get<Periodo[]>(`${this.url}/periodos`, {params: id===null ? {} : {idAgencia: String(id)}}); }
  consultar(r: Solicitud) { return this.http.post<Resultado>(`${this.url}/consultar`,r); }
  auditarExcel(r: Solicitud) {
    return this.http.post<void>(`${this.url}/auditoria-excel`, r);
  }
  pdf(r: Solicitud) { return this.http.post(`${this.url}/pdf`,r,{responseType:'blob'}); }
}
