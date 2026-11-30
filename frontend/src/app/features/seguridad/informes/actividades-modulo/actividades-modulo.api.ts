import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

export interface ActividadModulo {
  fuente: string;
  idRegistro: number;
  idUsuario: number;
  usuario: string;
  fechaHora: string;
  modulo: string;
  accion: string;
  descripcion: string;
  resultado: string | null;
  ipOrigen: string | null;
}

@Injectable({ providedIn: 'root' })
export class ActividadesModuloApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/seguridad/informes/actividades-modulo`;

  modulos() {
    return this.http.get<string[]>(`${this.url}/modulos`);
  }

  consultar(modulo: string, desde: string, hasta: string) {
    return this.http.get<ActividadModulo[]>(this.url, { params: this.parametros(modulo, desde, hasta) });
  }

  exportar(formato: 'excel' | 'pdf', modulo: string, desde: string, hasta: string) {
    return this.http.get(`${this.url}/${formato}`, {
      params: this.parametros(modulo, desde, hasta),
      responseType: 'blob'
    });
  }

  private parametros(modulo: string, desde: string, hasta: string): HttpParams {
    return new HttpParams().set('modulo', modulo).set('desde', desde).set('hasta', hasta);
  }
}
