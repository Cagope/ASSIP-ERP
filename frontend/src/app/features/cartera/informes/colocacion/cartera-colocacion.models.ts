export interface Agencia { id_agencia: number; codigo_agencia: string; nombre_agencia: string; }
export interface Opcion { codigo: string; descripcion: string; }
export type Fila = Record<string, string | number | null>;
export interface Resultado { desde: string; hasta: string; anoReferencia: number; detalle: Fila[]; referencia: Fila[]; }
export interface Filtros { clasificaciones: Opcion[]; lineas: Opcion[]; }
