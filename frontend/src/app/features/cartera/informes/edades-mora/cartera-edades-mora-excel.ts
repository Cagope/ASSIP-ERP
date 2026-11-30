import { Workbook } from 'exceljs';
import { Resultado, Agencia } from './cartera-edades-mora.models';
import { total, resumenes } from './cartera-edades-mora-resumen';
export async function exportar(r:Resultado,a:Agencia){
  const libro=new Workbook();
  function hoja(t:string,headers:string[],datos:(string|number|Date|null)[][]){
    const h=libro.addWorksheet(t,{views:[{state:'frozen',ySplit:4}]});
    h.addRow(['COOPVALLE - CARTERA POR EDADES DE MORA']);h.addRow([a.codigo_agencia+' - '+a.nombre_agencia+' | '+r.modalidad+' | '+r.fecha]);h.addRow(['Contactos actuales. Información de uso interno.']);h.addRow(headers);datos.forEach(d=>h.addRow(d));
    h.getRow(4).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>h.getColumn(i+1).width=Math.min(40,Math.max(16,k.length+3)));h.autoFilter={from:{row:4,column:1},to:{row:4,column:headers.length}};return h;
  }
  const headers=['GRUPO','CRÉDITOS','SALDO CAPITAL','SALDO B–E','CRÉDITOS B–E','CON ATRASO','ÍNDICE','CRÉDITOS AL DÍA','SALDO AL DÍA','SALDO CON ATRASO','CRÉDITOS SIN DATO','SALDO SIN DATO'];
  const valores=(v:ReturnType<typeof total>)=>[v.nombre,v.creditos,v.saldo,v.vencido,v.cantidad,v.atrasados,v.indice,v.alDia,v.saldoAlDia,v.saldoAtrasado,v.sinDato,v.saldoSinDato];
  function resumen(t:string,datos:ReturnType<typeof total>[]){const h=hoja(t,headers,datos.map(valores));h.getColumn(3).numFmt='#,##0.00';h.getColumn(4).numFmt='#,##0.00';h.getColumn(7).numFmt='0.00%'; for (const col of [9,10,12]) h.getColumn(col).numFmt='#,##0.00';}
  resumen('RESUMEN GENERAL',[total(r.detalle)]);
  const campos=[
    'id_credito',
    'codigo_agencia',
    'agencia',
    'clasificacion',
    'codigo_linea_credito',
    'descripcion_linea_credito',
    'pagare',
    'documento',
    'asociado',
    'celular_uno',
    'celular_dos',
    'telefono',
    'correo',
    'direccion',
    'municipio',
    'zona',
    'subzona',
    'valor_cuota',
    'ultima_fecha_capital',
    'ultima_fecha_interes',
    'proxima_fecha_capital',
    'proxima_fecha_interes',
    'dias_mora',
    'edad_de_mora',
    'saldo_actual',
    'fecha_gestion',
    'observaciones',
    'compromiso_pago'
  ];
  const h=hoja('DETALLE GENERAL',campos.map(k=>k === 'codigo_linea_credito' ? 'CÓDIGO LÍNEA' : k === 'descripcion_linea_credito' ? 'DESCRIPCIÓN LÍNEA' : k.replace(/_/g,' ').toUpperCase()),r.detalle.map(f=>campos.map(k=>k.includes('fecha')&&f[k]?new Date(String(f[k])+'T00:00:00Z'):f[k]??null)));
  campos.forEach((k,i)=>{if(k==='codigo_linea_credito')h.getColumn(i+1).numFmt='@';if(k==='descripcion_linea_credito')h.getColumn(i+1).width=40;if(k.includes('fecha'))h.getColumn(i+1).numFmt='dd/mm/yyyy';if(['saldo_actual','valor_cuota'].includes(k))h.getColumn(i+1).numFmt='#,##0.00';});
  for (const b of resumenes(r.detalle)) {
    if (b.titulo !== 'LÍNEAS DE CRÉDITO') {
      resumen(b.titulo, b.filas);
      continue;
    }
    const hLinea = hoja(b.titulo, ['CÓDIGO LÍNEA', 'DESCRIPCIÓN LÍNEA', ...headers.slice(1)],
      b.filas.map(v => [v.codigoLinea, v.descripcionLinea, ...valores(v).slice(1)]));
    hLinea.getColumn(1).numFmt = '@';
    hLinea.getColumn(2).width = 40;
    for (const col of [4, 5, 10, 11, 13]) hLinea.getColumn(col).numFmt = '#,##0.00';
    hLinea.getColumn(8).numFmt = '0.00%';
  }
  const buffer=await libro.xlsx.writeBuffer();const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));const link=document.createElement('a');link.href=url;link.download=`MORA_${a.codigo_agencia}_${r.fecha}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
