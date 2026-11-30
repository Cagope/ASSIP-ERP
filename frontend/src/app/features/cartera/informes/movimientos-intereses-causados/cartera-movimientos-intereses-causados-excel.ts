import ExcelJS from 'exceljs';
import { Agencia, Resultado } from './cartera-movimientos-intereses-causados.models';
import { total, agrupar, resumenes, columnas } from './cartera-movimientos-intereses-causados-resumen';
export async function exportar(r:Resultado,a:Agencia){
  const libro=new ExcelJS.Workbook();
  function hoja(nombre:string,cab:string[],filas:(string|number|null)[][]){
    const s=libro.addWorksheet(nombre);s.addRow(cab);
    for(const fila of filas)s.addRow(fila);
    s.views=[{state:'frozen',ySplit:1}];s.autoFilter={from:{row:1,column:1},to:{row:1,column:cab.length}};
    s.getRow(1).font={bold:true,color:{argb:'FFFFFFFF'}};s.getRow(1).fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF1D4ED8'}};
    s.columns.forEach((c,i)=>{c.width=Math.min(55,Math.max(16,cab[i].length+4));if(/VALOR|DÉBITO|CRÉDITO|NETO|SALDO BASE|TASA DE INTERÉS|INTERÉS BRUTO|PORCENTAJE APLICACIÓN/.test(cab[i])&&!/TIPO/.test(cab[i]))c.numFmt='#,##0.00##';});
  }
  const fs=r.detalle;const g=total(fs);const bloques=resumenes(fs);
  const cab=['GRUPO','CRÉDITOS','ASOCIADOS','MOVIMIENTOS','DÉBITOS','CRÉDITOS','NETO'];
  const fila=(x:ReturnType<typeof agrupar>[number])=>[x.nombre,x.creditos,x.asociados,x.movimientos,x.debito,x.credito,x.neto];
  hoja('RESUMEN GENERAL',['AGRUPACIÓN',...cab],[['TOTAL',`${a.codigo_agencia} ${r.desde} / ${r.hasta}`,g.creditos,g.asociados,g.movimientos,g.debito,g.credito,g.neto],...bloques.flatMap(b=>b.filas.map(x=>[b.titulo,...fila(x)]))]);
  hoja('DETALLE GENERAL',columnas.map(c=>c[1].toUpperCase()),fs.map(f=>columnas.map(c=>f[c[0]]??null)));
  hoja('RESUMEN MENSUAL',cab,agrupar(fs,f=>String(f['periodo'])).map(fila));
  hoja('CONSOLIDADO POR CÉDULA',['CÉDULA','ASOCIADO','MUNICIPIO','ZONA','SUBZONA','DIRECCIÓN','BARRIO','TELÉFONO','CELULAR 1','CELULAR 2','CORREO','CRÉDITOS','MOVIMIENTOS','DÉBITOS','CRÉDITOS','NETO'],agrupar(fs,f=>String(f['documento']??f['asociado_interno'])).map(x=>[x.documento,x.asociado,x.municipio,x.zona,x.subzona,x.direccion,x.barrio,x.telefono,x.celular_uno,x.celular_dos,x.correo,x.creditos,x.movimientos,x.debito,x.credito,x.neto]));
  hoja('CONSOLIDADO POR PAGARÉ',['PAGARÉ','CÉDULA','ASOCIADO','MOVIMIENTOS','DÉBITOS','CRÉDITOS','NETO'],agrupar(fs,f=>String(f['id_credito'])).map(x=>[x.pagare,x.documento,x.asociado,x.movimientos,x.debito,x.credito,x.neto]));
  hoja('TIPOS DE MOVIMIENTO',cab,agrupar(fs,f=>String(f['tipo_movimiento'])).map(fila));
  const buffer=await libro.xlsx.writeBuffer();
  const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));
  const link=document.createElement('a');link.href=url;link.download=`MOVIMIENTOS_INTERESES_CAUSADOS_${a.codigo_agencia}_${r.desde}_${r.hasta}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
