export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}
export type Estado = 'A' | 'C' | 'TODOS';
export interface Solicitud {
  idAgencia: number | null;
  estado: Estado;
  fuente: string;
  anio: number | null;
  mes: number | null;
  comparar: boolean;
}
export interface Fila {
  estado_cdat: string;
  codigo_agencia: string | null;
  codigo_cdat: string | null;
  documento: string | null;
  titular: string | null;
  descripcion_estado_cdat: string | null;
  fecha_apertura_cdat: string | null;
  fecha_vencimiento_cdat: string | null;
  plazo_meses: number | null;
  plazo_dias: number | null;
  nombre_amortizacion: string | null;
  tasa_nominal_anual: number | null;
  codigo_forma_ahorro: string | null;
  codigo_cuenta_ahorro: string | null;
  valor_apertura_cdat: number | null;
  saldo_actual_cdat: number | null;
}
export interface Resultado {
  solicitud: Solicitud;
  detalle: Fila[];
  historia: Historico[];
}
export interface Historico { anio: number; mes: number; cantidad: number; titulares: number; saldo: number; tasa: number | null; }
export function resumen(filas: Fila[]) {
  return {
    cantidad: filas.length,
    titulares: new Set(filas.map(f => f.documento).filter(Boolean)).size,
    vigente: filas.filter(f => f.estado_cdat === "A").reduce((s,f) => s + Number(f.saldo_actual_cdat ?? 0),0),
    activos: filas.filter(f => f.estado_cdat === 'A').length,
    cancelados: filas.filter(f => f.estado_cdat === 'C').length,
    apertura: filas.reduce((s, f) => s + Math.round(Number(f.valor_apertura_cdat ?? 0) * 100), 0) / 100,
    saldo: filas.reduce((s, f) => s + Math.round(Number(f.saldo_actual_cdat ?? 0) * 100), 0) / 100
  };
}
