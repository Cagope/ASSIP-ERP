import { Injectable, inject } from '@angular/core';
import { ExcelExportService, ExcelSheetOptions } from '../../../../shared/services/excel-export.service';

@Injectable({ providedIn: 'root' })
export class ChequesCajaExporterService {
  private readonly excel = inject(ExcelExportService);
  exportar(r: any, filtros: any) {
    const datos = r.items;
    const hoja = (nombre: string, campos: string[], columnas: string[], filas: any[]): ExcelSheetOptions => ({
      nombreHoja: nombre,
      titulo: nombre,
      filtros: [['Agencia', filtros.agencia === 0 ? 'TODAS' : String(datos[0]?.codigoAgencia ?? '')],
        ['Caja', filtros.caja === 0 ? 'TODAS' : String(datos[0]?.codigoCaja ?? '')],
        ['Banco', filtros.banco === 0 ? 'TODOS' : String(datos[0]?.banco ?? '')], ['Estado', filtros.estado]],
      columnas,
      filas: filas.map(d => campos.map(c => d[c] ?? '')),
      anchos: campos.map(c => ['titular', 'concepto', 'observacion', 'banco'].includes(c) ? 45 : 22)
    });
    const agrupar = (campos: string[]) => {
      const grupos = new Map<string, any>();
      for (const i of datos) {
        const clave = JSON.stringify(campos.map(c => i[c]));
        const g = grupos.get(clave) ?? { ...i, cantidad: 0, total: 0, recibidos: 0, consignados: 0, sinConfirmacion: 0 };
        g.cantidad++;
        const valor = Number(i.valor ?? 0);
        g.total = Math.round((g.total + valor) * 100) / 100;
        if (i.estado === 'RECIBIDO') g.recibidos = Math.round((g.recibidos + valor) * 100) / 100;
        if (i.estado === 'CONSIGNADO') {
          g.consignados = Math.round((g.consignados + valor) * 100) / 100;
          if (!i.fechaConfirmacion) g.sinConfirmacion = Math.round((g.sinConfirmacion + valor) * 100) / 100;
        }
        grupos.set(clave, g);
      }
      return Array.from(grupos.values());
    };
    const valores = ['cantidad', 'recibidos', 'consignados', 'sinConfirmacion', 'total'];
    const titulos = ['CHEQUES', 'VALOR RECIBIDO', 'VALOR CONSIGNADO', 'VALOR SIN CONFIRMACION', 'TOTAL'];
    const hojas = [
      hoja('DETALLE CHEQUES', ["codigoAgencia", "agencia", "codigoCaja", "caja", "tipoCaja", "codigoBanco", "banco", "cheque", "fechaRecibido", "dias", "valor", "estado", "fechaEstado", "modulo", "proceso", "referencia", "documento", "titular", "forma", "soporte", "tipoComprobante", "comprobante", "concepto", "fechaConsignacion", "numeroConsignacion", "fechaConfirmacion", "observacion"], ["AGENCIA", "NOMBRE AGENCIA", "CAJA", "NOMBRE CAJA", "TIPO CAJA", "CODIGO BANCO", "BANCO EMISOR", "CHEQUE", "FECHA RECIBIDO", "DIAS", "VALOR", "ESTADO", "FECHA ESTADO", "MODULO", "PROCESO", "REFERENCIA", "DOCUMENTO TITULAR", "TITULAR", "FORMA", "DOCUMENTO SOPORTE", "TIPO COMPROBANTE", "COMPROBANTE", "CONCEPTO", "FECHA CONSIGNACION", "NUMERO CONSIGNACION", "FECHA CONFIRMACION", "OBSERVACION"], datos),
      hoja('RESUMEN AGENCIA Y CAJA', ['codigoAgencia','agencia','codigoCaja','caja', ...valores], ['AGENCIA','NOMBRE AGENCIA','CAJA','NOMBRE CAJA', ...titulos], agrupar(['codigoAgencia','codigoCaja'])),
      hoja('RESUMEN POR BANCO', ['codigoBanco','banco', ...valores], ['CODIGO BANCO','BANCO', ...titulos], agrupar(['codigoBanco'])),
      hoja('RESUMEN POR ESTADO', ['estado', ...valores], ['ESTADO', ...titulos], agrupar(['estado']))
    ];
    this.excel.exportar({ nombreArchivo: 'cheques-en-caja.xlsx', hojas });
  }
}
