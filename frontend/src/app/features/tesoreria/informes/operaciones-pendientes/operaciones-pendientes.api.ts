import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../environments/environment';

export interface Filtros {
  agencia: number;
  modulo: string;
  proceso: string;
  naturaleza: string;
  estado: string;
  antiguedad: string;
  tercero: string;
  funcionario: string;
}

export interface Opciones {
  agencias: { idAgencia: number; codigoAgencia: string; nombreAgencia: string }[];
  modulos: string[];
  procesos: { modulo: string; proceso: string }[];
  funcionarios: { usuario: string; nombre: string }[];
  rangos: string[];
}

export interface Fila {
  codigoAgencia: string;
  nombreAgencia: string;
  moduloOrigen: string;
  procesoOrigen: string;
  naturaleza: string;
  fechaDocumento: string;
  diasAntiguedad: number;
  rangoAntiguedad: string;
  documento: string | null;
  nombreTercero: string | null;
  concepto: string;
  valorOriginal: number;
  valorEjecutado: number;
  saldoPendiente: number;
  porcentajeEjecucion: number;
  estado: string;
  usuarioRegistro: string | null;
  funcionarioRegistro: string | null;
  fechaCreacion: string;
  fechaEdicion: string | null;
}

export interface Resumen {
  operaciones: number;
  pendientes: number;
  parciales: number;
  cantidadEntradas: number;
  cantidadSalidas: number;
  entradas: number;
  salidas: number;
  valorPendiente: number;
  antiguedadPromedio: number;
  mayorAntiguedad: number;
}

export interface Informe {
  fechaConsulta: string;
  filas: Fila[];
  resumen: Resumen;
  porAgencia: Record<string, Resumen>;
  porModulo: Record<string, Resumen>;
  porProceso: Record<string, Resumen>;
  porAntiguedad: Record<string, Resumen>;
}

@Injectable({ providedIn: 'root' })
export class OperacionesPendientesInformeApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/tesoreria/informes/operaciones-pendientes`;

  filtros() {
    return firstValueFrom(this.http.get<Opciones>(`${this.base}/filtros`));
  }

  private parametros(f: Filtros): HttpParams {
    return new HttpParams({ fromObject: { ...f } });
  }

  consultar(f: Filtros) {
    return firstValueFrom(this.http.get<Informe>(this.base, {
      params: this.parametros(f)
    }));
  }

  exportar(f: Filtros) {
    return firstValueFrom(this.http.get(`${this.base}/excel`, {
      params: this.parametros(f),
      responseType: 'blob'
    }));
  }
}
