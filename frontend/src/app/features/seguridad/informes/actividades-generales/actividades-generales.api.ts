import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

export interface ActividadGeneral {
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
export class ActividadesGeneralesApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/seguridad/informes/actividades-generales`;

  consultar(desde: string, hasta: string, usuario: string, modulo: string, actividad: string) {
    return this.http.get<ActividadGeneral[]>(this.url, { params: this.parametros(desde, hasta, usuario, modulo, actividad) });
  }

  exportar(formato: 'excel' | 'pdf', desde: string, hasta: string, usuario: string, modulo: string, actividad: string) {
    return this.http.get(`${this.url}/${formato}`, {
      params: this.parametros(desde, hasta, usuario, modulo, actividad),
      responseType: 'blob'
    });
  }

  private parametros(desde: string, hasta: string, usuario: string, modulo: string, actividad: string): HttpParams {
    return new HttpParams().set('desde', desde).set('hasta', hasta)
      .set('usuario', usuario).set('modulo', modulo).set('actividad', actividad);
  }
}
