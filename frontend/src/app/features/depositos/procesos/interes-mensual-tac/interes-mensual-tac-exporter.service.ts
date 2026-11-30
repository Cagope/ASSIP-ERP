import { Injectable } from '@angular/core';
import { ExcelExportService } from '../../../../shared/services/excel-export.service';

@Injectable({
  providedIn: 'root'
})
export class InteresMensualTacExporterService {

  constructor(private readonly excelExport: ExcelExportService) {}

  exportarExcel(items: any[], filtros: any): void {
    if (!items?.length) {
      alert('No hay datos para exportar.');
      return;
    }

    const agencia = String(filtros.codigoAgencia ?? '00').padStart(2, '0');
    const fecha = String(filtros.fechaLiquidacion ?? '').replace(/[^0-9]/g, '');
    const forma = String(filtros.nombreForma ?? 'FORMA')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[^a-zA-Z0-9]+/g, '_')
      .replace(/^_+|_+$/g, '')
      .toUpperCase();

    const total = (campo: string): number => items.reduce(
      (suma, item) => suma + Number(item[campo] ?? 0), 0
    );

    const cuentas = filtros.cuentasContables ?? {};
    const movimientos: (string | number)[][] = [];

    for (const item of items) {
      const documento = String(item.documento ?? '');
      const asociado = String(item.nombreCompleto ?? '');
      const cuentaAhorro = String(item.codigoCuenta ?? '');
      const bruto = Number(item.interesBruto ?? 0);
      const neto = Number(item.interesNeto ?? 0);
      const retencion = Number(item.retencion ?? 0);
      const detalle = `LIQ INT MENSUAL TAC CTA ${cuentaAhorro}`;

      if (bruto > 0) {
        movimientos.push([
          cuentas.gasto?.codigo ?? '', cuentas.gasto?.nombre ?? '',
          documento, asociado, detalle, bruto, 0
        ]);
      }
      if (neto > 0) {
        movimientos.push([
          cuentas.ahorro?.codigo ?? '', cuentas.ahorro?.nombre ?? '',
          documento, asociado, detalle, 0, neto
        ]);
      }
      if (retencion > 0) {
        movimientos.push([
          cuentas.retencion?.codigo ?? '', cuentas.retencion?.nombre ?? '',
          documento, asociado, `RET INT MENSUAL TAC CTA ${cuentaAhorro}`,
          0, retencion
        ]);
      }
    }

    const debitos = movimientos.reduce((suma, fila) => suma + Number(fila[5]), 0);
    const creditos = movimientos.reduce((suma, fila) => suma + Number(fila[6]), 0);

    this.excelExport.exportar({
      nombreArchivo: `INT_MENSUAL_TAC_${fecha}_AG${agencia}_${forma}.xlsx`,
      hojas: [
        {
          nombreHoja: 'Detalle Intereses',
          titulo: 'INTERÉS MENSUAL TAC',
          filtros: [
            ['Fecha proceso', filtros.fechaProceso ?? ''],
            ['Fecha liquidación', filtros.fechaLiquidacion ?? ''],
            ['Agencia', agencia, filtros.nombreAgencia ?? ''],
            ['Forma', filtros.codigoForma ?? '', filtros.nombreForma ?? '']
          ],
          resumen: [
            ['Cuentas procesadas', items.length],
            ['Interés bruto', total('interesBruto')],
            ['Retención', total('retencion')],
            ['Interés neto', total('interesNeto')]
          ],
          columnas: [
            'Documento', 'Nombre Completo', 'Código Cuenta',
            'Promedio Mensual', 'Interés Bruto', 'Retención',
            'Interés Neto', 'Tasa (%)', 'Saldo Actual', 'Retención Aplicada'
          ],
          filas: items.map((item: any) => [
            item.documento ?? '',
            item.nombreCompleto ?? '',
            String(item.codigoCuenta ?? ''),
            Number(item.promedioMensual ?? 0),
            Number(item.interesBruto ?? 0),
            Number(item.retencion ?? 0),
            Number(item.interesNeto ?? 0),
            Number(item.tasa ?? 0),
            Number(item.saldoActual ?? 0),
            item.aplicaRetencion ? 'Sí' : 'No'
          ]),
          anchos: [18, 42, 20, 20, 18, 18, 18, 12, 18, 20]
        },
        {
          nombreHoja: 'Comprobante Contable',
          titulo: 'COMPROBANTE CONTABLE PROYECTADO - INTERÉS MENSUAL TAC',
          subtitulo: 'Previsualización. No constituye comprobante registrado.',
          filtros: [
            ['Fecha contable', filtros.fechaProceso ?? ''],
            ['Fecha liquidación', filtros.fechaLiquidacion ?? ''],
            ['Agencia', agencia, filtros.nombreAgencia ?? ''],
            ['Forma', filtros.codigoForma ?? '', filtros.nombreForma ?? ''],
            ['Tipo comprobante', filtros.tipoComprobante ?? ''],
            ['Número sugerido', filtros.numeroComprobante ?? '']
          ],
          resumen: [
            ['Total débitos', debitos],
            ['Total créditos', creditos],
            ['Diferencia', debitos - creditos]
          ],
          columnas: [
            'Código Cuenta', 'Nombre Cuenta', 'Documento',
            'Asociado', 'Detalle Movimiento', 'Débito', 'Crédito'
          ],
          filas: [
            ...movimientos,
            ['', '', '', '', 'TOTALES', debitos, creditos]
          ],
          anchos: [18, 38, 18, 42, 40, 18, 18]
        }
      ]
    });
  }
}
