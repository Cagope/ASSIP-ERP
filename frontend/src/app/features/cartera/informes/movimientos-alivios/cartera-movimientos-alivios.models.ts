export interface Agencia { id_agencia: number; codigo_agencia: string; nombre_agencia: string; }
export interface Opcion { codigo: string; descripcion: string; zona?: string; }
export type Fila = Record<string, string | number | null>;
export interface Resultado { desde: string; hasta: string; detalle: Fila[]; }
