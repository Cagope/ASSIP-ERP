import { Injectable } from '@angular/core';

import {
  ExcelExportService,
  ExcelSheetOptions
} from '../../../../shared/services/excel-export.service';

import {
  ResumenTipoMovimientoItem,
  ResumenTipoMovimientoResumen
} from './resumen-tipo-movimiento.api';

@Injectable({
  providedIn: 'root'
})
export class ResumenTipoMovimientoExporterService {

  constructor(
    private readonly excelExport: ExcelExportService
  ) {
  }

  async exportarExcel(
    items: ResumenTipoMovimientoItem[],
    resumen: ResumenTipoMovimientoResumen | null,
    detalles: ResumenTipoMovimientoItem[],
    fechaInicial: string,
    fechaFinal: string,
    agenciaFiltro: string,
    formaFiltro: string
  ): Promise<void> {

    if (!items.length) {
      alert('No hay datos para exportar.');
      return;
    }

    const filtros: (string | number)[][] = [
      ['Fecha inicial', fechaInicial],
      ['Fecha final', fechaFinal],
      ['Agencia consultada', agenciaFiltro],
      ['Forma de ahorro consultada', formaFiltro]
    ];

    const hojas: ExcelSheetOptions[] = [
      {
        nombreHoja: 'RESUMEN GENERAL',
        titulo: 'RESUMEN GENERAL POR TIPO DE MOVIMIENTO',
        filtros,
        resumen: this.filasResumen(resumen),
        columnas: this.columnasResumen(),
        filas: this.filasTipos(items),
        anchos: [16, 43, 18, 21, 21, 21]
      }
    ];

    // El endpoint de detalle devuelve la agencia institucional de cada movimiento.
    // La consulta de resumen original agrupa todas las agencias y no sirve
    // para calcular por sí sola los cortes institucionales.
    const porAgencia = new Map<string, ResumenTipoMovimientoItem[]>();

    for (const movimiento of detalles) {
      const codigo = String(movimiento.codigoAgencia || '').trim();

      if (!codigo) {
        throw new Error('Existen movimientos sin código institucional de agencia.');
      }

      if (!porAgencia.has(codigo)) {
        porAgencia.set(codigo, []);
      }

      porAgencia.get(codigo)!.push(movimiento);
    }

    const agencias = Array.from(porAgencia.keys()).sort((a, b) =>
      a.localeCompare(b, 'es', { numeric: true })
    );

    for (const codigo of agencias) {
      const movimientos = porAgencia.get(codigo)!;
      const nombre = movimientos[0].nombreAgencia || '';
      const tipos = this.agruparPorTipo(movimientos);
      const resumenAgencia = this.calcularTotales(movimientos, tipos.length);

      hojas.push({
        nombreHoja: `RESUMEN A${codigo}`,
        titulo: 'RESUMEN POR TIPO DE MOVIMIENTO - AGENCIA',
        subtitulo: `${codigo} - ${nombre}`,
        filtros,
        resumen: this.filasResumen(resumenAgencia),
        columnas: this.columnasResumen(),
        filas: this.filasTipos(tipos),
        anchos: [16, 43, 18, 21, 21, 21]
      });

      const ordenados = [...movimientos].sort((a, b) =>
        String(a.codigoMovimiento || '').localeCompare(String(b.codigoMovimiento || '')) ||
        String(a.fechaMovimiento || '').localeCompare(String(b.fechaMovimiento || '')) ||
        String(a.horaMovimiento || '').localeCompare(String(b.horaMovimiento || ''))
      );

      hojas.push({
        nombreHoja: `DETALLE A${codigo}`,
        titulo: 'DETALLE POR TIPO DE MOVIMIENTO - AGENCIA',
        subtitulo: `${codigo} - ${nombre}`,
        filtros,
        resumen: this.filasResumen(resumenAgencia),
        columnas: [
          'Tipo', 'Descripción movimiento', 'Fecha', 'Hora',
          'Cuenta', 'Documento', 'Nombre', 'Forma',
          'Nombre forma de ahorro', 'Débito', 'Crédito'
        ],
        filas: ordenados.map(item => [
          item.codigoMovimiento || '',
          item.nombreMovimiento || '',
          String(item.fechaMovimiento || '').substring(0, 10),
          item.horaMovimiento || '',
          item.codigoCuenta || '',
          item.documento || '',
          item.nombreCompleto || '',
          item.codigoForma || '',
          item.nombreForma || '',
          Number(item.debito || 0),
          Number(item.credito || 0)
        ]),
        anchos: [12, 38, 16, 15, 19, 19, 42, 12, 32, 20, 20]
      });
    }

    await this.excelExport.exportar({
      nombreArchivo: `resumen-tipo-movimiento-${fechaInicial}-${fechaFinal}.xlsx`,
      hojas
    });
  }

  private columnasResumen(): string[] {
    return ['Código', 'Tipo movimiento', 'Movimientos', 'Débitos', 'Créditos', 'Neto'];
  }

  private filasTipos(items: ResumenTipoMovimientoItem[]): (string | number)[][] {
    return items.map(item => [
      item.codigoMovimiento || '',
      item.nombreMovimiento || '',
      Number(item.cantidadMovimientos || 0),
      Number(item.totalDebitos || 0),
      Number(item.totalCreditos || 0),
      Number(item.neto || 0)
    ]);
  }

  private filasResumen(
    resumen: ResumenTipoMovimientoResumen | null
  ): (string | number)[][] {
    return [
      ['Total tipos', Number(resumen?.totalTipos || 0)],
      ['Total movimientos', Number(resumen?.totalMovimientos || 0)],
      ['Total débitos', Number(resumen?.totalDebitos || 0)],
      ['Total créditos', Number(resumen?.totalCreditos || 0)],
      ['Total neto', Number(resumen?.totalNeto || 0)]
    ];
  }

  private agruparPorTipo(
    movimientos: ResumenTipoMovimientoItem[]
  ): ResumenTipoMovimientoItem[] {
    const grupos = new Map<string, ResumenTipoMovimientoItem>();

    for (const movimiento of movimientos) {
      const codigo = movimiento.codigoMovimiento || '';
      let grupo = grupos.get(codigo);

      if (!grupo) {
        grupo = {
          codigoMovimiento: codigo,
          nombreMovimiento: movimiento.nombreMovimiento || '',
          cantidadMovimientos: 0,
          totalDebitos: 0,
          totalCreditos: 0,
          neto: 0
        };
        grupos.set(codigo, grupo);
      }

      grupo.cantidadMovimientos += 1;
      grupo.totalDebitos += Number(movimiento.debito || 0);
      grupo.totalCreditos += Number(movimiento.credito || 0);
      grupo.neto = grupo.totalCreditos - grupo.totalDebitos;
    }

    return Array.from(grupos.values()).sort((a, b) =>
      a.codigoMovimiento.localeCompare(b.codigoMovimiento)
    );
  }

  private calcularTotales(
    movimientos: ResumenTipoMovimientoItem[],
    totalTipos: number
  ): ResumenTipoMovimientoResumen {
    const totalDebitos = movimientos.reduce(
      (suma, item) => suma + Number(item.debito || 0), 0
    );
    const totalCreditos = movimientos.reduce(
      (suma, item) => suma + Number(item.credito || 0), 0
    );

    return {
      totalTipos,
      totalMovimientos: movimientos.length,
      totalDebitos,
      totalCreditos,
      totalNeto: totalCreditos - totalDebitos
    };
  }
}
