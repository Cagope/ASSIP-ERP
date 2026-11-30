import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';
import { Agencia, Periodo, Filtro, Resultado } from './libro-registro-social.models';

@Injectable({ providedIn: 'root' })
export class LibroRegistroSocialApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/informes/libro-registro-social`;
  agencias() { return this.http.get<Agencia[]>(`${this.url}/agencias`); }
  periodos() { return this.http.get<Periodo[]>(`${this.url}/periodos`); }
  consultar(filtro: Filtro) { return this.http.post<Resultado>(`${this.url}/consultar`, filtro); }
  pdf(filtro: Filtro) { return this.http.post(`${this.url}/pdf`, filtro, { responseType: 'blob' }); }
}
