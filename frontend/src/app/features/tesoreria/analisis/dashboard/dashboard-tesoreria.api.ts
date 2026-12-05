import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, DashboardRequest, DashboardResponse } from './dashboard-tesoreria.models';

@Injectable({ providedIn: 'root' })
export class DashboardTesoreriaApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/tesoreria/analisis/dashboard`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(filtro: DashboardRequest) {
    return this.http.post<DashboardResponse>(`${this.url}/consultar`, filtro);
  }
}
