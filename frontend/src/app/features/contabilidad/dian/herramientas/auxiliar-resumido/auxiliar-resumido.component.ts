import { CommonModule } from '@angular/common';
import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import {
  Agencia,
  Solicitud,
  Fila,
  Resultado,
  AuxiliarResumidoApi
} from './auxiliar-resumido.api';

@Component({
  selector: 'app-auxiliar-resumido',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './auxiliar-resumido.component.html',
  styleUrl: './auxiliar-resumido.component.scss'
})
export class AuxiliarResumidoComponent implements OnInit {
  private readonly api = inject(AuxiliarResumidoApi);
  private readonly cdr = inject(ChangeDetectorRef);
  private filtroConsultado: Solicitud | null = null;

  agencias: Agencia[] = [];
  resultado: Resultado | null = null;
  ocupado = false;
  error = '';

  filtro: Solicitud = {
    modalidad: 'RESUMIDO',
    idAgencia: 0,
    desde: `${new Date().getFullYear() - 1}-01-01`,
    hasta: `${new Date().getFullYear() - 1}-12-31`,
    cuentaDesde: '',
    cuentaHasta: '',
    documento: ''
  };

  private readonly columnasResumido: { campo: keyof Fila; titulo: string; formato: string }[] = [
    { campo: 'cuenta', titulo: 'CUENTA CONTABLE', formato: '' },
    { campo: 'nombreCuenta', titulo: 'NOMBRE CUENTA', formato: '' },
    { campo: 'naturaleza', titulo: 'NATURALEZA', formato: '' },
    { campo: 'tipoDocumento', titulo: 'TIPO DOCUMENTO DIAN', formato: '' },
    { campo: 'documento', titulo: 'DOCUMENTO', formato: '' },
    { campo: 'dv', titulo: 'DV', formato: '' },
    { campo: 'primerApellido', titulo: 'PRIMER APELLIDO', formato: '' },
    { campo: 'segundoApellido', titulo: 'SEGUNDO APELLIDO', formato: '' },
    { campo: 'primerNombre', titulo: 'PRIMER NOMBRE', formato: '' },
    { campo: 'segundoNombre', titulo: 'SEGUNDO NOMBRE', formato: '' },
    { campo: 'razonSocial', titulo: 'RAZÓN SOCIAL', formato: '' },
    { campo: 'direccion', titulo: 'DIRECCIÓN', formato: '' },
    { campo: 'departamento', titulo: 'DEPARTAMENTO', formato: '' },
    { campo: 'ciudad', titulo: 'CIUDAD', formato: '' },
    { campo: 'pais', titulo: 'PAÍS', formato: '' },
    { campo: 'totalDebitos', titulo: 'TOTAL DÉBITOS', formato: '1.2-2' },
    { campo: 'totalCreditos', titulo: 'TOTAL CRÉDITOS', formato: '1.2-2' },
    { campo: 'movimientoNeto', titulo: 'MOVIMIENTO NETO', formato: '1.2-2' },
    { campo: 'cantidadMovimientos', titulo: 'CANTIDAD MOVIMIENTOS', formato: '1.0-0' },
  ];

  get columnas(): { campo: keyof Fila; titulo: string; formato: string }[] {
    if (this.filtro.modalidad === 'RESUMIDO') {
      return this.columnasResumido;
    }

    return [
      ...this.columnasResumido.slice(0, 15),
      { campo: 'totalDebitos', titulo: 'DÉBITO', formato: '1.2-2' },
      { campo: 'totalCreditos', titulo: 'CRÉDITO', formato: '1.2-2' },
      { campo: 'movimientoNeto', titulo: 'MOVIMIENTO NETO', formato: '1.2-2' },
      { campo: 'agencia', titulo: 'AGENCIA', formato: '' },
      { campo: 'fecha', titulo: 'FECHA', formato: '' },
      { campo: 'tipoComprobante', titulo: 'TIPO COMPROBANTE', formato: '' },
      { campo: 'numeroComprobante', titulo: 'NÚMERO COMPROBANTE', formato: '' },
      { campo: 'detalleMovimiento', titulo: 'DETALLE MOVIMIENTO', formato: '' }
    ];
  }

  get valido(): boolean {
    return this.agencias.length > 0
      && !!this.filtro.desde
      && !!this.filtro.hasta
      && this.filtro.desde <= this.filtro.hasta
      && (!this.filtro.cuentaDesde || !this.filtro.cuentaHasta
        || this.filtro.cuentaDesde <= this.filtro.cuentaHasta);
  }

  ngOnInit(): void {
    this.ocupado = true;
    this.api.agencias().subscribe({
      next: agencias => {
        this.agencias = agencias.filter(a => a.id_agencia !== 0);
        this.finalizar();
      },
      error: e => this.fallo(e)
    });
  }

  // Cualquier cambio invalida la consulta anterior y su exportación.
  limpiar(): void {
    this.resultado = null;
    this.filtroConsultado = null;
    this.error = '';
  }

  consultar(): void {
    if (!this.valido || this.ocupado) {
      return;
    }

    this.limpiar();
    this.ocupado = true;
    const solicitud = {
      ...this.filtro,
      cuentaDesde: this.filtro.cuentaDesde.trim(),
      cuentaHasta: this.filtro.cuentaHasta.trim(),
      documento: this.filtro.documento.trim()
    };

    this.api.consultar(solicitud).subscribe({
      next: resultado => {
        this.resultado = resultado;
        this.filtroConsultado = solicitud;
        this.finalizar();
      },
      error: e => this.fallo(e)
    });
  }

  // El backend vuelve a consultar todos los registros con los mismos filtros.
  exportar(): void {
    if (!this.filtroConsultado || !this.resultado?.totales.registros || this.ocupado) {
      return;
    }

    const solicitud = { ...this.filtroConsultado };
    this.ocupado = true;
    this.error = '';

    this.api.exportar(solicitud).subscribe({
      next: archivo => {
        const url = URL.createObjectURL(archivo);
        const enlace = document.createElement('a');
        enlace.href = url;
        const codigo = solicitud.idAgencia === 0
          ? '00'
          : this.agencias.find(a => a.id_agencia === solicitud.idAgencia)?.codigo_agencia.trim();
        const desde = solicitud.desde.replace(/-/g, '');
        const hasta = solicitud.hasta.replace(/-/g, '');
        enlace.download = `DIAN_AUXILIAR_${solicitud.modalidad}_AG${codigo}_${desde}_${hasta}.xlsx`;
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

    this.error = detalle?.message || detalle?.detail
      || 'No fue posible completar la operación.';
    this.finalizar();
  }
}
