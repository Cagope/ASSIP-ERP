import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { AgenciaConsultaMasiva, FiltrosConsultaMasiva, InformeConsultaMasiva } from './consulta-masiva.models';

@Injectable({ providedIn: 'root' })
export class ConsultaMasivaApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/sarlaft/informes/consulta-masiva`;

  agencias() {
    return this.http.get<AgenciaConsultaMasiva[]>(`${this.url}/agencias`);
  }

  consultar(filtros: FiltrosConsultaMasiva) {
    return this.http.post<InformeConsultaMasiva>(this.url, filtros);
  }

  excel(filtros: FiltrosConsultaMasiva) {
    return this.http.post(`${this.url}/excel`, filtros, { responseType: 'blob' });
  }
}
