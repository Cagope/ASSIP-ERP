import { Injectable } from '@angular/core';
import { Workbook } from 'exceljs';
import {
  RollForwardDetalle,
  RollForwardLinea,
  RollForwardResumen
} from './roll-forward.models';

@Injectable({ providedIn: 'root' })
export class RollForwardExporterService {

  async exportar(params: {
    resumen: RollForwardResumen;
    lineas: RollForwardLinea[];
    historico: RollForwardResumen[];
    detalle: RollForwardDetalle[];
  }): Promise<void> {
    const wb = new Workbook();

    const resumen = [
      { Indicador: 'Corte anterior', Valor: params.resumen.fechaCorteAnterior },
      { Indicador: 'Corte actual', Valor: params.resumen.fechaCorte },
      { Indicador: 'Créditos iniciales', Valor: params.resumen.creditosIniciales },
      { Indicador: 'Créditos finales', Valor: params.resumen.creditosFinales },
      { Indicador: 'Créditos nuevos', Valor: params.resumen.creditosNuevos },
      { Indicador: 'Créditos reingresados', Valor: params.resumen.creditosReingresados },
      { Indicador: 'Créditos con reducción', Valor: params.resumen.creditosReduccion },
      { Indicador: 'Créditos sin variación', Valor: params.resumen.creditosSinVariacion },
      { Indicador: 'Créditos con aumento', Valor: params.resumen.creditosAumento },
      { Indicador: 'Prepagos', Valor: params.resumen.creditosPrepago },
      { Indicador: 'Cancelaciones normales', Valor: params.resumen.creditosCancelacionNormal },
      { Indicador: 'Cancelaciones post vencimiento', Valor: params.resumen.creditosCancelacionPostVencimiento },
      { Indicador: 'Ausencias temporales', Valor: params.resumen.creditosAusenciaTemporal },
      { Indicador: 'Otras salidas', Valor: params.resumen.creditosOtrasSalidas },
      { Indicador: 'Saldo inicial', Valor: params.resumen.saldoInicial },
      { Indicador: 'Nuevos', Valor: params.resumen.nuevos },
      { Indicador: 'Reingresos', Valor: params.resumen.reingresos },
      { Indicador: 'Aumentos de saldo', Valor: params.resumen.aumentosSaldo },
      { Indicador: 'Reducciones de saldo', Valor: params.resumen.reduccionesSaldo },
      { Indicador: 'Prepagos - valor', Valor: params.resumen.prepagos },
      { Indicador: 'Cancelaciones normales - valor', Valor: params.resumen.cancelacionesNormales },
      { Indicador: 'Cancelaciones post vencimiento - valor', Valor: params.resumen.cancelacionesPostVencimiento },
      { Indicador: 'Ausencias temporales - valor', Valor: params.resumen.ausenciasTemporales },
      { Indicador: 'Otras salidas - valor', Valor: params.resumen.otrasSalidas },
      { Indicador: 'Saldo final', Valor: params.resumen.saldoFinal },
      { Indicador: 'Total entradas', Valor: params.resumen.totalEntradas },
      { Indicador: 'Total salidas y reducciones', Valor: params.resumen.totalSalidasReducciones },
      { Indicador: 'Variación neta', Valor: params.resumen.variacionNeta },
      { Indicador: 'Variación %', Valor: params.resumen.variacionPorcentaje },
      { Indicador: 'Tasa nuevos / saldo inicial %', Valor: params.resumen.tasaNuevosSobreSaldoInicial },
      { Indicador: 'Tasa reducción / saldo inicial %', Valor: params.resumen.tasaReduccionSobreSaldoInicial },
      { Indicador: 'Tasa prepago / saldo inicial %', Valor: params.resumen.tasaPrepagoSobreSaldoInicial },
      { Indicador: 'Tasa salidas definitivas / saldo inicial %', Valor: params.resumen.tasaSalidasDefinitivasSobreSaldoInicial },
      { Indicador: 'Saldo final calculado', Valor: params.resumen.saldoFinalCalculado },
      { Indicador: 'Diferencia control', Valor: params.resumen.diferenciaControl },
      { Indicador: 'Créditos finales calculados', Valor: params.resumen.creditosFinalesCalculados },
      { Indicador: 'Diferencia control créditos', Valor: params.resumen.diferenciaControlCreditos }
    ];

    this.agregarHoja(wb, 'Resumen', resumen);

    this.agregarHoja(wb, 'Lineas', params.lineas);

    this.agregarHoja(wb, 'Historico', params.historico);

    this.agregarHoja(wb, 'Detalle', params.detalle);

    await this.descargar(wb, `roll-forward-${params.resumen.fechaCorteAnterior}-${params.resumen.fechaCorte}.xlsx`);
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
