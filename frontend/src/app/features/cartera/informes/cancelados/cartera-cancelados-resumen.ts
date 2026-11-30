import { Fila, Resultado } from './cartera-cancelados.models';
export interface Resumen { grupo: string; codigo: string; descripcion: string; creditos: number; asociados: number; valor: number; promedio: number; referencia: number; avance: number | null; participacion: number; desembolsado: number; anticipados: number; posteriores: number; vencimiento: number; promedioCreditos: number; referenciaCreditos: number; promedioDesembolsado: number; referenciaDesembolsado: number; intereses: number; mora: number; recaudo: number; }
export interface Bloque { titulo: string; filas: Resumen[]; }
const texto = (v: unknown) => String(v ?? '').trim() || 'SIN CLASIFICAR';
const suma = (f: Fila[]) => f.reduce((s, x) => s + Number(x['valor_capital'] ?? 0), 0);
export function factor(r: Resultado): number {
  let n = 0;
  const d = new Date(r.desde + 'T00:00:00Z');
  const fin = new Date(r.hasta + 'T00:00:00Z');
  while (d <= fin) {
    n += 1 / new Date(Date.UTC(d.getUTCFullYear(), d.getUTCMonth() + 1, 0)).getUTCDate();
    d.setUTCDate(d.getUTCDate() + 1);
  }
  return n;
}
function fila(grupo: string, a: Fila[], b: Fila[], r: Resultado, escala: number, codigo = '', descripcion = grupo): Resumen {
  const valor = suma(a), promedio = suma(b) / 12, referencia = promedio * escala;
  const sum = (k: string) => a.reduce((t,x)=>t+Number(x[k]??0),0);
  return {grupo, codigo, descripcion, desembolsado:sum('valor_desembolsado'), anticipados:a.filter(x=>x['tipo_cancelacion']==='ANTICIPADA').length, posteriores:a.filter(x=>x['tipo_cancelacion']==='POSTERIOR').length, vencimiento:a.filter(x=>x['tipo_cancelacion']==='AL VENCIMIENTO').length, promedioCreditos:b.length/12, referenciaCreditos:b.length/12*escala, promedioDesembolsado:b.reduce((t,x)=>t+Number(x['valor_desembolsado']??0),0)/12, referenciaDesembolsado:b.reduce((t,x)=>t+Number(x['valor_desembolsado']??0),0)/12*escala, intereses:sum('valor_interes_causado')+sum('valor_interes_ingreso')+sum('valor_interes_anticipado'), mora:sum('valor_interes_mora'), recaudo:sum('total_conceptos'), creditos: new Set(a.map(x => x['id_credito'])).size, asociados: new Set(a.map(x => x['asociado_interno']).filter(x => x != null)).size,
    valor, promedio, referencia, avance: referencia ? valor / referencia : null, participacion: suma(r.detalle) ? valor / suma(r.detalle) : 0};
}
export function total(r: Resultado) { return fila('TOTAL', r.detalle, r.referencia, r, factor(r)); }
function rango(v: unknown, limites: number[]): string {
  const n = Number(v); if (!n || n < 0) return 'SIN CLASIFICAR';
  const i = limites.findIndex(x => n <= x);
  return i < 0 ? `> ${limites[limites.length - 1]}` : `${i ? '> ' + limites[i-1] : 'Hasta'} ${i ? 'a ' : ''}${limites[i]}`;
}
export function resumenes(r: Resultado): Bloque[] {
  const defs: [string, (f: Fila) => string, boolean?][] = [
    ['POR AGENCIA', f => texto(f['codigo_agencia']) + ' - ' + texto(f['agencia'])],
    ['POR CLASIFICACIÓN', f => texto(f['clasificacion'])],
    ['LÍNEAS DE CRÉDITO', f => texto(f['codigo_linea_credito']) + ' - ' + texto(f['descripcion_linea_credito']), true],
    ['CLASIFICACIÓN Y LÍNEA', f => texto(f['clasificacion']) + ' | ' + texto(f['codigo_linea_credito']) + ' - ' + texto(f['descripcion_linea_credito']), true],
    ...[['TIPO GARANTÍA','tipo_garantia'],['GARANTÍA','garantia'],['SUBGARANTÍA','subgarantia'],['DESTINO ECONÓMICO','destino'],['ENTE APROBADOR','ente_aprobador'],['FORMA DE PAGO','forma_pago'],['MUNICIPIO','municipio'],['ZONA','zona'],['SUBZONA','subzona']].map(([t,k]): [string,(f: Fila)=>string] => [t,f=>texto(f[k])]),
    ['RANGOS DE PLAZO', f => rango(f['plazo'], [12,24,36,48,60,84,120,180])],
    ['OPORTUNIDAD CANCELACIÓN', f => texto(f['tipo_cancelacion'])],
    ['RANGOS DE VALOR', f => rango(f['valor_desembolsado'], [1000000,5000000,10000000,20000000,50000000,100000000])]
  ];
  const bloques = defs.map(([titulo, key, linea]) => {
    const grupos = new Map<string, {a: Fila[]; b: Fila[]}>();
    for (const [datos, lado] of [[r.detalle,'a'],[r.referencia,'b']] as const) for (const f of datos) {
      const k = key(f); if (!grupos.has(k)) grupos.set(k,{a:[],b:[]}); grupos.get(k)![lado].push(f);
    }
    return {titulo, filas: [...grupos.entries()].sort(([a],[b])=>a.localeCompare(b)).map(([k,g]) => {
      const x = g.a[0] ?? g.b[0];
      return fila(k,g.a,g.b,r,factor(r),linea ? texto(x['codigo_linea_credito']) : '',linea ? texto(x['descripcion_linea_credito']) : k);
    })};
  });
  const dias: Resumen[] = [], acumulados: Resumen[] = [], meses: Resumen[] = [];
  const d = new Date(r.desde+'T00:00:00Z'), fin = new Date(r.hasta+'T00:00:00Z');
  let escala = 0, mesEscala = 0, mesInicio = r.desde;
  while (d <= fin) {
    const fecha = d.toISOString().slice(0,10), paso = 1/new Date(Date.UTC(d.getUTCFullYear(),d.getUTCMonth()+1,0)).getUTCDate();
    escala += paso; mesEscala += paso;
    dias.push(fila(fecha,r.detalle.filter(x=>x['fecha_contable']===fecha),r.referencia,r,paso));
    acumulados.push(fila(fecha,r.detalle.filter(x=>String(x['fecha_contable'])<=fecha),r.referencia,r,escala));
    const mes = fecha.slice(0,7); d.setUTCDate(d.getUTCDate()+1);
    if (d > fin || d.toISOString().slice(0,7)!==mes) {
      meses.push(fila(mes,r.detalle.filter(x=>String(x['fecha_contable'])>=mesInicio && String(x['fecha_contable'])<=fecha),r.referencia,r,mesEscala));
      mesInicio=d.toISOString().slice(0,10); mesEscala=0;
    }
  }
  return [{titulo:'COMPARATIVO',filas:[total(r)]},{titulo:'CANCELACIONES DIARIA',filas:dias},{titulo:'ACUMULADO DIARIO',filas:acumulados},{titulo:'CANCELACIONES MENSUAL',filas:meses},...bloques];
}
