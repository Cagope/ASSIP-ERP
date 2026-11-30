export interface AgenciaActualizacion {
  id: number;
  codigo: string;
  nombre: string;
}

export interface FiltrosActualizacion {
  idAgencia: number;
  ano: number;
  mes: number;
}

export interface DetalleActualizacion {
  agencia: string;
  documento: string;
  nombre: string;
  fechaActualizacion: string | null;
}

export interface ResumenActualizacion {
  totalAsociados: number;
  actualizados: number;
  desactualizados: number;
  sinFecha: number;
  fechaFutura: number;
}

export interface InformeActualizacion {
  fechaCorte: string;
  fechaConsulta: string;
  idAgencia: number;
  resumen: ResumenActualizacion;
  detalle: DetalleActualizacion[];
}
