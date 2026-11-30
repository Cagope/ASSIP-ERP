import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom, timeout } from 'rxjs';
import { environment } from '../../../../../environments/environment';
export interface Agencia { id: number; codigo: string; nombre: string; }
export interface Asociado { documento: string; tipoDocumento: string; nombre: string; }
export interface Filtros { documento: string; agencia: number; agenciaEmisora: number; corte: string; expedicion: string; }
export interface Item { agencia: string; codigoProducto: string; producto: string; numero: string; saldo: number; }
export interface Resultado { asociado: Asociado; agencias: Agencia[]; emisora: Agencia; corte: string; expedicion: string; depositos: Item[]; cdats: Item[]; cartera: Item[]; rendimientos: Record<string, number>; pdfDisponible: boolean; advertencia: string; }
@Injectable({providedIn:'root'})
export class CertificadoSaldosApi {
  private http=inject(HttpClient);
  private base=`${environment.apiUrl}/depositos/informes/certificado-saldos`;
  agencias(){return firstValueFrom(this.http.get<Agencia[]>(`${this.base}/agencias`).pipe(timeout(30000)));}
  emisoras(){return firstValueFrom(this.http.get<Agencia[]>(`${this.base}/emisoras`).pipe(timeout(30000)));}
  periodos(agencia:number){return firstValueFrom(this.http.get<string[]>(`${this.base}/periodos`,{params:{agencia}}).pipe(timeout(30000)));}
  buscar(params:{documento:string;nombres:string;primero:string;segundo:string}){return firstValueFrom(this.http.get<Asociado[]>(`${this.base}/asociados`,{params}));}
  consultar(q:Filtros){return firstValueFrom(this.http.post<Resultado>(this.base,q));}
  pdf(q:Filtros){return firstValueFrom(this.http.post(`${this.base}/pdf`,q,{responseType:'blob'}));}
}
