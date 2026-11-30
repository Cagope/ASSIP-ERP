import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';

import { HeaderActionsComponent } from '../../../shared/header-actions/header-actions.component';
import { SessionService } from '../../../core/auth/session.service';

import {
  NovedadesNominaApi,
  NovedadMasivaRequestDTO,
  NovedadMasivaResultDTO
} from './novedades-nomina.api';

import {
  ConceptosNominaApi,
  ConceptoNominaListDTO
} from '../conceptos-nomina/conceptos-nomina.api';

import { Workbook } from 'exceljs';

import { MensajesUiService } from '../../../shared/services/mensajes-ui.service';

@Component({
  standalone: true,
  selector: 'app-novedades-nomina-masivo',
  templateUrl: './novedades-nomina-masivo.component.html',
  styleUrls: ['./novedades-nomina-masivo.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, FormsModule, RouterModule, HeaderActionsComponent]
})
export class NovedadesNominaMasivoComponent implements OnInit {
  private readonly mensajesUi = inject(MensajesUiService);


  private readonly api = inject(NovedadesNominaApi);
  private readonly conceptosApi = inject(ConceptosNominaApi);
  private readonly router = inject(Router);
  private readonly session = inject(SessionService);

  conceptos: ConceptoNominaListDTO[] = [];

  loading = false;
  procesando = false;

  get puedeEditar(): boolean {
    return this.session.tienePermiso('NOMINA_NOVEDADES_EDIT');
  }

  // ✅ flujo preview
  viendoPreview = false;
  preview: any[] = [];

  // resultado final (después de aplicar)
  resultado: NovedadMasivaResultDTO | null = null;

  periodoActivo: any = null;

  // =========================
  // 🔢 TOTALES PREVIEW
  // =========================
  totalContratos = 0;
  totalNuevos = 0;
  totalExistentes = 0;

  totalValorNuevos = 0;
  totalValorGeneral = 0;

  // 🔥 comportamiento dinámico según tipo_calculo del concepto
  valorEditable = true;
  requiereCantidad = false;
  esAuxTransporte = false;

  form: NovedadMasivaRequestDTO = {
    codigoConcepto: '',
    cantidad: 0,
    valor: 0,
    observacion: null
  };

  ngOnInit(): void {
    this.cargarCatalogos();
    this.cargarPeriodoActivo();
  }

  private cargarCatalogos(): void {

    this.conceptosApi.listar().subscribe({
      next: d => this.conceptos = d ?? [],
      error: () => this.conceptos = []
    });
  }

  private cargarPeriodoActivo(): void {
    this.api.obtenerPeriodoActivo().subscribe({
      next: (data) => this.periodoActivo = data,
      error: () => this.periodoActivo = null
    });
  }

  // =========================================================
  // 🔥 CAMBIO DE CONCEPTO (DINÁMICO)
  // =========================================================
  onConceptoChange(): void {

    // reset UI
    this.valorEditable = true;
    this.requiereCantidad = false;
    this.esAuxTransporte = false;

    // reset preview (cuando cambia concepto toca volver a previsualizar)
    this.viendoPreview = false;
    this.preview = [];
    this.resultado = null;

    const concepto =
      this.conceptos.find(c => c.codigoConcepto === this.form.codigoConcepto) ?? null;

    if (!concepto) return;

    if (!this.form.observacion || !this.form.observacion.trim()) {
      this.form.observacion =
        `Novedad ${concepto.nombreConcepto} - Carga masiva`;
    }

    switch (concepto.tipoCalculo) {

      case 'MANUAL':
        this.valorEditable = true;
        this.requiereCantidad = false;
        break;

      case 'POR_HORAS':
        this.valorEditable = false;
        this.requiereCantidad = true;
        this.form.valor = 0; // no se digita
        break;

      case 'POR_DIAS':
        this.valorEditable = false;
        this.requiereCantidad = true;
        this.form.valor = 0; // no se digita
        break;

      case 'POR_PORCENTAJE':
        this.valorEditable = false;
        this.requiereCantidad = false;
        this.form.valor = 0; // no se digita
        break;

      case 'AUX_TRANSPORTE':
        this.esAuxTransporte = true;
        this.valorEditable = false;
        this.requiereCantidad = true; // días
        this.form.valor = 0;          // NO se digita valor
        break;

      default:
        this.valorEditable = true;
        this.requiereCantidad = false;
        break;
    }

    if (!this.valorEditable) {
      this.form.valor = 0;
    }
  }

  // =========================================================
  // 🔍 PREVIEW (NO GRABA)
  // =========================================================
  previewMasivo(): void {

    if (!this.form.codigoConcepto) {
      this.mensajesUi.informar('Debe seleccionar un concepto.');
      return;
    }

    if (this.requiereCantidad && (!this.form.cantidad || this.form.cantidad <= 0)) {
      this.mensajesUi.informar('Debe ingresar una cantidad válida.');
      return;
    }

    if (this.valorEditable && (!this.form.valor || this.form.valor <= 0)) {
      this.mensajesUi.informar('Debe ingresar un valor válido.');
      return;
    }

    if (!this.form.observacion || !this.form.observacion.trim()) {
      this.mensajesUi.informar('La observación es obligatoria.');
      return;
    }

    this.procesando = true;
    this.resultado = null;

    // limpiar preview anterior
    this.preview = [];
    this.viendoPreview = false;

    this.api.previewMasivo(this.form).subscribe({
      next: (rows: any[]) => {
        this.preview = rows ?? [];
        this.viendoPreview = true;

        // 🔥 CALCULAR TOTALES
        this.calcularTotalesPreview();

        this.procesando = false;
      },

      error: () => {
        this.procesando = false;
        this.mensajesUi.informar('No se pudo generar el preview.');
      }
    });
  }

  private calcularTotalesPreview(): void {

    this.totalContratos = this.preview.length;

    this.totalNuevos = this.preview.filter(x => !x.ya_existe).length;
    this.totalExistentes = this.preview.filter(x => x.ya_existe).length;

    this.totalValorGeneral = this.preview.reduce(
      (acc, x) => acc + Number(x.valor_calculado ?? 0),
      0
    );

    this.totalValorNuevos = this.preview
      .filter(x => !x.ya_existe)
      .reduce((acc, x) => acc + Number(x.valor_calculado ?? 0), 0);
  }

  // =========================================================
  // ✅ APLICAR / GRABAR
  // =========================================================
  generar(): void {

    if (!this.puedeEditar) {
      return;
    }

    if (!this.preview || this.preview.length === 0) {
      this.mensajesUi.informar('Primero debe ejecutar Preview.');
      return;
    }

    if (!this.form.observacion || !this.form.observacion.trim()) {
      this.mensajesUi.informar('La observación es obligatoria.');
      return;
    }

    const ok = this.mensajesUi.confirmar(
      `¿Aplicar novedad masiva?\n\n` +
      `Concepto: ${this.form.codigoConcepto}\n` +
      `Nuevos: ${this.totalNuevos}\n` +
      `Existentes: ${this.totalExistentes}\n\n` +
      `Esta acción generará las novedades para el período activo.`
    );

    if (!ok) return;

    this.procesando = true;
    this.resultado = null;

    this.api.generarMasivo(this.form).subscribe({
      next: (res) => {
        this.resultado = res;
        this.procesando = false;
        this.limpiarFormulario();

        // ✅ después de aplicar, se puede mantener preview o limpiarlo
        // yo lo dejo visible para auditoría visual:
        // this.preview = [];
        // this.viendoPreview = false;
      },
      error: () => {
        this.procesando = false;
        this.mensajesUi.informar('No se pudo aplicar la novedad masiva.');
      }
    });
  }

  get formularioValido(): boolean {

    if (!this.form.codigoConcepto) return false;

    if (this.requiereCantidad && (!this.form.cantidad || this.form.cantidad <= 0)) {
      return false;
    }

    if (this.valorEditable && (!this.form.valor || this.form.valor <= 0)) {
      return false;
    }

    if (!this.form.observacion || !this.form.observacion.trim()) {
      return false;
    }

    return true;
  }

  volver(): void {
    this.router.navigate(['/nomina/novedades']);
  }

  async exportarPreview(): Promise<void> {

    if (!this.preview || this.preview.length === 0) {
      this.mensajesUi.informar('No hay información para exportar.');
      return;
    }

    // ==================================================
    // 🔥 EXPORTAR SOLO NUEVOS
    // ==================================================
    const nuevos = this.preview.filter(x => !x.ya_existe);

    if (nuevos.length === 0) {
      this.mensajesUi.informar('No hay registros NUEVOS para exportar.');
      return;
    }

    // ==================================================
    // ARMAR DATA PARA EXCEL (SOLO NUEVOS)
    // ==================================================
    const data = nuevos.map(x => ({
      Documento: x.documento,
      Empleado: x.nombre_empleado,
      Cantidad: x.cantidad ?? 0,
      'Salario Base': Number(x.salario_base ?? 0),
      'Valor Calculado': Number(x.valor_calculado ?? 0),
      Estado: 'Nuevo'
    }));

    // Hoja de novedades nuevas, con los tipos numéricos originales.
    const workbook = new Workbook();
    const worksheet = workbook.addWorksheet('Nuevos');
    worksheet.columns = [
      { header: 'Documento', key: 'Documento', width: 15 },
      { header: 'Empleado', key: 'Empleado', width: 35 },
      { header: 'Cantidad', key: 'Cantidad', width: 12 },
      { header: 'Salario Base', key: 'Salario Base', width: 18 },
      { header: 'Valor Calculado', key: 'Valor Calculado', width: 18 },
      { header: 'Estado', key: 'Estado', width: 12 }
    ];
    for (const fila of data) {
      worksheet.addRow(fila);
    }

    // ==================================================
    // NOMBRE DEL ARCHIVO
    // ==================================================
    const concepto = this.conceptos.find(
      c => c.codigoConcepto === this.form.codigoConcepto
    );

    const nombreConcepto = concepto
      ? `${concepto.codigoConcepto}_${concepto.nombreConcepto}`
      : 'Novedad';

    const nombreSeguro = nombreConcepto
      .replace(/[^a-zA-Z0-9_]/g, '_')
      .replace(/_+/g, '_');

    const fecha = new Date().toISOString().substring(0, 10);

    const fileName =
      `preview_novedades_NUEVOS_${nombreSeguro}_${fecha}.xlsx`;

    const contenido = await workbook.xlsx.writeBuffer();
    const blob = new Blob([new Uint8Array(contenido)], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    });
    const url = URL.createObjectURL(blob);
    const enlace = document.createElement('a');
    enlace.href = url;
    enlace.download = fileName;
    document.body.appendChild(enlace);
    try {
      enlace.click();
    } finally {
      enlace.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    }
  }

  private limpiarFormulario(): void {

    this.form = {
      codigoConcepto: '',
      cantidad: 0,
      valor: 0,
      observacion: null
    };

    // reset flags UI
    this.valorEditable = true;
    this.requiereCantidad = false;
    this.esAuxTransporte = false;

    // limpiar preview
    this.preview = [];
    this.viendoPreview = false;

    // limpiar totales
    this.totalContratos = 0;
    this.totalNuevos = 0;
    this.totalExistentes = 0;
    this.totalValorNuevos = 0;
    this.totalValorGeneral = 0;
  }

}
