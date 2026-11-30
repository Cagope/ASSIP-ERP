import { Workbook } from 'exceljs';
import { Resultado, Agencia, Fila } from './cartera-intereses-causados-informe.models';
import { total, pendientes, resumenes, estados, asociados } from './cartera-intereses-causados-informe-resumen';
export async function exportar(r:Resultado,a:Agencia){
  const libro=new Workbook();
  const actual=r.modalidad==='ACTUAL';
  function hoja(t:string,headers:string[],datos:(string|number|null)[][]){
    const h=libro.addWorksheet(t.slice(0,31),{views:[{state:'frozen',ySplit:3}]});
    h.addRow(['COOPVALLE - INTERESES CAUSADOS DE CARTERA']);
    h.addRow([`${a.codigo_agencia} - ${a.nombre_agencia} | ${r.modalidad} | ${r.fecha}`]);
    h.addRow(headers); datos.forEach(d=>h.addRow(d));
    h.getRow(3).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>h.getColumn(i+1).width=Math.min(45,Math.max(16,k.length+3)));
    h.autoFilter={from:{row:3,column:1},to:{row:3,column:headers.length}};
    return h;
  }
  const g=total(r.detalle,actual), p=pendientes(r.detalle);
  hoja('RESUMEN GENERAL',['INDICADOR','VALOR'],[['Créditos',g.creditos],['Con',g.con],['Sin',g.sin],['Capital total',g.saldo],['Capital con',g.capital],['Capital sin',g.resto],['Créditos pendientes',p.creditos],['Intereses pendientes',p.saldo],['Saldo a favor',p.favor],['Saldo neto',p.neto]]);
  const campos=['codigo_agencia','agencia','pagare','documento','asociado','estado','clasificacion','descripcion_linea_credito','tipo_garantia','municipio','zona','subzona','edad_de_mora','saldo_actual','saldo_intereses',...(actual?['total_debitos','total_creditos','direccion','barrio','telefono','celular_uno','celular_dos','correo']:[])];
  hoja('DETALLE GENERAL',campos.map(k=>k.toUpperCase().replace(/_/g,' ')),r.detalle.map(f=>campos.map(k=>f[k]??null)));
  for(const b of resumenes(r.detalle,actual)){
    const h=hoja(b.titulo,['GRUPO','TOTAL','CON','SIN','% CON','CAPITAL TOTAL','CAPITAL CON','CAPITAL SIN','% CAPITAL CON'],b.filas.map(v=>[v.nombre,v.creditos,v.con,v.sin,v.porcentaje,v.saldo,v.capital,v.resto,v.participacion]));
    for(const c of [5,9])h.getColumn(c).numFmt='0.00%';
    for(const c of [6,7,8])h.getColumn(c).numFmt='#,##0.00';
  }
  hoja('ESTADOS',['ESTADO','CRÉDITOS','ASOCIADOS','PENDIENTE','A FAVOR','NETO'],estados(r.detalle).map(v=>[v.nombre,v.creditos,v.asociados,v.saldo,v.favor,v.neto]));
  // Consolidado por documento: incluye obligaciones canceladas con saldo de seguro.
  const grupos = new Map<string, Fila[]>();
  for (const f of r.detalle) {
    const documento = String(f['documento'] ?? '').trim();
    const clave = documento || `SIN DOCUMENTO:${f['asociado_interno']}`;
    const grupo = grupos.get(clave) ?? [];
    grupo.push(f);
    grupos.set(clave, grupo);
  }
  const consolidado = [...grupos.values()].map(grupo => {
    const p = pendientes(grupo);
    return [
      String(grupo[0]['documento'] ?? ''),
      String(grupo[0]['asociado'] ?? ''),
      grupo.length,
      p.creditos,
      grupo.reduce((suma, f) => suma + Number(f['saldo_actual'] ?? 0), 0),
      p.saldo,
      p.favor,
      p.neto
    ];
  }).sort((a, b) => String(a[0]).localeCompare(String(b[0]), 'es', { numeric: true }));
  const hc = hoja('CONSOLIDADO POR CÉDULA', [
    'CÉDULA', 'ASOCIADO', 'CRÉDITOS', 'CRÉDITOS PENDIENTES',
    'SALDO CAPITAL', 'INTERESES PENDIENTES', 'SALDO A FAVOR', 'SALDO NETO'
  ], consolidado);
  hc.getColumn(1).numFmt = '@';
  hc.getColumn(2).width = 45;
  for (const c of [5, 6, 7, 8]) hc.getColumn(c).numFmt = '#,##0.00';
  const personas=asociados(r.detalle,actual);
  const totalPositivo=personas.reduce((a,f)=>a+f.pendiente,0);
  hoja('CONCENTRACIÓN',['TOP','SALDO','PARTICIPACIÓN'],[1,5,10,20].map(n=>{const saldo=personas.slice(0,n).reduce((a,f)=>a+f.pendiente,0);return [n,saldo,totalPositivo?saldo/totalPositivo:0];})).getColumn(3).numFmt='0.00%';
  hoja('EVOLUCIÓN HISTÓRICA',['CORTE','CRÉDITOS PENDIENTES','SALDO NETO'],r.evolucion.map(f=>[f['fecha_corte'],f['creditos'],f['saldo_intereses']]));
  const buffer=await libro.xlsx.writeBuffer();
  const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));
  const link=document.createElement('a');link.href=url;link.download=`CARTERA_INTERESES_CAUSADOS_${a.codigo_agencia}_${r.fecha}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
