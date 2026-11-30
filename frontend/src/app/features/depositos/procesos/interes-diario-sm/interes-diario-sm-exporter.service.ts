import { Injectable } from '@angular/core';

import {
  ExcelExportService
} from '../../../../shared/services/excel-export.service';

@Injectable({
  providedIn: 'root'
})
export class InteresDiarioSmExporterService {

  constructor(private excelExport: ExcelExportService) {
  }

  exportarExcel(items: any[], filtros: any): void {
    if (!items || items.length === 0) {
      alert('No hay datos para exportar.');
      return;
    }

    const codigoAgencia = filtros.codigoAgencia ?? '00';
    const codigoForma = filtros.codigoForma ?? 'XX';
    const fechaArchivo = String(filtros.fechaLiquidacion || '')
      .replace(/-/g, '')
      .replace(/[^0-9]/g, '');
    const nombreForma = String(filtros.nombreForma || 'FORMA')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .trim()
      .replace(/[^a-zA-Z0-9]+/g, '_')
      .replace(/^_+|_+$/g, '')
      .toUpperCase() || 'FORMA';

    const nombreArchivo =
      `INT_DIARIO_SM_${fechaArchivo}_AG${codigoAgencia}_${nombreForma}.xlsx`;

    const total = (campo: string) => items.reduce(
      (suma, item) => suma + Number(item[campo] || 0), 0
    );

    const filasComprobante: any[][] = [];
    items.forEach((item: any) => {
      const cuenta = item.codigoCuenta ?? '';
      const documento = item.documento ?? '';
      const asociado = item.nombreCompleto ?? '';
      const detalle = `LIQ INT DIARIO SM CTA ${cuenta}`;

      if (Number(item.interesBruto || 0) > 0) {
        filasComprobante.push([
          filtros.codigoCuentaGasto ?? '',
          filtros.nombreCuentaGasto ?? 'CUENTA GASTO',
          documento, asociado, detalle,
          Number(item.interesBruto || 0), 0
        ]);
      }
      if (Number(item.interesNeto || 0) > 0) {
        filasComprobante.push([
          filtros.codigoCuentaFormaCorto ?? '',
          filtros.nombreCuentaFormaCorto ?? 'CUENTA AHORRO',
          documento, asociado, detalle,
          0, Number(item.interesNeto || 0)
        ]);
      }
      if (Number(item.retencion || 0) > 0) {
        filasComprobante.push([
          filtros.codigoCuentaRetencionFuente ?? '',
          filtros.nombreCuentaRetencionFuente ?? 'RETENCION FUENTE',
          documento, asociado,
          `RET INT DIARIO SM CTA ${cuenta}`,
          0, Number(item.retencion || 0)
        ]);
      }
    });

    const debitos = filasComprobante.reduce(
      (suma, fila) => suma + Number(fila[5] || 0), 0
    );
    const creditos = filasComprobante.reduce(
      (suma, fila) => suma + Number(fila[6] || 0), 0
    );

    this.excelExport.exportar({
      nombreArchivo,
      hojas: [
        {
          nombreHoja: 'Detalle Intereses',
          titulo: 'INTERES DIARIO SALDO MINIMO',
          filtros: [
            ['Fecha proceso', filtros.fechaProceso || ''],
            ['Fecha liquidacion', filtros.fechaLiquidacion || ''],
            ['Agencia', codigoAgencia, filtros.nombreAgencia || ''],
            ['Forma', codigoForma, filtros.nombreForma || '']
          ],
          resumen: [
            ['Cuentas procesadas', items.length],
            ['Interes bruto', total('interesBruto')],
            ['Retencion', total('retencion')],
            ['Interes neto', total('interesNeto')]
          ],
          columnas: [
            'Documento', 'Nombre Completo', 'Saldo Minimo Dia',
            'Interes Bruto', 'Retencion', 'Interes Neto', 'Tasa (%)',
            'Tiempo Liquidacion', 'Minimo Forma', 'Retencion Aplicada'
          ],
          filas: items.map((item: any) => [
            item.documento || '',
            item.nombreCompleto || '',
            Number(item.saldoMinimoDia || 0),
            Number(item.interesBruto || 0),
            Number(item.retencion || 0),
            Number(item.interesNeto || 0),
            Number(item.tasaInteres || 0),
            item.tiempoLiquidacion || '',
            Number(item.minimoForma || 0),
            item.aplicaRetencion ? 'Si' : 'No'
          ]),
          anchos: [18, 42, 18, 18, 18, 18, 12, 18, 18, 18]
        },
        {
          nombreHoja: 'Comprobante Contable',
          titulo: 'COMPROBANTE CONTABLE - PREVISUALIZACION',
          subtitulo: 'Detalle contable calculado antes de aplicar la liquidacion',
          filtros: [
            ['Fecha contable', filtros.fechaProceso || ''],
            ['Fecha liquidacion', filtros.fechaLiquidacion || ''],
            ['Agencia', codigoAgencia, filtros.nombreAgencia || ''],
            ['Forma', codigoForma, filtros.nombreForma || ''],
            ['Tipo comprobante', filtros.tipoComprobante || ''],
            ['Numero sugerido', filtros.numeroComprobante || 'PENDIENTE DE ASIGNACION DEFINITIVA']
          ],
          resumen: [
            ['Cuentas de ahorro procesadas', items.length],
            ['Total debitos', debitos],
            ['Total creditos', creditos],
            ['Diferencia', debitos - creditos]
          ],
          columnas: [
            'Codigo Cuenta', 'Nombre Cuenta', 'Documento', 'Asociado',
            'Detalle Movimiento', 'Debito', 'Credito'
          ],
          filas: [
            ...filasComprobante,
            ['', '', '', '', 'TOTALES', debitos, creditos]
          ],
          anchos: [18, 38, 18, 42, 38, 18, 18]
        }
      ]
    });
  }
}
