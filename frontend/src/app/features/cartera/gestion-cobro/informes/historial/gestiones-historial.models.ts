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
  modalidad: 'CEDULA' | 'PAGARE';
  valor: string;
  idAgencia: number | null;
  desde: string;
  hasta: string;
  tipoGestion: string;
  tipoDeudor: string;
  idFuncionario: number | null;
  idAbogado: number | null;
}

export type Valor = string | number | boolean | null;
export interface Fila {
  [clave: string]: Valor | Fila[] | undefined;
  compromisos?: Fila[];
}

export interface Informe {
  indicadores: Record<string, number>;
  compromisos: Fila[];
  detalle: Fila[];
}
