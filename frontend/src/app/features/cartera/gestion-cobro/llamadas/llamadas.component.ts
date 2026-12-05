import { Component, inject, DestroyRef, ChangeDetectorRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { finalize, timeout } from 'rxjs';
import { NumericFormatDirective } from '../../../../shared/utils/numeric-format.directive';
import { presentarNumeroColombiano } from '../../../../shared/utils/numero-colombiano';
import { LlamadasApi } from './llamadas.api';
import { Agencia, Credito, LlamadasResponse, ResultadoGestion, GestionLlamada, HistorialGestion } from './llamadas.models';

@Component({
  selector: 'app-llamadas',
  standalone: true,
  imports: [CommonModule, FormsModule, NumericFormatDirective],
  templateUrl: './llamadas.component.html',
  styleUrls: ['./llamadas.component.scss']
})
export class LlamadasComponent {
  private readonly api = inject(LlamadasApi);
  private readonly destroy = inject(DestroyRef);
  private readonly cdr = inject(ChangeDetectorRef);

  agencias: Agencia[] = [];
  agencia: number | null = null;
  corte = new Intl.DateTimeFormat('en-CA', {
    timeZone: 'America/Bogota', year: 'numeric', month: '2-digit', day: '2-digit'
  }).format(new Date());
  buscar = '';
  linea = '';
  rango = '';
  ocupado = false;
  error = '';
  resultado: LlamadasResponse | null = null;
  seleccionado: Credito | null = null;

  constructor() {
    this.ocupado = true;
    this.api.agencias().pipe(
      timeout(30000),
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: agencias => {
        this.agencias = agencias;
        if (agencias.length === 1) this.agencia = agencias[0].id_agencia;
        if (!agencias.length) this.error = 'No hay agencias autorizadas.';
      },
      error: e => this.error = e.error?.message || 'No fue posible cargar agencias.'
    });
  }

  get lineas(): Credito[] {
    return Array.from(new Map((this.resultado?.detalle ?? []).map(
      fila => [fila.codigo_linea_credito, fila]
    )).values());
  }

  get filas(): Credito[] {
    return (this.resultado?.detalle ?? []).filter(fila => {
      if (this.linea && fila.codigo_linea_credito !== this.linea) return false;
      if (!this.rango) return true;
      const [min, max] = this.rango.split('-').map(Number);
      return fila.dias_mora >= min && fila.dias_mora <= max;
    });
  }

  get gestionados(): number {
    return this.filas.filter(fila => fila.ultima_llamada === this.corte).length;
  }

  invalidar(): void {
    this.cerrarHistorial();
    this.resultado = null;
    this.seleccionado = null;
    this.linea = '';
    this.rango = '';
    this.error = '';
  }

  consultar(): void {
    if (this.agencia === null || this.ocupado) return;
    this.invalidar();
    this.ocupado = true;
    this.api.consultar(this.corte, this.agencia, this.buscar.trim()).pipe(
      timeout(120000),
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: resultado => this.resultado = resultado,
      error: e => this.error = e.error?.message || e.error?.mensaje || 'No fue posible consultar los créditos.'
    });
  }
  exportar(formato: 'pdf' | 'xlsx'): void {
    if (this.agencia === null || this.ocupado || !this.filas.length) return;
    const [min, max] = this.rango ? this.rango.split('-').map(Number) : [0, 2147483647];
    this.ocupado = true;
    this.error = '';
    this.api.exportar(this.corte, this.agencia, this.buscar.trim(), this.linea, min, max, formato).pipe(
      timeout(120000),
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: archivo => {
        const url = URL.createObjectURL(archivo);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = `llamadas-${this.corte}.${formato}`;
        enlace.click();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: () => this.error = 'No fue posible generar el listado.'
    });
  }

  resultadosGestion: ResultadoGestion[] = [];
  gestion: GestionLlamada | null = null;
  mensaje = '';
  private ultimaSugerencia = '';

  get resultadoGestion(): ResultadoGestion | undefined {
    return this.resultadosGestion.find(r => r.id_resultado_gestion_cobro === this.gestion?.resultado);
  }

  gestionar(f: Credito): void {
    this.cerrarHistorial();
    this.seleccionado = f;
    this.mensaje = '';
    this.error = '';
    this.ultimaSugerencia = '';
    this.gestion = {
      credito: f.id_cartera_credito, persona: f.id_datos_personal,
      resultado: 0, nombre: f.asociado,
      telefono: f.celular_uno || f.celular_dos || f.telefono || '',
      observaciones: '', proximoContacto: null,
      fechaCompromiso: null, valorCompromiso: null
    };
    this.api.resultados().pipe(takeUntilDestroyed(this.destroy)).subscribe({
      next: r => { this.resultadosGestion = r; this.cdr.markForCheck(); },
      error: () => { this.error = 'No fue posible cargar resultados.'; this.cdr.markForCheck(); }
    });
  }

  cambiarContacto(): void {
    if (!this.gestion || !this.seleccionado) return;
    const titular = this.seleccionado;
    const contacto = this.gestion.persona === titular.id_datos_personal
      ? titular
      : titular.codeudores.find(c => c.id_datos_personal === this.gestion?.persona);
    if (!contacto) return;

    this.gestion.nombre = contacto.asociado;
    this.gestion.telefono = contacto.celular_uno || contacto.celular_dos || contacto.telefono || '';
    this.sugerirObservacion();
  }

  cambiarResultado(): void {
    if (!this.gestion) return;
    if (!this.resultadoGestion?.requiere_compromiso) {
      this.gestion.fechaCompromiso = null;
      this.gestion.valorCompromiso = null;
    }
    if (!this.resultadoGestion?.requiere_proximo_contacto) {
      this.gestion.proximoContacto = null;
    }
    this.sugerirObservacion();
  }

  // Actualizar únicamente el texto automático, respetando las notas del funcionario.
  sugerirObservacion(): void {
    const g = this.gestion;
    const r = this.resultadoGestion;
    if (!g || !this.seleccionado) return;
    const anterior = this.ultimaSugerencia;
    const partes: string[] = [];

    if (r) {
      partes.push(`Gestión telefónica del pagaré ${this.seleccionado.pagare}.`);
      if (r.contacto_efectivo && g.nombre.trim()) {
        partes.push(`Persona contactada: ${g.nombre.trim()}.`);
      }
      if (g.telefono.trim()) partes.push(`Teléfono: ${g.telefono.trim()}.`);
      partes.push(`Resultado: ${r.descripcion}.`);
      if (r.requiere_compromiso && g.fechaCompromiso &&
          typeof g.valorCompromiso === 'number' && g.valorCompromiso > 0) {
        partes.push(`Compromiso de pago por $${presentarNumeroColombiano(g.valorCompromiso)} para el ${this.fechaVisible(g.fechaCompromiso)}.`);
      }
      if (r.requiere_proximo_contacto && g.proximoContacto) {
        partes.push(`Próximo contacto: ${this.fechaVisible(g.proximoContacto)}.`);
      }
    }

    const sugerencia = partes.join(' ');
    if (!g.observaciones.trim() || g.observaciones === anterior) {
      g.observaciones = sugerencia;
      this.ultimaSugerencia = sugerencia;
    }
  }

  private fechaVisible(fecha: string): string {
    return fecha.split('-').reverse().join('/');
  }

  guardarGestion(): void {
    if (!this.gestion || !this.resultadoGestion || this.ocupado) return;
    this.sugerirObservacion();
    const datos = { ...this.gestion };
    if (this.resultadoGestion.requiere_compromiso &&
        (!datos.valorCompromiso || !Number.isFinite(datos.valorCompromiso) || datos.valorCompromiso <= 0)) {
      this.error = 'Ingrese un valor de compromiso válido.';
      return;
    }
    this.ocupado = true;
    this.error = '';
    this.api.guardar(datos).pipe(
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: r => {
        if (this.seleccionado) {
          this.seleccionado.ultima_llamada = this.corte;
          this.seleccionado.ultima_observacion = datos.observaciones;
        }
        this.mensaje = r.mensaje;
        this.gestion = null;
      },
      error: e => this.error = e.error?.message || e.error?.mensaje || 'No fue posible guardar la gestión.'
    });
  }


  creditoHistorial: Credito | null = null;
  historial: HistorialGestion[] = [];

  cerrarHistorial(): void {
    this.creditoHistorial = null;
    this.historial = [];
  }

  consultarHistorial(f: Credito): void {
    if (this.ocupado) return;
    this.seleccionado = null;
    this.gestion = null;
    this.creditoHistorial = f;
    this.historial = [];
    this.error = '';
    this.ocupado = true;
    this.api.historial(f.id_cartera_credito).pipe(
      timeout(30000),
      takeUntilDestroyed(this.destroy),
      finalize(() => { this.ocupado = false; this.cdr.markForCheck(); })
    ).subscribe({
      next: filas => this.historial = filas,
      error: e => {
        this.cerrarHistorial();
        this.error = e.error?.message || e.error?.mensaje || 'No fue posible consultar el historial.';
      }
    });
  }

}
