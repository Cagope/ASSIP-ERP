/**
 * Conversión y presentación numérica institucional.
 * Convención de captura: punto de miles, coma decimal.
 * No modifica la precisión del número almacenado.
 */
export function interpretarNumeroColombiano(texto: string): number | null {
  const entrada = texto.trim();
  if (!entrada) return null;
  if (!/^-?[\d.,]+$/.test(entrada) || (entrada.match(/-/g) ?? []).length > 1) {
    return null;
  }

  const negativo = entrada.startsWith('-');
  const cuerpo = negativo ? entrada.slice(1) : entrada;
  if (!cuerpo || cuerpo === '.' || cuerpo === ',') return null;
  const partes = cuerpo.split(',');
  if (partes.length > 2) return null;
  const entero = partes[0];
  const decimal = partes[1];
  // Los puntos solo pueden agrupar miles: 1.234.567,89.
  if (!/^(?:\d+|\d{1,3}(?:\.\d{3})+)$/.test(entero)) return null;
  if (decimal !== undefined && !/^\d*$/.test(decimal)) return null;
  const normalizado = `${negativo ? '-' : ''}${entero.replace(/\./g, '')}${decimal === undefined ? '' : '.' + decimal}`;
  const numero = Number(normalizado);
  return Number.isFinite(numero) ? numero : null;
}

export function presentarNumeroColombiano(valor: number, decimales = 2): string {
  const maximo = Number.isInteger(decimales) ? Math.min(20, Math.max(0, decimales)) : 2;
  return new Intl.NumberFormat('es-CO', {
    minimumFractionDigits: 0,
    maximumFractionDigits: maximo
  }).format(valor);
}
