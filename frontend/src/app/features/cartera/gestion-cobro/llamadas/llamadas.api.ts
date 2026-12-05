import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, LlamadasResponse } from './llamadas.models';

@Injectable({ providedIn: 'root' })
export class LlamadasApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cartera/gestion-cobro/llamadas`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(corte: string, idAgencia: number, buscar: string) {
    return this.http.get<LlamadasResponse>(this.url, {
      params: { corte, idAgencia, buscar }
    });
  }
  exportar(corte: string, idAgencia: number, buscar: string, linea: string,
           moraMin: number, moraMax: number, formato: 'pdf' | 'xlsx') {
    return this.http.get(`${this.url}/exportar`, {
      params: { corte, idAgencia, buscar, linea, moraMin, moraMax, formato },
      responseType: 'blob'
    });
  }

  resultados() {
    return this.http.get<import('./llamadas.models').ResultadoGestion[]>(`${this.url}/resultados`);
  }

  guardar(datos: import('./llamadas.models').GestionLlamada) {
    return this.http.post<{ mensaje: string }>(`${this.url}/gestiones`, datos);
  }


  historial(credito: number) {
    return this.http.get<import('./llamadas.models').HistorialGestion[]>(
      `${this.url}/historial/${credito}`
    );
  }

}
