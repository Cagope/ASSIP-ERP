import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Resultado, Opcion } from './cartera-movimientos-costas-judiciales.models';
@Injectable({providedIn:'root'})
export class CarteraMovimientosCostasJudicialesApi {
  private http = inject(HttpClient);
  private url = `${environment.apiUrl}/cartera/informes/movimientos-costas-judiciales`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  filtros() { return this.http.get<Record<string,Opcion[]>>(`${this.url}/filtros`); }
  consultar(params: Record<string,string|number>) { return this.http.get<Resultado>(this.url,{params}); }
}
