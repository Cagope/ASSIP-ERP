import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../environments/environment';
export interface AhorrosSinAportesDetalle {
  agencia: string; forma: string; nombreForma: string; cuenta: string;
  documento: string; nombre: string; estado: string; ahorros: number; aportes: number; observacion: string;
}
export interface AhorrosSinAportesResponse {
  fecha: string; agencias: string[]; forma: string; detalle: AhorrosSinAportesDetalle[];
  resumen: { titulares: number; cuentas: number; formas: number; ahorros: number };
}
@Injectable({ providedIn: 'root' })
export class AhorrosSinAportesApi {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/depositos/informes/ahorros-sin-aportes`;
  filtros() { return firstValueFrom(this.http.get<any>(`${this.base}/filtros`)); }
  consultar(f: any) { return firstValueFrom(this.http.post<AhorrosSinAportesResponse>(`${this.base}/consultar`, f)); }
  exportar(f: any) { return firstValueFrom(this.http.post<AhorrosSinAportesResponse>(`${this.base}/exportar`, f)); }
}
