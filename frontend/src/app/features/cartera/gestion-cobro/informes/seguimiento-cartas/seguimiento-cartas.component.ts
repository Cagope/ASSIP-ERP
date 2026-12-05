import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { SeguimientoCartasApi } from './seguimiento-cartas.api';
import { Agencia, Filtro, FiltrosDisponibles, Informe, Fila } from './seguimiento-cartas.models';

@Component({
  selector: 'app-seguimiento-cartas',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './seguimiento-cartas.component.html',
  styleUrl: './seguimiento-cartas.component.scss'
})
export class SeguimientoCartasComponent implements OnInit {
  private readonly api = inject(SeguimientoCartasApi);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  opciones: FiltrosDisponibles = { tipos: [], funcionarios: [] };
  filtro: Filtro = {
    idAgencia: null, desde: '', hasta: '', tipoCarta: '', estadoCredito: '', tipoDeudor: '',
    idFuncionario: null
  };
  aplicado: Filtro | null = null;
  informe: Informe | null = null;
  ocupado = false;
  error = '';
  aviso = '';
  pestana: 'resultados' | 'detalle' | 'seguimiento' | 'evolucion' = 'resultados';
  pagina = 1;
  readonly tamano = 50;
  readonly indicadores = [
    ['total_cartas', 'Cartas generadas'],
    ['cartas_titulares', 'Cartas a titulares'],
    ['cartas_codeudores', 'Cartas a codeudores'],
    ['creditos_gestionados', 'Créditos gestionados'],
    ['personas_gestionadas', 'Personas gestionadas'],
    ['creditos_evaluados', 'Créditos evaluados'],
    ['normalizados', 'Normalizados'],
    ['mejoraron', 'Mejoraron mora'],
    ['continuan_mora', 'Continúan en mora'],
    ['avanzar_etapa', 'Avanzar etapa'],
    ['mantienen_etapa', 'Mantienen etapa'],
    ['remitidos', 'Remitidos a abogado']
  ];

  readonly comunes = [
    ['codigo_agencia', 'Agencia'], ['pagare', 'Pagaré'],
    ['documento', 'Documento'], ['nombre_persona', 'Persona de la carta'],
    ['tipo_deudor', 'Deudor'], ['fecha_gestion', 'Fecha carta'],
    ['tipo_gestion', 'Tipo de carta'], ['codigo_estado_cartera', 'Estado crédito']
  ];

  readonly evolucion = [
    ['mora_registrada', 'Mora registrada'], ['mora_actual', 'Mora actual'],
    ['saldo_al_generar', 'Saldo al generar'], ['saldo_actual', 'Saldo actual'],
    ['estado_evolucion', 'Evolución']
  ];

  get columnas(): string[][] {
    if (this.pestana === 'seguimiento') {
      return [['estado_seguimiento', 'Seguimiento'], ['etapa_actual', 'Etapa actual'],
        ...this.comunes, ...this.evolucion];
    }
    if (this.pestana === 'evolucion') {
      return [...this.comunes, ...this.evolucion];
    }
    return [...this.comunes, ['hora_gestion', 'Hora'], ...this.evolucion,
      ['funcionario', 'Registrador'], ['observacion', 'Observación']];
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
    this.filtro.tipoCarta = '';
    this.filtro.idFuncionario = null;
    this.opciones = { tipos: [], funcionarios: [] };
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
    this.pestana = 'resultados';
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
        enlace.download = `Seguimiento-cartas-${filtro.desde}-${filtro.hasta}.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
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
      tipoCarta: '', estadoCredito: '', tipoDeudor: '', idFuncionario: null };
    this.cambiarAgencia();
  }

  seleccionarPestana(pestana: 'resultados' | 'detalle' | 'seguimiento' | 'evolucion'): void {
    this.pestana = pestana;
    this.pagina = 1;
  }

  get detalleFiltrado(): Fila[] {
    return this.pestana === 'resultados' ? [] : (this.informe?.[this.pestana] ?? []);
  }

  get paginas(): number {
    return Math.max(1, Math.ceil(this.detalleFiltrado.length / this.tamano));
  }

  get filas(): Fila[] {
    return this.detalleFiltrado.slice((this.pagina - 1) * this.tamano, this.pagina * this.tamano);
  }

  esMoneda(clave: string): boolean {
    return ['saldo_al_generar', 'saldo_actual'].includes(clave);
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
