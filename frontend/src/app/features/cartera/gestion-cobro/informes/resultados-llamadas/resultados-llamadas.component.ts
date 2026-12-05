import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { ResultadosLlamadasApi } from './resultados-llamadas.api';
import { Agencia, Filtro, FiltrosDisponibles, Informe, Fila } from './resultados-llamadas.models';

@Component({
  selector: 'app-resultados-llamadas',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './resultados-llamadas.component.html',
  styleUrl: './resultados-llamadas.component.scss'
})
export class ResultadosLlamadasComponent implements OnInit {
  private readonly api = inject(ResultadosLlamadasApi);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  opciones: FiltrosDisponibles = { resultados: [], funcionarios: [] };
  filtro: Filtro = {
    idAgencia: null, desde: '', hasta: '', resultado: '', tipoDeudor: '',
    idFuncionario: null
  };
  aplicado: Filtro | null = null;
  informe: Informe | null = null;
  ocupado = false;
  error = '';
  aviso = '';
  pestana: 'detalle' | 'seguimiento' | 'compromisos' = 'detalle';
  pagina = 1;
  readonly tamano = 50;
  readonly indicadores = [
    ['total_llamadas', 'Total llamadas'], ['con_resultado', 'Con resultado'],
    ['sin_resultado', 'Sin resultado histórico'], ['contactos_efectivos', 'Contactos efectivos'],
    ['sin_contacto_efectivo', 'Sin contacto efectivo'], ['efectividad', 'Efectividad (%)'],
    ['creditos_gestionados', 'Créditos gestionados'], ['personas_contactadas', 'Personas contactadas'],
    ['compromisos_pago', 'Compromisos'], ['valor_compromisos', 'Valor comprometido'],
    ['proximos_contactos', 'Próximos contactos'], ['pendientes_seguimiento', 'Pendientes de seguimiento']
  ];
  readonly comunes = [
    ['codigo_agencia', 'Agencia'], ['pagare', 'Pagaré'], ['documento', 'Documento'],
    ['nombre_persona', 'Persona'], ['tipo_deudor', 'Deudor'], ['fecha_gestion', 'Fecha llamada'],
    ['telefono_contactado', 'Teléfono'], ['resultado', 'Resultado'], ['funcionario', 'Registrador']
  ];
  readonly pagos = [
    ['fecha_compromiso', 'Vencimiento'], ['valor_compromiso', 'Comprometido'],
    ['pagado_en_plazo', 'Pagado en plazo'], ['total_pagado', 'Total pagado'],
    ['valor_pendiente', 'Pendiente'], ['cantidad_pagos', 'Pagos'], ['estado_compromiso', 'Estado']
  ];
  get columnas(): string[][] {
    if (this.pestana === 'compromisos') return [...this.comunes, ...this.pagos];
    if (this.pestana === 'seguimiento') return [
      ['prioridad', 'Prioridad'], ['motivo_seguimiento', 'Motivo'],
      ['fecha_seguimiento', 'Fecha recomendada'], ...this.comunes, ...this.pagos
    ];
    return [...this.comunes, ['hora_gestion', 'Hora'], ['dias_mora', 'Días mora'],
      ['contacto_efectivo', 'Contacto efectivo'], ['fecha_proximo_contacto', 'Próximo contacto'],
      ['nombre_persona_contactada', 'Contacto'], ['observacion', 'Observación'],
      ['observacion_adicional', 'Observación adicional']];
  }

