import { Workbook } from 'exceljs';
import { Agencia, Resultado } from './cartera-general.models';
import { campos, monetarios, suma, nombre, encabezados, generarResumenes } from './cartera-general-resumen';
export async function exportarCartera(resultado:Resultado,agencia:Agencia,corte:string):Promise<void>{
  const libro=new Workbook();
  const filas=resultado.detalle;
  function hoja(titulo:string,headers:string[],datos:(string|number|Date|null)[][]){
    const h=libro.addWorksheet(titulo,{views:[{state:'frozen',ySplit:4}]});
    h.addRow(['COOPVALLE - CARTERA GENERAL']);
    h.addRow([`${agencia.codigo_agencia} - ${agencia.nombre_agencia} | ${corte} | DEFINITIVO`]);
    h.addRow([titulo]);
    h.addRow(headers);
    for(const d of datos)h.addRow(d);
    h.getRow(4).eachCell(c=>{c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};c.font={bold:true,color:{argb:'FFFFFFFF'}};});
    headers.forEach((k,i)=>{h.getColumn(i+1).width=Math.min(42,Math.max(16,k.length+3));});
    h.autoFilter={from:{row:4,column:1},to:{row:4,column:headers.length}};
    return h;
  }
  const total=suma(filas,'saldo_actual');
  hoja('RESUMEN GENERAL',['CONCEPTO','VALOR'],[['CRÉDITOS',filas.length],['ASOCIADOS',resultado.asociados],...monetarios.map(k=>[nombre(k),suma(filas,k)] as [string,number])]);
  const h=hoja('DETALLE GENERAL',campos.map(nombre),filas.map(r=>campos.map(k=>k.startsWith('fecha_')||k.startsWith('ultima_fecha_')||k.startsWith('proxima_fecha_')?r[k]?new Date(String(r[k])+'T00:00:00Z'):null:r[k]??null)));
  campos.forEach((k,i)=>{if(monetarios.includes(k))h.getColumn(i+1).numFmt='#,##0.00';if(k.includes('fecha'))h.getColumn(i+1).numFmt='dd/mm/yyyy';});
  for (const resumen of generarResumenes(resultado)) {
    const h = hoja(resumen.titulo, ['GRUPO', ...encabezados], [...resumen.filas.map(f => [f.nombre,...f.valores]), ['TOTAL',...resumen.total]]);
    h.getColumn(4).numFmt = '0.00%';
    for (let i=5;i<=h.columnCount;i++) h.getColumn(i).numFmt = '#,##0.00';
    h.lastRow!.font = {bold:true};
  }
  const buffer=await libro.xlsx.writeBuffer();
  const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));
  const a=document.createElement('a');a.href=url;a.download=`CARTERA_${agencia.codigo_agencia}_${corte.replace(/-/g,'')}.xlsx`;document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
