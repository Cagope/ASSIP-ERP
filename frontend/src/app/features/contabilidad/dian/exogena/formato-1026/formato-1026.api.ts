import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface Solicitud {
  idAgencia: number;
  fechaInicial: string;
  fechaFinal: string;
  topeMinimo: number | null;
}

export interface Fila {
  codigoDian: string;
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
  valorSaldo: number;
}

export interface Resultado {
  solicitud: Solicitud;
  codigoAgencia: string;
  procesados: number;
  excluidos: number;
  valorTotal: number;
  detalle: Fila[];
}

@Injectable({ providedIn: 'root' })
export class Formato1026Api {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/dian/exogena/formato1026`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(solicitud: Solicitud) {
    return this.http.post<Resultado>(`${this.url}/consultar`, solicitud);
  }
}
