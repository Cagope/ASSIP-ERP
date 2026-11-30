import { Fila } from './cartera-zonas.models';
export function total(filas: Fila[], nombre = 'TOTAL', universo = filas.reduce((s,f)=>s+Number(f['saldo_actual']??0),0)) {
  const suma = (campo:string, grupo=filas) => grupo.reduce((s,f)=>s+Number(f[campo]??0),0);
  const saldo=suma('saldo_actual');
  const edades=['A','B','C','D','E'].map(e=>suma('saldo_actual',filas.filter(f=>f['edad_de_mora']===e)));
  const vencido=edades.slice(1).reduce((a,b)=>a+b,0);
  const tasa=(k:string)=>saldo?filas.reduce((s,f)=>s+Number(f[k]??0)*Number(f['saldo_actual']??0),0)/saldo:0;
  return {zonas:new Set(filas.filter(f=>f['codigo_zona']).map(f=>f['codigo_zona'])).size,subzonas:new Set(filas.filter(f=>f['codigo_zona']&&f['codigo_subzona']).map(f=>JSON.stringify([f['codigo_zona'],f['codigo_subzona']]))).size,nombre,creditos:filas.length,asociados:new Set(filas.map(f=>f['asociado_interno'])).size,desembolsado:suma('valor_desembolsado'),saldo,edades,vencido,indice:saldo?vencido/saldo:0,participacion:universo?saldo/universo:0,promedio:filas.length?saldo/filas.length:0,tna:tasa('tasa_nominal_anual'),tea:tasa('tasa_efectiva_anual')};
}
export function resumenes(filas: Fila[]) {
  const texto = (f: Fila, k: string) => String(f[k] || 'SIN CLASIFICAR');
  const sub = (f: Fila) => [f['codigo_subzona'], texto(f, 'subzona')].filter(Boolean).join(' - ');
  const grupos: [string, boolean, (f: Fila) => string][] = [
    ['ZONAS', false, () => ''],
    ['ZONA Y SUBZONA', false, sub],
    ['ZONA Y AGENCIA', false, f => String(f['codigo_agencia']) + ' - ' + f['agencia']],
    ...([['CLASIFICACIÓN','clasificacion'],['LÍNEA DE CRÉDITO','descripcion_linea_credito'],['EDAD DE MORA','edad_de_mora'],['EDAD DE RIESGO','edad_de_riesgo'],['TIPO GARANTÍA','tipo_garantia'],['GARANTÍA','garantia'],['SUBGARANTÍA','subgarantia'],['DESTINO ECONÓMICO','destino'],['MUNICIPIO','municipio']] as [string,string][]).map(([t,k]): [string,boolean,(f:Fila)=>string] => ['ZONA Y '+t,false,f=>texto(f,k)]),
    ...([['MUNICIPIO','municipio'],['LÍNEA DE CRÉDITO','descripcion_linea_credito'],['CLASIFICACIÓN','clasificacion'],['EDAD DE MORA','edad_de_mora'],['TIPO GARANTÍA','tipo_garantia']] as [string,string][]).map(([t,k]): [string,boolean,(f:Fila)=>string] => ['SUBZONA Y '+t,true,f=>texto(f,k)])
  ];
  const universo = total(filas).saldo;
  return grupos.map(([titulo, porSubzona, clave]) => {
    const mapa = new Map<string, Fila[]>();
    for (const f of filas) {
      const codigo = String(f['codigo_zona'] || '') + (porSubzona && f['codigo_subzona'] ? '-' + f['codigo_subzona'] : '');
      const descripcion = texto(f,'zona') + (porSubzona ? ' / ' + sub(f) : '');
      const k = JSON.stringify([codigo, descripcion, clave(f)]);
      const g = mapa.get(k) ?? [];
      g.push(f);
      mapa.set(k,g);
    }
    return {titulo, filas: [...mapa.entries()].sort(([a],[b])=>a.localeCompare(b)).map(([k,g])=>{
      const [codigo,descripcion,grupo] = JSON.parse(k) as string[];
      return {...total(g,[codigo,descripcion,grupo].filter(Boolean).join(' - '),universo),codigo,descripcion,grupo};
    })};
  });
}
