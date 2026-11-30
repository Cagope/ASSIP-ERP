import { Component, inject, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { ExcelExportService } from '../../../../shared/services/excel-export.service';
import { AsociadosDesactualizadosCarteraApi } from './asociados-desactualizados-cartera.api';
import { AsociadoCartera } from './asociados-desactualizados-cartera.models';

@Component({
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-asociados-desactualizados-cartera',
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './asociados-desactualizados-cartera.component.html',
  styleUrls: ['./asociados-desactualizados-cartera.component.scss']
})
export class AsociadosDesactualizadosCarteraComponent {
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly api = inject(AsociadosDesactualizadosCarteraApi);
  private readonly excel = inject(ExcelExportService);
  readonly estados = ['ACTUALIZADO', 'DESACTUALIZADO', 'SIN_FECHA', 'SIN_HISTORIAL'];
  filtros = { estado: '', fechaCorte: this.hoy() };
  aplicado = { ...this.filtros };
  registros: AsociadoCartera[] = [];
  cargando = false;
  consultado = false;
  error = '';
  pagina = 1;
  readonly limite = 100;

  private hoy(): string {
    const d = new Date();
    return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;
  }

  buscar(): void {
    if (this.cargando) return;
    this.error = '';
    this.cargando = true;
    this.consultado = false;
    this.registros = [];
    this.pagina = 1;
    this.aplicado = { ...this.filtros, fechaCorte: this.hoy() };
    this.api.consultar(this.aplicado).subscribe({
      next: datos => {
        this.registros = datos || [];
        this.consultado = true;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.error = 'Error al consultar asociados de cartera.';
        this.cargando = false;
        this.cdr.detectChanges();
      }
    });
  }

  limpiar(): void {
    if (this.cargando) return;
    this.filtros = { estado: '', fechaCorte: this.hoy() };
    this.registros = [];
    this.consultado = false;
    this.error = '';
    this.pagina = 1;
  }

  cantidad(estado: string): number {
    return this.registros.filter(r => r.estado === estado).length;
  }

  saldo(estado?: string): number {
    return this.registros.filter(r => !estado || r.estado === estado)
      .reduce((s, r) => s + Number(r.saldoCartera || 0), 0);
  }

  get creditos(): number {
    return this.registros.reduce((s, r) => s + Number(r.cantidadCreditos || 0), 0);
  }

  get paginas(): number {
    return Math.max(1, Math.ceil(this.registros.length / this.limite));
  }

  get visibles(): AsociadoCartera[] {
    return this.registros.slice((this.pagina - 1) * this.limite, this.pagina * this.limite);
  }

  exportar(): void {
    if (!this.consultado || !this.registros.length || this.cargando) return;
    const siNo = (v: boolean) => v == null ? '' : v ? 'SI' : 'NO';
    this.excel.exportar({
      nombreArchivo: `asociados_desactualizados_cartera_${this.aplicado.fechaCorte}.xlsx`,
      hojas: [{
        nombreHoja: 'Cartera',
        titulo: 'CONTROL DE ACTUALIZACIÓN DE DATOS - CARTERA',
        filtros: [['Fecha corte', this.aplicado.fechaCorte], ['Estado', this.aplicado.estado || 'TODOS']],
        columnas: ['Documento', 'Nombre', 'Créditos', 'Saldo cartera', 'Fecha actualización', 'Días', 'Estado', 'Teléfono', 'Celular 1', 'Celular 2', 'Correo', 'Zona', 'Subzona', 'Recibe llamadas', 'Recibe MSM', 'Recibe emails', 'Recibe cartas', 'Recibe redes sociales'],
        filas: this.registros.map(r => [r.documento || '', r.nombreCompleto || '', Number(r.cantidadCreditos || 0), Number(r.saldoCartera || 0), r.fechaActualizacion || '', r.diasDesactualizado ?? '', r.estado, r.telefono || '', r.celularUno || '', r.celularDos || '', r.correoPersonal || '', r.nombreZona || '', r.nombreSubZona || '', siNo(r.recibeLlamadas), siNo(r.recibeMsm), siNo(r.recibeEmails), siNo(r.recibeCartas), siNo(r.recibeRedesSociales)]),
        anchos: [18, 42, 12, 20, 20, 12, 20, 18, 18, 18, 34, 22, 22, 18, 18, 18, 18, 22]
      }]
    });
  }
}
