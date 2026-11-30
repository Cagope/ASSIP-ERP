import { Injectable } from '@angular/core';
import { Workbook } from 'exceljs';
import { Respuesta } from './saldos-consolidados-edad.api';

@Injectable({ providedIn: 'root' })
export class SaldosConsolidadosEdadExcelService {
  async exportar(r: Respuesta): Promise<void> {
    const libro = new Workbook();
    const resumen = libro.addWorksheet('RESUMEN GENERAL');
    resumen.addRows([['CORTE', r.fechaCorte], ['AGENCIAS', r.agencias], ['ASOCIADOS', r.resumen.asociados], ['APORTES', r.resumen.aportes], ...r.formas.map(f => [`${f.codigo} - ${f.nombre}`, r.resumen.saldosPorForma[f.codigo] ?? 0]), ['CDAT', r.resumen.cdats], ['CARTERA', r.resumen.cartera]]);
    resumen.getColumn(1).width = 24;
    resumen.getColumn(2).width = 28;
    for (let i = 4; i <= resumen.rowCount; i++) resumen.getCell(i, 2).numFmt = '#,##0.00';
    const porAgencia = libro.addWorksheet('RESUMEN POR AGENCIA');
    porAgencia.addRow(['CÓDIGO AGENCIA', 'AGENCIA', 'ASOCIADOS', 'APORTES', ...r.formas.map(f => `${f.codigo} - ${f.nombre}`), 'CDAT', 'CARTERA']);
    for (const id of new Set(r.detalle.map(d => d.idAgencia))) {
      const filas = r.detalle.filter(d => d.idAgencia === id);
      const suma = (campo: 'aportes' | 'demasAhorros' | 'cdats' | 'cartera') =>
        filas.reduce((total, d) => total + Number(d[campo]), 0);
      porAgencia.addRow([filas[0].codigoAgencia, filas[0].nombreAgencia,
        new Set(filas.map(d => d.documento)).size,
        suma('aportes'), ...r.formas.map(f => filas.reduce((total, d) => total + Number(d.saldosPorForma[f.codigo] ?? 0), 0)), suma('cdats'), suma('cartera')]);
    }
    porAgencia.columns.forEach((c, i) => {
      c.width = i === 1 ? 40 : 24;
      if (i >= 3) c.numFmt = '#,##0.00';
    });
    porAgencia.getRow(1).font = { bold: true, color: { argb: 'FFFFFFFF' } };
    porAgencia.getRow(1).fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF14532D' } };
    porAgencia.views = [{ state: 'frozen', ySplit: 1 }];
    const hoja = libro.addWorksheet('DETALLE');
    hoja.addRow(['CÓDIGO AGENCIA','AGENCIA','DOCUMENTO','ASOCIADO','TIPO PERSONA','GÉNERO','FECHA NACIMIENTO','EDAD','MUNICIPIO','DIRECCIÓN','TELÉFONO','CELULAR','CORREO PERSONAL','APORTES',...r.formas.map(f => `${f.codigo} - ${f.nombre}`),'CDAT','CARTERA']);
    for (const d of r.detalle) hoja.addRow([d.codigoAgencia,d.nombreAgencia,d.documento,d.nombreCompleto,d.tipoPersona,d.genero,d.fechaNacimiento,d.edad,d.municipio,d.direccion,d.telefono,d.celular,d.correo,d.aportes,...r.formas.map(f => d.saldosPorForma[f.codigo] ?? 0),d.cdats,d.cartera]);
    hoja.columns.forEach((c,i) => { c.width = [1, 3, 9, 12].includes(i) ? 48 : 22; if (i >= 13) c.numFmt = '#,##0.00'; });
    hoja.getRow(1).font = { bold: true, color: { argb: 'FFFFFFFF' } };
    hoja.getRow(1).fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF14532D' } };
    hoja.views = [{ state: 'frozen', ySplit: 1 }];
    hoja.autoFilter = { from: { row: 1, column: 1 }, to: { row: 1, column: hoja.columnCount } };
    const buffer = await libro.xlsx.writeBuffer();
    const url = URL.createObjectURL(new Blob([new Uint8Array(buffer)], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' }));
    const a = document.createElement('a');
    a.href = url; a.download = `SALDOS_CONSOLIDADOS_EDAD_${r.fechaCorte}.xlsx`; a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
}
