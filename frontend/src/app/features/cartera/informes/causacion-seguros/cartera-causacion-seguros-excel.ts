import ExcelJS from 'exceljs';
import { Agencia, Resultado } from './cartera-causacion-seguros.models';
import { total, agrupar, resumenes, columnas } from './cartera-causacion-seguros-resumen';
export async function exportar(r:Resultado,a:Agencia){
  const libro=new ExcelJS.Workbook();
  function hoja(nombre:string,cab:string[],filas:(string|number|null)[][]){
    const s=libro.addWorksheet(nombre);s.addRow(cab);
    for(const fila of filas)s.addRow(fila);
    s.views=[{state:'frozen',ySplit:1}];s.autoFilter={from:{row:1,column:1},to:{row:1,column:cab.length}};
    s.getRow(1).font={bold:true,color:{argb:'FFFFFFFF'}};s.getRow(1).fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF1D4ED8'}};
    s.columns.forEach((c,i)=>{c.width=Math.min(55,Math.max(16,cab[i].length+4));if(/VALOR|BASE|EXTRAPRIMA|PORCENTAJE/.test(cab[i])&&!/TIPO/.test(cab[i]))c.numFmt='#,##0.00##';});
  }
  const fs=r.detalle;const g=total(fs);const bloques=resumenes(fs);
  const cab=['GRUPO','CRÉDITOS','ASOCIADOS','CAUSACIONES','VALOR CAUSADO'];
  const fila=(x:ReturnType<typeof agrupar>[number])=>[x.nombre,x.creditos,x.asociados,x.causaciones,x.valor];
  hoja('RESUMEN GENERAL',['AGRUPACIÓN',...cab],[['TOTAL',`${a.codigo_agencia} ${r.desde} / ${r.hasta}`,g.creditos,g.asociados,g.causaciones,g.valor],...bloques.flatMap(b=>b.filas.map(x=>[b.titulo,...fila(x)]))]);
  hoja('RESUMEN MENSUAL',cab,agrupar(fs,f=>String(f['periodo'])).map(fila));
  hoja('CONSOLIDADO POR CÉDULA',['CÉDULA','ASOCIADO','CRÉDITOS','CAUSACIONES','VALOR CAUSADO'],agrupar(fs,f=>String(f['documento']??f['asociado_interno'])).map(x=>[x.documento,x.asociado,x.creditos,x.causaciones,x.valor]));
  hoja('CONSOLIDADO POR PAGARÉ',['PAGARÉ','CÉDULA','ASOCIADO','CAUSACIONES','VALOR CAUSADO'],agrupar(fs,f=>String(f['id_credito'])).map(x=>[x.pagare,x.documento,x.asociado,x.causaciones,x.valor]));
  hoja('EXTRAPRIMAS',cab,agrupar(fs,f=>[f['porcentaje_base_seguro'],f['porcentaje_extraprima'],f['porcentaje_aplicar']].join(' / ')).map(fila));
  hoja('DETALLE GENERAL',columnas.map(c=>c[1].toUpperCase()),fs.map(f=>columnas.map(c=>f[c[0]]??null)));
  const buffer=await libro.xlsx.writeBuffer();
  const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));
  const link=document.createElement('a');link.href=url;link.download=`CAUSACION_SEGUROS_${a.codigo_agencia}_${r.desde}_${r.hasta}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
