export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
  fecha_cierre?: string;
}

export interface Filtro {
  idAgencia: number;
  fechaInicial: string;
  fechaFinal: string;
  grupo: string;
  modalidad: 'RESUMIDO' | 'DETALLADO';
}

export interface Indicadores {
  dias: number;
  entradas: number;
  salidas: number;
  movimiento_neto: number;
  promedio_entradas: number;
  promedio_salidas: number;
  saldo_inicial: number;
  saldo_final: number;
  saldo_promedio: number;
  saldo_minimo: number;
  saldo_maximo: number;
}

export interface Fila extends Indicadores {
  codigo_cuenta: string;
  nombre_cuenta: string;
  codigo_agencia?: string;
  nombre_agencia?: string;
  id_catalogo_cuenta?: number;
}

export interface Diario {
  fecha: string;
  saldo_inicial: number;
  debitos: number;
  creditos: number;
  saldo: number;
  codigo_cuenta?: string;
  codigo_agencia?: string;
  id_catalogo_cuenta?: number;
}

export interface Respuesta {
  fechaInicial: string;
  fechaFinal: string;
  grupo: string;
  modalidad: string;
  estado: string;
  agencias: Agencia[];
  filas: Fila[];
  total: Indicadores;
  totalOperativo: Indicadores;
  evolucion: Diario[];
  diarios: Diario[];
}
