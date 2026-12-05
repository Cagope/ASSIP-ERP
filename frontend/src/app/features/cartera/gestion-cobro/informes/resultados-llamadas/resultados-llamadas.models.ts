export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface FiltrosDisponibles {
  resultados: { codigo: string; descripcion: string }[];
  funcionarios: { id_usuario: number; username: string; nombre_completo: string }[];
}

export interface Filtro {
  idAgencia: number | null;
  desde: string;
  hasta: string;
  resultado: string;
  tipoDeudor: string;
  idFuncionario: number | null;
}

export type Fila = Record<string, string | number | boolean | null>;

export interface Informe {
  indicadores: Record<string, number>;
  porFuncionario: Fila[];
  porAgencia: Fila[];
  porResultado: Fila[];
  seguimiento: Fila[];
  compromisos: Fila[];
  detalle: Fila[];
}
