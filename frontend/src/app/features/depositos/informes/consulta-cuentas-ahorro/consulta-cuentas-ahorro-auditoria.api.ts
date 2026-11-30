import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { firstValueFrom } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class ConsultaCuentasAhorroAuditoriaApi {
  private readonly http = inject(HttpClient);

  registrarImpresionExtracto(datos: {
    idAgencia: number;
    formaAhorro: number;
    codigoCuenta: string;
    fechaInicial: string;
    fechaFinal: string;
  }): Promise<{ registrado: boolean }> {
    return firstValueFrom(this.http.post<{ registrado: boolean }>(
      `${environment.apiUrl}/depositos/cuentas-ahorro/auditar-impresion-extracto`,
      datos
    ));
  }

  registrarDetalle(idCuentaAhorro: number): Promise<{ registrado: boolean }> {
    return firstValueFrom(this.http.post<{ registrado: boolean }>(
      `${environment.apiUrl}/depositos/cuentas-ahorro/${idCuentaAhorro}/auditar-detalle`,
      {}
    ));
  }
}
