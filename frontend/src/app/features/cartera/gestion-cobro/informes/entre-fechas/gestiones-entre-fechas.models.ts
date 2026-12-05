export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface FiltrosDisponibles {
  tipos: { codigo: string; descripcion: string }[];
  funcionarios: { id_usuario: number; username: string; nombre_completo: string }[];
  abogados: { id_abogado: number; nombre: string }[];
}

export interface Filtro {
  idAgencia: number;
  desde: string;
  hasta: string;
  tipoGestion: string;
  tipoDeudor: string;
  idFuncionario: number | null;
  idAbogado: number | null;
}

export type Fila = Record<string, string | number | null>;

export interface Informe {
  indicadores: Record<string, number>;
  porAgenciaGestion: Fila[];
  detalle: Fila[];
}
