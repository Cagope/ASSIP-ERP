import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams, HttpResponse } from '@angular/common/http';
import { Observable, timeout } from 'rxjs';
import { environment } from '../../../../../environments/environment';

export interface AgenciaMovimientosDTO {
  idAgencia: number;
  codigoAgencia: string;
  nombreAgencia: string;
}

export interface MovimientoAsesorDTO {
  agencia: string;
  tipo: string;
  documento: string;
  producto: string;
  codigo: string;
  fecha: string;
  canal: string;
  tipoMovimiento: string;
  valorDebitos: number;
  numDebitos: number;
  valorCreditos: number;
  numCreditos: number;
}

export interface MovimientosResumenDTO {
  totalMovimientos: number;
  totalAsociados: number;
  totalDebitos: number;
  totalCreditos: number;
  movimientos: MovimientoAsesorDTO[];
}

export interface FiltrosMovimientos {
  fechaInicial: string;
  fechaFinal: string;
  idAgencia: number | null;
  valorMinimo: number;
}

@Injectable({ providedIn: 'root' })
export class MovimientosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/sarlaft/asesores/movimientos`;

  agencias(): Observable<AgenciaMovimientosDTO[]> {
    return this.http.get<AgenciaMovimientosDTO[]>(`${this.url}/agencias`);
  }

  private params(filtros: FiltrosMovimientos): HttpParams {
    let params = new HttpParams()
      .set('fechaInicial', filtros.fechaInicial)
      .set('fechaFinal', filtros.fechaFinal)
      .set('valorMinimo', String(filtros.valorMinimo));
    if (filtros.idAgencia !== null) {
      params = params.set('idAgencia', String(filtros.idAgencia));
    }
    return params;
  }

  consultar(filtros: FiltrosMovimientos, pagina = 1, tamano = 25, auditar = false): Observable<MovimientosResumenDTO> {
    return this.http.get<MovimientosResumenDTO>(`${this.url}/consultar`, {
      params: this.params(filtros).set('pagina', String(pagina)).set('tamano', String(tamano)).set('auditar', String(auditar))
    }).pipe(timeout(180000));
  }

  exportar(filtros: FiltrosMovimientos): Observable<HttpResponse<Blob>> {
    return this.http.get(`${this.url}/excel`, {
      params: this.params(filtros),
      observe: 'response',
      responseType: 'blob'
    });
  }
}
