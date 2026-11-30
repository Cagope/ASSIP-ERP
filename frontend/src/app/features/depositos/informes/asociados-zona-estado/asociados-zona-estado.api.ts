import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../environments/environment';
export interface AsociadosZonaEstadoDetalle {
  codigoAgencia: string;
  agencia: string;
  cuenta: string;
  documento: string;
  nombre: string;
  fechaApertura: string | null;
  estado: string;
  zona: string;
  subzona: string;
  direccion: string | null;
  celular: string | null;
  telefono: string | null;
  correo: string | null;
  saldo: number;
}

export interface AsociadosZonaEstadoResponse {
  fecha: string;
  estado: string;
  detalle: AsociadosZonaEstadoDetalle[];
  resumen: {
    asociados: number;
    cuentas: number;
    zonas: number;
    subzonas: number;
    aportes: number;
  };
}

@Injectable({ providedIn: 'root' })
export class AsociadosZonaEstadoApi {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/depositos/informes/asociados-zona-estado`;
  filtros() { return firstValueFrom(this.http.get<any>(`${this.base}/filtros`)); }
  consultar(f: any) { return firstValueFrom(this.http.post<AsociadosZonaEstadoResponse>(`${this.base}/consultar`, f)); }
  exportar(f: any) { return firstValueFrom(this.http.post<AsociadosZonaEstadoResponse>(`${this.base}/exportar`, f)); }
  imprimir(f: any) { return firstValueFrom(this.http.post(`${this.base}/imprimir`, f, { responseType: 'blob' })); }
}
