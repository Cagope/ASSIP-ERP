import { Injectable } from '@angular/core';
import { Workbook, Worksheet } from 'exceljs';
import {
  MoraTempranaCosecha,
  MoraTempranaDetalle,
  MoraTempranaPrimeraMora,
  MoraTempranaResumen,
  MoraTempranaSegmento
} from './mora-temprana.models';

@Injectable({ providedIn: 'root' })
export class MoraTempranaExporterService {
  async exportar(params: {
    resumen: MoraTempranaResumen;
    cosechas: MoraTempranaCosecha[];
    agencias: MoraTempranaSegmento[];
    lineas: MoraTempranaSegmento[];
    primeraMora: MoraTempranaPrimeraMora[];
    detalle: MoraTempranaDetalle[];
  }): Promise<void> {
    const wb = new Workbook();

    const resumen = [
      { Indicador: 'Cosecha desde', Valor: params.resumen.cosechaDesde },
      { Indicador: 'Cosecha hasta', Valor: params.resumen.cosechaHasta },
      { Indicador: 'Cantidad de cosechas', Valor: params.resumen.cantidadCosechas },
      { Indicador: 'Créditos originados', Valor: params.resumen.creditosOriginados },
      { Indicador: 'Valor desembolsado', Valor: params.resumen.valorDesembolsado },
      { Indicador: '30+ hasta MOB3', Valor: params.resumen.mora30HastaMob3 },
      { Indicador: '% 30+ hasta MOB3', Valor: params.resumen.porcentajeMora30Mob3 },
      { Indicador: '30+ hasta MOB6', Valor: params.resumen.mora30HastaMob6 },
      { Indicador: '% 30+ hasta MOB6', Valor: params.resumen.porcentajeMora30Mob6 },
      { Indicador: '60+ hasta MOB6', Valor: params.resumen.mora60HastaMob6 },
      { Indicador: '% 60+ hasta MOB6', Valor: params.resumen.porcentajeMora60Mob6 }
    ];

    this.agregarHoja(wb, 'Resumen', resumen);
    this.agregarHoja(wb, 'Cosechas', params.cosechas);
    this.agregarHoja(wb, 'Lineas', params.lineas);
    this.agregarHoja(wb, 'Agencias', params.agencias);
    this.agregarHoja(wb, 'Primera mora', params.primeraMora);
    this.agregarHoja(wb, 'Detalle', params.detalle);

    const archivo =
      `mora-temprana-${params.resumen.cosechaDesde.substring(0, 7)}` +
      `-${params.resumen.cosechaHasta.substring(0, 7)}.xlsx`;

    const buffer = await wb.xlsx.writeBuffer();
    const blob = new Blob([buffer], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    });
    const url = URL.createObjectURL(blob);
    const enlace = document.createElement('a');
    enlace.href = url;
    enlace.download = archivo;
    document.body.appendChild(enlace);
    try {
      enlace.click();
    } finally {
      enlace.remove();
      URL.revokeObjectURL(url);
    }
  }

  private agregarHoja<T extends object>(
    libro: Workbook,
    nombre: string,
    registros: T[]
  ): void {
    const hoja: Worksheet = libro.addWorksheet(nombre);
    if (registros.length === 0) {
      return;
    }

    // json_to_sheet utiliza las claves del primer registro como columnas
    // y agrega nuevas claves si aparecen en registros posteriores.
    const columnas: string[] = [];
    for (const registro of registros) {
      for (const clave of Object.keys(registro)) {
        if (!columnas.includes(clave)) {
          columnas.push(clave);
        }
      }
    }

    hoja.addRow(columnas);
    for (const registro of registros) {
      const valores = registro as Record<string, unknown>;
      hoja.addRow(columnas.map(clave => this.valorCelda(valores[clave])));
    }
  }

  private valorCelda(valor: unknown): string | number | boolean | Date | null {
    if (valor == null) {
      return null;
    }
    if (typeof valor === 'string' || typeof valor === 'number' ||
        typeof valor === 'boolean' || valor instanceof Date) {
      // Los textos se mantienen como texto: no se interpretan como fórmulas.
      return valor;
    }
    return String(valor);
  }
}
