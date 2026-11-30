import { Injectable } from '@angular/core';
import { ExcelExportService } from '../../../../shared/services/excel-export.service';
import {
  InteresesRetencionItem,
  InteresesRetencionResumen
} from './intereses-retencion.api';

interface TotalesCorte {
  cuentas: number;
  intereses: number;
  retencion: number;
  neto: number;
}

@Injectable({ providedIn: 'root' })
export class InteresesRetencionExporterService {

  constructor(private excelExport: ExcelExportService) {}

  exportarExcel(
    items: InteresesRetencionItem[],
    resumen: InteresesRetencionResumen | null,
    fechaInicial: string,
    fechaFinal: string
  ): void {
    if (!items?.length) {
      alert('No hay datos para exportar.');
      return;
    }

    const ordenados = [...items].sort((a, b) =>
      (a.codigoAgencia || '').localeCompare(b.codigoAgencia || '', 'es') ||
      (a.codigoForma || '').localeCompare(b.codigoForma || '', 'es') ||
      (a.codigoCuenta || '').localeCompare(b.codigoCuenta || '', 'es')
    );

    const agencias = new Map<string, InteresesRetencionItem[]>();
    const cortes = new Map<string, InteresesRetencionItem[]>();

    for (const item of ordenados) {
      const agencia = item.codigoAgencia || 'SIN CODIGO';
      const forma = item.codigoForma || 'SIN CODIGO';
      const clave = `${agencia}|${forma}`;
      if (!agencias.has(agencia)) agencias.set(agencia, []);
      if (!cortes.has(clave)) cortes.set(clave, []);
      agencias.get(agencia)!.push(item);
      cortes.get(clave)!.push(item);
    }

    const sumar = (filas: InteresesRetencionItem[]): TotalesCorte => ({
      cuentas: filas.length,
      intereses: filas.reduce((s, x) => s + Number(x.intereses || 0), 0),
      retencion: filas.reduce((s, x) => s + Number(x.retencion || 0), 0),
      neto: filas.reduce((s, x) => s + Number(x.neto || 0), 0)
    });

    const columnasResumen = [
      'Agencia', 'Forma de ahorro', 'Cuentas', 'Intereses', 'Retención', 'Neto'
    ];
    const filasResumen = [...cortes.entries()].map(([clave, filas]) => {
      const primero = filas[0];
      const total = sumar(filas);
      return [
        `${primero.codigoAgencia || ''} - ${primero.nombreAgencia || ''}`,
        `${primero.codigoForma || ''} - ${primero.nombreForma || ''}`,
        total.cuentas, total.intereses, total.retencion, total.neto
      ];
    });

    const hojas: any[] = [{
      nombreHoja: 'RESUMEN GENERAL',
      titulo: 'INTERESES Y RETENCIÓN - RESUMEN GENERAL',
      filtros: [
        ['Fecha inicial', fechaInicial || ''],
        ['Fecha final', fechaFinal || '']
      ],
      resumen: [
        ['Total cuentas', Number(resumen?.totalCuentas ?? items.length)],
        ['Total intereses', Number(resumen?.totalIntereses ?? sumar(items).intereses)],
        ['Total retención', Number(resumen?.totalRetencion ?? sumar(items).retencion)],
        ['Total neto', Number(resumen?.totalNeto ?? sumar(items).neto)]
      ],
      columnas: columnasResumen,
      filas: filasResumen,
      anchos: [32, 34, 14, 20, 20, 20]
    }];

    for (const [codigoAgencia, filasAgencia] of agencias) {
      const primero = filasAgencia[0];
      const resumenAgencia = [...cortes.entries()]
        .filter(([clave]) => clave.startsWith(`${codigoAgencia}|`))
        .map(([, filas]) => {
          const item = filas[0];
          const total = sumar(filas);
          return [
            `${item.codigoForma || ''} - ${item.nombreForma || ''}`,
            total.cuentas, total.intereses, total.retencion, total.neto
          ];
        });
      const total = sumar(filasAgencia);
      hojas.push({
        nombreHoja: `RESUMEN A${codigoAgencia}`.substring(0, 31),
        titulo: 'INTERESES Y RETENCIÓN - RESUMEN POR AGENCIA',
        subtitulo: `${codigoAgencia} - ${primero.nombreAgencia || ''}`,
        filtros: [['Fecha inicial', fechaInicial], ['Fecha final', fechaFinal]],
        resumen: [
          ['Total cuentas', total.cuentas],
          ['Total intereses', total.intereses],
          ['Total retención', total.retencion],
          ['Total neto', total.neto]
        ],
        columnas: ['Forma de ahorro', 'Cuentas', 'Intereses', 'Retención', 'Neto'],
        filas: resumenAgencia,
        anchos: [36, 14, 20, 20, 20]
      });
    }

    for (const [clave, filas] of cortes) {
      const [agencia, forma] = clave.split('|');
      const primero = filas[0];
      const total = sumar(filas);
      hojas.push({
        nombreHoja: `A${agencia}-F${forma}`.replace(/[\\/?*\[\]:]/g, '-').substring(0, 31),
        titulo: 'INTERESES Y RETENCIÓN - DETALLE POR FORMA DE AHORRO',
        subtitulo: `Agencia ${agencia} - ${primero.nombreAgencia || ''} | Forma ${forma} - ${primero.nombreForma || ''}`,
        filtros: [
          ['Fecha inicial', fechaInicial],
          ['Fecha final', fechaFinal],
          ['Agencia', `${agencia} - ${primero.nombreAgencia || ''}`],
          ['Forma de ahorro', `${forma} - ${primero.nombreForma || ''}`]
        ],
        resumen: [
          ['Total cuentas', total.cuentas],
          ['Total intereses', total.intereses],
          ['Total retención', total.retencion],
          ['Total neto', total.neto]
        ],
        columnas: ['Cuenta', 'Documento', 'Nombre', 'Intereses', 'Retención', 'Neto'],
        filas: filas.map(item => [
          item.codigoCuenta || '',
          item.documento || '',
          item.nombreCompleto || '',
          Number(item.intereses || 0),
          Number(item.retencion || 0),
          Number(item.neto || 0)
        ]),
        anchos: [18, 20, 44, 20, 20, 20]
      });
    }

    void this.excelExport.exportar({
      nombreArchivo: `intereses-retencion-${fechaInicial}-${fechaFinal}.xlsx`,
      hojas
    });
  }
}
