import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Corte, Resultado } from './cartera-edades-mora.models';
@Injectable({providedIn:'root'})
export class CarteraEdadesMoraApi {
  private http=inject(HttpClient);
  private url=`${environment.apiUrl}/cartera/informes/edades-mora`;
  agencias(){return this.http.get<Agencia[]>(`${this.url}/agencias`);}
  cortes(){return this.http.get<Corte[]>(`${this.url}/cortes`);}
  consultar(corte:string,idAgencia:number,modalidad:string){return this.http.get<Resultado>(this.url,{params: modalidad === "ACTUAL" ? {idAgencia,modalidad} : {corte,idAgencia,modalidad}});}
}
