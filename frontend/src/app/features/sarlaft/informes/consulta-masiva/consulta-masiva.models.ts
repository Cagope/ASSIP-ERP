export interface AgenciaConsultaMasiva {
  id: number;
  codigo: string;
  nombre: string;
}

export interface FiltrosConsultaMasiva {
  idAgencia: number;
  fechaReferencia: string;
  diasAntiguedad: number;
}

export interface DetalleConsultaMasiva {
  tipo: string;
  documento: string;
  nombre: string;
}

export interface InformeConsultaMasiva extends FiltrosConsultaMasiva {
  totalPersonas: number;
  detalle: DetalleConsultaMasiva[];
}
