import { Injectable } from '@angular/core';

import {
  ExcelExportService
} from '../../../../shared/services/excel-export.service';

import {
  ExtractoPorValorItem,
  ExtractoPorValorResumen
} from './extracto-por-valor.api';

@Injectable({
  providedIn: 'root'
})
export class ExtractoPorValorExporterService {

  constructor(
    private excelExport: ExcelExportService
  ) {
  }

  exportarExcel(
    items: ExtractoPorValorItem[],
    resumen: ExtractoPorValorResumen | null,
    fechaInicial: string,
    fechaFinal: string,
    valor: number
  ): void {

    if (!items || items.length === 0) {
      alert('No hay datos para exportar.');
      return;
    }

    const ordenados = [...items].sort((a, b) =>
      (a.codigoAgencia || '').localeCompare(b.codigoAgencia || '') ||
      (a.fechaMovimiento || '').localeCompare(b.fechaMovimiento || '') ||
      (a.horaMovimiento || '').localeCompare(b.horaMovimiento || '')
    );

    const porAgencia = new Map<string, ExtractoPorValorItem[]>();

    for (const item of ordenados) {
      const codigo = item.codigoAgencia || 'SIN CODIGO';

      if (!porAgencia.has(codigo)) {
        porAgencia.set(codigo, []);
      }

      porAgencia.get(codigo)!.push(item);
    }

    const columnas = [
      'Fecha',
      'Hora',
      'Agencia',
      'Forma',
      'Cuenta',
      'Documento',
      'Nombre',
      'Movimiento',
      'Débito',
      'Crédito'
    ];

    const anchos = [14, 12, 24, 24, 14, 18, 40, 30, 18, 18];

    const filasDe = (datos: ExtractoPorValorItem[]) =>
      datos.map(item => [
        item.fechaMovimiento || '',
        item.horaMovimiento || '',
        `${item.codigoAgencia || ''} - ${item.nombreAgencia || ''}`,
        `${item.codigoForma || ''} - ${item.nombreForma || ''}`,
        item.codigoCuenta || '',
        item.documento || '',
        item.nombreCompleto || '',
        `${item.codigoMovimiento || ''} - ${item.nombreMovimiento || ''}`,
        Number(item.debito || 0),
        Number(item.credito || 0)
      ]);

    const totalizar = (datos: ExtractoPorValorItem[]) => {
      const debitos = datos.reduce(
        (total, item) => total + Number(item.debito || 0), 0
      );
      const creditos = datos.reduce(
        (total, item) => total + Number(item.credito || 0), 0
      );

      return [
        ['Total movimientos', datos.length],
        ['Total débitos', debitos],
        ['Total créditos', creditos],
        ['Total neto', creditos - debitos]
      ];
    };

    const filtros = [
      ['Fecha inicial', fechaInicial || ''],
      ['Fecha final', fechaFinal || ''],
      ['Valor buscado', Number(valor || 0)]
    ];

    const hojas = [
      {
        nombreHoja: 'RESUMEN GENERAL',
        titulo: 'EXTRACTO POR VALOR - CONSOLIDADO',
        filtros,
        resumen: [
          ['Total movimientos', Number(resumen?.totalMovimientos ?? items.length)],
          ['Total débitos', Number(resumen?.totalDebitos ?? 0)],
          ['Total créditos', Number(resumen?.totalCreditos ?? 0)],
          ['Total neto', Number(resumen?.totalNeto ?? 0)]
        ],
        columnas: ['Agencia', 'Movimientos', 'Débitos', 'Créditos', 'Neto'],
        filas: Array.from(porAgencia.entries()).map(([codigo, datos]) => {
          const debitos = datos.reduce(
            (total, item) => total + Number(item.debito || 0), 0
          );
          const creditos = datos.reduce(
            (total, item) => total + Number(item.credito || 0), 0
          );

          return [
            `${codigo} - ${datos[0].nombreAgencia || ''}`,
            datos.length,
            debitos,
            creditos,
            creditos - debitos
          ];
        }),
        anchos: [35, 18, 20, 20, 20]
      },
      ...Array.from(porAgencia.entries()).map(([codigo, datos]) => ({
        nombreHoja: `AGENCIA ${codigo}`.substring(0, 31),
        titulo: 'EXTRACTO POR VALOR - DETALLE POR AGENCIA',
        subtitulo: `${codigo} - ${datos[0].nombreAgencia || ''}`,
        filtros: [...filtros, ['Agencia', `${codigo} - ${datos[0].nombreAgencia || ''}`]],
        resumen: totalizar(datos),
        columnas,
        filas: filasDe(datos),
        anchos
      }))
    ];

    void this.excelExport.exportar({
      nombreArchivo: `extracto-por-valor-${fechaInicial}-${fechaFinal}.xlsx`,
      hojas
    });
  }
}
