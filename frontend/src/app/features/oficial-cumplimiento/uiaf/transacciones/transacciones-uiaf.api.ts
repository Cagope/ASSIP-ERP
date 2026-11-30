import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../../environments/environment';
import { TransaccionUiaf, TransaccionesUiafFiltros } from './transacciones-uiaf.models';

@Injectable({ providedIn: 'root' })
export class TransaccionesUiafApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/oficial-cumplimiento/uiaf/transacciones`;

  consultar(filtros: TransaccionesUiafFiltros): Observable<TransaccionUiaf[]> {
    return this.http.post<TransaccionUiaf[]>(`${this.url}/consultar`, filtros);
  }

  exportarDiagnostico(filtros: TransaccionesUiafFiltros): Observable<Blob> {
    return this.http.post(`${this.url}/excel-diagnostico`, filtros, { responseType: 'blob' });
  }
}
