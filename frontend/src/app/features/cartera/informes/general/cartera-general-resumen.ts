import { Fila, Resultado } from './cartera-general.models';
export const campos = ["id_credito", "codigo_agencia", "agencia", "pagare", "documento", "asociado", "linea", "clasificacion", "tipo_garantia", "garantia", "subgarantia", "destino", "municipio", "zona", "subzona", "estado_cartera", "estado_juridico", "forma_pago", "reestructurado", "modalidad", "plazo", "tasa_nominal_anual", "tasa_efectiva_anual", "valor_cuota", "valor_desembolsado", "fecha_desembolso", "fecha_final", "ultima_fecha_capital", "ultima_fecha_interes", "proxima_fecha_capital", "proxima_fecha_interes", "dias_mora", "edad_de_mora", "edad_de_riesgo", "edad_contable", "edad_de_homologacion", "edad_de_pe", "saldo_actual", "saldo_intereses_causados", "saldo_intereses_contingentes", "saldo_seguros", "saldo_alivios", "valor_costas_judiciales", "valor_aportes_credito", "valor_garantias_credito", "deterioro_capital", "deterioro_intereses", "deterioro_otros", "vea", "pi", "pdi", "perdida_esperada", "deterioro_total"];
export const monetarios=campos.filter(k=>k.startsWith('saldo_')||k.startsWith('valor_')||k.startsWith('deterioro_')||['vea','perdida_esperada'].includes(k));
export const edades=['edad_de_mora','edad_de_riesgo','edad_contable','edad_de_homologacion','edad_de_pe'];
export const suma=(filas:Fila[],k:string)=>filas.reduce((s,r)=>s+Number(r[k]??0),0);
export const nombre=(k:string)=>k.replace(/_/g,' ').toUpperCase();

export interface GrupoResumen { nombre: string; valores: number[]; porcentaje: number; grafico: number; }
export interface ResumenCartera { titulo: string; filas: GrupoResumen[]; total: number[]; }
export const encabezados = ['CRÉDITOS', 'ASOCIADOS', 'PARTICIPACIÓN', ...monetarios.map(nombre), ...edades.flatMap(e => ['A','B','C','D','E','SIN CLASIFICAR'].map(v => nombre(e)+' '+v))];
export function generarResumenes(resultado: Resultado): ResumenCartera[] {
  const filas = resultado.detalle;
  const total = suma(filas, 'saldo_actual');
  const bloques = edades.flatMap(e => ['A','B','C','D','E','SIN CLASIFICAR'].map(v => ({e,v})));
  const valores = (a: Fila[]) => [a.length, a === filas ? resultado.asociados : new Set(a.map(r => `${r['documento']}`)).size, total ? suma(a,'saldo_actual')/total : 0, ...monetarios.map(k => suma(a,k)), ...bloques.map(({e,v}) => suma(a.filter(r => (String(r[e]??'').trim()||'SIN CLASIFICAR')===v),'saldo_actual'))];
  const salida: ResumenCartera[] = [];
  function agrupar(titulo: string, clave: (r: Fila) => string) {
    const grupos = new Map<string,Fila[]>();
    for (const r of filas) {
      const k = clave(r).trim() || 'SIN CLASIFICAR';
      const a = grupos.get(k) || [];
      a.push(r);
      grupos.set(k,a);
    }
    salida.push({titulo, total: valores(filas), filas: Array.from(grupos.entries()).sort(([a],[b])=>a.localeCompare(b)).map(([k,a])=>({nombre:k,valores:valores(a),porcentaje:total?suma(a,'saldo_actual')/total:0,grafico:suma(a,titulo==='DETERIORO'?'deterioro_total':'saldo_actual')}))});
  }
  const grupos:[string,string][]=[['LÍNEAS DE CRÉDITO','linea'],['CLASIFICACIÓN','clasificacion'],['TIPO DE GARANTÍA','tipo_garantia'],['GARANTÍAS','garantia'],['SUBGARANTÍAS','subgarantia'],['DESTINO ECONÓMICO','destino'],['EDAD DE MORA','edad_de_mora'],['EDAD DE RIESGO','edad_de_riesgo'],['EDAD CONTABLE','edad_contable'],['EDAD DE HOMOLOGACIÓN','edad_de_homologacion'],['EDAD DE PÉRDIDA ESPERADA','edad_de_pe'],['ESTADO JURÍDICO','estado_juridico'],['FORMA DE PAGO','forma_pago'],['REESTRUCTURADOS','reestructurado']];
  for(const [t,k] of grupos)agrupar(t,r=>String(r[k]??''));
  agrupar('PLAZOS',r=>{const n=Number(r['plazo']);return n<=0?'SIN CLASIFICAR':n<=12?'01-12':n<=24?'13-24':n<=36?'25-36':n<=48?'37-48':n<=60?'49-60':n<=84?'61-84':n<=120?'85-120':n<=180?'121-180':'>180';});
  agrupar('TASAS',r=>r['tasa_nominal_anual']==null?'SIN CLASIFICAR':String(r['tasa_nominal_anual'])+' %');
  agrupar('DETERIORO',r=>String(r['edad_de_riesgo']??''));
  for(const [t,k] of [['MUNICIPIOS','municipio'],['ZONAS','zona'],['SUBZONAS','subzona']])agrupar(t,r=>String(r[k]??''));
  return salida;
}
