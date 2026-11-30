import { Workbook } from 'exceljs';
import { Agencia, Fila, Resultado, resumen } from './cdatdatos-basicos.models';

export function descargar(blob: Blob, nombre: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = nombre;
  a.click();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
export async function exportar(r: Resultado, agencias: Agencia[]) {
  const libro = new Workbook();
  const agencia = r.solicitud.idAgencia === null ? 'TODAS AUTORIZADAS' : agencias.find(a => a.id_agencia === r.solicitud.idAgencia)?.codigo_agencia ?? 'SELECCIONADA';
  const estado = r.solicitud.estado === 'A' ? 'ACTIVOS' : r.solicitud.estado === 'C' ? 'CANCELADOS' : 'TODOS';
  function hoja(nombre: string, headers: string[], filas: (string | number)[][], dinero: number[], tasa: number[] = []) {
    const h = libro.addWorksheet(nombre, { views: [{ state: 'frozen', ySplit: 3 }] });
    h.addRow(['COOPVALLE - DATOS BÁSICOS CDAT']);
    h.addRow([`Agencia: ${agencia} | Estado: ${estado} | Fuente: ${r.solicitud.fuente} ${r.solicitud.anio ?? ""}-${r.solicitud.mes ?? ""}`]);
    h.addRow(headers);
    filas.forEach(f => h.addRow(f));
    h.getRow(3).eachCell(c => {
      c.font = { bold: true, color: { argb: 'FFFFFFFF' } };
      c.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF17643C' } };
    });
    headers.forEach((k, i) => {
      const c = h.getColumn(i + 1);
      c.width = k === 'Titular' ? 45 : Math.max(16, k.length + 3);
      if (dinero.includes(i)) c.numFmt = '#,##0.00';
      if (tasa.includes(i)) c.numFmt = '0.000000';
    });
    h.autoFilter = { from: { row: 3, column: 1 }, to: { row: 3, column: headers.length } };
  }
  const headers = ['CDAT', 'Activos', 'Cancelados', 'Valor apertura', 'Saldo registrado'];
  function valores(f: Fila[]) {
    const s = resumen(f);
    return [s.cantidad, s.activos, s.cancelados, s.apertura, s.saldo];
  }
  hoja('RESUMEN GENERAL', headers, [valores(r.detalle)], [3, 4]);
  hoja('DETALLADO', ['Agencia', 'CDAT', 'Documento', 'Titular', 'Estado', 'Fecha apertura', 'Fecha vencimiento', 'Plazo meses', 'Plazo días', 'Amortización', 'TNA %', 'Forma ahorro', 'Cuenta ahorro', 'Valor apertura', 'Saldo registrado'], r.detalle.map(f => [
    String(f.codigo_agencia ?? "").trim(),
    String(f.codigo_cdat ?? "").trim(),
    String(f.documento ?? "").trim(),
    String(f.titular ?? "").trim(),
    String(f.descripcion_estado_cdat ?? "").trim(),
    String(f.fecha_apertura_cdat ?? "").trim(),
    String(f.fecha_vencimiento_cdat ?? "").trim(),
    Number(f.plazo_meses ?? 0),
    Number(f.plazo_dias ?? 0),
    String(f.nombre_amortizacion ?? "").trim(),
    Number(f.tasa_nominal_anual ?? 0),
    String(f.codigo_forma_ahorro ?? "").trim(),
    String(f.codigo_cuenta_ahorro ?? "").trim(),
    Number(f.valor_apertura_cdat ?? 0),
    Number(f.saldo_actual_cdat ?? 0),
  ]), [13, 14], [10]);
  // Consolidado por documento, incluyendo todas las agencias consultadas.
  const porCedula = new Map<string, Fila[]>();
  for (const [indice, fila] of r.detalle.entries()) {
    const documento = String(fila.documento ?? '').trim();
    // No agrupar titulares distintos cuando falta su documento.
    const clave = documento ? `DOC:${documento}` : `SIN_DOCUMENTO:${indice}`;
    const grupo = porCedula.get(clave) ?? [];
    grupo.push(fila);
    porCedula.set(clave, grupo);
  }
  const consolidadoCedula = [...porCedula.values()].map(filas => {
    const documento = String(filas[0].documento ?? '').trim();
    const titular = filas.map(f => String(f.titular ?? '').trim()).find(Boolean) ?? '';
    const saldoVigente = filas.filter(f => f.estado_cdat === 'A')
      .reduce((total, f) => total + Math.round(Number(f.saldo_actual_cdat ?? 0) * 100), 0) / 100;
    return [documento, titular, ...valores(filas), saldoVigente];
  }).sort((a, b) => String(a[0]).localeCompare(String(b[0]), 'es', { numeric: true }));
  hoja('CONSOLIDADO POR CEDULA', ['Documento', 'Titular', ...headers, 'Saldo vigente'],
    consolidadoCedula, [5, 6, 7]);
  hoja('POR AGENCIA', ['Agencia', ...headers], [...new Set(r.detalle.map(f => f.codigo_agencia))].map(a => [a ?? '', ...valores(r.detalle.filter(f => f.codigo_agencia === a))]), [4, 5]);
  hoja('POR ESTADO', ['Estado', ...headers], [...new Set(r.detalle.map(f => f.estado_cdat))].map(e => [e === 'A' ? 'ACTIVO' : e === 'C' ? 'CANCELADO' : e, ...valores(r.detalle.filter(f => f.estado_cdat === e))]), [4, 5]);
  hoja('EVOLUCION MENSUAL', ['Año','Mes','CDAT','Titulares','Saldo vigente','TNA ponderada'], r.historia.map(h=>[h.anio,h.mes,h.cantidad,h.titulares,h.saldo,h.tasa ?? '']),[4],[5]);
  for(const [nombre,campo] of [['POR AMORTIZACION','nombre_amortizacion'],['POR PLAZO','plazo_meses'],['POR TASA','tasa_nominal_anual']] as const) {
    hoja(nombre,['Concepto',...headers,'Saldo vigente'],[...new Set(r.detalle.map(f=>String(f[campo] ?? 'NO DISPONIBLE')))].map(k=>{const f=r.detalle.filter(x=>String(x[campo] ?? 'NO DISPONIBLE')===k);return [k,...valores(f),resumen(f).vigente];}),[4,5,6]);
  }
  if(r.solicitud.comparar) {
    const anio=r.solicitud.anio ?? r.historia[r.historia.length-1]?.anio;
    hoja('COMPARATIVO HISTORICO',['Mes','Saldo anterior','Saldo consultado','Variación'],r.historia.filter(h=>h.anio===anio).flatMap(h=>{const a=r.historia.find(x=>x.anio===h.anio-1 && x.mes===h.mes);return a?[[h.mes,a.saldo,h.saldo,h.saldo-a.saldo]]:[];}),[1,2,3]);
  }
  const bytes = new Uint8Array(await libro.xlsx.writeBuffer());
  descargar(new Blob([bytes], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }), 'DATOS_BASICOS_CDAT.xlsx');
}
