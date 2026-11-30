import { Injectable, inject } from '@angular/core';
import { ExcelExportService, ExcelSheetOptions } from '../../../../shared/services/excel-export.service';
@Injectable({ providedIn: 'root' })
export class DatosBasicosAsociadosExporterService {
  private excel = inject(ExcelExportService);
  exportar(r: any, filtros: any) {
    const hoja = (nombre: string, campos: string[], datos: any[]): ExcelSheetOptions => ({
      nombreHoja: nombre,
      titulo: nombre,
      filtros: [['Fecha corte', filtros.fechaCorte], ['Agencia', String(filtros.agencia)], ['Forma', filtros.codigoForma], ['Tipo persona', filtros.tipoPersona === '1' ? 'NATURAL' : filtros.tipoPersona === '2' ? 'JURÍDICA' : 'TODAS'], ['Nota', 'Estado y datos personales actuales']],
      columnas: campos.map(c => c.replace(/_/g, ' ').toUpperCase()),
      filas: datos.map(d => campos.map(c => c === 'tipo_persona' ? (String(d[c]).trim() === '1' ? 'NATURAL' : String(d[c]).trim() === '2' ? 'JURÍDICA' : (d[c] ?? '')) : (d[c] ?? ''))),
      anchos: campos.map(() => 22)
    });
    const campos = ['documento', 'tipo_persona', 'tipo_documento', 'nombres', 'primer_apellido', 'segundo_apellido', 'fecha_documento', 'fecha_nacimiento', 'fecha_apertura', 'fecha_actualizacion', 'cabeza_familia', 'estrato_social', 'numero_hijos', 'personas_a_cargo', 'codigo_actividad_ses', 'codigo_actividad_dian', 'barrio', 'telefono', 'celular_uno', 'celular_dos', 'correo_personal', 'valor_salario', 'valor_pension', 'ingresos_arriendo', 'ingresos_comisiones', 'otros_ingresos', 'egresos_familiares', 'egresos_arriendo', 'egresos_credito', 'otros_egresos', 'total_activos', 'total_pasivos', 'nombre_empresa', 'telefono_empresa', 'celular_empresa', 'correo_empresa', 'fecha_vinculacion', 'recibe_llamadas', 'recibe_msm', 'recibe_emails', 'recibe_cartas', 'recibe_redes_sociales'];
    const hojas = [hoja('CARACTERIZACION', [...campos, 'cantidad_cuentas', 'saldo_aportes', 'saldo_otros_depositos', 'saldo_corte'], r.items),
      hoja('DETALLE CUENTAS', ['codigo_agencia','agencia','codigo_forma','forma','cuenta','documento','tipo_persona','nombres','primer_apellido','segundo_apellido','codigo_estado','estado_actual','fecha_estado','fecha_apertura_cuenta','fecha_ultimo_movimiento','saldo_corte'], r.cuentas),
      hoja('RESUMEN GENERAL', ['personas','cuentas','saldo_aportes','saldo_otros_depositos','saldo'], [r.resumen])];
    for (const [nombre, dimensiones] of Object.entries({ DEMOGRAFIA: ['nombre_genero','nombre_estado_civil','nombre_escolaridad'], GEOGRAFICO: ['departamento_residencia','ciudad_residencia','nombre_zona','nombre_sub_zona'], SOCIOECONOMICO: ['nombre_tipo_vivienda','nombre_ocupacion','nombre_sector_economico'], ACTUALIZACION: ['fecha_actualizacion'] })) {
      const filas: any[] = [];
      for (const dimension of dimensiones) {
        const grupos = new Map<string, number>();
        for (const persona of r.items) {
          const valor = String(persona[dimension] ?? 'SIN INFORMACION');
          grupos.set(valor, (grupos.get(valor) ?? 0) + 1);
        }
        grupos.forEach((cantidad, valor) => filas.push({ dimension, valor, cantidad }));
      }
      hojas.push(hoja(nombre, ['dimension','valor','cantidad'], filas));
    }
    this.excel.exportar({ nombreArchivo: `datos-basicos-asociados-${filtros.fechaCorte}.xlsx`, hojas });
  }
}
