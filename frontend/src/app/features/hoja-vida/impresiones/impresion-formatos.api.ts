import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';

export type FormatoHojaVida =
  | 'AFILIACION'
  | 'TRATAMIENTO_DATOS'
  | 'ORIGEN_FONDOS'
  | 'EXONERACION_GMF'
  | 'ACTUALIZACION_DATOS';

@Injectable({ providedIn: 'root' })
export class ImpresionFormatosApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/hoja-vida/impresiones/auditoria/solicitud`;

  registrar(idDatosPersonal: number, formato: FormatoHojaVida): Observable<void> {
    return this.http.post<void>(this.url, { idDatosPersonal, formato });
  }
}
