import { Injectable } from '@angular/core';
import { Workbook } from 'exceljs';
import {
  RiesgoDeterioroConcentracion,
  RiesgoDeterioroDetalle,
  RiesgoDeterioroEdad,
  RiesgoDeterioroEvolucion,
  RiesgoDeterioroResumen,
  RiesgoDeterioroSegmento
} from './riesgo-deterioro.models';

@Injectable({ providedIn: 'root' })
export class RiesgoDeterioroExporterService {
  async exportar(params: {
    fechaCorte: string;
    resumen: RiesgoDeterioroResumen | null;
    edades: RiesgoDeterioroEdad[];
    segmentacion: RiesgoDeterioroSegmento[];
    evolucion: RiesgoDeterioroEvolucion[];
    concentracion: RiesgoDeterioroConcentracion[];
    detalle: RiesgoDeterioroDetalle[];
  }): Promise<void> {
    if (!params.resumen) return;

    const wb = new Workbook();

    const resumen = [
      { Indicador: 'Fecha de corte', Valor: params.fechaCorte },
      { Indicador: 'Cantidad de créditos', Valor: params.resumen.cantidadCreditos },
      { Indicador: 'Saldo cartera', Valor: params.resumen.saldoCartera },
      { Indicador: 'VEA', Valor: params.resumen.vea },
      { Indicador: 'Exposición total', Valor: params.resumen.exposicionTotal },
      { Indicador: 'Pérdida esperada', Valor: params.resumen.perdidaEsperada },
      { Indicador: 'Deterioro capital', Valor: params.resumen.deterioroCapital },
      { Indicador: 'Deterioro intereses', Valor: params.resumen.deterioroIntereses },
      { Indicador: 'Deterioro otros', Valor: params.resumen.deterioroOtros },
      { Indicador: 'Deterioro total', Valor: params.resumen.deterioroTotal },
      { Indicador: '% deterioro / saldo', Valor: params.resumen.porcentajeDeterioroSobreSaldo },
      { Indicador: 'Saldo mora 30+', Valor: params.resumen.saldoMora30 },
      { Indicador: '% mora 30+', Valor: params.resumen.porcentajeSaldoMora30 },
      { Indicador: 'Saldo mora 60+', Valor: params.resumen.saldoMora60 },
      { Indicador: '% mora 60+', Valor: params.resumen.porcentajeSaldoMora60 },
      { Indicador: 'Saldo mora 90+', Valor: params.resumen.saldoMora90 },
      { Indicador: '% mora 90+', Valor: params.resumen.porcentajeSaldoMora90 },
      { Indicador: 'Saldo mora 180+', Valor: params.resumen.saldoMora180 },
      { Indicador: '% mora 180+', Valor: params.resumen.porcentajeSaldoMora180 }
    ];

    this.agregarHoja(wb, 'Resumen', resumen);
    this.agregarHoja(wb, 'Edades', params.edades);
    this.agregarHoja(wb, 'Segmentacion', params.segmentacion);
    this.agregarHoja(wb, 'Evolucion', params.evolucion);
    this.agregarHoja(wb, 'Concentracion', params.concentracion);
    this.agregarHoja(wb, 'Detalle', params.detalle);

    await this.descargar(wb, `riesgo-deterioro-${params.fechaCorte}.xlsx`);
  }

  private agregarHoja(libro: Workbook, nombre: string, registros: object[]): void {
    const hoja = libro.addWorksheet(nombre);
    if (!registros.length) return;

    const columnas = Object.keys(registros[0]);
    hoja.addRow(columnas);
    for (const registro of registros) {
      const datos = registro as Record<string, unknown>;
      hoja.addRow(columnas.map(columna => {
        const valor = datos[columna];
        if (valor === null || valor === undefined) return null;
        if (typeof valor === 'number' || typeof valor === 'string' || typeof valor === 'boolean') return valor;
        return String(valor);
      }));
    }
  }

  private async descargar(libro: Workbook, nombre: string): Promise<void> {
    const contenido = await libro.xlsx.writeBuffer();
    const archivo = new Blob([contenido as BlobPart], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    });
    const url = URL.createObjectURL(archivo);
    const enlace = document.createElement('a');
    try {
      enlace.href = url;
      enlace.download = nombre;
      document.body.appendChild(enlace);
      enlace.click();
    } finally {
      enlace.remove();
      URL.revokeObjectURL(url);
    }
  }

}
