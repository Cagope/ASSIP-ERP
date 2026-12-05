export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export type Fila = Record<string, string | number | null>;

export interface Resultado {
  desde: string;
  hasta: string;
  detalle: Fila[];
}

export interface ResultadoRegistro {
  registrados: number;
  duplicados: number;
  sinCelular: number;
}
