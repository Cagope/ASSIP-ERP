import { Component, OnInit, inject, ChangeDetectorRef, ChangeDetectionStrategy, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { finalize, take, timeout } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { PlantaPersonalApi, FiltrosPlanta, InformePlanta, AgenciaPlanta, CatalogosPlanta } from './planta-personal.api';

@Component({
  selector: 'app-planta-personal',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, FormsModule],
  templateUrl: './planta-personal.component.html',
  styleUrl: './planta-personal.component.scss'
})
export class PlantaPersonalComponent implements OnInit {
  private readonly api = inject(PlantaPersonalApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);
  filtrosListos = false;

  agencias: AgenciaPlanta[] = [];
  cargos: CatalogosPlanta['cargos'] = [];
  secciones: CatalogosPlanta['secciones'] = [];
  tipos: CatalogosPlanta['tipos'] = [];
  filtros = this.iniciales();
  resultado: InformePlanta | null = null;
  private consultados: FiltrosPlanta | null = null;
  cargando = false;
  exportando = false;
  preparando = true;
  error = '';

  ngOnInit(): void {
    this.cargarFiltros();
  }

  cargarFiltros(): void {
    this.preparando = true;
    this.filtrosListos = false;
    this.error = '';
    this.api.filtros().pipe(
      timeout(15000),
      take(1),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.preparando = false;
        if (!this.filtrosListos && !this.error && !this.destroyRef.destroyed) {
          this.error = 'No se recibió información de los filtros.';
        }
        this.actualizarVista();
      })
    ).subscribe({
      next: datos => {
        this.agencias = datos.agencias;
        this.cargos = datos.cargos;
        this.secciones = datos.secciones;
        this.tipos = datos.tipos;
        this.filtrosListos = true;
        this.preparando = false;
        this.actualizarVista();
      },
      error: err => {
        this.error = this.mensajeError('cargar los filtros', err);
        this.preparando = false;
        this.actualizarVista();
      }
    });
  }

  private iniciales(): FiltrosPlanta {
    return { idAgencia: 0, idSeccion: 0, idCargo: 0, idTipoContrato: 0, estado: 'ACTIVOS' };
  }

  limpiar(): void {
    this.filtros = this.iniciales();
    this.resultado = null;
    this.consultados = null;
    this.error = '';
  }

  consultar(): void {
    if (this.preparando || this.cargando || this.exportando || !this.filtrosListos) return;
    const filtros = { ...this.filtros };
    this.cargando = true;
    this.error = '';
    this.resultado = null;
    this.consultados = null;
    this.api.consultar(filtros).pipe(
      timeout(30000),
      take(1),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.cargando = false;
        this.actualizarVista();
      })
    ).subscribe({
      next: datos => {
        this.resultado = datos;
        this.consultados = filtros;
      },
      error: err => this.error = this.mensajeError('consultar la planta de personal', err)
    });
  }

  // Exportar los filtros de la última consulta exitosa, no los cambios sin consultar.
  exportar(): void {
    if (!this.consultados || this.cargando || this.exportando || this.preparando) return;
    this.exportando = true;
    this.error = '';
    this.api.excel(this.consultados).pipe(
      timeout(60000),
      take(1),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        this.exportando = false;
        this.actualizarVista();
      })
    ).subscribe({
      next: archivo => {
        const url = URL.createObjectURL(archivo);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = 'planta_personal.xlsx';
        enlace.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: err => this.error = this.mensajeError('exportar el informe', err)
    });
  }

  // Actualizar la vista al finalizar cada operación, como en Límites de efectivo.
  private actualizarVista(): void {
    if (!this.destroyRef.destroyed) {
      this.cdr.detectChanges();
    }
  }

  private mensajeError(accion: string, err: { name?: string; status?: number }): string {
    if (err.name === 'TimeoutError') {
      return `Se agotó el tiempo de espera al ${accion}. Revise la conexión y el backend.`;
    }
    return `No fue posible ${accion} (HTTP ${err.status ?? 'desconocido'}).`;
  }

  antiguedad(meses: number | null): string {
    return meses === null ? '—' : `${Math.floor(meses / 12)} a. ${meses % 12} m.`;
  }
}
