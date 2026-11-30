import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ChequesCajaApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/tesoreria/informes/cheques-caja`;
  consultar(filtros: { agencia: number; caja: number; banco: number; estado: string }) {
    return firstValueFrom(this.http.post<any>(`${this.base}/consultar`, filtros));
  }
  catalogo(nombre: string) {
    return firstValueFrom(this.http.get<any[]>(`${this.base}/${nombre}`));
  }
}
