import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Corte, Resultado, Opcion } from './cartera-lineas.models';
@Injectable({providedIn:'root'})
export class CarteraLineasApi {
  private http=inject(HttpClient);
  private url=`${environment.apiUrl}/cartera/informes/lineas`;
  agencias(){return this.http.get<Agencia[]>(`${this.url}/agencias`);}
  cortes(){return this.http.get<Corte[]>(`${this.url}/cortes`);}
  filtros(){return this.http.get<{clasificaciones: Opcion[]; lineas: Opcion[]}>(`${this.url}/filtros`);}
  consultar(corte:string,idAgencia:number,modalidad:string,clasificacion:string,linea:string,garantia:string){return this.http.get<Resultado>(this.url,{params: modalidad === "ACTUAL" ? {idAgencia,modalidad,clasificacion,linea,garantia} : {corte,idAgencia,modalidad,clasificacion,linea,garantia}});}
}
