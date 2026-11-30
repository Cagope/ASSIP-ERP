import { Workbook } from 'exceljs';
import { Resultado, Agencia } from './cartera-zonas.models';
import { total, resumenes } from './cartera-zonas-resumen';
export async function exportar(r:Resultado,a:Agencia){
  const libro=new Workbook();
  function hoja(t:string,headers:string[],datos:(string|number|Date|null)[][]){
    const h=libro.addWorksheet(t.slice(0,31),{views:[{state:'frozen',ySplit:4}]});
    h.addRow(['COOPVALLE - CARTERA POR ZONAS Y SUBZONAS']);
    h.addRow([a.codigo_agencia+' - '+a.nombre_agencia+' | '+r.modalidad+' | '+r.fecha]);
    h.addRow([`Zonas: ${total(r.detalle).zonas} | Subzonas: ${total(r.detalle).subzonas}`]);h.addRow(headers);datos.forEach(d=>h.addRow(d));
    h.getRow(4).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>h.getColumn(i+1).width=Math.min(40,Math.max(16,k.length+3)));h.autoFilter={from:{row:4,column:1},to:{row:4,column:headers.length}};return h;
  }
  const headers=['CÓDIGO','ZONA / SUBZONA','GRUPO','CRÉDITOS','ASOCIADOS','DESEMBOLSADO','SALDO CAPITAL','PARTICIPACIÓN','A','B','C','D','E','SALDO B–E','ÍNDICE','PROMEDIO','TNA %','TEA %'];
  const valores=(v:ReturnType<typeof total>)=>[v.creditos,v.asociados,v.desembolsado,v.saldo,v.participacion,...v.edades,v.vencido,v.indice,v.promedio,v.tna,v.tea];
  function resumen(t:string,datos:(string|number)[][]){const h=hoja(t,headers,datos);h.getColumn(1).numFmt='@';h.getColumn(2).width=40;for(const c of [6,7,9,10,11,12,13,14,16])h.getColumn(c).numFmt='#,##0.00';for(const c of [8,15])h.getColumn(c).numFmt='0.00%';for(const c of [17,18])h.getColumn(c).numFmt='0.0000';}
  const bloques=resumenes(r.detalle);
  resumen('RESUMEN GENERAL',[['','TOTAL','',...valores(total(r.detalle))],...bloques[0].filas.map(v=>[v.codigo,v.descripcion,v.grupo,...valores(v)])]);
  const campos=['id_credito','codigo_agencia','agencia','clasificacion','codigo_linea_credito','descripcion_linea_credito','pagare','documento','asociado','valor_desembolsado','saldo_actual','valor_cuota','plazo','tasa_nominal_anual','tasa_efectiva_anual','edad_de_mora','edad_de_riesgo','edad_contable','tipo_garantia','codigo_garantia','garantia','codigo_subgarantia','subgarantia','destino','forma_pago','municipio','codigo_zona','zona','codigo_subzona','subzona','fecha_desembolso','fecha_final','ultima_fecha_capital','ultima_fecha_interes','proxima_fecha_capital','proxima_fecha_interes'];
  const h=hoja('DETALLE GENERAL',campos.map(k=>k.replace(/_/g,' ').toUpperCase()),r.detalle.map(f=>campos.map(k=>k.includes('fecha')&&f[k]?new Date(String(f[k])+'T00:00:00Z'):f[k]??null)));
  campos.forEach((k,i)=>{if(k.includes('fecha'))h.getColumn(i+1).numFmt='dd/mm/yyyy';if(['saldo_actual','valor_cuota','valor_desembolsado'].includes(k))h.getColumn(i+1).numFmt='#,##0.00';});
  for(const b of bloques)resumen(b.titulo,b.filas.map(v=>[v.codigo,v.descripcion,v.grupo,...valores(v)]));
  const buffer=await libro.xlsx.writeBuffer();const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));const link=document.createElement('a');link.href=url;link.download=`CARTERA_ZONAS_${a.codigo_agencia}_${r.fecha}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
