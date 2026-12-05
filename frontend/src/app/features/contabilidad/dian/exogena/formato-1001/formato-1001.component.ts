import { CommonModule } from '@angular/common';
import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Agencia, Concepto, Solicitud, Resultado, Modalidad, Formato1001Api } from './formato-1001.api';

@Component({
  selector: 'app-formato-1001',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './formato-1001.component.html',
  styleUrl: './formato-1001.component.scss'
})
export class Formato1001Component implements OnInit {
  private readonly api = inject(Formato1001Api);
  private readonly cdr = inject(ChangeDetectorRef);
  private filtroConsultado: Solicitud | null = null;

  agencias: Agencia[] = [];
  conceptos: Concepto[] = [];
  resultado: Resultado | null = null;
  ocupado = false;
  error = '';
  filtro: Solicitud = { idAgencia: 0, anoGravable: new Date().getFullYear() - 1, concepto: 'TODOS' };

  readonly monetarias = [
    { campo: 'PAGO_DEDUCIBLE', titulo: 'Pago deducible' },
    { campo: 'PAGO_NO_DEDUCIBLE', titulo: 'Pago no deducible' },
    { campo: 'IVA_DEDUCIBLE', titulo: 'IVA deducible' },
    { campo: 'IVA_NO_DEDUCIBLE', titulo: 'IVA no deducible' },
    { campo: 'RETENCION_RENTA', titulo: 'Retención renta' },
    { campo: 'RETENCION_RENTA_ASUMIDA', titulo: 'Retención renta asumida' },
    { campo: 'RETENCION_IVA_RESPONSABLES', titulo: 'Retención IVA responsables' },
    { campo: 'RETENCION_IVA_NO_RESIDENTES', titulo: 'Retención IVA no residentes' }
  ];

  readonly identificacion = [
    { campo: 'concepto', titulo: 'Concepto' },
    { campo: 'tipo_documento', titulo: 'Tipo documento DIAN' },
    { campo: 'documento', titulo: 'Documento' },
    { campo: 'primer_apellido', titulo: 'Primer apellido' },
    { campo: 'segundo_apellido', titulo: 'Segundo apellido' },
    { campo: 'primer_nombre', titulo: 'Primer nombre' },
    { campo: 'otros_nombres', titulo: 'Otros nombres' },
    { campo: 'razon_social', titulo: 'Razón social' },
    { campo: 'direccion', titulo: 'Dirección' },
    { campo: 'departamento', titulo: 'Departamento' },
    { campo: 'ciudad', titulo: 'Municipio' },
    { campo: 'pais', titulo: 'País' }
  ];

  get valido(): boolean {
    return this.agencias.length > 0 && this.conceptos.length > 0
      && Number.isInteger(this.filtro.anoGravable)
      && this.filtro.anoGravable >= 2000 && this.filtro.anoGravable <= 9998;
  }

  ngOnInit(): void {
    this.ocupado = true;
    this.api.agencias().subscribe({
      next: agencias => {
        this.agencias = agencias.filter(a => a.id_agencia !== 0);
        this.cargarConceptos();
      },
      error: e => this.fallo(e)
    });
  }

  limpiar(): void {
    this.resultado = null;
    this.filtroConsultado = null;
    this.error = '';
  }

  cargarConceptos(): void {
    this.limpiar();
    this.conceptos = [];
    this.filtro.concepto = 'TODOS';
    if (!Number.isInteger(this.filtro.anoGravable) || this.filtro.anoGravable < 2000 || this.filtro.anoGravable > 9998) {
      this.finalizar();
      return;
    }
    this.ocupado = true;
    this.api.conceptos(this.filtro.anoGravable).subscribe({
      next: conceptos => {
        this.conceptos = conceptos;
        if (!conceptos.length) {
          this.error = 'No existen conceptos configurados para este año gravable.';
        }
        this.finalizar();
      },
      error: e => this.fallo(e)
    });
  }

  consultar(): void {
    if (!this.valido || this.ocupado) {
      return;
    }
    this.limpiar();
    this.ocupado = true;
    const solicitud = { ...this.filtro };
    this.api.consultar(solicitud).subscribe({
      next: resultado => {
        this.resultado = resultado;
        this.filtroConsultado = solicitud;
        this.finalizar();
      },
      error: e => this.fallo(e)
    });
  }

  // Exportación completa con los filtros de la última consulta exitosa.
  exportar(modalidad: Modalidad): void {
    if (!this.filtroConsultado || !this.resultado || this.ocupado) {
      return;
    }
    const solicitud = { ...this.filtroConsultado };
    this.ocupado = true;
    this.error = '';
    this.api.exportar(solicitud, modalidad).subscribe({
      next: respuesta => {
        if (!respuesta.body) {
          this.error = 'El servidor no devolvió el archivo.';
          this.finalizar();
          return;
        }
        const url = URL.createObjectURL(respuesta.body);
        const enlace = document.createElement('a');
        const cabecera = respuesta.headers.get('Content-Disposition') || '';
        const nombre = /filename="?([^";]+)"?/i.exec(cabecera)?.[1];
        enlace.href = url;
        enlace.download = nombre || `DIAN_1001_${solicitud.anoGravable}_${modalidad}.xlsx`;
        enlace.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        this.finalizar();
      },
      error: e => this.fallo(e)
    });
  }

  private finalizar(): void {
    this.ocupado = false;
    this.cdr.markForCheck();
  }

  private async fallo(e: HttpErrorResponse): Promise<void> {
    let detalle = e.error;
    if (detalle instanceof Blob) {
      try {
        detalle = JSON.parse(await detalle.text());
      } catch {
        detalle = null;
      }
    }
    this.error = detalle?.message || detalle?.detail || 'No fue posible completar la operación.';
    this.finalizar();
  }
}
