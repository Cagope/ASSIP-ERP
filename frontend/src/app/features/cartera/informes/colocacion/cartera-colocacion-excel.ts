import { Workbook } from 'exceljs';
import { Agencia, Resultado } from './cartera-colocacion.models';
import { Resumen, total, resumenes } from './cartera-colocacion-resumen';
export async function exportar(r: Resultado, a: Agencia) {
  const libro = new Workbook();
  function hoja(nombre: string, headers: string[], datos: (string|number|Date|null)[][]) {
    const h = libro.addWorksheet(nombre,{views:[{state:'frozen',ySplit:4}]});
    h.addRow(['COOPVALLE - COLOCACIÓN DE CARTERA']);
    h.addRow([`${a.codigo_agencia} - ${a.nombre_agencia} | ${r.desde} a ${r.hasta}`]);
    h.addRow([`Referencia ${r.anoReferencia}: promedio anual / 12; proporción días calendario. Ubicación actual.`]);
    h.addRow(headers); datos.forEach(x=>h.addRow(x));
    h.getRow(4).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>h.getColumn(i+1).width=Math.min(42,Math.max(16,k.length+3)));
    h.autoFilter={from:{row:4,column:1},to:{row:4,column:headers.length}};
    return h;
  }
  function resumen(nombre:string, filas:Resumen[]) {
    const h=hoja(nombre,['GRUPO','CÓDIGO LÍNEA','DESCRIPCIÓN LÍNEA','CRÉDITOS','ASOCIADOS','COLOCACIÓN','PROMEDIO MENSUAL','REFERENCIA PERÍODO','AVANCE','PARTICIPACIÓN'],filas.map(x=>[x.grupo,x.codigo,x.codigo?x.descripcion:'',x.creditos,x.asociados,x.valor,x.promedio,x.referencia,x.avance,x.participacion]));
    h.getColumn(2).numFmt='@'; for(const i of [6,7,8])h.getColumn(i).numFmt='#,##0.00'; for(const i of [9,10])h.getColumn(i).numFmt='0.00%';
  }
  resumen('RESUMEN GENERAL',[total(r)]);
  const campos=['id_credito','codigo_agencia','agencia','clasificacion','codigo_linea_credito','descripcion_linea_credito','pagare','documento','asociado','fecha_desembolso','valor_desembolsado','plazo','tasa_nominal_anual','tasa_efectiva_anual','valor_cuota','fecha_final','tipo_garantia','garantia','subgarantia','destino','ente_aprobador','forma_pago','municipio','zona','subzona'];
  const headers=['ID CRÉDITO','CÓDIGO AGENCIA','AGENCIA','CLASIFICACIÓN','CÓDIGO LÍNEA','DESCRIPCIÓN LÍNEA','PAGARÉ','DOCUMENTO','ASOCIADO','FECHA DE DESEMBOLSO','VALOR DESEMBOLSADO','PLAZO','TASA NOMINAL ANUAL','TASA EFECTIVA ANUAL','VALOR CUOTA','FECHA VENCIMIENTO','TIPO GARANTÍA','GARANTÍA','SUBGARANTÍA','DESTINO ECONÓMICO','ENTE APROBADOR','FORMA DE PAGO','MUNICIPIO','ZONA','SUBZONA'];
  const h=hoja('DETALLE GENERAL',headers,r.detalle.map(x=>campos.map(k=>k.startsWith('fecha_')&&x[k]?new Date(String(x[k])+'T00:00:00Z'):x[k]??null)));
  for(const i of [2,5,7,8])h.getColumn(i).numFmt='@'; for(const i of [10,16])h.getColumn(i).numFmt='dd/mm/yyyy'; for(const i of [11,13,14,15])h.getColumn(i).numFmt='#,##0.00';
  for(const b of resumenes(r))resumen(b.titulo,b.filas);
  const buffer=await libro.xlsx.writeBuffer();
  const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));
  const link=document.createElement('a');link.href=url;link.download=`COLOCACION_${a.codigo_agencia}_${r.desde}_${r.hasta}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
