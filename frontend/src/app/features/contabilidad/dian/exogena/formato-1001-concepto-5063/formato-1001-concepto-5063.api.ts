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
  anio: number | null;
  topeMinimo: number | null;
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
  valorIntereses: number;
  valorRetencion: number;
}

export interface Resultado {
  solicitud: Solicitud;
  codigoAgencia: string;
  nombreAgencia: string;
  asociados: number;
  totalIntereses: number;
  totalRetencion: number;
  detalle: Fila[];
}

@Injectable({ providedIn: 'root' })
export class Formato1001Concepto5063Api {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/dian/exogena/formato1001concepto5063`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(solicitud: Solicitud) {
    return this.http.post<Resultado>(`${this.url}/consultar`, solicitud);
  }
}
