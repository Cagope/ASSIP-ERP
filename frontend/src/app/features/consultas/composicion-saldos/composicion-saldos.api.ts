import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../environments/environment';

export type Producto = 'DEPOSITOS' | 'CARTERA' | 'CDAT';
export interface Filtros {
  corte: string;
  idAgencia: number;
  tipo: string;
}
export interface Categoria {
  codigo: string;
  nombreForma?: string;
  categoria: string;
  personas: number;
  saldo: number;
}

@Injectable({ providedIn: 'root' })
export class ComposicionSaldosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/consultas/composicion-saldos`;

  tipos() {
    return this.http.get<string[]>(`${this.url}/tipos`);
  }

  consultar(producto: Producto, filtros: Filtros) {
    return this.http.post<Categoria[]>(`${this.url}/${producto}/consultar`, filtros);
  }

  excel(producto: Producto, filtros: Filtros) {
    return this.http.post(`${this.url}/${producto}/excel`, filtros, { responseType: 'blob' });
  }
}
