import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';
import { Agencia, Filtro, FiltrosDisponibles, Informe } from './gestiones-historial.models';

@Injectable({ providedIn: 'root' })
export class GestionesHistorialApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cartera/gestion-cobro/informes/historial`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  filtros(idAgencia: number | null) {
    const params = idAgencia === null ? new HttpParams() : new HttpParams().set('idAgencia', String(idAgencia));
    return this.http.get<FiltrosDisponibles>(`${this.url}/filtros`, { params });
  }

  consultar(filtro: Filtro) {
    return this.http.get<Informe>(this.url, { params: this.params(filtro) });
  }

  exportar(filtro: Filtro, formato: 'excel' | 'pdf') {
    return this.http.get(`${this.url}/${formato}`, {
      params: this.params(filtro),
      responseType: 'blob'
    });
  }

  private params(filtro: Filtro): HttpParams {
    let params = new HttpParams();
    for (const [clave, valor] of Object.entries(filtro)) {
      if (valor !== null && valor !== '') {
        params = params.set(clave, String(valor));
      }
    }
    return params;
  }
}