  ngOnInit(): void {
    const hoy = new Date();
    const mes = `${hoy.getMonth() + 1}`.padStart(2, '0');
    this.filtro.desde = `${hoy.getFullYear()}-${mes}-01`;
    this.filtro.hasta = `${hoy.getFullYear()}-${mes}-${String(hoy.getDate()).padStart(2, '0')}`;
    // El alcance consolidado no depende de la carga del catálogo.
    this.api.agencias().pipe(timeout(15000)).subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.cdr.detectChanges();
      },
      error: () => {
        this.aviso = 'No se pudo cargar el catálogo de agencias. Puede consultar todas las autorizadas.';
        this.cdr.detectChanges();
      }
    });
    this.cambiarAgencia();
  }

  cambiarAgencia(): void {
    this.invalidar();
    this.filtro.resultado = '';
    this.filtro.idFuncionario = null;
    this.opciones = { resultados: [], funcionarios: [] };
    this.ocupado = true;
    this.api.filtros(this.filtro.idAgencia).pipe(timeout(15000), finalize(() => this.terminar())).subscribe({
      next: opciones => this.opciones = opciones,
      error: e => this.fallo(e)
    });
  }

  invalidar(): void {
    this.informe = null;
    this.aplicado = null;
    this.pagina = 1;
    this.pestana = 'detalle';
    this.error = '';
  }

  consultar(): void {
    this.invalidar();
    if (!this.filtro.desde || !this.filtro.hasta || this.filtro.desde > this.filtro.hasta) {
      this.error = 'Seleccione un rango de fechas válido.';
      return;
    }
    const filtro = { ...this.filtro };
    this.ocupado = true;
    this.api.consultar(filtro).pipe(finalize(() => this.terminar())).subscribe({
      next: informe => { this.informe = informe; this.aplicado = filtro; },
      error: e => this.fallo(e)
    });
  }

  exportar(formato: 'excel' | 'pdf'): void {
    if (!this.aplicado || this.ocupado) return;
    const filtro = this.aplicado;
    this.error = '';
    this.ocupado = true;
    this.api.exportar(filtro, formato).pipe(finalize(() => this.terminar())).subscribe({
      next: blob => {
        const url = URL.createObjectURL(blob);
        const enlace = document.createElement('a');
        enlace.href = url;
        enlace.download = `Resultados-llamadas-${filtro.desde}-${filtro.hasta}.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: e => this.fallo(e)
    });
  }

  limpiar(): void {
    this.filtro = { idAgencia: null, desde: this.filtro.desde, hasta: this.filtro.hasta,
      resultado: '', tipoDeudor: '', idFuncionario: null };
    this.cambiarAgencia();
  }

  seleccionarPestana(pestana: 'detalle' | 'seguimiento' | 'compromisos'): void {
    this.pestana = pestana;
    this.pagina = 1;
  }

  get detalleFiltrado(): Fila[] {
    return this.informe?.[this.pestana] ?? [];
  }

  get paginas(): number {
    return Math.max(1, Math.ceil(this.detalleFiltrado.length / this.tamano));
  }

  get filas(): Fila[] {
    return this.detalleFiltrado.slice((this.pagina - 1) * this.tamano, this.pagina * this.tamano);
  }

  esMoneda(clave: string): boolean {
    return ['valor_compromisos', 'valor_compromiso', 'pagado_en_plazo', 'total_pagado', 'valor_pendiente'].includes(clave);
  }

  celda(fila: Fila, clave: string): string {
    if (clave === 'tipo_deudor') return fila[clave] === 'P' ? 'Titular' : fila[clave] === 'C' ? 'Codeudor' : '—';
    return this.mostrar(fila[clave], this.esMoneda(clave));
  }

  cantidad(valor: Fila[string] | undefined): number {
    return Number(valor ?? 0);
  }

  mostrar(valor: string | number | boolean | null | undefined, moneda: boolean): string {
    if (valor === null || valor === undefined || valor === '') return '—';
    if (typeof valor === 'boolean') return valor ? 'Sí' : 'No';
    return moneda ? Number(valor).toLocaleString('es-CO', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) : String(valor);
  }

  private terminar(): void {
    this.ocupado = false;
    this.cdr.detectChanges();
  }

  private fallo(e: any): void {
    this.error = typeof e?.error?.message === 'string' ? e.error.message : 'No fue posible completar la operación. HTTP ' + (e?.status ?? '');
    this.cdr.detectChanges();
  }
}
