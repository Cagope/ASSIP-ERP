import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, TercerAvisoResponse } from './tercer-aviso.models';

export interface ArchivoCarta {
  nombre: string;
  destinatario: string;
  calidad: string;
  contenido: string;
}

export interface CartasGeneradas {
  pagare: string;
  cantidad: number;
  consolidado: ArchivoCarta;
}

export interface BloqueGenerado {
  creditos: number;
  cantidad: number;
  cartas: ArchivoCarta;
  control: ArchivoCarta;
}

@Injectable({ providedIn: 'root' })
export class TercerAvisoApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cartera/gestion-cobro/tercer-aviso`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(corte: string, idAgencia: number, buscar: string) {
    return this.http.get<TercerAvisoResponse>(this.url, {
      params: { corte, idAgencia, buscar }
    });
  }
  generarIndividual(idCredito: number, idPersona: number, pagare: string, observacion: string, plazo: string) {
    return this.http.post<CartasGeneradas>(`${this.url}/individual`, {
      idCredito, idPersona, pagare, observacion, plazo
    });
  }

  generarBloque(idAgencia: number, corte: string, ids: number[], observacion: string, plazo: string) {
    return this.http.post<BloqueGenerado>(`${this.url}/bloque`, {
      idAgencia, corte, ids, observacion, plazo
    });
  }

}
