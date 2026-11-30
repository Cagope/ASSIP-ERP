import { Fila } from './cartera-movimientos-seguros.models';
export function total(fs: Fila[]) {
  return { movimientos: fs.length, creditos: new Set(fs.map(f=>f['id_credito'])).size,
    asociados: new Set(fs.map(f=>f['asociado_interno'])).size,
    ceros: fs.filter(f=>Number(f['valor_debito'])===0 && Number(f['valor_credito'])===0).length,
    debito: fs.reduce((a,f)=>a+Number(f['valor_debito']??0),0),
    credito: fs.reduce((a,f)=>a+Number(f['valor_credito']??0),0),
    neto: fs.reduce((a,f)=>a+Number(f['neto']??0),0) };
}
export function agrupar(fs: Fila[], clave: (f:Fila)=>string) {
  const grupos = new Map<string,Fila[]>();
  for (const f of fs) { const k=clave(f); const g=grupos.get(k)??[]; g.push(f); grupos.set(k,g); }
  return [...grupos].map(([nombre,g])=>({nombre, documento:String(g[0]['documento']??''), asociado:String(g[0]['asociado']??''), pagare:String(g[0]['pagare']??''), ...total(g)})).sort((a,b)=>a.nombre.localeCompare(b.nombre));
}
export function resumenes(fs:Fila[]) {
  return [['AGENCIA','codigo_agencia'],['PERÍODO MENSUAL','periodo'],['TIPO DE MOVIMIENTO','tipo_movimiento'],['ESTADO DEL MOVIMIENTO','estado_movimiento'],['TIPO DE SEGURO','seguro'],['CLASIFICACIÓN','clasificacion'],['LÍNEA','linea'],['GARANTÍA','garantia'],['MUNICIPIO','municipio'],['ZONA','zona'],['SUBZONA','subzona'],['EXTRAPRIMAS','porcentaje_extraprima'],['PORCENTAJE APLICADO','porcentaje_aplicar']].map(([titulo,k])=>({titulo,filas:agrupar(fs,f=>String(k==='subzona'?`${f['zona']??'SIN CLASIFICAR'} / ${f[k]??'SIN CLASIFICAR'}`:f[k]??'SIN CLASIFICAR'))}));
}
export const columnas = [
  ['codigo_agencia','Agencia'],
  ['pagare','Pagaré'],
  ['documento','Cédula'],
  ['asociado','Asociado'],
  ['clasificacion','Clasificación actual'],
  ['linea','Línea actual'],
  ['garantia','Garantía actual'],
  ['estado','Estado actual'],
  ['municipio','Municipio actual'],
  ['zona','Zona actual'],
  ['subzona','Subzona actual'],
  ['fecha','Fecha'],
  ['tipo_movimiento','Tipo movimiento'],
  ['seguro','Seguro'],
  ['saldo_base','Saldo base'],
  ['intereses_causados_base','Intereses base'],
  ['otros_base','Otros base'],
  ['base_calculo','Base cálculo'],
  ['porcentaje_base_seguro','Porcentaje base'],
  ['porcentaje_extraprima','Extraprima'],
  ['porcentaje_aplicar','Porcentaje aplicado'],
  ['estado_movimiento','Estado movimiento'],
  ['valor_debito','Débito'],
  ['valor_credito','Crédito'],
  ['neto','Movimiento neto'],
  ['tipo_comprobante','Tipo comprobante'],
  ['numero_comprobante','Número comprobante'],
  ['observacion_seguro','Observación']
];
