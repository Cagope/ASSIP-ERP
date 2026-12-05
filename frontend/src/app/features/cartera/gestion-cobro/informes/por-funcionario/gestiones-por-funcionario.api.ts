import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';
import { Agencia, Filtro, FiltrosDisponibles, Informe } from './gestiones-por-funcionario.models';

@Injectable({ providedIn: 'root' })
export class GestionesPorFuncionarioApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cartera/gestion-cobro/informes/por-funcionario`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  filtros(idAgencia: number | null) {
    return this.http.get<FiltrosDisponibles>(`${this.url}/filtros`, { params: idAgencia === null ? new HttpParams() : new HttpParams().set('idAgencia', idAgencia) });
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
