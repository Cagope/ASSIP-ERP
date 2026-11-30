import { Workbook } from 'exceljs';
import { Resultado, Agencia } from './cartera-garantias.models';
import { total, resumenes } from './cartera-garantias-resumen';
export async function exportar(r:Resultado,a:Agencia){
  const libro=new Workbook();
  function hoja(t:string,headers:string[],datos:(string|number|Date|null)[][]){
    const h=libro.addWorksheet(t.slice(0,31),{views:[{state:'frozen',ySplit:4}]});
    h.addRow(['COOPVALLE - CARTERA POR GARANTÍAS']);
    h.addRow([a.codigo_agencia+' - '+a.nombre_agencia+' | '+r.modalidad+' | '+r.fecha]);
    h.addRow(['Información de uso interno']);h.addRow(headers);datos.forEach(d=>h.addRow(d));
    h.getRow(4).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>h.getColumn(i+1).width=Math.min(40,Math.max(16,k.length+3)));h.autoFilter={from:{row:4,column:1},to:{row:4,column:headers.length}};return h;
  }
  const headers=['CÓDIGO','GARANTÍA','GRUPO','CRÉDITOS','ASOCIADOS','DESEMBOLSADO','SALDO CAPITAL','PARTICIPACIÓN','A','B','C','D','E','SALDO B–E','ÍNDICE','PROMEDIO','TNA %','TEA %'];
  if(r.modalidad==='CORTE') headers.push('APORTES ASIGNADOS','GARANTÍAS ASIGNADAS','FONDOS','VEA','COBERTURA NOMINAL','CRÉDITOS CON GARANTÍA ASIGNADA');
  const valores=(v:ReturnType<typeof total>)=>[v.creditos,v.asociados,v.desembolsado,v.saldo,v.participacion,...v.edades,v.vencido,v.indice,v.promedio,v.tna,v.tea,...(r.modalidad==='CORTE'?[v.aportes,v.garantias,v.fondos,v.vea,v.cobertura,v.conGarantia]:[])];
  function resumen(t:string,datos:(string|number)[][]){const h=hoja(t,headers,datos);h.getColumn(1).numFmt='@';h.getColumn(2).width=40;for(const c of [6,7,9,10,11,12,13,14,16])h.getColumn(c).numFmt='#,##0.00';for(const c of [8,15])h.getColumn(c).numFmt='0.00%';for(const c of [17,18])h.getColumn(c).numFmt='0.0000';if(r.modalidad==='CORTE'){for(const c of [19,20,21,22])h.getColumn(c).numFmt='#,##0.00';h.getColumn(23).numFmt='0.00%';}}
  const bloques=resumenes(r.detalle);
  resumen('RESUMEN GENERAL',[['','TOTAL','',...valores(total(r.detalle))],...bloques[2].filas.map(v=>[v.codigo,v.descripcion,v.grupo,...valores(v)])]);
  const campos=['id_credito','codigo_agencia','agencia','clasificacion','codigo_linea_credito','descripcion_linea_credito','pagare','documento','asociado','valor_desembolsado','saldo_actual','valor_cuota','plazo','tasa_nominal_anual','tasa_efectiva_anual','edad_de_mora','edad_de_riesgo','edad_contable','tipo_garantia','codigo_garantia','garantia','codigo_subgarantia','subgarantia','destino','forma_pago','municipio','zona','subzona','fecha_desembolso','fecha_final','ultima_fecha_capital','ultima_fecha_interes','proxima_fecha_capital','proxima_fecha_interes'];
  if(r.modalidad==='CORTE') campos.push('valor_aportes_credito','valor_garantias_credito','valor_fondos_garantias','vea');
  const h=hoja('DETALLE GENERAL',campos.map(k=>k.replace(/_/g,' ').toUpperCase()),r.detalle.map(f=>campos.map(k=>k.includes('fecha')&&f[k]?new Date(String(f[k])+'T00:00:00Z'):f[k]??null)));
  campos.forEach((k,i)=>{if(k.includes('fecha'))h.getColumn(i+1).numFmt='dd/mm/yyyy';if(['saldo_actual','valor_cuota','valor_desembolsado'].includes(k))h.getColumn(i+1).numFmt='#,##0.00';});
  for(const b of bloques)resumen(b.titulo,b.filas.map(v=>[v.codigo,v.descripcion,v.grupo,...valores(v)]));
  const buffer=await libro.xlsx.writeBuffer();const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));const link=document.createElement('a');link.href=url;link.download=`CARTERA_GARANTIAS_${a.codigo_agencia}_${r.fecha}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
