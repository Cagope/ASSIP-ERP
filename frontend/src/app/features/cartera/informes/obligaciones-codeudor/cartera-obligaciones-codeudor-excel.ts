import ExcelJS from 'exceljs';
import { Agencia, Resultado } from './cartera-obligaciones-codeudor.models';
import { total, columnas, resumenes, personas, recurrencia, concentracion } from './cartera-obligaciones-codeudor-resumen';

export async function exportar(r: Resultado, agencia: Agencia) {
  const libro = new ExcelJS.Workbook();
  function hoja(nombre: string, cab: string[], filas: (string | number | null)[][]) {
    const s = libro.addWorksheet(nombre);
    s.addRow(cab);
    for (const f of filas) s.addRow(f);
    s.views = [{ state: 'frozen', ySplit: 1 }];
    s.autoFilter = { from: { row: 1, column: 1 }, to: { row: 1, column: cab.length } };
    s.getRow(1).font = { bold: true, color: { argb: 'FFFFFFFF' } };
    s.getRow(1).fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF1D4ED8' } };
    s.columns.forEach((c, i) => {
      c.width = Math.min(55, Math.max(18, cab[i].length + 4));
      if (/SALDO|VALOR|EXPOSICIÓN/.test(cab[i])) c.numFmt = '#,##0.00';
    });
  }
  const fs = r.detalle;
  const g = total(fs);
  const cab = ['GRUPO', 'CODEUDORES', 'CRÉDITOS', 'RELACIONES', 'SALDO REAL', 'SALDO RESPALDADO'];
  hoja('RESUMEN GENERAL', ['CONCEPTO', 'VALOR'], [
    ['Agencia', agencia.nombre_agencia], ['Codeudores', g.codeudores], ['Créditos', g.creditos],
    ['Relaciones', g.relaciones], ['Saldo real', g.real], ['Saldo acumulado', g.respaldado],
    ['Saldo propio', g.propio], ['Exposición nominal', g.exposicion],
    ['Nota', 'Saldo respaldado repetido por codeudor; no determina responsabilidad jurídica.']
  ]);
  hoja('DETALLE GENERAL', columnas.map(c => c[1].toUpperCase()), fs.map(f => columnas.map(c => f[c[0]] ?? null)));
  hoja('CONSOLIDADO POR CÉDULA', ['DOCUMENTO', 'CODEUDOR', 'CRÉDITOS PROPIOS', 'SALDO PROPIO', 'CRÉDITOS RESPALDADOS', 'SALDO RESPALDADO', 'EXPOSICIÓN NOMINAL', 'ZONA', 'SUBZONA', 'MUNICIPIO', 'DIRECCIÓN', 'TELÉFONO', 'CELULAR 1', 'CELULAR 2', 'CORREO'],
    personas(fs).map(p => [p.persona['documento'], p.persona['codeudor'], p.propios, p.propio, p.creditos, p.respaldado, p.exposicion, p.persona['zona'], p.persona['subzona'], p.persona['municipio'], p.persona['direccion'], p.persona['telefono'], p.persona['celular_uno'], p.persona['celular_dos'], p.persona['correo']]));
  for (const b of resumenes(fs)) {
    hoja('POR ' + b.titulo, cab, b.filas.map(f => [f.nombre, f.codeudores, f.creditos, f.relaciones, f.real, f.respaldado]));
  }
  hoja('RECURRENCIA', ['CRÉDITOS RESPALDADOS', 'CODEUDORES'], recurrencia(fs));
  hoja('CONCENTRACIÓN', ['GRUPO', 'SALDO RESPALDADO', 'PARTICIPACIÓN %'], concentracion(fs).map(f => [f.nombre, f.valor, f.porcentaje]));
  const buffer = await libro.xlsx.writeBuffer();
  const url = URL.createObjectURL(new Blob([new Uint8Array(buffer)], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }));
  const link = document.createElement('a');
  link.href = url;
  link.download = `OBLIGACIONES_CODEUDOR_${agencia.codigo_agencia}.xlsx`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}
