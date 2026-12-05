import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../environments/environment';

export interface CajaAbierta {
  idCaja: number;
  idProvision: number;
  codigoCaja: string;
  nombreCaja: string;
  tipoCaja: string;
  efectivoDisponible: number;
  cajero: { idDatosPersonal: number; documento: string; nombre: string } | null;
}

export interface AjusteRequest {
  idAgencia: number;
  idCaja: number;
  idProvision: number;
  fechaContable: string;
  tipo: 'SOBRANTE' | 'FALTANTE';
  idCuentaContrapartida: number;
  idDatosPersonal: number;
  valor: number;
  concepto: string;
}

export interface Resultado {
  tipoComprobante: string;
  numeroComprobante: string | null;
  caja: string;
  fecha: string;
  partidas: { idCuenta: number; codigo: string; nombre: string; debito: number; credito: number }[];
}

@Injectable({ providedIn: 'root' })
export class SobrantesFaltantesApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/tesoreria/sobrantes-faltantes`;

  cajas(idAgencia: number, fechaContable: string) {
    return this.http.get<CajaAbierta[]>(`${this.base}/cajas`, {
      params: { idAgencia, fechaContable }
    });
  }

  preview(request: AjusteRequest) {
    return this.http.post<Resultado>(`${this.base}/preview-contable`, request);
  }

  aplicar(request: AjusteRequest) {
    return this.http.post<Resultado>(`${this.base}/aplicar`, request);
  }
}
