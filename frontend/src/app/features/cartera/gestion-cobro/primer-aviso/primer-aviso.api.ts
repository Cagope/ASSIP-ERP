import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';
import { Agencia, PrimerAvisoResponse } from './primer-aviso.models';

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
  individuales: ArchivoCarta[];
  comprimido: ArchivoCarta;
}

export interface BloqueGenerado {
  creditos: number;
  cantidad: number;
  cartas: ArchivoCarta;
  control: ArchivoCarta;
}

@Injectable({ providedIn: 'root' })
export class PrimerAvisoApi {
  private readonly http = inject(HttpClient);
  private readonly url = `${environment.apiUrl}/cartera/gestion-cobro/primer-aviso`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.url}/agencias`);
  }

  consultar(corte: string, idAgencia: number, buscar: string) {
    return this.http.get<PrimerAvisoResponse>(this.url, {
      params: { corte, idAgencia, buscar }
    });
  }
  generarIndividual(idCredito: number, pagare: string, observacion: string) {
    return this.http.post<CartasGeneradas>(`${this.url}/individual`, {
      idCredito, pagare, observacion
    });
  }

  generarBloque(idAgencia: number, corte: string, ids: number[], observacion: string) {
    return this.http.post<BloqueGenerado>(`${this.url}/bloque`, {
      idAgencia, corte, ids, observacion
    });
  }

}
