import { Component, OnInit, inject, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import {
  Agencia, Caja, Filtros, Informe, SobrantesFaltantesInformeApi
} from './sobrantes-faltantes.api';

@Component({
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './sobrantes-faltantes.component.html',
  styleUrls: ['./sobrantes-faltantes.component.scss']
})
export class SobrantesFaltantesInformeComponent implements OnInit {
  private readonly api = inject(SobrantesFaltantesInformeApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private catalogoCajas: Caja[] = [];
  private consultado: Filtros | null = null;
  agencias: Agencia[] = [];
  cajas: Caja[] = [];
  resultado: Informe | null = null;
  cargandoFiltros = true;
  cargando = false;
  exportando = false;
  error = '';
  filtros: Filtros = {
    agencia: 0,
    caja: 0,
    cajero: '',
    tipo: 'TODOS',
    fechaInicial: this.fechaLocal(new Date(new Date().getFullYear(), new Date().getMonth(), 1)),
    fechaFinal: this.fechaLocal(new Date())
  };

  private fechaLocal(fecha: Date): string {
    return `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}-${String(fecha.getDate()).padStart(2, '0')}`;
  }

  get ocupado(): boolean {
    return this.cargandoFiltros || this.cargando || this.exportando;
  }

  async ngOnInit() {
    try {
      [this.agencias, this.catalogoCajas] = await Promise.all([
        this.api.agencias(), this.api.cajas()
      ]);
      this.actualizarCajas();
    } catch {
      this.error = 'No se pudieron cargar los filtros.';
    } finally {
      this.cargandoFiltros = false;
      this.cdr.detectChanges();
    }
  }

  invalidar() {
    this.resultado = null;
    this.consultado = null;
    this.error = '';
  }

  actualizarCajas() {
    this.invalidar();
    this.filtros.caja = 0;
    this.cajas = this.catalogoCajas.filter(c =>
      this.filtros.agencia === 0 || c.idAgencia === this.filtros.agencia
    );
  }

  etiquetaCaja(caja: Caja): string {
    const agencia = this.agencias.find(a => a.idAgencia === caja.idAgencia);
    return `${agencia?.codigoAgencia ?? ''} - ${caja.codigoCaja} - ${caja.nombreCaja}`;
  }

  async buscar() {
    if (this.ocupado || !this.agencias.length) return;
    this.invalidar();
    if (!this.filtros.fechaInicial || !this.filtros.fechaFinal ||
        this.filtros.fechaInicial > this.filtros.fechaFinal) {
      this.error = 'Seleccione un rango de fechas válido.';
      return;
    }
    this.cargando = true;
    try {
      const filtros = { ...this.filtros, cajero: this.filtros.cajero.trim() };
      this.resultado = await this.api.consultar(filtros);
      this.consultado = filtros;
    } catch {
      this.error = 'No se pudo consultar el informe.';
    } finally {
      this.cargando = false;
      this.cdr.detectChanges();
    }
  }

  async exportar(formato: 'excel' | 'pdf') {
    if (this.ocupado || !this.consultado || !this.resultado?.filas.length) return;
    this.exportando = true;
    this.error = '';
    try {
      const archivo = await this.api.exportar(this.consultado, formato);
      const url = URL.createObjectURL(archivo);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `sobrantes_faltantes.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch {
      this.error = 'No se pudo exportar el informe.';
    } finally {
      this.exportando = false;
      this.cdr.detectChanges();
    }
  }
}
