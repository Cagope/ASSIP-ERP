import { Workbook } from 'exceljs';
import { Resultado, campos, etiquetas } from './cdatmovimientos-diarios.models';
import { bloques, detalle, total, titulares, resumenDiarioPorTipo } from './cdatmovimientos-diarios.resumen';
export async function exportar(r: Resultado, agencia: string) {
  const libro=new Workbook();
  function hoja(nombre:string, headers:string[], filas:(string|number)[][], inicio:number) {
    const h=libro.addWorksheet(nombre,{views:[{state:'frozen',ySplit:3}]});
    h.addRow(['COOPVALLE - MOVIMIENTOS DIARIOS CDAT']);
    h.addRow([`${agencia} | ${r.solicitud.desde} a ${r.solicitud.hasta}`]);
    h.addRow(headers); filas.forEach(x=>h.addRow(x));
    h.getRow(3).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>{h.getColumn(i+1).width=Math.max(18,k.length+3);if(i>=inicio)h.getColumn(i+1).numFmt='#,##0.00';});
    h.autoFilter={from:{row:3,column:1},to:{row:3,column:headers.length}};
  }
  hoja('RESUMEN GENERAL',['GRUPO','MOVIMIENTOS','CDAT',...etiquetas],[[ 'TOTAL',r.actual.length,total(r.actual).cantidad,...campos.map(k=>total(r.actual)[k])]],3);
  hoja('DETALLADO',['AGENCIA','FECHA','DOCUMENTO','TITULAR','CDAT','ESTADO','CODIGO MOVIMIENTO','DESCRIPCION','TIPO COMPROBANTE','NUMERO COMPROBANTE','DEBITO','CREDITO'],r.actual.map(x=>[x.codigo_agencia,x.fecha,x.documento,x.titular,x.codigo_cdat,x.estado,x.tipo_movimiento,x.descripcion_movimiento,x.tipo_comprobante,x.numero_comprobante,x.valor_debito,x.valor_credito]),10);
  hoja('CONSOLIDADO POR CEDULA',['DOCUMENTO','TITULAR','CDAT',...etiquetas],titulares(r.actual).map(x=>[x.documento,x.titular,x.cantidad,...campos.map(k=>x[k])]),3);
  hoja('CONSOLIDADO POR CDAT',['AGENCIA','CDAT','DOCUMENTO','TITULAR','ESTADO',...etiquetas],detalle(r.actual).map(x=>[x.codigo_agencia,x.codigo_cdat,x.documento,x.titular,x.estado,...campos.map(k=>x[k])]),5);
  for(const b of bloques(r)) {
    hoja(b.titulo,['GRUPO',...etiquetas,...(r.solicitud.comparar?etiquetas.map(e=>e+' anterior'):[])],b.filas.map(x=>[x.grupo,...campos.map(k=>x[k]),...(r.solicitud.comparar?campos.map(k=>x.anterior[k]):[])]),1);
  }
  hoja('RESUMEN DIARIO POR TIPO',
    ['FECHA', 'CODIGO', 'MOVIMIENTO', 'CANTIDAD MOVIMIENTOS', 'DEBITOS', 'CREDITOS', 'NETO'],
    resumenDiarioPorTipo(r.actual).map(x => [
      x.fecha, x.codigo, x.descripcion, x.movimientos, x.debitos, x.creditos, x.neto
    ]), 4);
  libro.getWorksheet('RESUMEN DIARIO POR TIPO')!.getColumn(3).width = 48;
  descargar(new Blob([new Uint8Array(await libro.xlsx.writeBuffer())],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}),`MOVIMIENTOS_DIARIOS_${r.solicitud.desde}_${r.solicitud.hasta}.xlsx`);
}
export function descargar(blob:Blob,nombre:string) {const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=nombre;document.body.appendChild(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);}
