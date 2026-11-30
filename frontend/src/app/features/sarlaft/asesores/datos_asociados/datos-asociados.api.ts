import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams, HttpResponse } from '@angular/common/http';
import { Observable, timeout } from 'rxjs';
import { environment } from '../../../../../environments/environment';

export interface AgenciaAsesoresDTO {
  idAgencia: number;
  codigoAgencia: string;
  nombreAgencia: string;
}

export interface DatosAsociadosResumenDTO {
  fechaCorte: string;
  idAgencia: number | null;
  totalAsociados: number;
  hombres: number;
  mujeres: number;
  sinClasificar: number;
}

@Injectable({ providedIn: 'root' })
export class DatosAsociadosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/sarlaft/asesores/datos-asociados`;

  agencias(): Observable<AgenciaAsesoresDTO[]> {
    return this.http.get<AgenciaAsesoresDTO[]>(`${this.url}/agencias`);
  }

  consultar(fecha: string, idAgencia: number | null): Observable<DatosAsociadosResumenDTO> {
    let params = new HttpParams().set('fecha', fecha);
    if (idAgencia !== null) {
      params = params.set('idAgencia', String(idAgencia));
    }
    return this.http.get<DatosAsociadosResumenDTO>(`${this.url}/consultar`, { params }).pipe(timeout(120000));
  }

  exportar(fecha: string, idAgencia: number | null): Observable<HttpResponse<Blob>> {
    let params = new HttpParams().set('fecha', fecha);
    if (idAgencia !== null) {
      params = params.set('idAgencia', String(idAgencia));
    }
    return this.http.get(`${this.url}/excel`, {
      params,
      observe: 'response',
      responseType: 'blob'
    });
  }
}
