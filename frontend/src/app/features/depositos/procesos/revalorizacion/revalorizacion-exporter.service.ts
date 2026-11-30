import { Injectable } from '@angular/core';

import {
  ExcelExportService
} from '../../../../shared/services/excel-export.service';

@Injectable({
  providedIn: 'root'
})
export class RevalorizacionExporterService {

  constructor(
    private excelExport: ExcelExportService
  ) {
  }

  exportarExcel(
    items: any[],
    filtros: any
  ): void {

    if (!items || items.length === 0) {
      alert('No hay datos para exportar.');
      return;
    }

    const fecha = String(filtros.fechaLiquidacion || '').replace(/-/g, '');

    const codigoAgencia =
      filtros.codigoAgencia ?? '00';

    const codigoForma =
      filtros.codigoForma ?? 'XX';

    const nombreForma = String(filtros.nombreForma || codigoForma)
      .normalize('NFD').replace(/[\u0300-\u036f]/g, '')
      .replace(/[^a-zA-Z0-9]+/g, '_').replace(/^_+|_+$/g, '').toUpperCase();

    const total = items.reduce(
      (acumulado: number, x: any) => acumulado + Number(x.valorRevalorizacion || 0), 0
    );

    const resumenContable = Array.isArray(filtros.resumenContable)
      ? filtros.resumenContable : [];

    this.excelExport.exportar({

      nombreArchivo:
        `REVALORIZACION_APORTES_${fecha}_AG${codigoAgencia}_${nombreForma}.xlsx`,

      hojas: [

        {
          nombreHoja:
            'Revalorizacion',

          titulo:
            'REVALORIZACIÓN DE APORTES',

          filtros: [
            ['Fecha inicio', filtros.fechaInicio || ''],
            ['Fecha fin', filtros.fechaFin || ''],
            ['Agencia', codigoAgencia],
            ['Forma', `${codigoForma} - ${filtros.nombreForma || ''}`],
            ['Fecha contable', filtros.fechaProceso || ''],
            ['Fecha liquidación', filtros.fechaLiquidacion || ''],
            ['Tasa revalorización (%)', filtros.tasa || ''],
            ['Cuentas procesadas', items.length],
            ['Total revalorización', total]
          ],

          columnas: [
            'Documento',
            'Nombre Completo',
            'Saldo Actual',
            'Valor Promedio',
            'Valor Revalorización',
            'Nuevo Saldo',
            'Tasa (%)',
            'Tiempo Liquidación',
            'Mínimo Forma',
            'Estado Cuenta'
          ],

          filas: items.map((x: any) => [
            x.documento || '',
            x.nombreCompleto || '',
            Number(x.saldoActual || 0),
            Number(x.valorPromedio || 0),
            Number(x.valorRevalorizacion || 0),
            Number(x.nuevoSaldo || 0),
            Number(x.tasaRevalorizacion || 0),
            x.tiempoLiquidacion || '',
            Number(x.minimoForma || 0),
            x.estadoCuenta || ''
          ]),

          anchos: [
            18,
            42,
            18,
            18,
            20,
            18,
            12,
            18,
            18,
            18
          ]
        },
        {
          nombreHoja: 'Comprobante Contable',
          titulo: 'REVALORIZACIÓN DE APORTES - CONTABILIZACIÓN PROYECTADA',
          filtros: [
            ['Agencia', `${codigoAgencia} - ${filtros.nombreAgencia || ''}`],
            ['Forma', `${codigoForma} - ${filtros.nombreForma || ''}`],
            ['Fecha contable', filtros.fechaProceso || ''],
            ['Fecha liquidación', filtros.fechaLiquidacion || ''],
            ['Comprobante proyectado', `${filtros.tipoComprobante || ''} ${filtros.numeroComprobante || ''}`],
            ['Cuentas procesadas', items.length],
            ['Valor revalorización', total]
          ],
          columnas: ['Código cuenta', 'Nombre cuenta', 'Débito', 'Crédito'],
          filas: [
            ...resumenContable.map((r: any) => [
              String(r.cuenta || ''),
              String(r.nombre || ''),
              Number(r.debito || 0),
              Number(r.credito || 0)
            ]),
            [
              'TOTALES', '',
              resumenContable.reduce((sum: number, r: any) => sum + Number(r.debito || 0), 0),
              resumenContable.reduce((sum: number, r: any) => sum + Number(r.credito || 0), 0)
            ]
          ],
          anchos: [20, 52, 22, 22]
        }

      ]

    });
  }
}
