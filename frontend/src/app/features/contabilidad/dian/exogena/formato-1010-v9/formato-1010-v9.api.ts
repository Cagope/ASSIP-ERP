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
  fecha_cierre: string;
}

export interface Solicitud {
  idAgencia: number;
  anio: number | null;
  mes: number | null;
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
  valorAportes: number;
  primaColocacion: number;
  participacion: number;
  porcentajeParticipacion: number;
  posicionesDecimales: string;
}

export interface Resultado {
  solicitud: Solicitud;
  codigoAgencia: string;
  nombreAgencia: string;
  asociados: number;
  totalAportes: number;
  detalle: Fila[];
}

@Injectable({ providedIn: 'root' })
export class Formato1010V9Api {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/contabilidad/dian/exogena/formato1010v9`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  periodos() {
    return this.http.get<Periodo[]>(`${this.url}/periodos`);
  }

  consultar(solicitud: Solicitud) {
    return this.http.post<Resultado>(`${this.url}/consultar`, solicitud);
  }
}
