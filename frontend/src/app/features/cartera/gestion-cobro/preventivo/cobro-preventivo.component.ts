import { Component, inject, DestroyRef, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, timeout } from 'rxjs';
import { CobroPreventivoApi } from './cobro-preventivo.api';
import { Agencia, Resultado, ResultadoRegistro } from './cobro-preventivo.models';

import { SessionService } from '../../../../core/auth/session.service';

@Component({
  selector: 'app-cobro-preventivo',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './cobro-preventivo.component.html',
  styleUrls: ['./cobro-preventivo.component.scss']
})
export class CobroPreventivoComponent {
  private readonly api = inject(CobroPreventivoApi);
  private readonly destroy = inject(DestroyRef);
  private readonly cdr = inject(ChangeDetectorRef);

  private readonly session = inject(SessionService);

  confirmandoRegistro = false;
  registro: ResultadoRegistro | null = null;

  get puedeRegistrar(): boolean {
    return this.session.getPermisos().includes('CARTERA_GESTION_COBRO_EDIT');
  }

  agencias: Agencia[] = [];
  agencia: number | null = null;
  desde = '';
  hasta = '';
  resultado: Resultado | null = null;
  cargando = false;
  ocupado = false;
  error = '';

  get cantidadCreditos(): number {
    return this.resultado?.detalle.filter(fila => fila['calidad'] === 'TITULAR').length ?? 0;
  }

  get cantidadCodeudores(): number {
    return this.resultado?.detalle.filter(fila => fila['calidad'] === 'CODEUDOR').length ?? 0;
  }

  constructor() {
    this.cargarAgencias();
  }

  cargarAgencias(): void {
    this.cargando = true;
    this.error = '';
    this.api.agencias().pipe(
      timeout(30000),
      takeUntilDestroyed(this.destroy),
      finalize(() => {
        this.cargando = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: agencias => {
        this.agencias = agencias;
        if (agencias.length === 1) {
          this.agencia = agencias[0].id_agencia;
        }
        if (!agencias.length) {
          this.error = 'No hay agencias autorizadas.';
        }
      },
      error: e => {
        this.error = e.error?.message || e.error?.mensaje || 'No fue posible cargar las agencias.';
      }
    });
  }

  invalidar(): void {
    this.resultado = null;
    this.registro = null;
    this.confirmandoRegistro = false;
    this.error = '';
  }

  limpiar(): void {
    this.desde = '';
    this.hasta = '';
    this.invalidar();
  }

  consultar(): void {
    if (this.agencia === null || !this.desde || !this.hasta || this.ocupado) {
      return;
    }
    this.invalidar();
    if (this.hasta < this.desde) {
      this.error = 'La fecha final debe ser igual o posterior a la inicial.';
      return;
    }
    this.ocupado = true;
    this.api.consultar(this.desde, this.hasta, this.agencia).pipe(
      timeout(120000),
      takeUntilDestroyed(this.destroy),
      finalize(() => {
        this.ocupado = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: resultado => {
        this.resultado = resultado;
      },
      error: e => {
        this.error = e.error?.message || e.error?.mensaje || 'No fue posible consultar las cuotas.';
      }
    });
  }
  exportar(): void {
    if (this.agencia === null || !this.resultado?.detalle.length || this.ocupado) {
      return;
    }
    const agencia = this.agencias.find(a => a.id_agencia === this.agencia);
    const nombre = `CUOTAS_A_VENCER_${agencia?.codigo_agencia ?? ''}_${this.desde}_${this.hasta}.xlsx`;
    this.ocupado = true;
    this.error = '';
    this.api.exportar(this.desde, this.hasta, this.agencia).pipe(
      timeout(120000),
      takeUntilDestroyed(this.destroy),
      finalize(() => {
        this.ocupado = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: archivo => {
        const url = URL.createObjectURL(archivo);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = nombre;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: () => {
        this.error = 'No fue posible exportar las cuotas a Excel.';
      }
    });
  }

  solicitarRegistro(): void {
    if (this.puedeRegistrar && this.cantidadCreditos > 0 && !this.ocupado) {
      this.confirmandoRegistro = true;
    }
  }

  registrar(): void {
    if (!this.confirmandoRegistro || !this.puedeRegistrar ||
        this.agencia === null || !this.cantidadCreditos || this.ocupado) {
      return;
    }

    this.confirmandoRegistro = false;
    this.registro = null;
    this.error = '';
    this.ocupado = true;

    this.api.registrar(this.desde, this.hasta, this.agencia).pipe(
      takeUntilDestroyed(this.destroy),
      finalize(() => {
        this.ocupado = false;
        this.cdr.markForCheck();
      })
    ).subscribe({
      next: registro => {
        this.registro = registro;
      },
      error: e => {
        this.error = e.error?.message || e.error?.mensaje ||
          'No se pudo confirmar el registro. Verifique las gestiones antes de reintentar.';
      }
    });
  }
}
