import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

export interface FiltrosPlanta {
  idAgencia: number;
  idSeccion: number;
  idCargo: number;
  idTipoContrato: number;
  estado: string;
}

export interface AgenciaPlanta {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface CatalogosPlanta {
  agencias: AgenciaPlanta[];
  cargos: { idCargo: number; nombreCargo: string }[];
  secciones: { idSeccion: number; nombreSeccion: string }[];
  tipos: { idTipoContrato: number; nombre: string }[];
}

export interface FilaPlanta {
  idEmpleado: number;
  agencia: string;
  documento: string;
  nombre: string;
  cargo: string | null;
  seccion: string | null;
  tipoContrato: string | null;
  fechaInicio: string | null;
  fechaFin: string | null;
  antiguedadMeses: number | null;
  salarioBase: number | null;
  periodoPago: string | null;
  estado: string;
}

export interface InformePlanta {
  filas: FilaPlanta[];
  empleados: number;
  contratos: number;
  totalSalarios: number;
  administrativos: number;
  operativos: number;
  porAgencia: Record<string, number>;
  porTipoContrato: Record<string, number>;
}

@Injectable({ providedIn: 'root' })
export class PlantaPersonalApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/nomina/informes/planta-personal`;

  filtros() {
    return this.http.get<CatalogosPlanta>(`${this.base}/filtros`);
  }

  agencias() {
    return this.http.get<AgenciaPlanta[]>(`${this.base}/agencias`);
  }

  consultar(filtros: FiltrosPlanta) {
    return this.http.get<InformePlanta>(this.base, { params: this.params(filtros) });
  }

  excel(filtros: FiltrosPlanta) {
    return this.http.get(`${this.base}/excel`, {
      params: this.params(filtros), responseType: 'blob'
    });
  }

  private params(f: FiltrosPlanta): HttpParams {
    return new HttpParams({ fromObject: { ...f } });
  }
}
