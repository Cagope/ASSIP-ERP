import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../../environments/environment';
import { UsuarioRolesPermisosInforme } from './usuarios-roles-permisos.models';

@Injectable({ providedIn: 'root' })
export class UsuariosRolesPermisosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/seguridad/informes/usuarios-roles-permisos`;

  consultar(): Observable<UsuarioRolesPermisosInforme[]> {
    return this.http.get<UsuarioRolesPermisosInforme[]>(this.url);
  }

  descargarExcel(): Observable<Blob> {
    return this.http.get(`${this.url}/excel`, { responseType: 'blob' });
  }

  descargarPdf(): Observable<Blob> {
    return this.http.get(`${this.url}/pdf`, { responseType: 'blob' });
  }
}
