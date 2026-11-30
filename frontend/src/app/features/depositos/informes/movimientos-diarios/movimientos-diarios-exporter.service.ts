import { Injectable } from '@angular/core';

import {
  ExcelExportService,
  ExcelSheetOptions
} from '../../../../shared/services/excel-export.service';

import {
  MovimientosDiariosItem,
  MovimientosDiariosResumen
} from './movimientos-diarios.api';

@Injectable({ providedIn: 'root' })
export class MovimientosDiariosExporterService {

  constructor(private readonly excelExport: ExcelExportService) {}

  exportarExcel(
    items: MovimientosDiariosItem[],
    resumen: MovimientosDiariosResumen | null,
    fechaInicial: string,
    fechaFinal: string
  ): void {
    if (!items?.length) {
      alert('No hay datos para exportar.');
      return;
    }

    // Misma jerarquía de la pantalla: agencia -> fecha -> forma de ahorro.
    const ordenados = [...items].sort((a, b) =>
      String(a.codigoAgencia || '').localeCompare(String(b.codigoAgencia || '')) ||
      String(a.fechaMovimiento || '').localeCompare(String(b.fechaMovimiento || '')) ||
      String(a.codigoForma || '').localeCompare(String(b.codigoForma || '')) ||
      String(a.horaMovimiento || '').localeCompare(String(b.horaMovimiento || ''))
    );

    const grupos = new Map<string, MovimientosDiariosItem[]>();

    for (const item of ordenados) {
      const agencia = String(item.codigoAgencia || '').trim();
      const fecha = String(item.fechaMovimiento || '').substring(0, 10);
      const forma = String(item.codigoForma || '').trim();
      const grupo = `${agencia}|${fecha}|${forma}`;

      if (!grupos.has(grupo)) grupos.set(grupo, []);
      grupos.get(grupo)!.push(item);
    }

    const sumar = (datos: MovimientosDiariosItem[], campo: 'debito' | 'credito'): number =>
      datos.reduce((total, item) => total + Number(item[campo] || 0), 0);

    const hojas: ExcelSheetOptions[] = [
      {
        nombreHoja: 'RESUMEN GENERAL',
        titulo: 'MOVIMIENTOS DIARIOS - RESUMEN POR CORTES',
        filtros: [
          ['Fecha inicial', fechaInicial],
          ['Fecha final', fechaFinal]
        ],
        resumen: [
          ['Total movimientos', Number(resumen?.totalMovimientos || 0)],
          ['Total débitos', Number(resumen?.totalDebitos || 0)],
          ['Total créditos', Number(resumen?.totalCreditos || 0)]
        ],
        columnas: [
          'Agencia', 'Fecha', 'Forma de ahorro', 'Movimientos',
          'Total débitos', 'Total créditos'
        ],
        filas: Array.from(grupos.entries()).map(([clave, datos]) => {
          const [agencia, fecha] = clave.split('|');
          const primero = datos[0];
          return [
            `${agencia} - ${primero.nombreAgencia || ''}`,
            fecha,
            `${primero.codigoForma || ''} - ${primero.nombreForma || ''}`,
            datos.length,
            sumar(datos, 'debito'),
            sumar(datos, 'credito')
          ];
        }),
        anchos: [34, 16, 34, 17, 20, 20]
      }
    ];

    // Cada pestaña corresponde a un corte independiente:
    // agencia + fecha + forma de ahorro.
    for (const [clave, datos] of grupos) {
      const [agencia, fecha, forma] = clave.split('|');
      const primero = datos[0];
      const nombreHoja = `A${agencia}-${fecha}-F${forma}`
        .replace(/[\\/?*\[\]:]/g, '-')
        .substring(0, 31);

      hojas.push({
        nombreHoja,
        titulo: 'MOVIMIENTOS DIARIOS - DETALLE POR AGENCIA, FECHA Y FORMA',
        subtitulo: `Agencia ${agencia} - ${primero.nombreAgencia || ''} | Fecha ${fecha} | Forma ${forma} - ${primero.nombreForma || ''}`,
        filtros: [
          ['Agencia', `${agencia} - ${primero.nombreAgencia || ''}`],
          ['Fecha', fecha],
          ['Forma de ahorro', `${forma} - ${primero.nombreForma || ''}`],
          ['Período consultado', `${fechaInicial} a ${fechaFinal}`]
        ],
        resumen: [
          ['Total movimientos', datos.length],
          ['Total débitos', sumar(datos, 'debito')],
          ['Total créditos', sumar(datos, 'credito')]
        ],
        columnas: [
          'Hora', 'Cuenta', 'Documento', 'Nombre', 'Forma de ahorro',
          'Tipo movimiento', 'Número', 'Débito', 'Crédito'
        ],
        filas: datos.map(item => [
          item.horaMovimiento || '',
          String(item.codigoCuenta || '').trim(),
          item.documento || '',
          item.nombreCompleto || '',
          `${item.codigoForma || ''} - ${item.nombreForma || ''}`,
          `${item.codigoMovimiento || ''} - ${item.nombreMovimiento || ''}`,
          item.idExtractoCuentaAhorro || '',
          Number(item.debito || 0),
          Number(item.credito || 0)
        ]),
        anchos: [13, 16, 18, 38, 34, 36, 16, 20, 20]
      });
    }

    void this.excelExport.exportar({
      nombreArchivo: `movimientos-diarios-${fechaInicial}-${fechaFinal}.xlsx`,
      hojas
    });
  }
}
