import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class ConsultaExtractoPdfApi {
  private readonly http = inject(HttpClient);

  generar(datos: { idAgencia: number; formaAhorro: number; codigoCuenta: string; fechaInicial: string; fechaFinal: string }): Promise<Blob> {
    return firstValueFrom(this.http.post(`${environment.apiUrl}/depositos/informes/extracto_cuenta/pdf-consulta`, datos, { responseType: 'blob' }));
  }
}
