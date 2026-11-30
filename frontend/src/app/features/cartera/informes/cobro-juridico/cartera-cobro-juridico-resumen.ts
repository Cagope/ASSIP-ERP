import { Fila } from './cartera-cobro-juridico.models';

export function total(filas: Fila[], actual = true) {
  return {
    creditos: filas.length,
    asociados: new Set(filas.map(f => f['asociado_interno'])).size,
    saldo: filas.reduce((s, f) => s + Number(f['saldo_actual'] ?? 0), 0),
    costas: filas.reduce((s, f) => s + Number(f['saldo_costas'] ?? 0), 0),
    desembolsado: filas.reduce((s, f) => s + Number(f['valor_desembolsado'] ?? 0), 0)
  };
}

export function agrupar(filas: Fila[], campo: string) {
  const grupos = new Map<string, Fila[]>();
  for (const fila of filas) {
    const clave = String(fila[campo] ?? 'SIN INFORMACIÓN');
    const grupo = grupos.get(clave) ?? [];
    grupo.push(fila);
    grupos.set(clave, grupo);
  }
  return [...grupos.entries()].map(([nombre, grupo]) => ({ nombre, ...total(grupo), fila: grupo[0] }));
}

export function asociados(filas: Fila[], actual = true) {
  return agrupar(filas, 'asociado_interno').sort((a, b) => b.saldo - a.saldo);
}

export function resumenes(filas: Fila[], actual = true) {
  return [
    ['Agencia', 'agencia'], ['Estado jurídico', 'estado_juridico'],
    ['Edades de mora', 'edad_de_mora'], ['Clasificación', 'clasificacion'],
    ['Línea de crédito', 'descripcion_linea_credito']
  ].map(([titulo, campo]) => ({ titulo, filas: agrupar(filas, campo) }));
}

export function concentracion(filas: Fila[]) {
  const personas = asociados(filas);
  const saldo = total(filas).saldo;
  return [1, 5, 10, 20].map(n => {
    const capital = personas.slice(0, n).reduce((s, p) => s + p.saldo, 0);
    return { n, capital, porcentaje: saldo ? capital / saldo : 0 };
  });
}
