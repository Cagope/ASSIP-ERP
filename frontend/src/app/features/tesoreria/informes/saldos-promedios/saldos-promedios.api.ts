import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Filtro, Respuesta } from './saldos-promedios.models';

@Injectable({ providedIn: 'root' })
export class SaldosPromediosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/tesoreria/informes/saldos-promedios`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(filtro: Filtro) {
    return this.http.post<Respuesta>(`${this.url}/consultar`, filtro);
  }

  exportar(filtro: Filtro, diarios: boolean) {
    const ruta = diarios ? '/diarios/exportar/excel' : '/exportar/excel';
    return this.http.post(`${this.url}${ruta}`, filtro, { responseType: 'blob' });
  }
}
