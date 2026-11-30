export interface Agencia { id_agencia: number; codigo_agencia: string; nombre_agencia: string; }
export interface Corte { fecha_corte: string; estado: string; }
export type Fila = Record<string, string | number | null>;
export interface Resultado { fecha: string; modalidad: string; detalle: Fila[]; prorrogas: Fila[]; universo: Fila[]; }

export interface Opcion { codigo: string; descripcion: string; zona?: string; }
