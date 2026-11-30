import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../../environments/environment';
import { DashboardContableRequest, DashboardContableResponse } from './dashboard-contable.models';

/** Único punto de acceso HTTP para los seis dashboards. */
@Injectable({ providedIn: 'root' })
export class DashboardContableApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/analisis/dashboard-contable`;

  consultar(filtro: DashboardContableRequest): Observable<DashboardContableResponse> {
    return this.http.post<DashboardContableResponse>(`${this.url}/consultar`, filtro);
  }
  consultarReferencia(filtro: DashboardContableRequest): Observable<DashboardContableResponse> {
    return this.http.post<DashboardContableResponse>(`${this.url}/referencia`, filtro);
  }
}
