import { Workbook } from 'exceljs';
import { Resultado, Agencia, Fila } from './cartera-prorrogas.models';
import { total, resumenes, comparar, comparativos } from './cartera-prorrogas-resumen';
export async function exportar(r:Resultado,a:Agencia){
  const libro=new Workbook();const actual=r.modalidad==='CREDITOS';
  function hoja(t:string,headers:string[],datos:(string|number|Date|null)[][]){
    const h=libro.addWorksheet(t.slice(0,31),{views:[{state:'frozen',ySplit:3}]});
    h.addRow(['COOPVALLE - PRÓRROGAS DE CARTERA']);h.addRow([a.codigo_agencia+' - '+a.nombre_agencia+' | '+r.modalidad+' | '+r.fecha]);h.addRow(headers);datos.forEach(d=>h.addRow(d));
    h.getRow(3).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>h.getColumn(i+1).width=Math.min(40,Math.max(16,k.length+3)));h.autoFilter={from:{row:3,column:1},to:{row:3,column:headers.length}};return h;
  }
  const headers=['GRUPO','CRÉDITOS','ASOCIADOS','PRÓRROGAS',...(actual?['DESEMBOLSADO','SALDO','B–E','ÍNDICE']:[]),'TOTAL REGISTRADO'];
  const vals=(v:ReturnType<typeof total>)=>[v.creditos,v.asociados,v.prorrogas,...(actual?[v.desembolsado,v.saldo,v.mora,v.indice]:[]),v.pagado];
  const compHeaders=['GRUPO','TOTAL CRÉDITOS','CON PRÓRROGAS','SIN PRÓRROGAS','% CON PRÓRROGAS','SALDO TOTAL','SALDO CON PRÓRROGAS','SALDO SIN PRÓRROGAS','% SALDO CON PRÓRROGAS'];
  const compVals=(v:ReturnType<typeof comparar>)=>[v.creditos,v.con,v.sin,v.porcentaje,v.saldo,v.saldoCon,v.saldoSin,v.porcentajeSaldo];
  function formatoComp(h:ReturnType<typeof hoja>){h.getColumn(5).numFmt='0.00%';h.getColumn(9).numFmt='0.00%';for(const i of [6,7,8])h.getColumn(i).numFmt='#,##0.00';}
  if(actual) formatoComp(hoja('RESUMEN GENERAL',compHeaders,[['TOTAL',...compVals(comparar(r.universo))]]));
  else hoja('RESUMEN GENERAL',headers,[['TOTAL',...vals(total(r.detalle,actual))]]);
  const base=['id_credito','codigo_agencia','agencia','clasificacion','codigo_linea_credito','descripcion_linea_credito','pagare','documento','asociado','estado_credito','tipo_garantia','garantia','municipio','codigo_zona','zona','codigo_subzona','subzona'];
  const ops=["numero_prorroga", "fecha_prorroga", "dias_prorroga", "meses_prorroga", "proxima_fecha_capital_anterior", "proxima_fecha_interes_anterior", "fecha_vencimiento_anterior", "plazo_anterior", "proxima_fecha_capital_nueva", "proxima_fecha_interes_nueva", "fecha_vencimiento_nueva", "plazo_nuevo", "valor_interes_corriente", "valor_interes_mora", "valor_seguro", "valor_aportes", "valor_fondo_garantia", "valor_otros_conceptos", "valor_total_pagado", "tipo_comprobante", "numero_comprobante", "fecha_comprobante", "estado_prorroga", "observacion"];
  function detalle(t:string,filas:Fila[],campos:string[]){const h=hoja(t,campos.map(k=>k.replace(/_/g,' ').toUpperCase()),filas.map(f=>campos.map(k=> (k.includes('fecha')||k==='primera_prorroga'||k==='ultima_prorroga')&&f[k]?new Date(String(f[k]).slice(0,10)+'T00:00:00Z'):f[k]??null)));campos.forEach((k,i)=>{if(k.includes('fecha')||k==='primera_prorroga'||k==='ultima_prorroga')h.getColumn(i+1).numFmt='dd/mm/yyyy';else if(k.startsWith('valor_')||k==='saldo_actual')h.getColumn(i+1).numFmt='#,##0.00';});}
  detalle('DETALLE GENERAL',r.detalle,[...base,...(actual?['cantidad_prorrogas','primera_prorroga','ultima_prorroga','valor_desembolsado','saldo_actual','edad_de_mora','edad_de_riesgo','proxima_fecha_capital','proxima_fecha_interes','valor_total_pagado']:ops)]);
  if(actual)detalle('DETALLE PRORROGAS',r.prorrogas,[...base,...ops]);
  if(actual) for(const b of comparativos(r.universo)) formatoComp(hoja(b.titulo,compHeaders,b.filas.map(v=>[v.nombre,...compVals(v)])));
  for(const b of resumenes(r.detalle,actual).filter(b=>!actual||b.titulo==='CANTIDAD PRORROGAS')){const h=hoja(b.titulo,headers,b.filas.map(v=>[v.nombre,...vals(v)]));if(actual)h.getColumn(8).numFmt='0.00%';}
  const buffer=await libro.xlsx.writeBuffer();const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));const link=document.createElement('a');link.href=url;link.download=`CARTERA_PRORROGAS_${a.codigo_agencia}_${r.fecha}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
