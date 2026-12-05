import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../../environments/environment';

export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface Solicitud {
  modalidad: 'RESUMIDO' | 'DETALLADO';
  idAgencia: number;
  desde: string;
  hasta: string;
  cuentaDesde: string;
  cuentaHasta: string;
  documento: string;
}

export interface Fila {
  cuenta: string | null;
  nombreCuenta: string | null;
  naturaleza: string | null;
  tipoDocumento: string | null;
  documento: string | null;
  dv: string | null;
  primerApellido: string | null;
  segundoApellido: string | null;
  primerNombre: string | null;
  segundoNombre: string | null;
  razonSocial: string | null;
  direccion: string | null;
  departamento: string | null;
  ciudad: string | null;
  pais: string | null;
  totalDebitos: number;
  totalCreditos: number;
  movimientoNeto: number;
  cantidadMovimientos: number;
  agencia: string;
  fecha: string;
  tipoComprobante: string;
  numeroComprobante: string;
  detalleMovimiento: string;
}

export interface Totales {
  registros: number;
  cuentas: number;
  terceros: number;
  movimientos: number;
  totalDebitos: number;
  totalCreditos: number;
  diferencia: number;
  registrosNetoCero: number;
}

export interface Resultado {
  agencia: string;
  totales: Totales;
  detalle: Fila[];
  cantidadAlertas: number;
}

@Injectable({ providedIn: 'root' })
export class AuxiliarResumidoApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/dian/herramientas/auxiliarresumido`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(filtro: Solicitud) {
    return this.http.post<Resultado>(`${this.url}/consultar`, filtro);
  }

  exportar(filtro: Solicitud) {
    return this.http.post(`${this.url}/exportar`, filtro, {
      responseType: 'blob'
    });
  }
}
