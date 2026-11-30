import { Fila } from './cartera-edades-mora.models';
export function total(filas: Fila[], nombre = 'TOTAL') {
  const mora = filas.filter(f => ['B','C','D','E'].includes(String(f['edad_de_mora'])));
  const saldo = filas.reduce((s,f) => s + Number(f['saldo_actual'] ?? 0),0);
  const vencido = mora.reduce((s,f) => s + Number(f['saldo_actual'] ?? 0),0);
  const alDia = filas.filter(f => f['dias_mora'] != null && Number(f['dias_mora']) === 0);
  const atraso = filas.filter(f => f['dias_mora'] != null && Number(f['dias_mora']) > 0);
  const sinDato = filas.filter(f => f['dias_mora'] == null || Number(f['dias_mora']) < 0);
  const sumar = (grupo: Fila[]) => grupo.reduce((s, f) => s + Number(f['saldo_actual'] ?? 0), 0);
  return { alDia: alDia.length, saldoAlDia: sumar(alDia), saldoAtrasado: sumar(atraso), sinDato: sinDato.length, saldoSinDato: sumar(sinDato), nombre, creditos: filas.length, saldo, vencido, cantidad: mora.length, atrasados: atraso.length, indice: saldo ? vencido/saldo : 0};
}
export function resumenes(filas: Fila[]) {
  const grupos: [string,(f:Fila)=>string][] = [
    ['CLASIFICACIÓN', f=>String(f['clasificacion'] ?? 'SIN CLASIFICAR')],
    ['EDADES DE MORA', f=>String(f['edad_de_mora'] ?? 'SIN CLASIFICAR')],
    ['RANGOS DE DÍAS', f=>{if(f['dias_mora']==null || Number(f['dias_mora']) < 0)return 'SIN DATO'; const n=Number(f['dias_mora']); return n===0?'0 - AL DÍA':n<=30?'001-030':n<=60?'031-060':n<=90?'061-090':n<=120?'091-120':n<=180?'121-180':n<=360?'181-360':'>360';}],
    ['AGENCIAS', f=>String(f['codigo_agencia'])+' - '+String(f['agencia'])],
    ['LÍNEAS DE CRÉDITO', f=>JSON.stringify([String(f['codigo_linea_credito'] ?? ''), String(f['descripcion_linea_credito'] ?? 'SIN CLASIFICAR')])]
  ];
  return grupos.map(([titulo,clave])=>{
    const mapa = new Map<string,Fila[]>();
    for(const fila of filas){const k=clave(fila); const grupo=mapa.get(k)??[]; grupo.push(fila); mapa.set(k,grupo);}
    return {
      titulo,
      filas: Array.from(mapa.entries()).sort(([a], [b]) => a.localeCompare(b)).map(([k, v]) => {
        if (titulo === 'LÍNEAS DE CRÉDITO') {
          const [codigo, descripcion] = JSON.parse(k) as [string, string];
          return { ...total(v, [codigo, descripcion].filter(Boolean).join(' - ')), codigoLinea: codigo, descripcionLinea: descripcion };
        }
        return { ...total(v, k), codigoLinea: '', descripcionLinea: '' };
      })
    };
  });
}
