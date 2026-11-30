import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Resultado, Opcion } from './cartera-obligaciones-codeudor.models';
@Injectable({providedIn:'root'})
export class CarteraObligacionesCodeudorApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cartera/informes/obligaciones-codeudor`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  filtros() { return this.http.get<Record<string,Opcion[]>>(`${this.url}/filtros`); }
  consultar(params: Record<string,string|number>) { return this.http.get<Resultado>(this.url,{params}); }
}
