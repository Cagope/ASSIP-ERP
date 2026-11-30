import { campos, Valores, Movimiento, Grupo } from './cdatmovimientos-por-valor.models';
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
