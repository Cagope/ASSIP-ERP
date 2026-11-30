import { Fila } from './cartera-seguros-informe.models';
const n = (f: Fila, k: string) => Number(f[k] ?? 0);
const vigente = (f: Fila) => f['estado'] === 'A' && n(f,'saldo_actual') > 0;
const suma = (fs: Fila[], k: string) => fs.reduce((a,f)=>a+n(f,k),0);
export function total(fs: Fila[], actual = true) {
  const base = actual ? fs.filter(vigente) : fs;
  const con = base.filter(f=>actual ? f['configuracion']==='ACTIVA' : n(f,'saldo_seguro')>0);
  const saldo = suma(base,'saldo_actual');
  const capital = suma(con,'saldo_actual');
  return {creditos:base.length, con:con.length, sin:base.length-con.length, saldo, capital, resto:saldo-capital,
    porcentaje:base.length?con.length/base.length:0, participacion:saldo?capital/saldo:0,
    inactivos:base.filter(f=>f['configuracion']==='INACTIVA').length,
    sinConfiguracion:base.filter(f=>f['configuracion']==='SIN CONFIGURACION').length,
    pendientes:base.filter(f=>n(f,'saldo_seguro')>0).length};
}
export function pendientes(fs: Fila[]) {
  const positivos=fs.filter(f=>n(f,'saldo_seguro')>0);
  return {creditos:positivos.length, asociados:new Set(positivos.map(f=>f['asociado_interno'])).size,
    saldo:suma(positivos,'saldo_seguro'), favor:suma(fs.filter(f=>n(f,'saldo_seguro')<0),'saldo_seguro'), neto:suma(fs,'saldo_seguro')};
}
function agrupar(fs: Fila[], clave:(f:Fila)=>string) {
  const grupos=new Map<string,Fila[]>();
  for(const f of fs){const k=clave(f);const g=grupos.get(k)??[];g.push(f);grupos.set(k,g);}
  return [...grupos.entries()];
}
export function resumenes(fs:Fila[], actual:boolean) {
  const campos=[['AGENCIA','codigo_agencia'],['CLASIFICACIÓN','clasificacion'],['LÍNEA','descripcion_linea_credito'],['GARANTÍA','tipo_garantia'],['MUNICIPIO','municipio'],['ZONA','zona'],['SUBZONA','subzona'],['EDAD DE MORA','edad_de_mora']];
  return campos.map(([titulo,k])=>({titulo,filas:agrupar(fs.filter(f=>!actual||vigente(f)),f=>String(k==='subzona'?`${f['zona']??'SIN CLASIFICAR'} / ${f[k]??'SIN CLASIFICAR'}`:f[k]??'SIN CLASIFICAR')).map(([nombre,g])=>({nombre,...total(g,actual)})).sort((a,b)=>a.nombre.localeCompare(b.nombre))}));
}
export function asociados(fs:Fila[],actual:boolean){return agrupar(fs.filter(f=>actual?(vigente(f)&&f['configuracion']==='ACTIVA'):n(f,'saldo_seguro')>0),f=>String(f['asociado_interno'])).map(([,g])=>({nombre:String(g[0]['asociado']),documento:String(g[0]['documento']),creditos:g.length,capital:suma(g,'saldo_actual'),...{pendiente:pendientes(g).saldo}})).sort((a,b)=>b.capital-a.capital);}
export function extraprimas(fs:Fila[]){return agrupar(fs.filter(f=>vigente(f)&&f['configuracion']==='ACTIVA'),f=>[f['porcentaje_base'],f['extraprima'],f['porcentaje_aplicado']].map(x=>x??'NO DISPONIBLE').join(' / ')).map(([nombre,g])=>({nombre,creditos:g.length,capital:suma(g,'saldo_actual'),pendiente:pendientes(g).saldo}));}
export function estados(fs:Fila[]){return agrupar(fs.filter(f=>n(f,'saldo_seguro')!==0),f=>String(f['estado'])).map(([nombre,g])=>({nombre,...pendientes(g)}));}
