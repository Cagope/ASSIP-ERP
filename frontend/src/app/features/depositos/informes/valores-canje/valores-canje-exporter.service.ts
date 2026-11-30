import { Injectable, inject } from '@angular/core';
import { ExcelExportService, ExcelSheetOptions } from '../../../../shared/services/excel-export.service';

@Injectable({ providedIn: 'root' })
export class ValoresCanjeExporterService {
  private readonly excel = inject(ExcelExportService);

  exportar(r: any, filtros: any) {
    const datos = r.items.map((i: any) => ({ ...i, estadoCanje: i.estadoCanje === 'A' ? 'ACTIVO' : i.estadoCanje }));
    const hoja = (nombre: string, campos: string[], columnas: string[], filas: any[]): ExcelSheetOptions => ({
      nombreHoja: nombre,
      titulo: nombre,
      filtros: [['Agencia', filtros.agencia === 0 ? 'TODAS' : String(datos[0]?.codigoAgencia ?? '')], ['Forma', filtros.codigoForma === '0' ? 'TODAS' : filtros.codigoForma]],
      columnas,
      filas: filas.map(d => campos.map(c => d[c] ?? '')),
      anchos: campos.map(c => c === 'titular' ? 45 : 22)
    });
    const agrupar = (campos: string[]) => {
      const grupos = new Map<string, any>();
      for (const i of datos) {
        const clave = JSON.stringify(campos.map(c => i[c]));
        const g = grupos.get(clave) ?? { ...i, cheques: 0, valorCanje: 0, valorLiberado: 0, saldoPendiente: 0 };
        g.cheques++;
        for (const c of ['valorCanje', 'valorLiberado', 'saldoPendiente']) {
          g[c] = Math.round((g[c] + Number(i[c])) * 100) / 100;
        }
        grupos.set(clave, g);
      }
      return Array.from(grupos.values());
    };
    const valores = ['cheques', 'valorCanje', 'valorLiberado', 'saldoPendiente'];
    const titulos = ['CHEQUES', 'VALOR CANJE', 'VALOR LIBERADO', 'SALDO PENDIENTE'];
    const hojas = [
      hoja('DETALLE CANJES', ['codigoAgencia','agencia','codigoForma','forma','cuenta','documento','titular','estadoCuenta','cheque','fechaIngreso','dias','estadoCanje','valorCanje','valorLiberado','saldoPendiente'], ['AGENCIA','NOMBRE AGENCIA','CODIGO FORMA','FORMA','CUENTA','DOCUMENTO','TITULAR','ESTADO CUENTA','CHEQUE','FECHA INGRESO','DIAS','ESTADO CANJE','VALOR CANJE','VALOR LIBERADO','SALDO PENDIENTE'], datos),
      hoja('RESUMEN POR CUENTA', ['codigoAgencia','codigoForma','cuenta','documento','titular', ...valores], ['AGENCIA','FORMA','CUENTA','DOCUMENTO','TITULAR', ...titulos], agrupar(['idCuenta'])),
      hoja('RESUMEN AGENCIA Y FORMA', ['codigoAgencia','agencia','codigoForma','forma', ...valores], ['AGENCIA','NOMBRE AGENCIA','CODIGO FORMA','FORMA', ...titulos], agrupar(['codigoAgencia','codigoForma']))
    ];
    this.excel.exportar({ nombreArchivo: 'valores-en-canje.xlsx', hojas });
  }
}
