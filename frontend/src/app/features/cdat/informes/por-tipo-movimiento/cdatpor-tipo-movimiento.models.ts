export interface TipoMovimiento { codigo_movimiento: string; descripcion: string; }
export interface Agencia { id_agencia: number; codigo_agencia: string; nombre_agencia: string; }
export interface Solicitud { desde: string; hasta: string; idAgencia: number | null; comparar: boolean; tipoMovimiento: string; }
export const campos = ['debitos','creditos','neto'] as const;
export const etiquetas = ['Débitos','Créditos','Movimiento neto'];
export type Campo = typeof campos[number];
export type Valores = Record<Campo, number>;
export interface Movimiento extends Valores { id_cuenta_cdat: number; fecha: string; codigo_cdat: string; codigo_agencia: string; documento: string; titular: string; estado: string; tipo_movimiento: string; descripcion_movimiento: string; tipo_comprobante: string; numero_comprobante: string; valor_debito: number; valor_credito: number; }
export interface Resultado { solicitud: Solicitud; actual: Movimiento[]; anterior: Movimiento[]; }
export interface Grupo extends Valores { grupo: string; cantidad: number; }
