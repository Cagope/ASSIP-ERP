/**
 * Formato de presentación de números en informes del ERP.
 * Mantiene exactamente la conversión Number(valor).toLocaleString('es-CO').
 * No se utiliza para interpretar entradas ni para cálculos financieros.
 */
export function formatoNumeroInforme(valor: unknown): string {
  return Number(valor).toLocaleString('es-CO');
}
