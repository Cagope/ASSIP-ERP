import { Component, inject, OnInit, ChangeDetectorRef, ChangeDetectionStrategy, DestroyRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { ConsultaMasivaApi } from './consulta-masiva.api';
import { AgenciaConsultaMasiva, FiltrosConsultaMasiva, InformeConsultaMasiva } from './consulta-masiva.models';

@Component({
  standalone: true,
  selector: 'app-consulta-masiva',
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './consulta-masiva.component.html',
  styleUrls: ['./consulta-masiva.component.scss'],
  changeDetection: ChangeDetectionStrategy.Eager
})
export class ConsultaMasivaComponent implements OnInit {
  private readonly api = inject(ConsultaMasivaApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly destroyRef = inject(DestroyRef);

  agencias: AgenciaConsultaMasiva[] = [];
  filtros = this.iniciales();
  informe: InformeConsultaMasiva | null = null;
  cargando = false;
  exportando = false;
  error = '';
  pagina = 1;
  readonly limite = 100;

  private iniciales(): FiltrosConsultaMasiva {
    const hoy = new Date();
    const fecha = `${hoy.getFullYear()}-${String(hoy.getMonth() + 1).padStart(2, '0')}-${String(hoy.getDate()).padStart(2, '0')}`;
    return { idAgencia: 0, fechaReferencia: fecha, diasAntiguedad: 365 };
  }

  ngOnInit(): void {
    this.cargando = true;
    this.api.agencias().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: datos => {
        this.agencias = datos;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => this.fallar('No fue posible cargar las agencias.')
    });
  }

  get valido(): boolean {
    return this.agencias.length > 0 && !!this.filtros.fechaReferencia
      && Number.isInteger(this.filtros.diasAntiguedad) && this.filtros.diasAntiguedad >= 0;
  }

  cambiarFiltros(): void {
    this.informe = null;
    this.pagina = 1;
    this.error = '';
  }

  private fallar(mensaje: string): void {
    this.error = mensaje;
    this.cargando = false;
    this.exportando = false;
    this.cdr.detectChanges();
  }

  buscar(): void {
    if (!this.valido || this.cargando || this.exportando) return;
    this.cambiarFiltros();
    this.cargando = true;
    this.api.consultar({ ...this.filtros }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: datos => {
        this.informe = datos;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => this.fallar('No fue posible consultar el informe.')
    });
  }

  limpiar(): void {
    if (this.cargando || this.exportando) return;
    this.filtros = this.iniciales();
    this.cambiarFiltros();
  }

  get paginas(): number {
    return Math.max(1, Math.ceil((this.informe?.detalle.length ?? 0) / this.limite));
  }

  get visibles() {
    return (this.informe?.detalle ?? []).slice((this.pagina - 1) * this.limite, this.pagina * this.limite);
  }

  exportar(): void {
    const r = this.informe;
    if (!r?.detalle.length || this.cargando || this.exportando) return;
    this.exportando = true;
    this.error = '';
    const codigo = r.idAgencia === 0 ? '00' : this.agencias.find(a => a.id === r.idAgencia)?.codigo;
    if (!codigo) {
      this.fallar('No fue posible identificar la agencia.');
      return;
    }
    this.api.excel({ idAgencia: r.idAgencia, fechaReferencia: r.fechaReferencia,
      diasAntiguedad: r.diasAntiguedad }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: archivo => {
        const url = URL.createObjectURL(archivo);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = `SARLAFT_CONSULTA_MASIVA_${r.fechaReferencia.replace(/-/g, '')}_${codigo}.xls`;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
        this.exportando = false;
        this.cdr.detectChanges();
      },
      error: () => this.fallar('No fue posible exportar el informe.')
    });
  }
}
