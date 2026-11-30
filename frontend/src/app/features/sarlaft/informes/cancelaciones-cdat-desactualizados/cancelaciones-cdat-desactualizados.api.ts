import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { FiltrosCancelacionesCdat, CancelacionCdatDesactualizada } from './cancelaciones-cdat-desactualizados.models';

@Injectable({ providedIn: 'root' })
export class CancelacionesCdatDesactualizadosApi {
  private readonly http = inject(HttpClient);

  consultar(filtros: FiltrosCancelacionesCdat) {
    return this.http.post<CancelacionCdatDesactualizada[]>(
      `${environment.apiUrl}/sarlaft/informes/cancelaciones-cdat-desactualizados`,
      filtros
    );
  }
}
