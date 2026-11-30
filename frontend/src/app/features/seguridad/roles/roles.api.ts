import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../environments/environment';
import { PermisoRol, Rol, RolGuardar } from './roles.models';

@Injectable({ providedIn: 'root' })
export class RolesApi {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/seguridad/roles`;
  private readonly rolPermisosUrl = `${environment.apiUrl}/seguridad/rol-permisos`;

  listar(auditar = false) {
    return this.http.get<Rol[]>(this.baseUrl, { params: new HttpParams().set('auditar', String(auditar)) });
  }

  obtener(idRol: number) {
    return this.http.get<Rol>(`${this.baseUrl}/${idRol}`);
  }

  crear(data: RolGuardar) {
    return this.http.post<Rol>(this.baseUrl, data);
  }

  actualizar(idRol: number, data: RolGuardar) {
    return this.http.put<Rol>(`${this.baseUrl}/${idRol}`, data);
  }

  cambiarEstado(idRol: number, activo: boolean) {
    const params = new HttpParams().set('activo', String(activo));
    return this.http.patch<Rol>(`${this.baseUrl}/${idRol}/estado`, null, { params });
  }

  listarPermisosRol(idRol: number) {
    return this.http.get<PermisoRol[]>(`${this.rolPermisosUrl}/${idRol}`);
  }

  actualizarPermisosRol(idRol: number, idsPermisos: number[]) {
    return this.http.put<PermisoRol[]>(`${this.rolPermisosUrl}/${idRol}`, idsPermisos);
  }
}
