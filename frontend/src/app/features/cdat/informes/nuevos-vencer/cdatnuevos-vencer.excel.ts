import { Workbook } from 'exceljs';
import { Resultado, Panel, Fila } from './cdatnuevos-vencer.models';
export function descargar(blob:Blob,nombre:string){const url=URL.createObjectURL(blob);const a=document.createElement('a');a.href=url;a.download=nombre;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);}
export async function exportar(r:Resultado,paneles:Panel[]){
  const libro=new Workbook();
  function hoja(nombre:string,headers:string[],filas:(string|number|null)[][],dinero:number[]=[]){
    const h=libro.addWorksheet(nombre,{views:[{state:'frozen',ySplit:3}]});
    h.addRow(['COOPVALLE - CDAT NUEVOS O A VENCER']);
    h.addRow([`${r.solicitud.tipo} | ${r.solicitud.desde} a ${r.solicitud.hasta} | Incluir vencidos: ${r.solicitud.incluirVencidos ? "SI" : "NO"} | Agencia: ${r.solicitud.idAgencia===null?'TODAS AUTORIZADAS':r.detalle[0]?.codigo_agencia ?? 'SELECCIONADA'}`]);
    h.addRow(headers);filas.forEach(f=>h.addRow(f));
    h.getRow(3).eachCell(c=>{c.font={bold:true,color:{argb:'FFFFFFFF'}};c.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF17643C'}};});
    headers.forEach((k,i)=>{const c=h.getColumn(i+1);c.width=['Titular','Dirección','Correo electrónico'].includes(k)?45:Math.max(18,k.length+3);if(dinero.includes(i))c.numFmt='#,##0.00';});
    h.autoFilter={from:{row:3,column:1},to:{row:3,column:headers.length}};
  }
  const s=r.resumen;
  hoja('RESUMEN GENERAL',['CDAT','Titulares','Valor','Valor promedio','TNA ponderada %'],[[s.cantidad,s.titulares,s.valor,s.valorPromedio,s.tasaPonderada]],[2,3]);
  hoja('DETALLADO',['Agencia','CDAT','Documento','Titular','Estado','Situación vencimiento','Fecha referencia','Apertura','Vencimiento','Cancelación','Plazo meses','Plazo días','Amortización','TNA %','Valor apertura','Saldo actual','Valor informe','Departamento','Municipio','Zona','Subzona','Barrio','Dirección','Teléfono','Celular 1','Celular 2','Correo electrónico'],r.detalle.map(f=>[f.codigo_agencia,String(f.codigo_cdat??''),String(f.documento??''),f.titular,f.descripcion_estado_cdat,f.situacion_vencimiento,f.fecha_referencia,f.fecha_apertura_cdat,f.fecha_vencimiento_cdat,f.fecha_cancelacion_cdat,f.plazo_meses,f.plazo_dias,f.nombre_amortizacion,f.tasa_nominal_anual,f.valor_apertura_cdat,f.saldo_actual_cdat,f.valor_informe,String(f.departamento_residencia??''),String(f.ciudad_residencia??''),String(f.nombre_zona??''),String(f.nombre_sub_zona??''),String(f.barrio??''),String(f.direccion_residencia??''),String(f.telefono??''),String(f.celular_uno??''),String(f.celular_dos??''),String(f.correo_personal??'')]),[14,15,16]);
  const mapa=new Map<string,Fila[]>();
  r.detalle.forEach((f,i)=>{const doc=String(f.documento??'').trim();const k=doc?'DOC:'+doc:'SIN:'+i;const g=mapa.get(k)??[];g.push(f);mapa.set(k,g);});
  hoja('CONSOLIDADO POR CEDULA',['Documento','Titular','CDAT','Valor','Departamento','Municipio','Zona','Subzona','Barrio','Dirección','Teléfono','Celular 1','Celular 2','Correo electrónico'],[...mapa.values()].map(g=>[String(g[0].documento??''),g[0].titular,g.length,g.reduce((v,f)=>v+Math.round(Number(f.valor_informe??0)*100),0)/100,String(g[0].departamento_residencia??''),String(g[0].ciudad_residencia??''),String(g[0].nombre_zona??''),String(g[0].nombre_sub_zona??''),String(g[0].barrio??''),String(g[0].direccion_residencia??''),String(g[0].telefono??''),String(g[0].celular_uno??''),String(g[0].celular_dos??''),String(g[0].correo_personal??'')]),[3]);
  for(const p of paneles)hoja(p.hoja,['Concepto','CDAT','Valor','Participación %'],p.grupos.map(g=>[g.nombre,g.cantidad,g.valor,g.participacion]),[2]);
  if(r.resumenAnterior){const a=r.resumenAnterior;hoja('COMPARATIVO HISTORICO',['Concepto','Anterior','Consultado','Variación','Variación %'],[['CDAT',a.cantidad,s.cantidad,s.cantidad-a.cantidad,a.cantidad?(s.cantidad-a.cantidad)/a.cantidad*100:null],['Valor',a.valor,s.valor,s.valor-a.valor,a.valor?(s.valor-a.valor)/a.valor*100:null],['Titulares',a.titulares,s.titulares,s.titulares-a.titulares,a.titulares?(s.titulares-a.titulares)/a.titulares*100:null]]);}
  const bytes=new Uint8Array(await libro.xlsx.writeBuffer());descargar(new Blob([bytes],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'}),'NUEVOS_VENCER_CDAT.xlsx');
}
