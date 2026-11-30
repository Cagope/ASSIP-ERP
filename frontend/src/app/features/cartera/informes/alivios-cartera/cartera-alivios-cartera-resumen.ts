import { Fila } from './cartera-alivios-cartera.models';
const n = (f: Fila, k: string) => Number(f[k] ?? 0);
const vigente = (f: Fila) => f['estado'] === 'A' && n(f,'saldo_actual') > 0;
const suma = (fs: Fila[], k: string) => fs.reduce((a,f)=>a+n(f,k),0);
export function total(fs: Fila[], actual = true) {
  const base = fs;
  const con = base.filter(f=>n(f,'saldo_alivios')>0);
  const saldo = suma(base,'saldo_actual');
  const capital = suma(con,'saldo_actual');
  return {debitos:suma(base,'total_debitos'), creditosValor:suma(base,'total_creditos'), activosCantidad:base.filter(f=>f['estado']==='A').length, canceladosCantidad:base.filter(f=>f['estado']==='C').length, creditos:base.length, con:con.length, sin:base.length-con.length, saldo, capital, resto:saldo-capital,
    alivios:suma(base,'saldo_alivios'), asociados:new Set(base.map(f=>f['asociado_interno'])).size, activos:suma(base.filter(f=>f['estado']==='A'),'saldo_alivios'), cancelados:suma(base.filter(f=>f['estado']==='C'),'saldo_alivios'), porcentaje:base.length?con.length/base.length:0, participacion:saldo?capital/saldo:0,
    inactivos:base.filter(f=>f['configuracion']==='INACTIVA').length,
    sinConfiguracion:base.filter(f=>f['configuracion']==='SIN CONFIGURACION').length,
    pendientes:base.filter(f=>n(f,'saldo_alivios')>0).length};
}
export function pendientes(fs: Fila[]) {
  const positivos=fs.filter(f=>n(f,'saldo_alivios')>0);
  return {creditos:positivos.length, asociados:new Set(positivos.map(f=>f['asociado_interno'])).size,
    saldo:suma(positivos,'saldo_alivios'), favor:suma(fs.filter(f=>n(f,'saldo_alivios')<0),'saldo_alivios'), neto:suma(fs,'saldo_alivios')};
}
function agrupar(fs: Fila[], clave:(f:Fila)=>string) {
  const grupos=new Map<string,Fila[]>();
  for(const f of fs){const k=clave(f);const g=grupos.get(k)??[];g.push(f);grupos.set(k,g);}
  return [...grupos.entries()];
}
export function resumenes(fs:Fila[], actual:boolean) {
  const campos=[['AGENCIA','codigo_agencia'],['ESTADO','estado_cartera'],['CLASIFICACIÓN','clasificacion'],['LÍNEA','descripcion_linea_credito'],['GARANTÍA','tipo_garantia'],['MUNICIPIO','municipio'],['ZONA','zona'],['SUBZONA','subzona'],['EDAD DE MORA','edad_de_mora']];
  if(actual) campos.push(['MESES DE ALIVIO','meses_alivio'],['MODIFICACIÓN DE CONDICIONES','incremento_plazo']);
  return campos.map(([titulo,k])=>({titulo,filas:agrupar(fs,f=>String(k==='subzona'?`${f['zona']??'SIN CLASIFICAR'} / ${f[k]??'SIN CLASIFICAR'}`:f[k]??'SIN CLASIFICAR')).map(([nombre,g])=>({nombre,...total(g,actual)})).sort((a,b)=>a.nombre.localeCompare(b.nombre))}));
}
export function asociados(fs:Fila[],actual:boolean){return agrupar(fs,f=>String(f['asociado_interno'])).map(([,g])=>({nombre:String(g[0]['asociado']),documento:String(g[0]['documento']),municipio:String(g[0]['municipio']??''),zona:String(g[0]['zona']??''),subzona:String(g[0]['subzona']??''),direccion:String(g[0]['direccion']??''),barrio:String(g[0]['barrio']??''),telefono:String(g[0]['telefono']??''),celular_uno:String(g[0]['celular_uno']??''),celular_dos:String(g[0]['celular_dos']??''),correo:String(g[0]['correo']??''),creditos:g.length,capital:suma(g,'saldo_actual'),...{pendiente:pendientes(g).saldo}})).filter(a=>a.pendiente>0).sort((a,b)=>b.pendiente-a.pendiente);}
export function estados(fs:Fila[]){return agrupar(fs,f=>String(f['estado'])).map(([nombre,g])=>({nombre,...pendientes(g)}));}
