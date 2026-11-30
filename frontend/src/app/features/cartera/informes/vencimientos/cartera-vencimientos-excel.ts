import { Workbook } from 'exceljs';
import { Agencia, Resultado } from './cartera-vencimientos.models';
import { Resumen, total, resumenes } from './cartera-vencimientos-resumen';
export async function exportar(r: Resultado, a: Agencia) {
  const libro = new Workbook();
  function hoja(nombre: string, headers: string[], datos: (string|number|Date|null)[][]) {
    const h = libro.addWorksheet(nombre,{views:[{state:'frozen',ySplit:4}]});
    h.addRow(['COOPVALLE - VENCIMIENTOS DE CUOTAS']);
    h.addRow([`${a.codigo_agencia} - ${a.nombre_agencia} | ${r.desde} a ${r.hasta}`]);
    h.addRow(["Próximos vencimientos del maestro. Valor cuota informativo. Ubicación actual."]);
    h.addRow(headers); datos.forEach(x=>h.addRow(x));
    h.getRow(4).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>h.getColumn(i+1).width=Math.min(42,Math.max(16,k.length+3)));
    h.autoFilter={from:{row:4,column:1},to:{row:4,column:headers.length}};
    return h;
  }
  function resumen(nombre:string, filas:Resumen[]) {
    const h=hoja(nombre,['GRUPO','CÓDIGO LÍNEA','DESCRIPCIÓN LÍNEA','CRÉDITOS','ASOCIADOS','VALOR CUOTAS','SALDO CAPITAL','ABONOS PENDIENTES','PARTICIPACIÓN'],filas.map(x=>[x.grupo,x.codigo,x.descripcion,x.creditos,x.asociados,x.valor,x.saldo,x.abonos,x.participacion]));
    for(const i of [6,7,8])h.getColumn(i).numFmt='#,##0.00'; h.getColumn(9).numFmt='0.00%';
  }
  resumen('RESUMEN GENERAL',[total(r)]);
  const campos=["id_credito", "codigo_agencia", "agencia", "clasificacion", "codigo_linea_credito", "descripcion_linea_credito", "pagare", "documento", "asociado", "telefono", "celular_uno", "celular_dos", "correo", "direccion", "barrio", "municipio", "zona", "subzona", "fecha_vencimiento", "proxima_fecha_capital", "proxima_fecha_interes", "concepto_vencimiento", "valor_cuota", "saldo_actual", "abonos_pendientes", "saldo_neto_pendiente", "fecha_desembolso", "fecha_final", "valor_desembolsado", "plazo", "tasa_nominal_anual", "tasa_efectiva_anual", "ultima_fecha_capital", "ultima_fecha_interes", "edad_de_mora", "edad_de_riesgo", "tipo_garantia", "garantia", "subgarantia", "destino", "forma_pago"];
  const headers=campos.map(k=>k.replace(/_/g," ").toUpperCase());
  const h=hoja('DETALLE GENERAL',headers,r.detalle.map(x=>campos.map(k=>k.includes('fecha_')&&x[k]?new Date(String(x[k])+'T00:00:00Z'):x[k]??null)));
  for(const i of [2,5,7,8,10,11,12])h.getColumn(i).numFmt="@"; for(const i of [19,20,21,28,29,34,35])h.getColumn(i).numFmt="dd/mm/yyyy"; for(const i of [24,25,26,27,30,32,33])h.getColumn(i).numFmt="#,##0.00";
  for(const b of resumenes(r))resumen(b.titulo,b.filas);
  const buffer=await libro.xlsx.writeBuffer();
  const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));
  const link=document.createElement('a');link.href=url;link.download=`VENCIMIENTOS_${a.codigo_agencia}_${r.desde}_${r.hasta}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
