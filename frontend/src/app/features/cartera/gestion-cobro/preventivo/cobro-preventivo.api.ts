import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Resultado, ResultadoRegistro } from './cobro-preventivo.models';

@Injectable({ providedIn: 'root' })
export class CobroPreventivoApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cartera/gestion-cobro/preventivo`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(desde: string, hasta: string, idAgencia: number) {
    return this.http.get<Resultado>(this.url, {
      params: { desde, hasta, idAgencia }
    });
  }
  exportar(desde: string, hasta: string, idAgencia: number) {
    return this.http.get(`${this.url}/excel`, {
      params: { desde, hasta, idAgencia },
      responseType: 'blob'
    });
  }
  registrar(desde: string, hasta: string, idAgencia: number) {
    return this.http.post<ResultadoRegistro>(`${this.url}/registrar`, null, {
      params: { desde, hasta, idAgencia }
    });
  }
}
