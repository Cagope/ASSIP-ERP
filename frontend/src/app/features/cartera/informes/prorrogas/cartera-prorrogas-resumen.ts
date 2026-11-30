import { Fila } from './cartera-prorrogas.models';
export function total(filas:Fila[], actual:boolean){
  const suma=(k:string)=>filas.reduce((s,f)=>s+Number(f[k]??0),0);
  const saldo=actual?suma('saldo_actual'):0;
  const mora=actual?filas.filter(f=>['B','C','D','E'].includes(String(f['edad_de_mora']))).reduce((s,f)=>s+Number(f['saldo_actual']??0),0):0;
  return {creditos:new Set(filas.map(f=>f['id_credito'])).size,asociados:new Set(filas.map(f=>f['asociado_interno']).filter(x=>x!=null)).size,prorrogas:actual?suma('cantidad_prorrogas'):filas.length,saldo,mora,indice:saldo?mora/saldo:0,pagado:suma('valor_total_pagado'),desembolsado:actual?suma('valor_desembolsado'):0};
}
export function resumenes(filas:Fila[],actual:boolean){
  const campos=actual?['cantidad_prorrogas','agencia','clasificacion','descripcion_linea_credito','garantia','municipio','zona','subzona','edad_de_mora','edad_de_riesgo','rango_saldo']:['periodo','estado_prorroga','meses_prorroga','agencia','clasificacion','descripcion_linea_credito','garantia','municipio','zona','subzona','cantidad_prorrogas'];
  const conteo=new Map<string,number>();for(const f of filas){const k=String(f['id_credito']);conteo.set(k,(conteo.get(k)??0)+1);}
  return campos.map(c=>{const grupos=new Map<string,Fila[]>();for(const f of filas){const n=Number(f['saldo_actual']);const k=String(c==='periodo'?String(f['fecha_prorroga']).slice(0,7):c==='subzona'?`${f['zona']??'SIN CLASIFICAR'} / ${f['subzona']??'SIN CLASIFICAR'}`:c==='cantidad_prorrogas'&&!actual?conteo.get(String(f['id_credito'])):c==='rango_saldo'?(n<=5000000?'HASTA 5 MILLONES':n<=20000000?'5 A 20 MILLONES':'MÁS DE 20 MILLONES'):f[c]??'SIN CLASIFICAR');const g=grupos.get(k)??[];g.push(f);grupos.set(k,g);}return {titulo:c.replace(/_/g,' ').toUpperCase(),filas:[...grupos].sort((a,b)=>a[0].localeCompare(b[0],undefined,{numeric:true})).map(([nombre,g])=>({nombre,...total(g,actual)}))};});
}


export function comparar(filas: Fila[]) {
  const con = filas.filter(f => Number(f['cantidad_prorrogas']) > 0);
  const sin = filas.filter(f => Number(f['cantidad_prorrogas']) === 0);
  const a = total(con, true), b = total(sin, true);
  const creditos = a.creditos + b.creditos, saldo = a.saldo + b.saldo;
  return { creditos, saldo, con: a.creditos, sin: b.creditos, saldoCon: a.saldo,
    saldoSin: b.saldo, porcentaje: creditos ? a.creditos / creditos : 0,
    porcentajeSaldo: saldo ? a.saldo / saldo : 0 };
}

export function comparativos(filas: Fila[]) {
  const campos = ['agencia','clasificacion','descripcion_linea_credito','garantia','municipio','zona','subzona','edad_de_mora','edad_de_riesgo','rango_saldo'];
  return campos.map(c => {
    const grupos = new Map<string,Fila[]>();
    for (const f of filas) {
      const n = Number(f['saldo_actual']);
      const nombre = String(c === 'subzona' ? `${f['zona'] ?? 'SIN CLASIFICAR'} / ${f['subzona'] ?? 'SIN CLASIFICAR'}` : c === 'rango_saldo' ? (n <= 5000000 ? 'HASTA 5 MILLONES' : n <= 20000000 ? '5 A 20 MILLONES' : 'MÁS DE 20 MILLONES') : f[c] ?? 'SIN CLASIFICAR');
      const g = grupos.get(nombre) ?? []; g.push(f); grupos.set(nombre,g);
    }
    return { titulo: c.replace(/_/g,' ').toUpperCase(), filas: [...grupos].sort((a,b)=>a[0].localeCompare(b[0])).map(([nombre,g])=>({nombre,...comparar(g)})) };
  });
}
