import { Component, OnInit, inject, ChangeDetectionStrategy, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { firstValueFrom } from 'rxjs';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { ChequesCajaApi } from './cheques-caja.api';
import { ChequesCajaExporterService } from './cheques-caja-exporter.service';
@Component({
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './cheques-caja.component.html',
  styleUrls: ['./cheques-caja.component.scss']
})
export class ChequesCajaComponent implements OnInit {
  private api = inject(ChequesCajaApi);
  private exporter = inject(ChequesCajaExporterService);
  private readonly cdr = inject(ChangeDetectorRef);
  cargandoFiltros = true;
  agencias: any[] = [];
  cajas: any[] = [];
  bancos: any[] = [];
  private catalogoCajas: any[] = [];
  filtros = { agencia: 0, caja: 0, banco: 0, estado: 'RECIBIDO' };
  resultado: any = null;
  consultado: any;
  cargando = false;
  error = '';
  async ngOnInit() {
    try {
      [this.agencias, this.catalogoCajas, this.bancos] = await Promise.all([
        this.api.catalogo('agencias'), this.api.catalogo('cajas'), this.api.catalogo('bancos')
      ]);
      this.actualizarCajas();
    } catch {
      this.error = 'No se pudieron cargar los filtros.';
    } finally {
      this.cargandoFiltros = false;
      this.cdr.detectChanges();
    }
  }
  actualizarCajas() {
    this.resultado = null;
    this.filtros.caja = 0;
    this.cajas = this.catalogoCajas.filter(c => this.filtros.agencia === 0 || c.idAgencia === this.filtros.agencia);
  }
  async buscar() {
    if (this.cargandoFiltros || this.cargando || !this.agencias.length) return;
    this.cargando = true;
    this.resultado = null;
    this.error = '';
    try {
      this.consultado = { ...this.filtros };
      this.resultado = await this.api.consultar(this.consultado);
    } catch { this.error = 'No se pudo consultar el informe.'; }
    finally {
      this.cargando = false;
      this.cdr.detectChanges();
    }
  }
  exportar() {
    if (this.resultado) this.exporter.exportar(this.resultado, this.consultado);
  }
}
