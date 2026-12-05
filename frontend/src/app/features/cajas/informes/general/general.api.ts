import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

export interface Agencia {
  idAgencia: number;
  codigoAgencia: string;
  nombreAgencia: string;
}

export interface Caja {
  idCaja: number;
  codigoCaja: string;
  nombreCaja: string;
  tipoCaja: string;
}

export interface FiltroGeneral {
  idAgencia: number;
  fecha: string;
  idCaja: number | null;
}

export interface SaldoCaja {
  codigoCaja: string;
  nombreCaja: string;
  tipoCaja: string;
  estado: string;
  efectivoInicio: number;
  chequesInicio: number;
  efectivoFinal: number;
  chequesFinal: number;
  efectivoDiferencia: number | null;
  chequesDiferencia: number | null;
}

export interface Movimiento {
  codigoCaja: string;
  hora: string;
  departamento: string;
  codigoDepartamento: string;
  operacion: string;
  documento: string;
  referencia: string;
  concepto: string;
  medioPago: string;
  ingresos: number;
  egresos: number;
  tipoComprobante: string;
  numeroComprobante: string;
}

export interface ResultadoGeneral {
  agencia: string;
  fecha: string;
  caja: string;
  resumen: Record<string, Record<string, number>>;
  cajas: SaldoCaja[];
  movimientos: Movimiento[];
  cantidadMovimientos: number;
}

@Injectable({ providedIn: 'root' })
export class GeneralApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cajas/informes/general`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  cajas(idAgencia: number) {
    return this.http.get<Caja[]>(`${this.url}/cajas`, {
      params: new HttpParams().set('idAgencia', idAgencia)
    });
  }

  consultar(filtro: FiltroGeneral) {
    return this.http.post<ResultadoGeneral>(`${this.url}/consultar`, filtro);
  }
}
