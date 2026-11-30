export interface Agencia { id: number; codigo: string; nombre: string; }
export interface Filtros { agencia: number; fechaCorte: string; }
export interface Detalle { agencia: string; cuenta: string; documento: string; titular: string; estado: string; plazo: number; corto: number; largo: number; direccion: string | null; telefono: string | null; correo: string | null; fechaInicial: string | null; fechaFinal: string | null; cuota: number | null; cuotasPagadas: number | null; cuotasEsperadas: number | null; cuotasVencidas: number | null; valorFaltante: number | null; ultimoMovimiento: string | null; }
export interface Resumen { cuentasCorto: number; saldoCorto: number; cuentasLargo: number; saldoLargo: number; totalCuentas: number; saldoTotal: number; alDia: number; vencidas: number; sinCalculo: number; cuotasVencidas: number; valorFaltante: number; valorEsperado: number; }
export interface Grupo { agencia: Agencia; resumen: Resumen; detalle: Detalle[]; }
export interface Resultado { fechaCorte: string; agencias: Agencia[]; resumen: Resumen; detalle: Detalle[]; grupos: Grupo[]; }
