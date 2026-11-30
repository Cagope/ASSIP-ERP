import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../../environments/environment';
import { Agencia, Filtros, Resultado } from './verificacion-tac.models';
@Injectable({ providedIn: 'root' })
export class VerificacionTacApi {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/depositos/informes/tac/verificacion`;
  agencias() { return firstValueFrom(this.http.get<Agencia[]>(`${this.base}/agencias`)); }
  consultar(q: Filtros) { return firstValueFrom(this.http.post<Resultado>(this.base, q)); }
  excel(q: Filtros) { return firstValueFrom(this.http.post(`${this.base}/excel`, q, { responseType: 'blob' })); }
}
