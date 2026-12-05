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

export interface Departamento {
  clave: string;
  codigo: string;
  nombre: string;
}

export interface FiltroDepartamento {
  idAgencia: number;
  fecha: string;
  idCaja: number | null;
  departamento: string;
}

export interface ResumenDepartamento {
  codigo: string;
  departamento: string;
  ingresosEfectivo: number;
  ingresosCheques: number;
  ingresosOtros: number;
  egresosEfectivo: number;
  egresosCheques: number;
  egresosOtros: number;
  cantidadMovimientos: number;
}

export interface Movimiento {
  codigoCaja: string;
  hora: string;
  codigo: string;
  departamento: string;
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

export interface ResultadoDepartamento {
  agencia: string;
  fecha: string;
  caja: string;
  departamento: string;
  resumen: ResumenDepartamento[];
  totales: ResumenDepartamento;
  movimientos: Movimiento[];
  cantidadMovimientos: number;
}

@Injectable({ providedIn: 'root' })
export class DepartamentoApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cajas/informes/departamento`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  cajas(idAgencia: number) {
    return this.http.get<Caja[]>(`${this.url}/cajas`, {
      params: new HttpParams().set('idAgencia', idAgencia)
    });
  }

  departamentos(idAgencia: number) {
    return this.http.get<Departamento[]>(`${this.url}/departamentos`, {
      params: new HttpParams().set('idAgencia', idAgencia)
    });
  }

  consultar(filtro: FiltroDepartamento) {
    return this.http.post<ResultadoDepartamento>(`${this.url}/consultar`, filtro);
  }
}
