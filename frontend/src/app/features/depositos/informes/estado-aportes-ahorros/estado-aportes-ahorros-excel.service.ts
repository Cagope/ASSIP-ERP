import { Injectable, inject } from '@angular/core';
import { ExcelExportService, ExcelSheetOptions } from '../../../../shared/services/excel-export.service';
@Injectable({ providedIn: 'root' })
export class EstadoAportesAhorrosExcelService {
  private excel = inject(ExcelExportService);
  exportar(r: any) {
    const hoja = (nombre: string, columnas: string[], filas: any[][]): ExcelSheetOptions => ({
      nombreHoja: nombre, titulo: nombre, filtros: [['FECHA', r.fecha], ['ESTADO', r.estado]], columnas, filas
    });
    const agrupar = (zona: boolean) => {
      const grupos = new Map<string, { campos: string[]; docs: Set<string>; cuentas: number; saldo: number; ahorros: number }>();
      for (const d of r.detalle) {
        const campos = zona ? [d.codigoAgencia, d.zona, d.subzona] : [d.codigoAgencia, d.agencia];
        const k = JSON.stringify(campos);
        const g = grupos.get(k) ?? { campos, docs: new Set<string>(), cuentas: 0, saldo: 0, ahorros: 0 };
        g.docs.add(d.documento); g.cuentas++; g.saldo += Number(d.saldo); g.ahorros += Number(d.ahorros); grupos.set(k, g);
      }
      return Array.from(grupos.values(), g => [...g.campos, g.docs.size, g.cuentas, Math.round(g.saldo * 100) / 100, Math.round(g.ahorros * 100) / 100]);
    };
    return this.excel.exportar({ nombreArchivo: `estado-aportes-ahorros-${r.fecha}.xlsx`, hojas: [
      hoja('RESUMEN GENERAL', ['AGENCIA','NOMBRE','ASOCIADOS','CUENTAS','APORTES','AHORROS'], agrupar(false)),
      hoja('RESUMEN POR ZONA', ['AGENCIA','ZONA','SUBZONA','ASOCIADOS','CUENTAS','APORTES','AHORROS'], agrupar(true)),
      hoja('DETALLE ASOCIADOS', ['AGENCIA','CUENTA','DOCUMENTO','NOMBRE','APERTURA','ESTADO','ZONA','SUBZONA','DIRECCION','CELULAR','TELEFONO','CORREO','APORTES','AHORROS'], r.detalle.map((d: any) => [d.codigoAgencia,d.cuenta,d.documento,d.nombre,d.fechaApertura,d.estado,d.zona,d.subzona,d.direccion,d.celular,d.telefono,d.correo,Number(d.saldo),Number(d.ahorros)])),
      hoja('CONTACTOS', ['DOCUMENTO','NOMBRE','CELULAR','TELEFONO','CORREO'], Array.from(new Map<string, any>(r.detalle.map((d: any) => [d.documento,d])).values(), d => [d.documento,d.nombre,d.celular,d.telefono,d.correo]))
    ] });
  }
}
