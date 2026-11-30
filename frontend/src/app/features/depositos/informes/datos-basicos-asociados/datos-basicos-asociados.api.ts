import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class DatosBasicosAsociadosApi {

  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/depositos/informes/datos-basicos-asociados`;

  // ======================================================
  // 🔍 Consulta principal (FUNCIONA Y NO SE TOCA)
  // ======================================================
  consultar(filtros: { agencia: number; fechaCorte: string; codigoForma: string; tipoPersona: string }) {
    return this.http
      .post<any>(`${this.base}/consultar`, filtros)
      .toPromise();
  }

  listarFormasAhorro() {
    return this.http.get<any[]>(`${this.base}/formas-ahorro`).toPromise();
  }
}
