import { Fila } from './cartera-causacion-intereses.models';
export function total(fs: Fila[]) {
  return { causaciones: fs.length, creditos: new Set(fs.map(f=>f['id_credito'])).size,
    asociados: new Set(fs.map(f=>f['asociado_interno'])).size,
    ceros: fs.filter(f=>Number(f['valor_causado'])===0).length,
    valor: fs.reduce((a,f)=>a+Number(f['valor_causado']??0),0) };
}
export function agrupar(fs: Fila[], clave: (f:Fila)=>string) {
  const grupos = new Map<string,Fila[]>();
  for (const f of fs) { const k=clave(f); const g=grupos.get(k)??[]; g.push(f); grupos.set(k,g); }
  return [...grupos].map(([nombre,g])=>({nombre, documento:String(g[0]['documento']??''), asociado:String(g[0]['asociado']??''), pagare:String(g[0]['pagare']??''), ...total(g)})).sort((a,b)=>a.nombre.localeCompare(b.nombre));
}
export function resumenes(fs:Fila[]) {
  return [['AGENCIA','codigo_agencia'],['PERÍODO MENSUAL','periodo'],['TIPO DE CAUSACIÓN','tipo_causacion'],['CLASIFICACIÓN','clasificacion'],['LÍNEA','linea'],['GARANTÍA','garantia'],['MUNICIPIO','municipio'],['ZONA','zona'],['SUBZONA','subzona'],['PORCENTAJE APLICADO','porcentaje_aplicacion']].map(([titulo,k])=>({titulo,filas:agrupar(fs,f=>String(k==='subzona'?`${f['zona']??'SIN CLASIFICAR'} / ${f[k]??'SIN CLASIFICAR'}`:f[k]??'SIN CLASIFICAR'))}));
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
  ['tipo_causacion','Tipo causación'],
  ['saldo_base','Saldo base'],
  ['fecha_inicial_periodo','Inicio período'],
  ['fecha_final_periodo','Fin período'],
  ['tasa_interes','Tasa interés'],
  ['dias_causados','Días causados'],
  ['interes_bruto','Interés bruto'],
  ['porcentaje_aplicacion','Porcentaje aplicado'],
  ['valor_causado','Valor causado'],
  ['tipo_comprobante','Tipo comprobante'],
  ['numero_comprobante','Número comprobante'],
  ['observacion_interes','Observación'],
  ['direccion','Dirección'],
  ['barrio','Barrio'],
  ['telefono','Teléfono'],
  ['celular_uno','Celular 1'],
  ['celular_dos','Celular 2'],
  ['correo','Correo']
];
