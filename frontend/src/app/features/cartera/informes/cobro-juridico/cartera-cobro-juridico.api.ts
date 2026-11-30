import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Corte, Resultado, Opcion } from './cartera-cobro-juridico.models';
@Injectable({providedIn:'root'})
export class CarteraCobroJuridicoApi {
  private http=inject(HttpClient);
  private url=`${environment.apiUrl}/cartera/informes/cobro-juridico`;
  agencias(){return this.http.get<Agencia[]>(`${this.url}/agencias`);}
  cortes(){return this.http.get<Corte[]>(`${this.url}/cortes`);}
  filtros(){return this.http.get<{clasificaciones: Opcion[]; lineas: Opcion[]; zonas: Opcion[]; subzonas: Opcion[]; municipios: Opcion[]}>(`${this.url}/filtros`);}
  consultar(corte:string,idAgencia:number,modalidad:string,clasificacion:string,linea:string,garantia:string,zona:string,subzona:string,municipio:string,estado:string,juridico:string,edad:string,documento:string){return this.http.get<Resultado>(this.url,{params: modalidad === "ACTUAL" ? {idAgencia,modalidad,clasificacion,linea,garantia,zona,subzona,municipio,estado,juridico,edad,documento} : {corte,idAgencia,modalidad,clasificacion,linea,garantia,zona,subzona,municipio,estado,juridico,edad,documento}});}
}
