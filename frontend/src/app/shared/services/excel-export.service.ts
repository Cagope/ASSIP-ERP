
import { Injectable } from '@angular/core';
import { Workbook, Worksheet } from 'exceljs';

export type ExcelValor =
  | string
  | number
  | boolean
  | Date
  | null
  | undefined;

export type ExcelFila = ExcelValor[];

export interface ExcelSheetOptions {
  nombreHoja: string;
  titulo?: string;
  subtitulo?: string;
  filtros?: ExcelFila[];
  resumen?: ExcelFila[];
  columnas: string[];
  filas: ExcelFila[];
  anchos?: number[];
}

export interface ExcelExportOptions {
  nombreArchivo: string;
  hojas: ExcelSheetOptions[];
}

@Injectable({
  providedIn: 'root'
})
export class ExcelExportService {

  async exportar(
    options: ExcelExportOptions
  ): Promise<void> {

    if (!options.hojas || options.hojas.length === 0) {
      alert('No hay hojas para exportar.');
      return;
    }

    const workbook = new Workbook();

    for (const hoja of options.hojas) {

      if (!hoja.filas || hoja.filas.length === 0) {
        continue;
      }

      const datos = this.construirDatosHoja(hoja);

      const worksheet = workbook.addWorksheet(
        this.nombreHoja(hoja.nombreHoja)
      );

      this.agregarDatos(worksheet, datos);

      this.configurarAnchos(
        worksheet,
        hoja.anchos
          ? hoja.anchos
          : this.calcularAnchos(datos)
      );
    }

    if (workbook.worksheets.length === 0) {
      alert('No hay datos para exportar.');
      return;
    }

    const contenido = await workbook.xlsx.writeBuffer();

    const blob = new Blob(
      [new Uint8Array(contenido)],
      {
        type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
      }
    );

    this.descargarArchivo(
      blob,
      this.nombreArchivo(options.nombreArchivo)
    );
  }

  private agregarDatos(
    worksheet: Worksheet,
    datos: ExcelFila[]
  ): void {

    for (const fila of datos) {

      if (fila.length === 0) {
        worksheet.addRow([]);
        continue;
      }

      worksheet.addRow(
        fila.map(valor => this.valorCelda(valor))
      );
    }
  }

  private valorCelda(
    valor: ExcelValor
  ): ExcelValor {

    if (valor === null || valor === undefined) {
      return null;
    }

    if (
      typeof valor === 'string' ||
      typeof valor === 'number' ||
      typeof valor === 'boolean' ||
      valor instanceof Date
    ) {
      return valor;
    }

    return String(valor);
  }

  private configurarAnchos(
    worksheet: Worksheet,
    anchos: number[]
  ): void {

    anchos.forEach((ancho, index) => {
      worksheet.getColumn(index + 1).width = ancho;
    });
  }

  private construirDatosHoja(
    hoja: ExcelSheetOptions
  ): ExcelFila[] {

    const datos: ExcelFila[] = [];

    if (hoja.titulo) {
      datos.push([hoja.titulo]);
    }

    if (hoja.subtitulo) {
      datos.push([hoja.subtitulo]);
    }

    if (hoja.titulo || hoja.subtitulo) {
      datos.push([]);
    }

    if (hoja.filtros && hoja.filtros.length > 0) {
      datos.push(['Filtros']);
      datos.push(...hoja.filtros);
      datos.push([]);
    }

    if (hoja.resumen && hoja.resumen.length > 0) {
      datos.push(['Resumen']);
      datos.push(...hoja.resumen);
      datos.push([]);
    }

    datos.push(hoja.columnas);
    datos.push(...hoja.filas);

    return datos;
  }

  private calcularAnchos(
    datos: ExcelFila[]
  ): number[] {

    const totalColumnas = Math.max(
      ...datos.map(fila => fila.length),
      1
    );

    return Array.from(
      { length: totalColumnas },
      (_, index) => {

        const max = Math.max(
          ...datos.map(fila =>
            String(fila[index] ?? '').length
          ),
          10
        );

        return Math.min(max + 2, 50);
      }
    );
  }

  private descargarArchivo(
    blob: Blob,
    nombreArchivo: string
  ): void {

    const url = URL.createObjectURL(blob);
    const enlace = document.createElement('a');

    enlace.href = url;
    enlace.download = nombreArchivo;

    document.body.appendChild(enlace);

    try {
      enlace.click();
    } finally {
      enlace.remove();

      // Se libera la URL temporal después de iniciar la descarga.
      setTimeout(() => {
        URL.revokeObjectURL(url);
      }, 1000);
    }
  }

  private nombreArchivo(
    value: string
  ): string {

    const limpio = (value || 'reporte')
      .trim()
      .replace(/[\\/:*?"<>|]/g, '-');

    return limpio.toLowerCase().endsWith('.xlsx')
      ? limpio
      : `${limpio}.xlsx`;
  }

  private nombreHoja(
    value: string
  ): string {

    const limpio = (value || 'Reporte')
      .trim()
      .replace(/[\\/?*[\]:]/g, '')
      .substring(0, 31);

    return limpio || 'Reporte';
  }
}
