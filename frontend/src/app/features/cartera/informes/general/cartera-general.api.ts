import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Corte, Resultado } from './cartera-general.models';
@Injectable({providedIn:'root'})
export class CarteraGeneralApi {
  private http=inject(HttpClient);
  private url=`${environment.apiUrl}/cartera/informes/general`;
  agencias(){return this.http.get<Agencia[]>(`${this.url}/agencias`);}
  cortes(){return this.http.get<Corte[]>(`${this.url}/cortes`);}
  consultar(corte:string,idAgencia:number){return this.http.get<Resultado>(this.url,{params:{corte,idAgencia}});}
}
