import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { GestionesHistorialApi } from './gestiones-historial.api';
import { Agencia, Filtro, FiltrosDisponibles, Informe, Fila } from './gestiones-historial.models';

@Component({
  selector: 'app-gestiones-historial',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './gestiones-historial.component.html',
  styleUrl: './gestiones-historial.component.scss'
})
export class GestionesHistorialComponent implements OnInit {
  private readonly api = inject(GestionesHistorialApi);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  opciones: FiltrosDisponibles = { tipos: [], funcionarios: [], abogados: [] };
  filtro: Filtro = {
    modalidad: 'CEDULA', valor: '', idAgencia: null, desde: '', hasta: '', tipoGestion: '', tipoDeudor: '',
    idFuncionario: null, idAbogado: null
  };
  aplicado: Filtro | null = null;
  informe: Informe | null = null;
  ocupado = false;
  error = '';
  pagina = 1;
  seleccion: Fila | null = null;
  readonly tamano = 50;
  readonly indicadores = [
    ['total_gestiones', 'Total gestiones'], ['creditos_gestionados', 'Créditos gestionados'],
    ['personas_gestionadas', 'Personas gestionadas'], ['gestiones_titulares', 'Gestiones a titulares'],
    ['gestiones_codeudores', 'Gestiones a codeudores'], ['compromisos_pago', 'Compromisos de pago'], ['remisiones_abogado', 'Remisiones al abogado']
  ];
  readonly columnas = [
    { clave: 'fecha_gestion', titulo: 'Fecha', moneda: false },
    { clave: 'hora_gestion', titulo: 'Hora', moneda: false },
    { clave: 'codigo_agencia', titulo: 'Agencia', moneda: false },
    { clave: 'nombre_agencia', titulo: 'Nombre agencia', moneda: false },
    { clave: 'codigo_linea_credito', titulo: 'Línea', moneda: false },
    { clave: 'nombre_linea_credito', titulo: 'Nombre línea', moneda: false },
    { clave: 'pagare', titulo: 'Pagaré', moneda: false },
    { clave: 'documento_titular', titulo: 'Documento titular', moneda: false },
    { clave: 'nombre_titular', titulo: 'Titular', moneda: false },
    { clave: 'documento_gestionado', titulo: 'Documento gestionado', moneda: false },
    { clave: 'nombre_gestionado', titulo: 'Persona gestionada', moneda: false },
    { clave: 'tipo_deudor', titulo: 'Deudor', moneda: false },
    { clave: 'codigo_gestion', titulo: 'Código gestión', moneda: false },
    { clave: 'tipo_gestion', titulo: 'Gestión', moneda: false },
    { clave: 'resultado_gestion', titulo: 'Resultado', moneda: false },
    { clave: 'dias_mora', titulo: 'Días mora', moneda: false },
    { clave: 'saldo_inicial', titulo: 'Saldo inicial', moneda: true },
    { clave: 'saldo_actual', titulo: 'Saldo histórico', moneda: true },
    { clave: 'capital_vencido', titulo: 'Capital vencido', moneda: true },
    { clave: 'intereses_corrientes', titulo: 'Intereses corrientes', moneda: true },
    { clave: 'intereses_moratorios', titulo: 'Intereses moratorios', moneda: true },
    { clave: 'telefono_contactado', titulo: 'Teléfono', moneda: false },
    { clave: 'nombre_persona_contactada', titulo: 'Contacto', moneda: false },
    { clave: 'observacion', titulo: 'Observación', moneda: false },
    { clave: 'observacion_adicional', titulo: 'Observación adicional', moneda: false },
    { clave: 'fecha_proximo_contacto', titulo: 'Próximo contacto', moneda: false },
    { clave: 'nombre_abogado', titulo: 'Abogado', moneda: false },
    { clave: 'usuario', titulo: 'Usuario', moneda: false },
    { clave: 'funcionario', titulo: 'Funcionario registrador', moneda: false },
  ];

  ngOnInit(): void {
    this.cambiarAgencia();
    // El catálogo de agencias es opcional y no bloquea la consulta.
    this.api.agencias().pipe(timeout(15000)).subscribe({
      next: agencias => {
        this.agencias = agencias;
        this.cdr.markForCheck();
      },
      error: () => {
        this.agencias = [];
        this.cdr.markForCheck();
      }
    });
  }

  cambiarModalidad(): void {
    this.filtro.valor = '';
    this.filtro.idAgencia = null;
    this.cambiarAgencia();
  }

  cambiarAgencia(): void {
    this.invalidar();
    this.filtro.tipoGestion = '';
    this.filtro.idFuncionario = null;
    this.filtro.idAbogado = null;
    this.opciones = { tipos: [], funcionarios: [], abogados: [] };
    this.ocupado = true;
    this.api.filtros(this.filtro.idAgencia).pipe(
      timeout(15000),
      finalize(() => this.terminar())
    ).subscribe({
      next: opciones => this.opciones = opciones,
      error: e => this.fallo(e)
    });
  }

  invalidar(): void {
    this.seleccion = null;
    this.informe = null;
    this.aplicado = null;
    this.pagina = 1;
    this.error = '';
  }

  consultar(): void {
    this.invalidar();
    if (this.filtro.desde && this.filtro.hasta && this.filtro.desde > this.filtro.hasta) {
      this.error = 'Seleccione un rango de fechas válido.';
      return;
    }
    if (!/^\d{1,30}$/.test(this.filtro.valor.trim())) {
      this.error = 'Digite un número válido.';
      return;
    }
    const filtro = { ...this.filtro, valor: this.filtro.valor.trim() };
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
        enlace.download = `Historial-cobro-${filtro.modalidad}-${filtro.valor}.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
        document.body.appendChild(enlace);
        enlace.click();
        enlace.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: e => this.fallo(e)
    });
  }

  get paginas(): number {
    return Math.max(1, Math.ceil((this.informe?.detalle.length ?? 0) / this.tamano));
  }

  get filas(): Fila[] {
    return this.informe?.detalle.slice((this.pagina - 1) * this.tamano, this.pagina * this.tamano) ?? [];
  }

  limpiar(): void {
    this.filtro.valor = '';
    this.filtro.desde = '';
    this.filtro.hasta = '';
    this.filtro.tipoDeudor = '';
    this.filtro.idAgencia = null;
    this.cambiarAgencia();
  }

  mostrar(valor: unknown, moneda: boolean): string {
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
