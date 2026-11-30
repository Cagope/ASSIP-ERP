import { Workbook } from 'exceljs';
import { Resultado, Agencia } from './cartera-cobro-juridico.models';
import { total, resumenes, asociados, concentracion } from './cartera-cobro-juridico-resumen';

export async function exportar(r: Resultado, a: Agencia) {
  const libro = new Workbook();
  function hoja(nombre: string, headers: string[], datos: (string | number | null)[][]) {
    const h = libro.addWorksheet(nombre.slice(0, 31), { views: [{ state: 'frozen', ySplit: 3 }] });
    h.addRow(['COOPVALLE - CRÉDITOS EN COBRO JURÍDICO']);
    h.addRow([`${a.codigo_agencia} - ${a.nombre_agencia} | ${r.modalidad} | ${r.fecha}`]);
    h.addRow(headers);
    datos.forEach(d => h.addRow(d));
    h.getRow(3).eachCell(c => {
      c.font = { bold: true, color: { argb: 'FFFFFFFF' } };
      c.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF14532D' } };
    });
    headers.forEach((k, i) => h.getColumn(i + 1).width = Math.min(45, Math.max(16, k.length + 3)));
    h.autoFilter = { from: { row: 3, column: 1 }, to: { row: 3, column: headers.length } };
    return h;
  }
  const g = total(r.detalle);
  hoja('RESUMEN GENERAL', ['INDICADOR', 'VALOR'], [['Créditos', g.creditos], ['Asociados', g.asociados], ['Capital', g.saldo], ['Costas', g.costas], ['Desembolsado', g.desembolsado]]);
  const campos = ['codigo_agencia', 'agencia', 'pagare', 'documento', 'asociado', 'estado', 'estado_juridico', 'fecha_estado_juridico', 'clasificacion', 'descripcion_linea_credito', 'tipo_garantia', 'edad_de_mora', 'edad_de_riesgo', 'valor_desembolsado', 'saldo_actual', 'saldo_costas', 'municipio', 'zona', 'subzona', 'direccion', 'barrio', 'telefono', 'celular_uno', 'celular_dos', 'correo', ...(r.modalidad === 'ACTUAL' ? ['codeudores', 'bienes_codeudores'] : ['deterioro_capital', 'deterioro_intereses', 'deterioro_otros'])];
  hoja('DETALLE GENERAL', campos.map(c => c.toUpperCase().replace(/_/g, ' ')), r.detalle.map(f => campos.map(c => f[c] ?? null)));
  hoja('CONSOLIDADO POR ASOCIADO', ['DOCUMENTO', 'ASOCIADO', 'CRÉDITOS', 'CAPITAL', 'COSTAS'], asociados(r.detalle).map(p => [p.fila['documento'], p.fila['asociado'], p.creditos, p.saldo, p.costas]));
  for (const b of resumenes(r.detalle)) {
    hoja(b.titulo.toUpperCase(), ['GRUPO', 'CRÉDITOS', 'ASOCIADOS', 'CAPITAL', 'COSTAS'], b.filas.map(f => [f.nombre, f.creditos, f.asociados, f.saldo, f.costas]));
  }
  const hc = hoja('CONCENTRACIÓN', ['TOP', 'CAPITAL', 'PARTICIPACIÓN'], concentracion(r.detalle).map(c => [c.n, c.capital, c.porcentaje]));
  hc.getColumn(3).numFmt = '0.00%';
  if (r.modalidad === 'CORTE') {
    hoja('EVOLUCIÓN MENSUAL', ['CORTE', 'CRÉDITOS', 'ASOCIADOS', 'CAPITAL', 'COSTAS'], r.evolucion.map(f => [f['fecha_corte'], f['creditos'], f['asociados'], f['saldo_actual'], f['saldo_costas']]));
  }
  const buffer = await libro.xlsx.writeBuffer();
  const url = URL.createObjectURL(new Blob([new Uint8Array(buffer)], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }));
  const link = document.createElement('a');
  link.href = url;
  link.download = `CARTERA_COBRO_JURIDICO_${a.codigo_agencia}_${r.fecha}.xlsx`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
