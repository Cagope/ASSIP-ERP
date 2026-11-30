import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Corte, Resultado, Opcion } from './cartera-prorrogas.models';
@Injectable({providedIn:'root'})
export class CarteraProrrogasApi {
  private http=inject(HttpClient);
  private url=`${environment.apiUrl}/cartera/informes/prorrogas`;
  agencias(){return this.http.get<Agencia[]>(`${this.url}/agencias`);}
  filtros(){return this.http.get<{clasificaciones: Opcion[]; lineas: Opcion[]; zonas: Opcion[]; subzonas: Opcion[]; municipios: Opcion[]}>(`${this.url}/filtros`);}
  consultar(desde:string,hasta:string,idAgencia:number,modalidad:string,clasificacion:string,linea:string,garantia:string,zona:string,estado:string,cantidad:number){
    const base={idAgencia,modalidad,clasificacion,linea,garantia,zona,estado,cantidad};
    return this.http.get<Resultado>(this.url,{params: modalidad==='CREDITOS'?base:{...base,desde,hasta}});
  }
}
