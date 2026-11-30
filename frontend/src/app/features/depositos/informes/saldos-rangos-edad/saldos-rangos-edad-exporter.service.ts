import { Injectable } from '@angular/core';
import {
  ExcelExportService,
  ExcelSheetOptions
} from '../../../../shared/services/excel-export.service';
import {
  SaldosRangosEdadItem,
  SaldosRangosEdadResumen
} from './saldos-rangos-edad.api';

@Injectable({ providedIn: 'root' })
export class SaldosRangosEdadExporterService {

  constructor(private readonly excelExport: ExcelExportService) {}

  async exportarExcel(
    resumen: SaldosRangosEdadResumen[],
    items: SaldosRangosEdadItem[],
    fechaCorte: string
  ): Promise<void> {
    if (!items?.length) {
      alert('No hay datos para exportar.');
      return;
    }

    const hojas: ExcelSheetOptions[] = [];
    const filtros: (string | number)[][] = [['Fecha de corte', fechaCorte]];
    const rangos = resumen || [];

    // Primera hoja: consolidado de todas las agencias consultadas.
    hojas.push({
      nombreHoja: 'RESUMEN GENERAL',
      titulo: 'SALDOS POR RANGOS DE EDAD - CONSOLIDADO',
      filtros,
      resumen: this.totales(items),
      columnas: this.columnasResumen(),
      filas: this.filasResumen(rangos),
      anchos: [23, 15, 15, 16, 23, 24, 21]
    });

    // Una hoja de resumen y otra de detalle por agencia institucional.
    const porAgencia = new Map<string, SaldosRangosEdadItem[]>();
    for (const item of items) {
      const codigo = String(item.codigoAgencia || '').trim();
      if (!codigo) {
        throw new Error('Una cuenta no tiene código institucional de agencia.');
      }
      if (!porAgencia.has(codigo)) {
        porAgencia.set(codigo, []);
      }
      porAgencia.get(codigo)!.push(item);
    }

    for (const codigo of Array.from(porAgencia.keys()).sort()) {
      const registros = porAgencia.get(codigo)!;
      const nombreAgencia = registros[0]?.nombreAgencia || '';
      const porRango = rangos.map(rango => {
        const grupo = registros.filter(item =>
          item.nombreRango === rango.nombreRango &&
          item.edad >= rango.edadInicial && item.edad <= rango.edadFinal
        );
        const saldo = grupo.reduce((suma, item) => suma + Number(item.saldoAportes || 0), 0);
        const salarios = grupo.reduce((suma, item) => suma + Number(item.salario || 0), 0);
        return {
          nombreRango: rango.nombreRango,
          edadInicial: rango.edadInicial,
          edadFinal: rango.edadFinal,
          cantidadAsociados: grupo.length,
          saldoTotalAportes: saldo,
          saldoPromedioAportes: grupo.length ? saldo / grupo.length : 0,
          salarioPromedio: grupo.length ? salarios / grupo.length : 0
        };
      });

      hojas.push({
        nombreHoja: `RESUMEN A${codigo}`,
        titulo: 'SALDOS POR RANGOS DE EDAD - RESUMEN POR AGENCIA',
        subtitulo: `${codigo} - ${nombreAgencia}`,
        filtros,
        resumen: this.totales(registros),
        columnas: this.columnasResumen(),
        filas: this.filasResumen(porRango),
        anchos: [23, 15, 15, 16, 23, 24, 21]
      });

      hojas.push({
        nombreHoja: `DETALLE A${codigo}`,
        titulo: 'SALDOS POR RANGOS DE EDAD - DETALLE POR AGENCIA',
        subtitulo: `${codigo} - ${nombreAgencia}`,
        filtros,
        resumen: this.totales(registros),
        columnas: [
          'Rango', 'Documento', 'Nombre', 'Edad', 'Ocupación',
          'Sector económico', 'Salario', 'Otros ingresos', 'Total ingresos',
          'Ciudad', 'Celular', 'Correo', 'Saldo aportes', 'Agencia'
        ],
        filas: [...registros].sort((a, b) =>
          a.edad - b.edad || a.nombreCompleto.localeCompare(b.nombreCompleto)
        ).map(item => [
          item.nombreRango || '',
          item.documento || '',
          item.nombreCompleto || '',
          Number(item.edad || 0),
          item.ocupacion || '',
          item.sectorEconomico || '',
          Number(item.salario || 0),
          Number(item.otrosIngresos || 0),
          Number(item.totalIngresos || 0),
          item.ciudad || '',
          item.celular || '',
          item.correo || '',
          Number(item.saldoAportes || 0),
          `${codigo} - ${item.nombreAgencia || ''}`
        ]),
        anchos: [23, 18, 42, 10, 28, 28, 19, 19, 19, 26, 18, 35, 21, 32]
      });
    }

    await this.excelExport.exportar({
      nombreArchivo: `saldos-rangos-edad-${fechaCorte}.xlsx`,
      hojas
    });
  }

  private columnasResumen(): string[] {
    return [
      'Rango', 'Edad inicial', 'Edad final', 'Asociados',
      'Saldo total aportes', 'Saldo promedio aportes', 'Salario promedio'
    ];
  }

  private filasResumen(resumen: SaldosRangosEdadResumen[]): (string | number)[][] {
    return resumen.map(r => [
      r.nombreRango || '',
      Number(r.edadInicial || 0),
      Number(r.edadFinal || 0),
      Number(r.cantidadAsociados || 0),
      Number(r.saldoTotalAportes || 0),
      Number(r.saldoPromedioAportes || 0),
      Number(r.salarioPromedio || 0)
    ]);
  }

  private totales(items: SaldosRangosEdadItem[]): (string | number)[][] {
    return [
      ['Total cuentas', items.length],
      ['Total saldo aportes', items.reduce((s, i) => s + Number(i.saldoAportes || 0), 0)]
    ];
  }
}
