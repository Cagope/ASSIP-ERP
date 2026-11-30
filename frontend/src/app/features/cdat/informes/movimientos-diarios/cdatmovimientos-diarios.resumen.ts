import { campos, Valores, Movimiento, Grupo, Resultado } from './cdatmovimientos-diarios.models';
export function cero(): Valores { return {debitos:0,creditos:0,neto:0}; }
export function sumar(a: Valores,b: Valores) { for(const k of campos) a[k]+=Number(b[k] || 0); }
export function agrupar(filas: Movimiento[], clave: (m: Movimiento)=>string): Grupo[] {
  const mapa = new Map<string,{g:Grupo,ids:Set<number>}>();
  for(const m of filas) {
    const k=clave(m);
    if(!mapa.has(k)) mapa.set(k,{g:{grupo:k,cantidad:0,...cero()},ids:new Set()});
    const x=mapa.get(k)!; sumar(x.g,m); x.ids.add(m.id_cuenta_cdat); x.g.cantidad=x.ids.size;
  }
  return [...mapa.values()].map(x=>x.g).sort((a,b)=>a.grupo.localeCompare(b.grupo));
}
export function total(filas: Movimiento[]): Grupo { return agrupar(filas,()=> 'TOTAL')[0] || {grupo:'TOTAL',cantidad:0,...cero()}; }
export function detalle(filas: Movimiento[]): Movimiento[] {
  const mapa=new Map<number,Movimiento>();
  for(const m of filas) { if(!mapa.has(m.id_cuenta_cdat)) mapa.set(m.id_cuenta_cdat,{...m,...cero()}); sumar(mapa.get(m.id_cuenta_cdat)!,m); }
  return [...mapa.values()].sort((a,b)=>(a.codigo_agencia+a.codigo_cdat).localeCompare(b.codigo_agencia+b.codigo_cdat));
}
export function titulares(filas: Movimiento[]) {
  const mapa = new Map<string, {documento:string; titular:string; ids:Set<number>; valores:Valores}>();
  for (const m of filas) {
    const clave = m.documento;
    if (!mapa.has(clave)) mapa.set(clave,{documento:m.documento,titular:m.titular,ids:new Set(),valores:cero()});
    const x=mapa.get(clave)!;
    x.ids.add(m.id_cuenta_cdat);
    sumar(x.valores,m);
  }
  return [...mapa.values()].map(x=>({documento:x.documento,titular:x.titular,cantidad:x.ids.size,...x.valores})).sort((a,b)=>a.documento.localeCompare(b.documento));
}
export function bloques(r: Resultado) {
  const vacio=(grupo:string):Grupo=>({grupo,cantidad:0,...cero()});
  const fechas=(desde:string,hasta:string)=>{
    const dias:string[]=[];
    for(let d=new Date(desde+'T00:00:00Z');d.toISOString().slice(0,10)<=hasta;d.setUTCDate(d.getUTCDate()+1)) dias.push(d.toISOString().slice(0,10));
    return dias;
  };
  const diario=(filas:Movimiento[],desde:string,hasta:string)=>{
    const mapa=new Map(agrupar(filas,m=>m.fecha).map(x=>[x.grupo,x]));
    return fechas(desde,hasta).map(d=>mapa.get(d)||vacio(d));
  };
  const previo=(s:string)=>{const d=new Date(s+'T00:00:00Z');const mes=d.getUTCMonth();d.setUTCFullYear(d.getUTCFullYear()-1);if(d.getUTCMonth()!==mes)d.setUTCDate(0);return d.toISOString().slice(0,10);};
  const actual=diario(r.actual,r.solicitud.desde,r.solicitud.hasta);
  const anterior=r.solicitud.comparar?diario(r.anterior,previo(r.solicitud.desde),previo(r.solicitud.hasta)):[];
  const acum=(xs:Grupo[])=>{const v=cero();return xs.map(x=>{sumar(v,x);return {...x,...v,cantidad:0};});};
  const unir=(a:Grupo[],b:Grupo[],clave:(s:string,prev?:boolean)=>string)=>{
    const ma=new Map(a.map(x=>[clave(x.grupo),x]));const mb=new Map(b.map(x=>[clave(x.grupo,true),x]));
    return [...new Set([...ma.keys(),...mb.keys()])].sort().map(k=>({...(ma.get(k)||vacio(k)),grupo:ma.get(k)?.grupo||k,anterior:mb.get(k)||vacio(k)}));
  };
  return [
    {titulo:'COMPARATIVO HISTÓRICO',filas:unir([total(r.actual)],r.solicitud.comparar?[total(r.anterior)]:[],s=>s)},
    {titulo:'EVOLUCIÓN DIARIA',filas:unir(actual,anterior,(s,p)=>p?String(Number(s.slice(0,4))+1)+s.slice(4):s)},
    {titulo:'ACUMULADO DIARIO',filas:unir(acum(actual),acum(anterior),(s,p)=>p?String(Number(s.slice(0,4))+1)+s.slice(4):s)},
    {titulo:'RESUMEN MENSUAL',filas:unir(agrupar(r.actual,m=>m.fecha.slice(0,7)),agrupar(r.anterior,m=>m.fecha.slice(0,7)),(s,p)=>p?String(Number(s.slice(0,4))+1)+s.slice(4):s)},
    {titulo:'POR TIPO MOVIMIENTO',filas:unir(agrupar(r.actual,m=>m.tipo_movimiento+' - '+(m.descripcion_movimiento||'')),agrupar(r.anterior,m=>m.tipo_movimiento+' - '+(m.descripcion_movimiento||'')),s=>s)},
    {titulo:'POR AGENCIA',filas:unir(agrupar(r.actual,m=>m.codigo_agencia),agrupar(r.anterior,m=>m.codigo_agencia),s=>s)}
  ];
}

// Resumen del extracto por fecha y código de movimiento.
export function resumenDiarioPorTipo(filas: Movimiento[]) {
  const mapa = new Map<string, Valores & {
    fecha: string;
    codigo: string;
    descripcion: string;
    movimientos: number;
  }>();

  for (const m of filas) {
    const clave = JSON.stringify([m.fecha, m.tipo_movimiento]);
    let grupo = mapa.get(clave);
    if (!grupo) {
      grupo = {
        fecha: m.fecha,
        codigo: m.tipo_movimiento,
        descripcion: m.descripcion_movimiento || '',
        movimientos: 0,
        ...cero()
      };
      mapa.set(clave, grupo);
    }
    grupo.movimientos++;
    grupo.debitos += Number(m.valor_debito || 0);
    grupo.creditos += Number(m.valor_credito || 0);
    if (!grupo.descripcion) grupo.descripcion = m.descripcion_movimiento || '';
  }

  return [...mapa.values()].map(x => {
    const debitos = Math.round(x.debitos * 100) / 100;
    const creditos = Math.round(x.creditos * 100) / 100;
    return { ...x, debitos, creditos, neto: Math.round((creditos - debitos) * 100) / 100 };
  }).sort((a, b) => a.fecha.localeCompare(b.fecha) || a.codigo.localeCompare(b.codigo));
}
