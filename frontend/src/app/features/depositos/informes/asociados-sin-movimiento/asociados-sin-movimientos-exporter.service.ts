import { Injectable } from '@angular/core';

import {
  ExcelExportService,
  ExcelSheetOptions
} from '../../../../shared/services/excel-export.service';

import {
  AsociadosSinMovimientosItem,
  AsociadosSinMovimientosResumen
} from './asociados-sin-movimientos.api';

interface GrupoCuentas {
  codigoAgencia: string;
  nombreAgencia: string;
  codigoForma: string;
  nombreForma: string;
  items: AsociadosSinMovimientosItem[];
}

@Injectable({ providedIn: 'root' })
export class AsociadosSinMovimientosExporterService {

  constructor(private readonly excelExport: ExcelExportService) {
  }

  exportarExcel(
    items: AsociadosSinMovimientosItem[],
    resumen: AsociadosSinMovimientosResumen | null,
    fechaCorte: string
  ): void {
    if (!items?.length) {
      alert('No hay datos para exportar.');
      return;
    }

    const grupos = new Map<string, GrupoCuentas>();
    const agencias = new Map<string, GrupoCuentas[]>();

    for (const item of items) {
      const codigoAgencia = String(item.codigoAgencia || '').trim().padStart(2, '0');
      const codigoForma = String(item.codigoForma || '').trim().padStart(2, '0');
      const clave = `${codigoAgencia}|${codigoForma}`;

      if (!grupos.has(clave)) {
        grupos.set(clave, {
          codigoAgencia,
          nombreAgencia: item.nombreAgencia || '',
          codigoForma,
          nombreForma: item.nombreForma || '',
          items: []
        });
      }
      grupos.get(clave)!.items.push(item);
    }

    const ordenados = [...grupos.values()].sort((a, b) =>
      a.codigoAgencia.localeCompare(b.codigoAgencia, 'es', { numeric: true }) ||
      a.codigoForma.localeCompare(b.codigoForma, 'es', { numeric: true })
    );

    for (const grupo of ordenados) {
      if (!agencias.has(grupo.codigoAgencia)) {
        agencias.set(grupo.codigoAgencia, []);
      }
      agencias.get(grupo.codigoAgencia)!.push(grupo);
    }

    const resumenGrupo = (datos: AsociadosSinMovimientosItem[]) => ({
      total: datos.length,
      conSaldo: datos.filter(item => Number(item.saldoActual || 0) !== 0).length,
      sinSaldo: datos.filter(item => Number(item.saldoActual || 0) === 0).length,
      saldo: datos.reduce((suma, item) => suma + Number(item.saldoActual || 0), 0)
    });

    const hojas: ExcelSheetOptions[] = [];
    const total = resumenGrupo(items);

    hojas.push({
      nombreHoja: 'RESUMEN GENERAL',
      titulo: 'ASOCIADOS SIN MOVIMIENTOS - RESUMEN GENERAL',
      filtros: [['Fecha de corte', fechaCorte]],
      resumen: [
        ['Total cuentas', Number(resumen?.totalCuentas ?? total.total)],
        ['Total con saldo', Number(resumen?.totalConSaldo ?? total.conSaldo)],
        ['Total sin saldo', Number(resumen?.totalSinSaldo ?? total.sinSaldo)],
        ['Saldo total', Number(resumen?.saldoTotal ?? total.saldo)]
      ],
      columnas: [
        'Agencia', 'Forma de ahorro', 'Cuentas',
        'Con saldo', 'Sin saldo', 'Saldo total'
      ],
      filas: ordenados.map(grupo => {
        const datos = resumenGrupo(grupo.items);
        return [
          `${grupo.codigoAgencia} - ${grupo.nombreAgencia}`,
          `${grupo.codigoForma} - ${grupo.nombreForma}`,
          datos.total, datos.conSaldo, datos.sinSaldo, datos.saldo
        ];
      }),
      anchos: [28, 36, 16, 16, 16, 22]
    });

    for (const [codigoAgencia, gruposAgencia] of agencias) {
      const datosAgencia = gruposAgencia.flatMap(grupo => grupo.items);
      const totales = resumenGrupo(datosAgencia);
      const nombreAgencia = gruposAgencia[0].nombreAgencia;

      hojas.push({
        nombreHoja: `RESUMEN A${codigoAgencia}`,
        titulo: 'ASOCIADOS SIN MOVIMIENTOS - RESUMEN POR AGENCIA',
        subtitulo: `Agencia ${codigoAgencia} - ${nombreAgencia}`,
        filtros: [['Fecha de corte', fechaCorte]],
        resumen: [
          ['Total cuentas', totales.total],
          ['Total con saldo', totales.conSaldo],
          ['Total sin saldo', totales.sinSaldo],
          ['Saldo total', totales.saldo]
        ],
        columnas: [
          'Forma de ahorro', 'Cuentas', 'Con saldo', 'Sin saldo', 'Saldo total'
        ],
        filas: gruposAgencia.map(grupo => {
          const datos = resumenGrupo(grupo.items);
          return [
            `${grupo.codigoForma} - ${grupo.nombreForma}`,
            datos.total, datos.conSaldo, datos.sinSaldo, datos.saldo
          ];
        }),
        anchos: [40, 16, 16, 16, 22]
      });

      for (const grupo of gruposAgencia) {
        const datos = resumenGrupo(grupo.items);
        hojas.push({
          nombreHoja: `A${codigoAgencia}-F${grupo.codigoForma}`.substring(0, 31),
          titulo: 'ASOCIADOS SIN MOVIMIENTOS - DETALLE',
          subtitulo: `Agencia ${codigoAgencia} - ${nombreAgencia} | Forma ${grupo.codigoForma} - ${grupo.nombreForma}`,
          filtros: [
            ['Fecha de corte', fechaCorte],
            ['Agencia', `${codigoAgencia} - ${nombreAgencia}`],
            ['Forma de ahorro', `${grupo.codigoForma} - ${grupo.nombreForma}`]
          ],
          resumen: [
            ['Total cuentas', datos.total],
            ['Total con saldo', datos.conSaldo],
            ['Total sin saldo', datos.sinSaldo],
            ['Saldo total', datos.saldo]
          ],
          columnas: [
            'Cuenta', 'Documento', 'Nombre', 'Fecha apertura',
            'Último movimiento', 'Días sin movimiento', 'Saldo actual', 'Estado'
          ],
          filas: [...grupo.items]
            .sort((a, b) => (a.codigoCuenta || '').localeCompare(b.codigoCuenta || '', 'es', { numeric: true }))
            .map(item => [
              item.codigoCuenta || '',
              item.documento || '',
              item.nombreCompleto || '',
              item.fechaAperturaCuenta || '',
              item.fechaUltimoMovimiento || '',
              Number(item.diasSinMovimiento || 0),
              Number(item.saldoActual || 0),
              item.estadoCuenta || ''
            ]),
          anchos: [18, 20, 44, 19, 20, 23, 22, 15]
        });
      }
    }

    void this.excelExport.exportar({
      nombreArchivo: `asociados-sin-movimientos-${fechaCorte}.xlsx`,
      hojas
    });
  }
}
