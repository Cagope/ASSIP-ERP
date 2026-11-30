/** Nombres institucionales de los meses; no contiene cálculos de fechas. */
export interface MesCatalogo {
  readonly numero: number;
  readonly nombre: string;
  readonly abreviatura: string;
}

export const MESES: readonly MesCatalogo[] = [
  { numero: 1, nombre: 'Enero', abreviatura: 'ENE' },
  { numero: 2, nombre: 'Febrero', abreviatura: 'FEB' },
  { numero: 3, nombre: 'Marzo', abreviatura: 'MAR' },
  { numero: 4, nombre: 'Abril', abreviatura: 'ABR' },
  { numero: 5, nombre: 'Mayo', abreviatura: 'MAY' },
  { numero: 6, nombre: 'Junio', abreviatura: 'JUN' },
  { numero: 7, nombre: 'Julio', abreviatura: 'JUL' },
  { numero: 8, nombre: 'Agosto', abreviatura: 'AGO' },
  { numero: 9, nombre: 'Septiembre', abreviatura: 'SEP' },
  { numero: 10, nombre: 'Octubre', abreviatura: 'OCT' },
  { numero: 11, nombre: 'Noviembre', abreviatura: 'NOV' },
  { numero: 12, nombre: 'Diciembre', abreviatura: 'DIC' },
];

export const NOMBRES_MESES: readonly string[] = MESES.map(mes => mes.nombre);
export const ABREVIATURAS_MESES: readonly string[] = MESES.map(mes => mes.abreviatura);

export function nombreMes(numero: number): string {
  return MESES[numero - 1]?.nombre ?? '';
}

export function abreviaturaMes(numero: number): string {
  return MESES[numero - 1]?.abreviatura ?? '';
}

export function mesesConNumero(): { numero: number; nombre: string }[] {
  return MESES.map(({ numero, nombre }) => ({ numero, nombre }));
}

export function mesesConValor(): { valor: number; nombre: string }[] {
  return MESES.map(({ numero, nombre }) => ({ valor: numero, nombre }));
}
