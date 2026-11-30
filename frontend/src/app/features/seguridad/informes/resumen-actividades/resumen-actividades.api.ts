import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

export interface ResumenActividad {
  idUsuario: number;
  usuario: string;
  modulo: string;
  accion: string;
  cantidad: number;
}

@Injectable({ providedIn: 'root' })
export class ResumenActividadesApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/seguridad/informes/resumen-actividades`;

  consultar(desde: string, hasta: string, usuario = '', modulo = '', actividad = '') {
    return this.http.get<ResumenActividad[]>(this.url, { params: this.parametros(desde, hasta, usuario, modulo, actividad) });
  }

  exportar(formato: 'excel' | 'pdf', desde: string, hasta: string, usuario = '', modulo = '', actividad = '') {
    return this.http.get(`${this.url}/${formato}`, {
      params: this.parametros(desde, hasta, usuario, modulo, actividad),
      responseType: 'blob'
    });
  }

  private parametros(desde: string, hasta: string, usuario: string, modulo: string, actividad: string): HttpParams {
    let params = new HttpParams().set('desde', desde).set('hasta', hasta);
    if (usuario.trim()) params = params.set('usuario', usuario.trim());
    if (modulo.trim()) params = params.set('modulo', modulo.trim());
    if (actividad.trim()) params = params.set('actividad', actividad.trim());
    return params;
  }
}
