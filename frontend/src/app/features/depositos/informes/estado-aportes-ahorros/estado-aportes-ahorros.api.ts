import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../environments/environment';
export interface EstadoAportesAhorrosDetalle {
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
  ahorros: number;
}

export interface EstadoAportesAhorrosResponse {
  fecha: string;
  estado: string;
  detalle: EstadoAportesAhorrosDetalle[];
  resumen: {
    asociados: number;
    cuentas: number;
    zonas: number;
    subzonas: number;
    aportes: number;
    ahorros: number;
  };
}

@Injectable({ providedIn: 'root' })
export class EstadoAportesAhorrosApi {
  private http = inject(HttpClient);
  private base = `${environment.apiUrl}/depositos/informes/estado-aportes-ahorros`;
  filtros() { return firstValueFrom(this.http.get<any>(`${this.base}/filtros`)); }
  consultar(f: any) { return firstValueFrom(this.http.post<EstadoAportesAhorrosResponse>(`${this.base}/consultar`, f)); }
  exportar(f: any) { return firstValueFrom(this.http.post<EstadoAportesAhorrosResponse>(`${this.base}/exportar`, f)); }
}
