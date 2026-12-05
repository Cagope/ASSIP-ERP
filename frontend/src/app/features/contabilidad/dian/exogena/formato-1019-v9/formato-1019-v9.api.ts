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
  mes: number | null;
  topeSaldos: number | null;
  topeMovimientosCredito: number | null;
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
  codigoCuenta: string;
  tipoCuenta: string;
  gmf: string;
  valorSaldo: number;
  promedioDiario: number;
  medianaDiaria: number;
  valorMaximo: number;
  valorMinimo: number;
  movimientosCreditos: number;
  cantidadCreditos: number;
  promedioCreditos: number;
  medianaCreditos: number;
  movimientosDebitos: number;
  cantidadDebitos: number;
  promedioDebitos: number;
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
export class Formato1019V9Api {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/dian/exogena/formato1019v9`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(solicitud: Solicitud) {
    return this.http.post<Resultado>(`${this.url}/consultar`, solicitud);
  }
}
