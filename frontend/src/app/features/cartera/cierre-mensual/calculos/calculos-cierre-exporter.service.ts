import { Injectable } from '@angular/core';
import { Workbook, Worksheet } from 'exceljs';

import {
  DetalleCalculosCierre
} from './calculos-cierre.api';

@Injectable({
  providedIn: 'root'
})
export class CalculosCierreExporterService {

  // =========================================================
  // EXPORTAR
  // =========================================================

  async exportar(
    detalle: DetalleCalculosCierre[],
    fechaCorte: string
  ): Promise<void> {

    if (!detalle?.length) {
      return;
    }

    const wb = new Workbook();

    const grupos =
      this.agruparPorClasificacion(detalle);

    // =======================================================
    // RESUMEN GENERAL
    // =======================================================

    this.agregarResumen(
      wb,
      detalle,
      grupos,
      fechaCorte
    );

    // =======================================================
    // UNA HOJA POR CLASIFICACIÓN
    // =======================================================

    for (const [clasificacion, creditos] of grupos.entries()) {

      this.agregarDetalleClasificacion(
        wb,
        clasificacion,
        creditos
      );

    }

    // =======================================================
    // GENERAR ARCHIVO
    // =======================================================

    await this.guardarLibro(
      wb,
      `calculos-cierre-cartera-${fechaCorte || 'proceso'}.xlsx`
    );
  }


  // =========================================================
  // RESUMEN
  // =========================================================

  private agregarResumen(
    wb: Workbook,
    detalle: DetalleCalculosCierre[],
    grupos: Map<string, DetalleCalculosCierre[]>,
    fechaCorte: string
  ): void {

    const filas: any[][] = [];

    // =======================================================
    // ENCABEZADO
    // =======================================================

    filas.push(
      ['CÁLCULOS DEL CIERRE MENSUAL DE CARTERA'],
      [],
      ['Fecha de corte', fechaCorte || ''],
      ['Total créditos', detalle.length],
      ['Saldo total', this.sumar(detalle, 'saldoFotografia')],
      ['Aportes aplicados', this.sumar(detalle, 'valorAportesCredito')],
      ['Garantías asignadas', this.sumar(detalle, 'valorGarantiasCredito')],
      []
    );

    // =======================================================
    // RESUMEN POR CLASIFICACIÓN
    // =======================================================

    filas.push([
      'Clasificación',
      'Créditos',
      'Saldo',
      'Edad A',
      'Edad B',
      'Edad C',
      'Edad D',
      'Edad E',
      'Sin edad',
      'Aportes aplicados',
      'Garantías asignadas'
    ]);

    for (const [clasificacion, creditos] of grupos.entries()) {

      filas.push([
        clasificacion,

        creditos.length,

        this.sumar(
          creditos,
          'saldoFotografia'
        ),

        this.contarEdad(
          creditos,
          'A'
        ),

        this.contarEdad(
          creditos,
          'B'
        ),

        this.contarEdad(
          creditos,
          'C'
        ),

        this.contarEdad(
          creditos,
          'D'
        ),

        this.contarEdad(
          creditos,
          'E'
        ),

        this.contarSinEdad(
          creditos
        ),

        this.sumar(
          creditos,
          'valorAportesCredito'
        ),

        this.sumar(
          creditos,
          'valorGarantiasCredito'
        )
      ]);
    }

    // =======================================================
    // TOTAL
    // =======================================================

    filas.push([
      'TOTAL',

      detalle.length,

      this.sumar(
        detalle,
        'saldoFotografia'
      ),

      this.contarEdad(
        detalle,
        'A'
      ),

      this.contarEdad(
        detalle,
        'B'
      ),

      this.contarEdad(
        detalle,
        'C'
      ),

      this.contarEdad(
        detalle,
        'D'
      ),

      this.contarEdad(
        detalle,
        'E'
      ),

      this.contarSinEdad(
        detalle
      ),

      this.sumar(
        detalle,
        'valorAportesCredito'
      ),

      this.sumar(
        detalle,
        'valorGarantiasCredito'
      )
    ]);

    const ws = this.crearHoja(wb, filas);

    this.configurarAnchos(ws, [28, 14, 20, 12, 12, 12, 12, 12, 12, 22, 22]);

    ws.name = 'RESUMEN';
  }


  // =========================================================
  // DETALLE POR CLASIFICACIÓN
  // =========================================================

