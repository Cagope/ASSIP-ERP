import { Workbook } from 'exceljs';
import { Resultado, Agencia, Fila } from './cartera-alivios-cartera.models';
import { total, pendientes, resumenes, estados } from './cartera-alivios-cartera-resumen';
export async function exportar(r:Resultado,a:Agencia){
  const libro=new Workbook();
  const actual=r.modalidad==='ACTUAL';
  function hoja(t:string,headers:string[],datos:(string|number|null)[][]){
    const h=libro.addWorksheet(t.slice(0,31),{views:[{state:'frozen',ySplit:3}]});
    h.addRow(['COOPVALLE - ALIVIOS DE CARTERA']);
    h.addRow([`${a.codigo_agencia} - ${a.nombre_agencia} | ${r.modalidad} | ${r.fecha}`]);
    h.addRow(headers); datos.forEach(d=>h.addRow(d));
    h.getRow(3).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF14532D'}};});
    headers.forEach((k,i)=>h.getColumn(i+1).width=Math.min(45,Math.max(16,k.length+3)));
    h.autoFilter={from:{row:3,column:1},to:{row:3,column:headers.length}};
    return h;
  }
  const g=total(r.detalle,actual), p=pendientes(r.detalle);
  const hg=hoja('RESUMEN GENERAL',['INDICADOR','VALOR'],[['Créditos',g.creditos],['Con',g.con],['Sin',g.sin],['Capital total',g.saldo],['Capital con',g.capital],['Capital sin',g.resto],['Créditos pendientes',p.creditos],['Alivios pendientes',p.saldo],['Saldo a favor',p.favor],['Saldo neto',p.neto]]);
  if(actual){hg.addRow(['Débitos acumulados',g.debitos]);hg.addRow(['Créditos acumulados',g.creditosValor]);}
  const campos=['codigo_agencia','agencia','pagare','documento','asociado','estado','clasificacion','descripcion_linea_credito','tipo_garantia','municipio','zona','subzona','direccion','barrio','telefono','celular_uno','celular_dos','correo','edad_de_mora','saldo_actual','saldo_alivios',...(actual?['fecha_inicial_alivio', 'fecha_final_alivio', 'meses_alivio', 'plazo_original', 'plazo_nuevo', 'fecha_final_original', 'fecha_final_nueva', 'incremento_plazo', 'dias_extension_fecha_final', 'total_debitos', 'total_creditos', 'comentario_alivio']:[])];
  const hd = hoja('DETALLE GENERAL',campos.map(k=>k.toUpperCase().replace(/_/g,' ')),r.detalle.map(f=>campos.map(k=>f[k]??null)));
  hd.getColumn(campos.indexOf('asociado') + 1).width = 45;
  for (const campo of ['documento', 'pagare', 'telefono', 'celular_uno', 'celular_dos']) {
    hd.getColumn(campos.indexOf(campo) + 1).numFmt = '@';
  }
  for(const b of resumenes(r.detalle,actual)){
    const h=hoja(b.titulo,['GRUPO','TOTAL','CON','SIN','% CON','CAPITAL TOTAL','CAPITAL CON','CAPITAL SIN','% CAPITAL CON','SALDO ALIVIOS'],b.filas.map(v=>[v.nombre,v.creditos,v.con,v.sin,v.porcentaje,v.saldo,v.capital,v.resto,v.participacion,v.alivios]));
    for(const c of [5,9])h.getColumn(c).numFmt='0.00%';
    for(const c of [6,7,8])h.getColumn(c).numFmt='#,##0.00';
  }
  hoja('ESTADOS',['ESTADO','CRÉDITOS','ASOCIADOS','PENDIENTE','A FAVOR','NETO'],estados(r.detalle).map(v=>[v.nombre,v.creditos,v.asociados,v.saldo,v.favor,v.neto]));
  // Consolidado por documento: incluye obligaciones canceladas con saldo de alivios.
  const grupos = new Map<string, Fila[]>();
  for (const f of r.detalle) {
    const saldo = Number(f['saldo_alivios'] ?? 0);
    const configurado = f['configuracion'] === 'ACTIVA' || f['configuracion'] === 'INACTIVA';
    if (saldo === 0 && !(actual && configurado)) continue;
    const documento = String(f['documento'] ?? '').trim();
    const clave = documento || `SIN DOCUMENTO:${f['asociado_interno']}`;
    const grupo = grupos.get(clave) ?? [];
    grupo.push(f);
    grupos.set(clave, grupo);
  }
  const consolidado = [...grupos.values()].map(grupo => {
    const p = pendientes(grupo);
    return [
      String(grupo[0]['documento'] ?? ''),
      String(grupo[0]['asociado'] ?? ''),
      grupo.length,
      p.creditos,
      grupo.reduce((suma, f) => suma + Number(f['saldo_actual'] ?? 0), 0),
      p.saldo,
      p.favor,
      p.neto,
      String(grupo[0]['municipio'] ?? ''),
      String(grupo[0]['zona'] ?? ''),
      String(grupo[0]['subzona'] ?? ''),
      String(grupo[0]['direccion'] ?? ''),
      String(grupo[0]['barrio'] ?? ''),
      String(grupo[0]['telefono'] ?? ''),
      String(grupo[0]['celular_uno'] ?? ''),
      String(grupo[0]['celular_dos'] ?? ''),
      String(grupo[0]['correo'] ?? '')
    ];
  }).sort((a, b) => String(a[0]).localeCompare(String(b[0]), 'es', { numeric: true }));
  const hc = hoja('CONSOLIDADO POR CÉDULA', [
    'CÉDULA', 'ASOCIADO', 'CRÉDITOS', 'CRÉDITOS PENDIENTES',
    'SALDO CAPITAL', 'ALIVIOS PENDIENTES', 'SALDO A FAVOR', 'SALDO NETO',
    'MUNICIPIO', 'ZONA', 'SUBZONA', 'DIRECCIÓN', 'BARRIO', 'TELÉFONO', 'CELULAR 1', 'CELULAR 2', 'CORREO ELECTRÓNICO'
  ], consolidado);
  hc.getColumn(1).numFmt = '@';
  hc.getColumn(2).width = 45;
  for (const c of [14, 15, 16]) hc.getColumn(c).numFmt = '@';
  for (const c of [5, 6, 7, 8]) hc.getColumn(c).numFmt = '#,##0.00';
  hoja('EVOLUCIÓN',['CORTE','CRÉDITOS PENDIENTES','SALDO NETO'],r.evolucion.map(f=>[f['fecha_corte'],f['creditos'],f['saldo_alivios']]));
  const buffer=await libro.xlsx.writeBuffer();
  const url=URL.createObjectURL(new Blob([new Uint8Array(buffer)],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}));
  const link=document.createElement('a');link.href=url;link.download=`CARTERA_ALIVIOS_CARTERA_${a.codigo_agencia}_${r.fecha}.xlsx`;document.body.appendChild(link);link.click();link.remove();setTimeout(()=>URL.revokeObjectURL(url),1000);
}
