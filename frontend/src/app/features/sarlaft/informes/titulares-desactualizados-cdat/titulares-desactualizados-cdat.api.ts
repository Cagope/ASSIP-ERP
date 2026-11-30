import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { TitularCdat, AgenciaCdat } from './titulares-desactualizados-cdat.models';

@Injectable({ providedIn: 'root' })
export class TitularesDesactualizadosCdatApi {
  private readonly http = inject(HttpClient);

  agencias() {
    return this.http.get<AgenciaCdat[]>(`${environment.apiUrl}/sarlaft/informes/titulares-desactualizados-cdat/agencias`);
  }

  consultar(filtros: { idAgencia: number; estado: string }) {
    return this.http.post<TitularCdat[]>(
      `${environment.apiUrl}/sarlaft/informes/titulares-desactualizados-cdat`, filtros
    );
  }
}
