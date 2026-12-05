export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface FiltrosDisponibles {
  abogados: { id_abogado: number; nombre_abogado: string }[];
}

export interface Filtro {
  idAgencia: number | null;
  desde: string;
  hasta: string;
  estadoCredito: string;
  idAbogado: number | null;
}

export type Fila = Record<string, string | number | boolean | null>;

export interface Informe {
  indicadores: Record<string, number>;
  porAbogado: Fila[];
  porAgencia: Fila[];
  recuperacion: Fila[];
  seguimiento: Fila[];
  detalle: Fila[];
}
