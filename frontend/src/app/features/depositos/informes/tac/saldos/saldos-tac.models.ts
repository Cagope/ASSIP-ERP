export interface Agencia { id: number; codigo: string; nombre: string; }
export interface Filtros { agencia: number; fechaCorte: string; }
export interface Detalle { agencia: string; cuenta: string; documento: string; titular: string; estado: string; plazo: number; corto: number; largo: number; }
export interface Resumen { cuentasCorto: number; saldoCorto: number; cuentasLargo: number; saldoLargo: number; totalCuentas: number; saldoTotal: number; }
export interface Grupo { agencia: Agencia; resumen: Resumen; detalle: Detalle[]; }
export interface Resultado { fechaCorte: string; agencias: Agencia[]; resumen: Resumen; detalle: Detalle[]; grupos: Grupo[]; }
