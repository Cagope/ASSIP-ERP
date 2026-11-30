import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { FiltrosAperturasCdat, AperturaCdatDesactualizada } from './aperturas-cdat-desactualizados.models';

@Injectable({ providedIn: 'root' })
export class AperturasCdatDesactualizadosApi {
  private readonly http = inject(HttpClient);

  consultar(filtros: FiltrosAperturasCdat) {
    return this.http.post<AperturaCdatDesactualizada[]>(
      `${environment.apiUrl}/sarlaft/informes/aperturas-cdat-desactualizados`,
      filtros
    );
  }
}
