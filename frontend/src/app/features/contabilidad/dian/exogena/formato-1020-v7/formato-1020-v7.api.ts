import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface Periodo {
  anio: number;
  mes: number;
}

export interface Solicitud {
  idAgencia: number;
  anio: number;
  mes: number;
  version: 'ORIGINAL_VB6' | 'AJUSTADA_ERP';
}

export interface Fila {
  tipoDocumento: string;
  documento: string;
  dv: string;
  primerApellido: string;
  segundoApellido: string;
  primerNombre: string;
  segundoNombre: string;
  razonSocial: string;
  direccion: string;
  departamento: string;
  ciudad: string;
  pais: string;
  numeroCdat: string;
  tipo: string;
  tipoMovimiento: string;
  saldoInicial: number;
  valorInversion: number;
  interesesCausados: number;
  interesesPagados: number;
  valorRetencion: number;
  saldoFinal: number;
}

export interface Resultado {
  solicitud: Solicitud;
  codigoAgencia: string;
  procesados: number;
  renovaciones: number;
  excluidos: number;
  detalle: Fila[];
}

@Injectable({ providedIn: 'root' })
export class Formato1020V7Api {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/dian/exogena/formato-1020-v7`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  periodos(idAgencia: number) {
    return this.http.get<Periodo[]>(`${this.url}/periodos`, { params: { idAgencia } });
  }

  consultar(solicitud: Solicitud) {
    return this.http.post<Resultado>(`${this.url}/consultar`, solicitud);
  }
}
