import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Solicitud, Resultado, TipoMovimiento } from './cdatpor-tipo-movimiento.models';
@Injectable({ providedIn: 'root' })
export class PorTipoMovimientoApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cdat/informes/por-tipo-movimiento`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  tipos() {
    return this.http.get<TipoMovimiento[]>(`${this.url}/tipos`);
  }

  consultar(r: Solicitud) {
    return this.http.post<Resultado>(`${this.url}/consultar`, r);
  }

  pdf(r: Solicitud) {
    return this.http.post(`${this.url}/pdf`, r, { responseType: 'blob' });
  }

  auditarExcel(r: Solicitud) {
    return this.http.post<void>(`${this.url}/auditoria-excel`, r);
  }
}
