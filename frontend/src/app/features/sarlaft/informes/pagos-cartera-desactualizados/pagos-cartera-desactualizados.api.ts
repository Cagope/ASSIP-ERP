import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { FiltrosPagosCartera, PagoCarteraDesactualizado } from './pagos-cartera-desactualizados.models';

@Injectable({ providedIn: 'root' })
export class PagosCarteraDesactualizadosApi {
  private readonly http = inject(HttpClient);

  consultar(filtros: FiltrosPagosCartera) {
    return this.http.post<PagoCarteraDesactualizado[]>(
      `${environment.apiUrl}/sarlaft/informes/pagos-cartera-desactualizados`,
      filtros
    );
  }
}
