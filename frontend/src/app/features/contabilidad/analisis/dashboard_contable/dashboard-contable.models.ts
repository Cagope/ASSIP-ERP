/** Contratos del endpoint POST /contabilidad/analisis/dashboard-contable/consultar. */
export type TipoDashboard = 'GERENCIAL' | 'BALANCE' | 'RESULTADOS' | 'EVOLUCION' | 'CONTROL' | 'AGENCIAS';
export type EstadoDashboard = 'CERRADO' | 'PROVISIONAL' | 'MIXTO' | 'SIN_INFORMACION';

export interface DashboardContableRequest {
  tipoDashboard: TipoDashboard;
  anio: number;
  mes: number;
  idAgencia: number | null;
}

export interface DashboardContableResumen {
  totalActivo: number;
  totalPasivo: number;
  totalPatrimonio: number;
  totalIngresos: number;
  totalGastos: number;
  totalCostos: number;
  resultadoEjercicio: number;
  activoMenosPasivo: number;
  diferenciaPatrimonial: number;
  porcentajeEndeudamiento: number | null;
  porcentajePatrimonio: number | null;
  margenExcedente: number | null;
  resultadoPeriodoAnterior: number | null;
  variacionResultado: number | null;
  porcentajeVariacionResultado: number | null;
}

export interface DashboardContableEvolucion {
  anio: number;
  mes: number;
  periodo: string;
  estadoPeriodo: string;
  definitivo: boolean;
  totalActivo: number;
  totalPasivo: number;
  totalPatrimonio: number;
  totalIngresos: number;
  totalGastos: number;
  totalCostos: number;
  resultadoEjercicio: number;
  ingresosMes: number;
  gastosMes: number;
  costosMes: number;
  resultadoMes: number;
  porcentajeEndeudamiento: number | null;
  porcentajePatrimonio: number | null;
  margenExcedente: number | null;
  cantidadAgencias: number;
  informacionCompleta: boolean;
}

export interface DashboardContableComposicion {
  codigoCuenta: string;
  nombreCuenta: string;
  claseContable: string;
  nivelCuenta: number | null;
  codigoCuentaPadre: string | null;
  saldoContable: number;
  saldoPresentacion: number;
  porcentajeParticipacion: number | null;
  totalReferencia: number;
  tieneHijos: boolean | null;
  agrupadora: boolean | null;
  orden: number | null;
}

export interface DashboardContableAgencia {
  idAgencia: number;
  codigoAgencia: string;
  nombreAgencia: string;
  anio: number;
  mes: number;
  fechaCorte: string;
  estadoPeriodo: string;
  definitivo: boolean;
  informacionCompleta: boolean;
  totalActivo: number;
  totalPasivo: number;
  totalPatrimonio: number;
  totalIngresos: number;
  totalGastos: number;
  totalCostos: number;
  resultadoEjercicio: number;
  porcentajeEndeudamiento: number | null;
  porcentajePatrimonio: number | null;
  margenExcedente: number | null;
  participacionActivo: number | null;
  participacionIngresos: number | null;
  participacionResultado: number | null;
  diferenciaContable: number | null;
  observacion: string | null;
}

export interface DashboardContableControl {
  idAgencia: number;
  codigoAgencia: string;
  nombreAgencia: string;
  anio: number;
  mes: number;
  fecha: string | null;
  tipoControl: 'DIARIO' | 'MENSUAL';
  estado: string;
  cerrado: boolean;
  fechaCierre: string | null;
  cantidadComprobantes: number;
  cantidadMovimientos: number;
  totalDebitos: number;
  totalCreditos: number;
  diferencia: number;
  cantidadDiasPeriodo: number | null;
  diasCerrados: number | null;
  diasPendientes: number | null;
  porcentajeCierre: number | null;
  tieneSaldos: boolean | null;
  tieneDiferencias: boolean | null;
  informacionCompleta: boolean | null;
  observacion: string | null;
}

export interface DashboardContableIndicador {
  codigo: string;
  nombre: string;
  valor: number;
  unidad: string;
  variacionAbsoluta: number | null;
  variacionPorcentual: number | null;
}

export interface DashboardContableResponse {
  tipoDashboard: TipoDashboard;
  nombreDashboard: string;
  anio: number;
  mes: number;
  fechaCorte: string;
  estadoPeriodo: string;
  definitivo: boolean;
  idAgencia: number | null;
  codigoAgencia: string | null;
  nombreAgencia: string | null;
  consolidado: boolean;
  cantidadAgencias: number;
  resumen: DashboardContableResumen | null;
  evolucion: DashboardContableEvolucion[];
  composicion: DashboardContableComposicion[];
  agencias: DashboardContableAgencia[];
  controles: DashboardContableControl[];
  indicadores: DashboardContableIndicador[];
  observaciones: string[];
}
