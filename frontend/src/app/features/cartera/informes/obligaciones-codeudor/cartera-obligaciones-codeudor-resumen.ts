import { Fila } from './cartera-obligaciones-codeudor.models';

export const columnas: [string, string][] = [
  [
    "documento",
    "Documento codeudor"
  ],
  [
    "codeudor",
    "Codeudor"
  ],
  [
    "documento_titular",
    "Documento titular"
  ],
  [
    "titular",
    "Titular"
  ],
  [
    "codigo_agencia",
    "Agencia"
  ],
  [
    "pagare",
    "Pagaré"
  ],
  [
    "estado",
    "Estado"
  ],
  [
    "clasificacion",
    "Clasificación"
  ],
  [
    "linea",
    "Línea"
  ],
  [
    "garantia",
    "Garantía"
  ],
  [
    "valor_desembolsado",
    "Valor desembolsado"
  ],
  [
    "saldo_actual",
    "Saldo actual"
  ],
  [
    "valor_cuota",
    "Valor cuota"
  ],
  [
    "edad_de_mora",
    "Edad mora"
  ],
  [
    "edad_de_riesgo",
    "Edad riesgo"
  ],
  [
    "fecha_desembolso",
    "Desembolso"
  ],
  [
    "fecha_final",
    "Vencimiento"
  ],
  [
    "zona",
    "Zona"
  ],
  [
    "subzona",
    "Subzona"
  ],
  [
    "municipio",
    "Municipio"
  ],
  [
    "direccion",
    "Dirección"
  ],
  [
    "barrio",
    "Barrio"
  ],
  [
    "telefono",
    "Teléfono"
  ],
  [
    "celular_uno",
    "Celular 1"
  ],
  [
    "celular_dos",
    "Celular 2"
  ],
  [
    "correo",
    "Correo"
  ]
];

export function agrupar(filas: Fila[], clave: (f: Fila) => string) {
  const grupos = new Map<string, Fila[]>();
  for (const f of filas) {
    const k = clave(f);
    if (!grupos.has(k)) grupos.set(k, []);
    grupos.get(k)!.push(f);
  }
  return [...grupos.entries()].map(([nombre, fs]) => ({ nombre, ...total(fs), persona: fs[0] }));
}

export function total(fs: Fila[]) {
  const creditos = new Map(fs.map(f => [f['id_credito'], Number(f['saldo_actual'] || 0)]));
  const personas = new Map(fs.map(f => [f['id_codeudor'], f]));
  const propio = [...personas.values()].reduce((s, f) => s + Number(f['saldo_propio'] || 0), 0);
  const respaldado = fs.reduce((s, f) => s + Number(f['saldo_actual'] || 0), 0);
  return {
    codeudores: personas.size,
    creditos: creditos.size,
    relaciones: fs.length,
    real: [...creditos.values()].reduce((s, n) => s + n, 0),
    respaldado,
    propio,
    propios: [...personas.values()].reduce((s, f) => s + Number(f['creditos_propios'] || 0), 0),
    exposicion: propio + respaldado
  };
}

export function resumenes(fs: Fila[]) {
  return ['agencia', 'clasificacion', 'linea', 'garantia'].map(k => ({
    titulo: k.toUpperCase(), filas: agrupar(fs, f => String(f[k] ?? 'SIN CLASIFICAR'))
  }));
}

export function personas(fs: Fila[]) {
  return agrupar(fs, f => String(f['id_codeudor'])).sort((a, b) => b.respaldado - a.respaldado);
}

export function recurrencia(fs: Fila[]) {
  const grupos = new Map<number, number>();
  for (const p of personas(fs)) grupos.set(p.creditos, (grupos.get(p.creditos) || 0) + 1);
  return [...grupos.entries()].sort((a, b) => a[0] - b[0]);
}

export function concentracion(fs: Fila[]) {
  const ps = personas(fs);
  const saldo = total(fs).respaldado;
  return [1, 5, 10, 20].map(n => {
    const valor = ps.slice(0, n).reduce((s, p) => s + p.respaldado, 0);
    return { nombre: `TOP ${n}`, valor, porcentaje: saldo ? valor / saldo * 100 : 0 };
  });
}
