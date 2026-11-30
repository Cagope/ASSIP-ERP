import { Injectable, inject } from '@angular/core';
import { ExcelExportService, ExcelSheetOptions } from '../../../../shared/services/excel-export.service';
@Injectable({ providedIn: 'root' })
export class AsociadosZonaEstadoExcelService {
  private excel = inject(ExcelExportService);
  exportar(r: any) {
    const hoja = (nombre: string, columnas: string[], filas: any[][]): ExcelSheetOptions => ({
      nombreHoja: nombre, titulo: nombre, filtros: [['FECHA', r.fecha], ['ESTADO', r.estado]], columnas, filas
    });
    const agrupar = (zona: boolean) => {
      const grupos = new Map<string, { campos: string[]; docs: Set<string>; cuentas: number; saldo: number }>();
      for (const d of r.detalle) {
        const campos = zona ? [d.codigoAgencia, d.zona, d.subzona] : [d.codigoAgencia, d.agencia];
        const k = JSON.stringify(campos);
        const g = grupos.get(k) ?? { campos, docs: new Set<string>(), cuentas: 0, saldo: 0 };
        g.docs.add(d.documento); g.cuentas++; g.saldo += Number(d.saldo); grupos.set(k, g);
      }
      return Array.from(grupos.values(), g => [...g.campos, g.docs.size, g.cuentas, Math.round(g.saldo * 100) / 100]);
    };
    return this.excel.exportar({ nombreArchivo: `asociados-zona-estado-${r.fecha}.xlsx`, hojas: [
      hoja('RESUMEN GENERAL', ['AGENCIA','NOMBRE','ASOCIADOS','CUENTAS','APORTES'], agrupar(false)),
      hoja('RESUMEN POR ZONA', ['AGENCIA','ZONA','SUBZONA','ASOCIADOS','CUENTAS','APORTES'], agrupar(true)),
      hoja('DETALLE ASOCIADOS', ['AGENCIA','CUENTA','DOCUMENTO','NOMBRE','APERTURA','ESTADO','ZONA','SUBZONA','DIRECCION','CELULAR','TELEFONO','CORREO','SALDO'], r.detalle.map((d: any) => [d.codigoAgencia,d.cuenta,d.documento,d.nombre,d.fechaApertura,d.estado,d.zona,d.subzona,d.direccion,d.celular,d.telefono,d.correo,Number(d.saldo)])),
      hoja('CONTACTOS', ['DOCUMENTO','NOMBRE','CELULAR','TELEFONO','CORREO'], Array.from(new Map<string, any>(r.detalle.map((d: any) => [d.documento,d])).values(), d => [d.documento,d.nombre,d.celular,d.telefono,d.correo]))
    ] });
  }
}
