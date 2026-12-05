export type Fila = Record<string, string | number | boolean | null>;

export interface Agencia {
  id_agencia: number;
  codigo_agencia: string;
  nombre_agencia: string;
}

export interface DashboardRequest {
  idAgencia: number | null;
  fechaCorte: string;
  fechaInicial: string | null;
}

export interface DashboardResponse {
  resumenEjecutivo?: DashboardResumenEjecutivo | null;
  fechaCorte: string;
  fechaConsultaOperativa: string;
  estado: string;
  saldoCajaConocido: number;
  saldoBancosConocido: number;
  recursosConocidos: number;
  agencias: Agencia[];
  cuentas: Fila[];
  evolucion: Fila[];
  movimientos: Fila[];
  pendientesActuales: Fila[];
  chequesActuales: Fila[];
  regularizacionesActuales: Fila[];
  cajasActuales: Fila[];
  alertas: Fila[];
  historico: Fila[];
  fechaInicioHistorico: string;
  fechaFinHistorico: string;
}

// Contrato del resumen ejecutivo del backend (etapa 2).
export interface DashboardResumenEjecutivo {
  detalleFondo: { estado: string; total: number; filas: Fila[]; historico: Fila[]; alertas: string[] } | null;
  concentracion: { estado: string; total: number; bancos: Fila[]; hhi: number | null; top1: number | null; top2: number | null; alertas: string[]; historico: Fila[] } | null;
  promedios: { fechaInicial: string; fechaFinal: string; total: Fila; filas: Fila[]; evolucion: Fila[] } | null;
  detallePendientes: { filas: Fila[]; porAgencia: Record<string, ResumenPendiente>; porModulo: Record<string, ResumenPendiente>; porProceso: Record<string, ResumenPendiente>; porAntiguedad: Record<string, ResumenPendiente> } | null;
  detalleCheques: { items: Fila[] } | null;
  detalleLimites: { filas: Fila[] } | null;
  detalleNovedades: { filas: Fila[] } | null;
  avisoPromedios: string | null;
  disponibilidad?: DisponibilidadDashboard | null;
  recursosDisponibles: number | null;
  estadoDisponibilidad: string | null;
  fondoLiquidez: number | null;
  estadoFondoLiquidez: string | null;
  operacionesPendientes: {
    operaciones: number;
    pendientes: number;
    parciales: number;
    cantidadEntradas: number;
    cantidadSalidas: number;
    entradas: number;
    salidas: number;
    valorPendiente: number;
    antiguedadPromedio: number;
    mayorAntiguedad: number;
  } | null;
  pendientesMayoresSieteDias: number | null;
  cheques: {
    recibidos: number;
    valorRecibidos: number;
    consignados: number;
    valorConsignados: number;
    sinConfirmacion: number;
    valorSinConfirmacion: number;
    total: number;
    valorTotal: number;
  } | null;
  limitesEfectivo: {
    cajas: number;
    normales: number;
    excesos: number;
    deficits: number;
    sinInformacion: number;
    sinProvision: number;
    pendientesCierre: number;
  } | null;
  fechaLimites: string;
  fechaInicialNovedades: string;
  fechaFinalNovedades: string;
  sobrantes: number | null;
  faltantes: number | null;
  cantidadNovedades: number | null;
}

export interface CuentaDisponibilidadDashboard {
  codigo_cuenta: string;
  nombre_cuenta: string;
  id_agencia: number;
  codigo_agencia: string;
  saldo: number | null;
  estado: string;
}

export interface DisponibilidadDashboard {
  fechaCorte: string;
  fechaComparativa: string;
  estado: string;
  total: number;
  agencias: Agencia[];
  cuentas: CuentaDisponibilidadDashboard[];
  cuentasComparativas: CuentaDisponibilidadDashboard[];
  alertas: string[];
}

export interface ResumenPendiente { operaciones: number; entradas: number; salidas: number; valorPendiente: number; }
