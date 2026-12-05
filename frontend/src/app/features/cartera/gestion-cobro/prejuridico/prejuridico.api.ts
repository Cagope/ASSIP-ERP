import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, Abogado, Credito, Solicitud, Resultado } from './prejuridico.models';

@Injectable({ providedIn: 'root' })
export class PrejuridicoApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cartera/gestion-cobro/prejuridico`;

  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  abogados() { return this.http.get<Abogado[]>(`${this.url}/abogados`); }
  consultar(corte: string, idAgencia: number, actuacion: string, buscar: string) {
    return this.http.get<Credito[]>(this.url, { params: { corte, idAgencia, actuacion, buscar } });
  }
  generar(datos: Solicitud, individual: boolean) {
    return this.http.post<Resultado>(`${this.url}/${individual ? 'individual' : 'bloque'}`, datos);
  }
}
