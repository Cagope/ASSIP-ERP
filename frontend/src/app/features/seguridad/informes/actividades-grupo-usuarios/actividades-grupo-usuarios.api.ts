import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

export interface ActividadGrupoUsuario {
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

export interface UsuarioOpcion {
  idUsuario: number;
  username: string;
  nombreCompleto: string;
}

@Injectable({ providedIn: 'root' })
export class ActividadesGrupoUsuariosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/seguridad/informes/actividades-grupo-usuarios`;

  usuarios() {
    return this.http.get<UsuarioOpcion[]>(`${this.url}/usuarios`);
  }

  consultar(idsUsuarios: number[], desde: string, hasta: string) {
    return this.http.get<ActividadGrupoUsuario[]>(this.url, { params: this.parametros(idsUsuarios, desde, hasta) });
  }

  exportar(formato: 'excel' | 'pdf', idsUsuarios: number[], desde: string, hasta: string) {
    return this.http.get(`${this.url}/${formato}`, {
      params: this.parametros(idsUsuarios, desde, hasta),
      responseType: 'blob'
    });
  }

  private parametros(idsUsuarios: number[], desde: string, hasta: string): HttpParams {
    let params = new HttpParams().set('desde', desde).set('hasta', hasta);
    for (const id of idsUsuarios) params = params.append('idsUsuarios', String(id));
    return params;
  }
}