  private agregarDetalleClasificacion(
    wb: Workbook,
    clasificacion: string,
    creditos: DetalleCalculosCierre[]
  ): void {

    const filas: any[][] = [];

    // =======================================================
    // COLUMNAS
    // =======================================================

    filas.push([
      'Tipo documento',
      'Documento',
      'Asociado',
      'Pagaré',

      'Código línea',
      'Línea',
      'Clasificación',

      'Saldo al corte',

      'Días mora',
      'Edad mora',

      'Cantidad créditos asociado',
      'Saldo total créditos asociado',

      'Saldo aportes al corte',
      '% aporte crédito',
      'Valor aporte aplicado',

      'Cantidad bienes garantía',
      'Valor garantías total',
      '% garantías crédito',
      'Valor garantía asignada'
    ]);

    // =======================================================
    // DETALLE
    // =======================================================

    creditos.forEach(c => {

      filas.push([
        c.tipoDocumento || '',
        c.documento || '',
        c.nombreCompleto || '',
        c.pagareCartera || '',

        c.codigoLineaCredito || '',
        c.nombreLineaCredito || '',
        c.descripcionClasificacionCredito || '',

        this.numero(
          c.saldoFotografia
        ),

        this.numero(
          c.diasMora
        ),

        c.edadMoraCalculada || '',

        this.numero(
          c.cantidadCreditosAsociado
        ),

        this.numero(
          c.saldoTotalCreditosAsociado
        ),

        this.numero(
          c.saldoAportesFechaCorte
        ),

        this.numero(
          c.porcentajeAportesCredito
        ),

        this.numero(
          c.valorAportesCredito
        ),

        this.numero(
          c.cantidadBienesGarantia
        ),

        this.numero(
          c.valorGarantiasTotal
        ),

        this.numero(
          c.porcentajeGarantiasCredito
        ),

        this.numero(
          c.valorGarantiasCredito
        )
      ]);

    });

    const ws = this.crearHoja(wb, filas);

    this.configurarAnchos(ws, [16, 18, 38, 16, 14, 32, 24, 20, 12, 12, 18, 24, 22, 18, 22, 20, 22, 20, 24]);

    // =======================================================
    // AUTOFILTRO
    // =======================================================

    if (creditos.length > 0) {

      ws.autoFilter = `A1:S${creditos.length + 1}`;

    }

    ws.name = this.nombreHoja(
        clasificacion,
        wb.worksheets.map(hoja => hoja.name)
      );
  }


  // =========================================================
  // AGRUPAR POR CLASIFICACIÓN
  // =========================================================

  private agruparPorClasificacion(
    detalle: DetalleCalculosCierre[]
  ): Map<string, DetalleCalculosCierre[]> {

    const grupos =
      new Map<string, DetalleCalculosCierre[]>();

    detalle.forEach(c => {

      const clasificacion =
        (
          c.descripcionClasificacionCredito ||
          c.codigoClasificacionCredito ||
          'SIN CLASIFICAR'
        ).trim();

      if (!grupos.has(clasificacion)) {
        grupos.set(
          clasificacion,
          []
        );
      }

      grupos.get(clasificacion)!
        .push(c);

    });

    return new Map(
      [...grupos.entries()]
        .sort((a, b) =>
          a[0].localeCompare(
            b[0],
            'es'
          )
        )
    );
  }


  // =========================================================
  // CONTAR EDADES
  // =========================================================

  private contarEdad(
    detalle: DetalleCalculosCierre[],
    edad: string
  ): number {

    return detalle.filter(c =>
      (c.edadMoraCalculada || '')
        .trim()
        .toUpperCase() === edad
    ).length;
  }


  private contarSinEdad(
    detalle: DetalleCalculosCierre[]
  ): number {

    return detalle.filter(c =>
      !(c.edadMoraCalculada || '')
        .trim()
    ).length;
  }


  // =========================================================
  // SUMAR
  // =========================================================

  private sumar(
    detalle: DetalleCalculosCierre[],
    campo: keyof DetalleCalculosCierre
  ): number {

    return detalle.reduce(
      (total, item) =>
        total +
        this.numero(
          item[campo]
        ),
      0
    );
  }


  // =========================================================
  // CONVERTIR A NÚMERO
  // =========================================================

  private numero(
    valor: unknown
  ): number {

    if (
      valor === null ||
      valor === undefined ||
      valor === ''
    ) {
      return 0;
    }

    const numero =
      Number(valor);

    return Number.isFinite(numero)
      ? numero
      : 0;
  }


  // =========================================================
  // NOMBRE SEGURO PARA LA HOJA
  // =========================================================

  private nombreHoja(
    nombre: string,
    existentes: string[]
  ): string {

    let base =
      (nombre || 'SIN CLASIFICAR')
        .replace(
          /[\\/?*\[\]:]/g,
          ' '
        )
        .replace(
          /\s+/g,
          ' '
        )
        .trim()
        .substring(
          0,
          31
        );

    if (!base) {
      base = 'SIN CLASIFICAR';
    }

    let candidato =
      base;

    let consecutivo =
      2;

    while (
      existentes.includes(candidato)
    ) {

      const sufijo =
        ` ${consecutivo}`;

      candidato =
        base.substring(
          0,
          31 - sufijo.length
        ) + sufijo;

      consecutivo++;
    }

    return candidato;
  }

  // Mantiene las filas y los tipos de valores de la exportación original.
  private crearHoja(wb: Workbook, filas: any[][]): Worksheet {
    const hoja = wb.addWorksheet(`TEMP_${wb.worksheets.length + 1}`);
    for (const fila of filas) {
      hoja.addRow(fila.length ? fila : []);
    }
    return hoja;
  }

  private configurarAnchos(hoja: Worksheet, anchos: number[]): void {
    anchos.forEach((ancho, indice) => {
      hoja.getColumn(indice + 1).width = ancho;
    });
  }

  private async guardarLibro(wb: Workbook, nombreArchivo: string): Promise<void> {
    const contenido = await wb.xlsx.writeBuffer();
    const blob = new Blob([new Uint8Array(contenido)], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    });
    const url = URL.createObjectURL(blob);
    const enlace = document.createElement('a');
    enlace.href = url;
    enlace.download = nombreArchivo;
    document.body.appendChild(enlace);
    try {
      enlace.click();
    } finally {
      enlace.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    }
  }
}
