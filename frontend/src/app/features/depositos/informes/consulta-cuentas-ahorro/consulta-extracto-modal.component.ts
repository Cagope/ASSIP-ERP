import {
  Component,
  Input,
  Output,
  EventEmitter,
  inject,
  OnChanges,
  SimpleChanges,
  HostListener,
  ChangeDetectionStrategy
} from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ExtractoCuentaApi, ExtractoCuentaResponse, ExtractoCuentaRequest } from '../extracto-cuenta/extracto-cuenta.api';
import { ExtractoCuentaExporterService } from '../extracto-cuenta/extracto-cuenta-exporter.service';

@Component({
  selector: 'app-extracto-modal',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './extracto-modal.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./consulta-extracto-modal.component.scss']
})
export class ExtractoModalComponent implements OnChanges {
  @Input() idCuentaAhorro!: number;
  @Input() idAgencia!: number;
  @Input() formaAhorro!: number;
  @Input() codigoCuenta!: string;
  @Input() asociado: any = null;
  @Input() visible = false;
  @Output() cerrar = new EventEmitter<void>();

  private readonly api = inject(ExtractoCuentaApi);
  private readonly exporter = inject(ExtractoCuentaExporterService);
  private resultado: ExtractoCuentaResponse | null = null;
  private solicitud: ExtractoCuentaRequest | null = null;

  fechaInicial = '';
  fechaFinal = '';
  cargando = false;
  movimientos: any[] = [];
  resumen: any | null = null;
  hoy = new Date();

  @HostListener('document:keydown.escape')
  onEsc(): void {
    if (this.visible) this.onCerrar();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['visible']?.currentValue === true) {
      this.movimientos = [];
      this.resumen = null;
      this.resultado = null;
      this.solicitud = null;
      const hoy = new Date();
      const inicioMes = new Date(hoy.getFullYear(), hoy.getMonth(), 1);
      this.fechaInicial = this.toISODate(inicioMes);
      this.fechaFinal = this.toISODate(hoy);
    }
  }

  onCerrar(): void {
    this.cerrar.emit();
    this.cargando = false;
  }

  async consultar(): Promise<void> {
    if (!this.idCuentaAhorro) {
      console.warn('⚠️ Faltan parámetros clave para consultar el extracto.');
      alert('No se identificó la cuenta seleccionada.');
      return;
    }

    if (!this.fechaInicial || !this.fechaFinal) {
      alert('Debe seleccionar ambas fechas.');
      return;
    }

    if (this.fechaInicial > this.fechaFinal) {
      alert('La fecha inicial no puede ser mayor que la final.');
      return;
    }

    this.cargando = true;
    this.movimientos = [];
    this.resumen = null;

    try {
      const solicitud = {
        idCuentaAhorro: Number(this.idCuentaAhorro),
        fechaInicial: this.fechaInicial,
        fechaFinal: this.fechaFinal
      };
      const res = await this.api.consultar(solicitud);
      this.resultado = res;
      this.solicitud = solicitud;
      this.resumen = res.resumen;
      this.movimientos = (res.movimientos || []).map(m => ({
        fecha_movimiento: m.fechaMovimiento,
        tipo_movimiento: m.tipoMovimiento,
        descripcion_movimiento: m.descripcionMovimiento,
        tipo_comprobante: m.tipoComprobante,
        numero_comprobante: m.numeroComprobante,
        valor_debito: m.debito,
        valor_credito: m.credito,
        saldo_resultante: m.saldo
      }));
    } catch (err) {
      console.error('❌ Error al consultar extracto:', err);
      alert('No se pudo obtener el extracto.');
    } finally {
      this.cargando = false;
    }
  }

  private toISODate(d: Date): string {
    const yyyy = d.getFullYear();
    const mm = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  generandoPdf = false;

  get consultaVigente(): boolean {
    return !!this.solicitud && this.solicitud.idCuentaAhorro === Number(this.idCuentaAhorro)
      && this.solicitud.fechaInicial === this.fechaInicial
      && this.solicitud.fechaFinal === this.fechaFinal;
  }

  exportar(): void {
    if (!this.consultaVigente || !this.resultado || !this.solicitud) return;
    this.exporter.exportarExcel(this.resultado.resumen, this.resultado.movimientos,
      this.solicitud.fechaInicial, this.solicitud.fechaFinal);
  }

  async generarPdf(): Promise<void> {
    if (!this.consultaVigente || !this.solicitud || this.generandoPdf || this.cargando) return;
    this.generandoPdf = true;
    try {
      const pdf = await this.api.generarPdf(this.solicitud);
      const url = URL.createObjectURL(pdf);
      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.download = `extracto-cuenta-${this.codigoCuenta.trim()}.pdf`;
      enlace.click();
      setTimeout(() => URL.revokeObjectURL(url), 60000);
    } catch (error) {
      console.error('Error al generar PDF:', error);
      alert('No se pudo generar el extracto PDF.');
    } finally {
      this.generandoPdf = false;
    }
  }
}
