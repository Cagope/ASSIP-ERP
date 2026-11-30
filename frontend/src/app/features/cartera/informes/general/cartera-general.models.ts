export type Fila = Record<string, string | number | null>;
export interface Agencia { id_agencia: number; codigo_agencia: string; nombre_agencia: string; }
export interface Corte { fecha_corte: string; estado: string; }
export interface Resultado { detalle: Fila[]; asociados: number; }
