import { Workbook } from 'exceljs';
import { Resultado, total } from './cdatcausacion-mensual-intereses.models';
export function descargar(blob: Blob, nombre: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a'); a.href=url; a.download=nombre; a.click();
  setTimeout(()=>URL.revokeObjectURL(url),1000);
}
export async function exportar(r: Resultado) {
  const libro = new Workbook();
  const periodo = `${r.solicitud.anio}-${String(r.solicitud.mes).padStart(2,'0')}`;
  function hoja(nombre: string, headers: string[], filas: (string|number)[][], numericos: number[]) {
    const h=libro.addWorksheet(nombre,{views:[{state:'frozen',ySplit:3}]});
    h.addRow(['COOPVALLE - CAUSACIÓN MENSUAL DE INTERESES CDAT']);
    h.addRow([periodo]); h.addRow(headers); filas.forEach(x=>h.addRow(x));
    h.getRow(3).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF17643C'}};});
    headers.forEach((k,i)=>{h.getColumn(i+1).width=k==='Titular'?45:Math.max(16,k.length+3);if(numericos.includes(i))h.getColumn(i+1).numFmt='#,##0.00';});
    h.autoFilter={from:{row:3,column:1},to:{row:3,column:headers.length}};
  }
  const resumen=['CDAT','Capital base','Interés causado','Retención','Interés neto'];
  hoja('RESUMEN GENERAL',resumen,[[r.detalle.length,...total(r.detalle)]],[1,2,3,4]);
  hoja('DETALLADO',["Agencia","CDAT","Documento","Titular","Capital base","TNA %","Días","Interés causado","Retención","Interés neto"],r.detalle.map(x=>[x.codigo_agencia ?? '',x.codigo_cdat ?? '',x.documento ?? '',x.nombre_completo ?? '',x.saldo_base ?? 0,x.tasa_nominal_anual ?? 0,x.dias_causados ?? 0,x.valor_interes ?? 0,x.valor_retencion ?? 0,x.valor_neto ?? 0]),[4,5,7,8,9]);
  hoja('POR AGENCIA',['Agencia',...resumen],[...new Set(r.detalle.map(x=>x.codigo_agencia))].map(a=>{const f=r.detalle.filter(x=>x.codigo_agencia===a);return [a,f.length,...total(f)];}),[2,3,4,5]);
  descargar(new Blob([new Uint8Array(await libro.xlsx.writeBuffer())],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}),`CAUSACION_CDAT_${periodo}.xlsx`);
}
