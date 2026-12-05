import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../environments/environment';

export interface Filtros {
  agencia: number;
  modalidad: 'FECHA' | 'ULTIMA';
  fecha: string;
  tipoCaja: string;
  estado: string;
}

export interface Agencia {
  idAgencia: number;
  codigoAgencia: string;
  nombreAgencia: string;
}

export interface Fila {
  codigo_agencia: string;
  nombre_agencia: string;
  codigo_caja: string;
  nombre_caja: string;
  tipo_caja: string;
  fecha_contable: string | null;
  estado_provision: string;
  estado_control: string;
  observaciones: string;
  provisiones_anteriores: number;
  efectivo_inicio: number | null;
  ingresos: number | null;
  egresos: number | null;
  efectivo_total: number | null;
  saldo_ventanilla: number | null;
  saldo_caja_interna: number | null;
  fondo_sugerido_ventanilla: number | null;
  limite_maximo_ventanilla: number | null;
  saldo_minimo_caja: number | null;
  saldo_maximo_caja: number | null;
  exceso_caja: number | null;
  deficit_caja: number | null;
  exceso_ventanilla: number | null;
  bajo_fondo_ventanilla: number | null;
}

export interface Informe {
  filas: Fila[];
  resumen: Record<string, number>;
}

@Injectable({ providedIn: 'root' })
export class LimitesEfectivoApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/tesoreria/informes/limites-efectivo`;

  agencias() {
    return firstValueFrom(this.http.get<Agencia[]>(`${this.base}/agencias`));
  }

  private parametros(f: Filtros): HttpParams {
    return new HttpParams({ fromObject: { ...f } });
  }

  consultar(f: Filtros) {
    return firstValueFrom(this.http.get<Informe>(this.base, { params: this.parametros(f) }));
  }

  exportar(f: Filtros) {
    return firstValueFrom(this.http.get(`${this.base}/excel`, {
      params: this.parametros(f),
      responseType: 'blob'
    }));
  }
}
