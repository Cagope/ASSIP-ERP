import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import {
  AgenciaInforme,
  ConvenioInforme,
  MovimientosRecaudosConveniosApi,
  MovimientosRecaudosConveniosPreview,
  MovimientosRecaudosConveniosRequest
} from './movimientos-recaudos-convenios.api';

@Component({
  selector: 'app-movimientos-recaudos-convenios',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './movimientos-recaudos-convenios.component.html',
  styleUrls: ['./movimientos-recaudos-convenios.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class MovimientosRecaudosConveniosComponent implements OnInit {
  private readonly api = inject(MovimientosRecaudosConveniosApi);

  agencias: AgenciaInforme[] = [];
  convenios: ConvenioInforme[] = [];
  idAgencia: number | null = null;
  idConvenio: number | null = null;
  fechaDesde = new Date().toISOString().slice(0, 10);
  fechaHasta = new Date().toISOString().slice(0, 10);
  resultado: MovimientosRecaudosConveniosPreview | null = null;
  cargando = false;
  consultando = false;
  exportando = false;
  error = '';
  mensaje = '';

  ngOnInit(): void {
    this.cargando = true;
    this.api.agencias().pipe(finalize(() => this.cargando = false)).subscribe({
      next: data => {
        this.agencias = data;
        if (data.length === 1) {
          this.idAgencia = data[0].idAgencia;
          this.cambiarAgencia();
        }
      },
      error: err => this.error = err?.error?.message || 'No fue posible cargar las agencias autorizadas.'
    });
  }

  cambiarAgencia(): void {
    this.idConvenio = null;
    this.convenios = [];
    this.resultado = null;
    if (this.idAgencia == null) return;
    this.api.convenios(this.idAgencia).subscribe({
      next: data => this.convenios = data,
      error: err => this.error = err?.error?.message || 'No fue posible cargar los convenios.'
    });
  }

  consultar(): void {
    this.error = '';
    this.mensaje = '';
    this.resultado = null;
    if (this.idAgencia == null || !this.fechaDesde || !this.fechaHasta) {
      this.error = 'Seleccione agencia y rango de fechas.';
      return;
    }
    if (this.fechaDesde > this.fechaHasta) {
      this.error = 'La fecha desde no puede ser posterior a la fecha hasta.';
      return;
    }
    const request: MovimientosRecaudosConveniosRequest = {
      idAgencia: this.idAgencia,
      fechaDesde: this.fechaDesde,
      fechaHasta: this.fechaHasta,
      ...(this.idConvenio == null ? {} : { idConvenio: this.idConvenio })
    };
    this.consultando = true;
    this.api.consultar(request).pipe(finalize(() => this.consultando = false)).subscribe({
      next: data => {
        this.resultado = data;
        this.mensaje = data.items.length ? 'Consulta realizada correctamente.' : 'No se encontraron recaudos en el período.';
      },
      error: err => this.error = err?.error?.message || 'No fue posible consultar los recaudos.'
    });
  }

  exportarExcel(): void {
    if (!this.resultado || this.idAgencia == null || this.exportando) return;
    this.error = '';
    const request: MovimientosRecaudosConveniosRequest = {
      idAgencia: this.idAgencia,
      fechaDesde: this.fechaDesde,
      fechaHasta: this.fechaHasta,
      ...(this.idConvenio == null ? {} : { idConvenio: this.idConvenio })
    };
    this.exportando = true;
    this.api.exportarExcel(request).pipe(finalize(() => this.exportando = false)).subscribe({
      next: archivo => {
        const url = URL.createObjectURL(archivo);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = `movimientos_recaudos_convenios_${this.fechaDesde}_${this.fechaHasta}.xlsx`;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        URL.revokeObjectURL(url);
      },
      error: err => this.error = 'No fue posible exportar el informe a Excel.'
    });
  }

  totalPreview(): number {
    return Number(this.resultado?.valorTotal || 0);
  }
}
