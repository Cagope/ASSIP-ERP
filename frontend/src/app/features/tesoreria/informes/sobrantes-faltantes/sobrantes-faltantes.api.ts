import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../environments/environment';

export interface Filtros {
  agencia: number;
  caja: number;
  cajero: string;
  tipo: string;
  fechaInicial: string;
  fechaFinal: string;
}

export interface Agencia {
  idAgencia: number;
  codigoAgencia: string;
  nombreAgencia: string;
}

export interface Caja {
  idCaja: number;
  idAgencia: number;
  codigoCaja: string;
  nombreCaja: string;
}

export interface Fila {
  fecha_contable: string;
  codigo_agencia: string;
  nombre_agencia: string;
  codigo_caja: string;
  nombre_caja: string;
  documento_cajero: string | null;
  nombre_cajero: string;
  tipo_comprobante: string;
  numero_comprobante: string;
  concepto: string;
  sobrante: number;
  faltante: number;
  estado: string;
  usuario_registro: string;
  funcionario_registro: string;
  fecha_registro: string;
}

export interface Informe {
  filas: Fila[];
  cantidadSobrantes: number;
  cantidadFaltantes: number;
  sobrantes: number;
  faltantes: number;
  diferencia: number;
  valorAbsoluto: number;
}

@Injectable({ providedIn: 'root' })
export class SobrantesFaltantesInformeApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/tesoreria/informes/sobrantes-faltantes`;

  agencias() {
    return firstValueFrom(this.http.get<Agencia[]>(`${this.base}/agencias`));
  }

  cajas() {
    return firstValueFrom(this.http.get<Caja[]>(`${this.base}/cajas`));
  }

  consultar(filtros: Filtros) {
    return firstValueFrom(this.http.post<Informe>(`${this.base}/consultar`, filtros));
  }

  exportar(filtros: Filtros, formato: 'excel' | 'pdf') {
    return firstValueFrom(this.http.post(`${this.base}/exportar/${formato}`, filtros, {
      responseType: 'blob'
    }));
  }
}
