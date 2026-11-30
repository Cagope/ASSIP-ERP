import { Fila } from './cartera-garantias.models';
export function total(filas: Fila[], nombre = 'TOTAL', universo = filas.reduce((s,f)=>s+Number(f['saldo_actual']??0),0)) {
  const suma = (campo:string, grupo=filas) => grupo.reduce((s,f)=>s+Number(f[campo]??0),0);
  const saldo=suma('saldo_actual');
  const edades=['A','B','C','D','E'].map(e=>suma('saldo_actual',filas.filter(f=>f['edad_de_mora']===e)));
  const vencido=edades.slice(1).reduce((a,b)=>a+b,0);
  const tasa=(k:string)=>saldo?filas.reduce((s,f)=>s+Number(f[k]??0)*Number(f['saldo_actual']??0),0)/saldo:0;
  const aportes=suma('valor_aportes_credito'), garantias=suma('valor_garantias_credito'), fondos=suma('valor_fondos_garantias'), vea=suma('vea');
  return {aportes,garantias,fondos,vea,cobertura:saldo?garantias/saldo:0,conGarantia:filas.filter(f=>Number(f['valor_garantias_credito'])>0).length,nombre,creditos:filas.length,asociados:new Set(filas.map(f=>f['asociado_interno'])).size,desembolsado:suma('valor_desembolsado'),saldo,edades,vencido,indice:saldo?vencido/saldo:0,participacion:universo?saldo/universo:0,promedio:filas.length?saldo/filas.length:0,tna:tasa('tasa_nominal_anual'),tea:tasa('tasa_efectiva_anual')};
}
export function resumenes(filas:Fila[]) {
  const grupos:[string,(f:Fila)=>string][]=[['GARANTÍAS',()=> ''],['GARANTÍA Y AGENCIA',f=>String(f['codigo_agencia'])+' - '+f['agencia']],
  ...([['CLASIFICACIÓN','clasificacion'],['EDAD DE MORA','edad_de_mora'],['EDAD DE RIESGO','edad_de_riesgo'],['EDAD CONTABLE','edad_contable'],['TIPO GARANTÍA','tipo_garantia'],['LÍNEA DE CRÉDITO','descripcion_linea_credito'],['SUBGARANTÍA','subgarantia'],['DESTINO','destino'],['FORMA DE PAGO','forma_pago'],['MUNICIPIO','municipio'],['ZONA','zona'],['SUBZONA','subzona']] as [string,string][]).map(([t,k]):[string,(f:Fila)=>string]=>['GARANTÍA Y '+t,f=>String(f[k]||'SIN CLASIFICAR')]),
  ['GARANTÍA Y PLAZO',f=>{const n=Number(f['plazo']);return n<=0?'SIN DEFINIR':n<=12?'01-12':n<=24?'13-24':n<=36?'25-36':n<=48?'37-48':n<=60?'49-60':n<=84?'61-84':n<=120?'85-120':n<=180?'121-180':'>180';}],
  ['GARANTÍA Y RANGO DE SALDO',f=>{const n=Number(f['saldo_actual']);return n<=1000000?'HASTA 1 M':n<=5000000?'1-5 M':n<=10000000?'5-10 M':n<=50000000?'10-50 M':'>50 M';}]];
  const universo=total(filas).saldo;
  grupos.unshift(['TIPOS DE GARANTÍA',()=> ''],['SUBGARANTÍAS',()=> '']);
  return grupos.map(([titulo,clave])=>{const mapa=new Map<string,Fila[]>();for(const fila of filas){const k=JSON.stringify([titulo==='TIPOS DE GARANTÍA'?'':titulo==='SUBGARANTÍAS'?fila['codigo_subgarantia']:fila['codigo_garantia'],titulo==='TIPOS DE GARANTÍA'?fila['tipo_garantia']:titulo==='SUBGARANTÍAS'?fila['subgarantia']:fila['garantia'],clave(fila)]);const g=mapa.get(k)??[];g.push(fila);mapa.set(k,g);}return {titulo,filas:[...mapa.entries()].sort(([a],[b])=>a.localeCompare(b)).map(([k,g])=>{const [codigo,descripcion,grupo]=JSON.parse(k) as string[];return {...total(g,[codigo,descripcion,grupo].filter(Boolean).join(' - '),universo),codigo,descripcion,grupo};})};});
}
