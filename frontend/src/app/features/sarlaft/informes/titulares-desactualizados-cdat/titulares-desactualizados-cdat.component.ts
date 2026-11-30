import { Component, inject, ChangeDetectorRef, ChangeDetectionStrategy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { HeaderActionsComponent } from '../../../../shared/header-actions/header-actions.component';
import { ExcelExportService } from '../../../../shared/services/excel-export.service';
import { TitularesDesactualizadosCdatApi } from './titulares-desactualizados-cdat.api';
import { TitularCdat, AgenciaCdat } from './titulares-desactualizados-cdat.models';

@Component({
  standalone: true,
  changeDetection: ChangeDetectionStrategy.Eager,
  selector: 'app-titulares-desactualizados-cdat',
  imports: [CommonModule, FormsModule, HeaderActionsComponent],
  templateUrl: './titulares-desactualizados-cdat.component.html',
  styleUrls: ['./titulares-desactualizados-cdat.component.scss']
})
export class TitularesDesactualizadosCdatComponent {
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly api = inject(TitularesDesactualizadosCdatApi);
  private readonly excel = inject(ExcelExportService);
  readonly estados = ['ACTUALIZADO', 'DESACTUALIZADO', 'SIN_FECHA', 'FECHA_FUTURA'];
  filtros = { idAgencia: 0, estado: 'TODOS', fechaCorte: this.hoy() };
  agencias: AgenciaCdat[] = [];
  cargandoAgencias = true;
  errorAgencias = '';

  ngOnInit(): void {
    this.api.agencias().subscribe({
      next: datos => {
        this.agencias = datos;
        this.cargandoAgencias = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.errorAgencias = 'No fue posible cargar las agencias.';
        this.cargandoAgencias = false;
        this.cdr.detectChanges();
      }
    });
  }
  aplicado = { ...this.filtros };
  registros: TitularCdat[] = [];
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
    if (this.cargando || this.cargandoAgencias || this.errorAgencias) return;
    this.error = '';
    this.cargando = true;
    this.consultado = false;
    this.registros = [];
    this.pagina = 1;
    this.aplicado = { ...this.filtros, fechaCorte: this.hoy() };
    this.api.consultar({ idAgencia: this.aplicado.idAgencia, estado: this.aplicado.estado }).subscribe({
      next: datos => {
        this.registros = datos || [];
        this.consultado = true;
        this.cargando = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.error = 'Error al consultar titulares de CDAT.';
        this.cargando = false;
        this.cdr.detectChanges();
      }
    });
  }

  limpiar(): void {
    if (this.cargando) return;
    this.filtros = { idAgencia: 0, estado: 'TODOS', fechaCorte: this.hoy() };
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
      .reduce((s, r) => s + Number(r.saldoCdat || 0), 0);
  }

  get cdats(): number {
    return this.registros.reduce((s, r) => s + Number(r.cantidadCdats || 0), 0);
  }

  get paginas(): number {
    return Math.max(1, Math.ceil(this.registros.length / this.limite));
  }

  get visibles(): TitularCdat[] {
    return this.registros.slice((this.pagina - 1) * this.limite, this.pagina * this.limite);
  }

  exportar(): void {
    if (!this.consultado || !this.registros.length || this.cargando) return;
    const siNo = (v: boolean) => v == null ? '' : v ? 'SI' : 'NO';
    this.excel.exportar({
      nombreArchivo: `titulares_desactualizados_cdat_${this.aplicado.fechaCorte}.xlsx`,
      hojas: [{
        nombreHoja: 'CDAT',
        titulo: 'CONTROL DE ACTUALIZACIÓN DE DATOS - CDAT',
        filtros: [['Agencia', this.aplicado.idAgencia === 0 ? 'TODAS AUTORIZADAS' : (this.agencias.find(a => a.id === this.aplicado.idAgencia)?.codigo || '')], ['Fecha corte', this.aplicado.fechaCorte], ['Estado', this.aplicado.estado || 'TODOS']],
        columnas: ['Agencia', 'Documento', 'Nombre', 'CDAT', 'Saldo CDAT', 'Fecha actualización', 'Días', 'Estado', 'Teléfono', 'Celular 1', 'Celular 2', 'Correo', 'Zona', 'Subzona', 'Recibe llamadas', 'Recibe MSM', 'Recibe emails', 'Recibe cartas', 'Recibe redes sociales'],
        filas: this.registros.map(r => [r.agencia || '', r.documento || '', r.nombreCompleto || '', Number(r.cantidadCdats || 0), Number(r.saldoCdat || 0), r.fechaActualizacion || '', r.diasDesactualizado ?? '', r.estado, r.telefono || '', r.celularUno || '', r.celularDos || '', r.correoPersonal || '', r.nombreZona || '', r.nombreSubZona || '', siNo(r.recibeLlamadas), siNo(r.recibeMsm), siNo(r.recibeEmails), siNo(r.recibeCartas), siNo(r.recibeRedesSociales)]),
        anchos: [14, 18, 42, 12, 20, 20, 12, 20, 18, 18, 18, 34, 22, 22, 18, 18, 18, 18, 22]
      }]
    });
  }
}
