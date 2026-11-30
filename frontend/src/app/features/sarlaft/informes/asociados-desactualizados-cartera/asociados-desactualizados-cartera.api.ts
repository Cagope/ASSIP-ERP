import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { AsociadoCartera } from './asociados-desactualizados-cartera.models';

@Injectable({ providedIn: 'root' })
export class AsociadosDesactualizadosCarteraApi {
  private readonly http = inject(HttpClient);

  consultar(filtros: { estado: string; fechaCorte: string }) {
    return this.http.post<AsociadoCartera[]>(
      `${environment.apiUrl}/sarlaft/informes/asociados-desactualizados-cartera`, filtros
    );
  }
}
