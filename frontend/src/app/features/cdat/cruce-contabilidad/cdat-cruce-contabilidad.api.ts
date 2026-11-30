import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../environments/environment';

export interface AgenciaCruce {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface SolicitudCruce {
  idAgencia: number | null;
  fechaCorte: string;
}

export interface SaldosCruce {
  saldo_contabilidad: number | null;
  saldo_cdat: number | null;
  diferencia: number | null;
}

export interface FilaCruce extends AgenciaCruce, SaldosCruce {
  codigo_cuenta: string;
  nombre_cuenta: string;
  fecha_base_cdat: string | null;
  fecha_base_contabilidad: string | null;
  resultado_cruce: string;
}

export interface RespuestaCruce {
  solicitud: SolicitudCruce;
  detalle: FilaCruce[];
  resumen: SaldosCruce & { completo: boolean };
}

@Injectable({ providedIn: 'root' })
export class CdatCruceContabilidadApi {
  private readonly baseUrl = `${environment.apiUrl}/cdat/cruce-contabilidad`;

  constructor(private http: HttpClient) {}

  agencias(): Promise<AgenciaCruce[]> {
    return firstValueFrom(this.http.get<AgenciaCruce[]>(`${this.baseUrl}/agencias`));
  }

  consultar(solicitud: SolicitudCruce): Promise<RespuestaCruce> {
    return firstValueFrom(this.http.post<RespuestaCruce>(`${this.baseUrl}/consultar`, solicitud));
  }
  imprimir(resultado: RespuestaCruce): Promise<Blob> {
    return firstValueFrom(this.http.post(`${this.baseUrl}/pdf`, resultado, { responseType: 'blob' }));
  }
}
