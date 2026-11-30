import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { AgenciaActualizacion, FiltrosActualizacion, InformeActualizacion } from './fechas-actualizacion-asociados.models';

@Injectable({ providedIn: 'root' })
export class FechasActualizacionAsociadosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/sarlaft/informes/fechas-actualizacion-asociados`;

  agencias() {
    return this.http.get<AgenciaActualizacion[]>(`${this.url}/agencias`);
  }

  periodos(idAgencia: number) {
    return this.http.get<string[]>(`${this.url}/periodos`, { params: { idAgencia } });
  }

  consultar(filtros: FiltrosActualizacion) {
    return this.http.post<InformeActualizacion>(this.url, filtros);
  }
}
