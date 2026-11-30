import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ValoresCanjeApi {

  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/depositos/informes/valores-canje`;

  // ======================================================
  // 🔍 Consulta principal (FUNCIONA Y NO SE TOCA)
  // ======================================================
  consultar(filtros: { agencia: number; codigoForma: string }) {
    return this.http
      .post<any>(`${this.base}/consultar`, filtros)
      .toPromise();
  }

  listarAgencias() {
    return this.http.get<any[]>(`${this.base}/agencias`);
  }

  listarFormasAhorro() {
    return this.http.get<any[]>(`${this.base}/formas-ahorro`).toPromise();
  }
}
