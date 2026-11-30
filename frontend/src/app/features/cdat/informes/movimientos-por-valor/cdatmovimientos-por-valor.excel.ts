import { Workbook } from 'exceljs';
import { Resultado, campos, etiquetas } from './cdatmovimientos-por-valor.models';
import { total } from './cdatmovimientos-por-valor.resumen';
export async function exportar(r: Resultado, agencia: string) {
  const libro=new Workbook();
  function hoja(nombre:string, headers:string[], filas:(string|number)[][], inicio:number) {
    const h=libro.addWorksheet(nombre,{views:[{state:'frozen',ySplit:3}]});
    h.addRow(['COOPVALLE - MOVIMIENTOS POR VALOR CDAT']);
    h.addRow([`${agencia} | Valor: ${r.solicitud.valor} | ${r.solicitud.desde} a ${r.solicitud.hasta}`]);
    h.addRow(headers); filas.forEach(x=>h.addRow(x));
    h.getRow(3).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>{h.getColumn(i+1).width=Math.max(18,k.length+3);if(i>=inicio)h.getColumn(i+1).numFmt='#,##0.00';});
    h.autoFilter={from:{row:3,column:1},to:{row:3,column:headers.length}};
  }
  hoja('RESUMEN GENERAL',['GRUPO','MOVIMIENTOS','CDAT',...etiquetas],[[ 'TOTAL',r.actual.length,total(r.actual).cantidad,...campos.map(k=>total(r.actual)[k])]],3);
  hoja('DETALLADO',['AGENCIA','FECHA','DOCUMENTO','TITULAR','CDAT','ESTADO','CODIGO MOVIMIENTO','DESCRIPCION','TIPO COMPROBANTE','NUMERO COMPROBANTE','DEBITO','CREDITO'],r.actual.map(x=>[x.codigo_agencia,x.fecha,x.documento,x.titular,x.codigo_cdat,x.estado,x.tipo_movimiento,x.descripcion_movimiento,x.tipo_comprobante,x.numero_comprobante,x.valor_debito,x.valor_credito]),10);
  descargar(new Blob([new Uint8Array(await libro.xlsx.writeBuffer())],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}),`MOVIMIENTOS_POR_VALOR_${r.solicitud.desde}_${r.solicitud.hasta}.xlsx`);
}
export function descargar(blob:Blob,nombre:string) {const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=nombre;document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);}
