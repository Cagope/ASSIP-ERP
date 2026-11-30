import { Injectable, inject } from '@angular/core';
import { ExcelExportService, ExcelSheetOptions } from '../../../../shared/services/excel-export.service';
import { AhorrosSinAportesResponse } from './ahorros-sin-aportes.api';
@Injectable({ providedIn: 'root' })
export class AhorrosSinAportesExcelService {
  private excel = inject(ExcelExportService);
  exportar(r: AhorrosSinAportesResponse) {
    const hoja = (nombre: string, columnas: string[], filas: any[][]): ExcelSheetOptions => ({
      nombreHoja: nombre, titulo: nombre, filtros: [['FECHA CORTE', r.fecha], ['AGENCIAS', r.agencias.join(', ')], ['FORMA', r.forma]], columnas, filas
    });
    const grupos = new Map<string, { forma: string; nombre: string; docs: Set<string>; cuentas: number; saldo: number }>();
    for (const d of r.detalle) {
      const g = grupos.get(d.forma) ?? { forma: d.forma, nombre: d.nombreForma, docs: new Set<string>(), cuentas: 0, saldo: 0 };
      g.docs.add(d.documento); g.cuentas++; g.saldo += Number(d.ahorros); grupos.set(d.forma,g);
    }
    return this.excel.exportar({ nombreArchivo: `ahorros-sin-aportes-${r.fecha}.xlsx`, hojas: [
      hoja('RESUMEN GENERAL', ['TITULARES','CUENTAS','FORMAS','AHORROS'], [[r.resumen.titulares,r.resumen.cuentas,r.resumen.formas,Number(r.resumen.ahorros)]]),
      hoja('RESUMEN POR FORMA', ['FORMA','NOMBRE','TITULARES','CUENTAS','AHORROS'], Array.from(grupos.values(),g => [g.forma,g.nombre,g.docs.size,g.cuentas,Math.round(g.saldo*100)/100])),
      hoja('DETALLE DE CUENTAS', ['AGENCIA','FORMA','NOMBRE FORMA','CUENTA','DOCUMENTO','TITULAR','ESTADO ACTUAL','AHORROS','APORTES','OBSERVACION'], r.detalle.map(d => [d.agencia,d.forma,d.nombreForma,d.cuenta,d.documento,d.nombre,d.estado,Number(d.ahorros),Number(d.aportes),d.observacion]))
    ] });
  }
}
