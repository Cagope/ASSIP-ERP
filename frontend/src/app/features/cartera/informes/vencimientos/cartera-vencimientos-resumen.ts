import { Fila, Resultado } from './cartera-vencimientos.models';
export interface Resumen { grupo:string; codigo:string; descripcion:string; creditos:number; asociados:number; valor:number; saldo:number; abonos:number; participacion:number; }
export interface Bloque { titulo:string; filas:Resumen[]; }
const num=(x:unknown)=>Number(x)||0;
const txt=(x:unknown)=>String(x??'SIN CLASIFICAR')||'SIN CLASIFICAR';
function sumar(f: Fila[], grupo:string, total:number, codigo='', descripcion=''):Resumen {
  const valor=f.reduce((s,x)=>s+num(x['valor_cuota']),0);
  return {grupo,codigo,descripcion,creditos:new Set(f.map(x=>x['id_credito'])).size,asociados:new Set(f.map(x=>x['asociado_interno']).filter(x=>x!=null)).size,valor,saldo:f.reduce((s,x)=>s+num(x['saldo_actual']),0),abonos:f.reduce((s,x)=>s+num(x['abonos_pendientes']),0),participacion:total?valor/total:0};
}
export function total(r:Resultado):Resumen {return sumar(r.detalle,'TOTAL',r.detalle.reduce((s,x)=>s+num(x['valor_cuota']),0));}
export function resumenes(r:Resultado):Bloque[] {
  const t=total(r).valor;
  function agrupar(titulo:string, clave:(x:Fila)=>string, linea=false):Bloque {
    const m=new Map<string,Fila[]>();
    for(const x of r.detalle){const k=clave(x);if(!m.has(k))m.set(k,[]);m.get(k)!.push(x);}
    return {titulo,filas:[...m.entries()].sort(([a],[b])=>a.localeCompare(b)).map(([k,f])=>sumar(f,k,t,linea?txt(f[0]['codigo_linea_credito']):'',linea?txt(f[0]['descripcion_linea_credito']):''))};
  }
  const dia=(x:Fila)=>txt(x['fecha_vencimiento']);
  const semana=(x:Fila)=>{const d=new Date(dia(x)+'T00:00:00Z');d.setUTCDate(d.getUTCDate()-(d.getUTCDay()+6)%7);return d.toISOString().slice(0,10);};
  const diario=agrupar('VENCIMIENTOS DIARIOS',dia);
  const acumulado={titulo:'ACUMULADO DIARIO',filas:diario.filas.map(x=>sumar(r.detalle.filter(y=>dia(y)<=x.grupo),x.grupo,t))};
  return [diario,acumulado,agrupar('VENCIMIENTOS SEMANALES',semana),agrupar('VENCIMIENTOS MENSUALES',x=>dia(x).slice(0,7)),agrupar('POR LÍNEA',x=>txt(x['codigo_linea_credito']),true),agrupar('CLASIFICACIÓN Y LÍNEA',x=>txt(x['clasificacion'])+' - '+txt(x['codigo_linea_credito']),true),...Object.entries({'POR AGENCIA':'agencia','POR CLASIFICACIÓN':'clasificacion','POR TIPO GARANTÍA':'tipo_garantia','POR GARANTÍA':'garantia','POR SUBGARANTÍA':'subgarantia','POR DESTINO':'destino','POR FORMA PAGO':'forma_pago','POR MUNICIPIO':'municipio','POR ZONA':'zona','POR SUBZONA':'subzona','POR CONCEPTO':'concepto_vencimiento','POR ASOCIADO':'asociado'}).map(([titulo,k])=>agrupar(titulo,x=>k==='asociado'?txt(x['documento'])+' - '+txt(x[k]):txt(x[k])))];
}
