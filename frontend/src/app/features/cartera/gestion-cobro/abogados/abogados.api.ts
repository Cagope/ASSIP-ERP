import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Abogado, AbogadoPersona, AbogadoRequest } from './abogados.models';

@Injectable({ providedIn: 'root' })
export class AbogadosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cartera/gestion-cobro/abogados`;

  listar() {
    return this.http.get<Abogado[]>(this.url);
  }

  personas(buscar: string) {
    return this.http.get<AbogadoPersona[]>(`${this.url}/personas`, { params: { buscar } });
  }

  guardar(id: number | null, datos: AbogadoRequest) {
    return id === null ? this.http.post<Abogado>(this.url, datos)
      : this.http.put<Abogado>(`${this.url}/${id}`, datos);
  }

  cargarFirma(id: number, archivo: File) {
    const datos = new FormData();
    datos.append('archivo', archivo);
    return this.http.post<Abogado>(`${this.url}/${id}/firma`, datos);
  }

  firma(id: number) {
    return this.http.get(`${this.url}/${id}/firma`, { responseType: 'blob' });
  }
}
