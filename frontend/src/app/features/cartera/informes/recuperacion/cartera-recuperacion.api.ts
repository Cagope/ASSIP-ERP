import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Filtros, Resultado } from './cartera-recuperacion.models';
@Injectable({providedIn: 'root'})
export class CarteraRecuperacionApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cartera/informes/recuperacion`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  filtros() { return this.http.get<Filtros>(`${this.url}/filtros`); }
  consultar(desde: string, hasta: string, idAgencia: number, clasificacion: string, linea: string, garantia: string) {
    return this.http.get<Resultado>(this.url, {params: {desde, hasta, idAgencia, clasificacion, linea, garantia}});
  }
}
