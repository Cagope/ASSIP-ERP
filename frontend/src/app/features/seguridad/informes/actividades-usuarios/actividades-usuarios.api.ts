import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

export interface UsuarioOpcion {
  idUsuario: number;
  username: string;
  nombreCompleto: string;
}

export interface ActividadUsuario {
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
export class ActividadesUsuariosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/seguridad/informes/actividades-usuarios`;

  usuarios() {
    return this.http.get<UsuarioOpcion[]>(`${this.url}/usuarios`);
  }

  consultar(idUsuario: number, desde: string, hasta: string) {
    return this.http.get<ActividadUsuario[]>(this.url, { params: this.parametros(idUsuario, desde, hasta) });
  }

  exportar(formato: 'excel' | 'pdf', idUsuario: number, desde: string, hasta: string) {
    return this.http.get(`${this.url}/${formato}`, {
      params: this.parametros(idUsuario, desde, hasta),
      responseType: 'blob'
    });
  }

  private parametros(idUsuario: number, desde: string, hasta: string): HttpParams {
    return new HttpParams().set('idUsuario', idUsuario).set('desde', desde).set('hasta', hasta);
  }
}
