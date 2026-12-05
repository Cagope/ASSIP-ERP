import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../../environments/environment';

export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface Grupo {
  codigoAgencia: string;
  nombre: string;
  empleados: number;
  contratos: number;
  salarios: number;
}

export interface DashboardNomina {
  empleadosActivos: number;
  empleadosInactivos: number;
  contratosActivos: number;
  empleadosSinContrato: number;
  cantidadAgencias: number;
  salariosMensuales: number;
  salarioPromedio: number;
  porAgencia: Grupo[];
  porSeccion: Grupo[];
  porTipoContrato: Grupo[];
  porAgenciaSeccion: Grupo[];
}

export interface DistribucionSalarial {
  empleados: number;
  contratos: number;
  salariosMensuales: number;
  salarioPromedio: number;
  salarioMinimo: number;
  salarioMaximo: number;
  smmlv: number | null;
  porAgencia: Grupo[];
  porSeccion: Grupo[];
  porCargo: Grupo[];
  porRango: Grupo[];
}

export interface AlertaNomina {
  agencia: string;
  documento: string;
  nombre: string;
  cargo: string;
  codigo: string;
  prioridad: string;
  fecha: string | null;
  dias: number | null;
  observacion: string;
}

export interface AlertasNomina {
  totalAlertas: number;
  resumen: Record<string, number>;
  detalle: AlertaNomina[];
}

@Injectable({ providedIn: 'root' })
export class DashboardNominaApi {
  private readonly http = inject(HttpClient);
  private readonly base = `${environment.apiUrl}/nomina/analisis/dashboard-nomina`;

  agencias() {
    return this.http.get<Agencia[]>(`${this.base}/agencias`);
  }

  general(idAgencia: number) {
    return this.http.get<DashboardNomina>(`${this.base}/general`, {
      params: { idAgencia }
    });
  }
  distribucionSalarial(idAgencia: number) {
    return this.http.get<DistribucionSalarial>(`${this.base}/distribucion-salarial`, {
      params: { idAgencia }
    });
  }
  alertas(idAgencia: number) {
    return this.http.get<AlertasNomina>(`${this.base}/alertas`, {
      params: { idAgencia }
    });
  }
}
