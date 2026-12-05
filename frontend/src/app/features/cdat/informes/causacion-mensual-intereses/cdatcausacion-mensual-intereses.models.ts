export interface Agencia { id_agencia: number; codigo_agencia: string; nombre_agencia: string; }
export interface Periodo { anio: number; mes: number; }
export interface Solicitud { idAgencia: number | null; anio: number; mes: number; }
export interface Fila { codigo_agencia: string; codigo_cdat: string; documento: string; nombre_completo: string; saldo_base: number; tasa_nominal_anual: number; dias_causados: number; valor_interes: number; valor_retencion: number; valor_neto: number; }
export interface Resultado { solicitud: Solicitud; detalle: Fila[]; cobertura: Cobertura[]; }
export interface Cobertura { codigo_agencia: string; nombre_agencia: string; generado: boolean; }
export const campos = ['saldo_base','valor_interes','valor_retencion','valor_neto'] as const;
export function total(filas: Fila[]) { return campos.map(k => filas.reduce((s,x) => s + Number(x[k] ?? 0),0)); }
