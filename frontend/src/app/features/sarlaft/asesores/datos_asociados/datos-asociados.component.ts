import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, Subscription, timeout } from 'rxjs';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { AgenciaAsesoresDTO, DatosAsociadosApi } from './datos-asociados.api';

@Component({
  selector: 'app-datos-asociados',
  standalone: true,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './datos-asociados.component.html',
  styleUrls: ['./datos-asociados.component.scss']
})
export class DatosAsociadosComponent implements OnInit {
  private readonly api = inject(DatosAsociadosApi);

  fecha = '';
  fechaMaxima = this.fechaHoy();
  idAgencia: number | null = null;
  agencias: AgenciaAsesoresDTO[] = [];
  cargandoAgencias = false;
  agenciasCargadas = false;
  exportando = false;
  private exportacionActual?: Subscription;
  error = '';

  ngOnInit(): void {
    if (this.fechaValida) {
      this.cargarAgencias();
    }
  }

  get fechaValida(): boolean {
    return !!this.fecha && this.fecha <= this.fechaHoy();
  }

  alCambiarFecha(): void {
    this.idAgencia = null;
    this.error = '';
    if (this.fechaValida) {
      this.cargarAgencias();
    }
  }

  private cargarAgencias(): void {
    if (this.agenciasCargadas || this.cargandoAgencias) {
      return;
    }
    this.cargandoAgencias = true;
    this.api.agencias().pipe(
      finalize(() => { this.cargandoAgencias = false; })
    ).subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.agenciasCargadas = true;
        if (!agencias.length) {
          this.error = 'No se encontraron agencias autorizadas.';
        }
      },
      error: () => {
        this.error = 'No fue posible cargar las agencias autorizadas.';
      }
    });
  }

  limpiar(): void {
    // Permite recuperar el formulario incluso si la descarga queda pendiente.
    this.exportacionActual?.unsubscribe();
    this.exportacionActual = undefined;
    this.exportando = false;
    this.fecha = '';
    this.idAgencia = null;
    this.error = '';
  }

  exportar(): void {
    this.error = '';
    if (!this.fechaValida) {
      this.error = 'Seleccione una fecha de corte válida.';
      return;
    }
    if (this.exportando || this.cargandoAgencias || !this.agenciasCargadas || !this.agencias.length) {
      return;
    }

    const fechaConsulta = this.fecha;
    const agenciaConsulta = this.idAgencia;
    this.exportando = true;
    this.exportacionActual = this.api.exportar(fechaConsulta, agenciaConsulta).pipe(
      timeout(90000),
      finalize(() => {
        this.exportando = false;
        this.exportacionActual = undefined;
      })
    ).subscribe({
      next: response => {
        const blob = response.body;
        if (!blob || blob.size === 0) {
          this.error = 'El servidor devolvió un archivo vacío.';
          return;
        }
        const archivo = `SARLAFT_DATOS_ASOCIADOS_${agenciaConsulta ?? 'TODAS'}_${fechaConsulta.replace(/-/g, '')}.xlsx`;
        const url = URL.createObjectURL(blob);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = archivo;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: (err) => {
        this.error = err?.name === 'TimeoutError'
          ? 'La generación del Excel superó 90 segundos. Puede intentar nuevamente.'
          : 'No fue posible generar el Excel. Verifique los filtros y permisos.';
      }
    });
  }

  private fechaHoy(): string {
    const hoy = new Date();
    const anio = hoy.getFullYear();
    const mes = String(hoy.getMonth() + 1).padStart(2, '0');
    const dia = String(hoy.getDate()).padStart(2, '0');
    return `${anio}-${mes}-${dia}`;
  }
}
