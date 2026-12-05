import { CommonModule } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize, timeout } from 'rxjs';
import { GestionesPorFuncionarioApi } from './gestiones-por-funcionario.api';
import { Agencia, Filtro, FiltrosDisponibles, Informe, Fila } from './gestiones-por-funcionario.models';

@Component({
  selector: 'app-gestiones-por-funcionario',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './gestiones-por-funcionario.component.html',
  styleUrl: './gestiones-por-funcionario.component.scss'
})
export class GestionesPorFuncionarioComponent implements OnInit {
  private readonly api = inject(GestionesPorFuncionarioApi);
  private readonly cdr = inject(ChangeDetectorRef);
  agencias: Agencia[] = [];
  opciones: FiltrosDisponibles = { tipos: [], funcionarios: [] };
  filtro: Filtro = {
    idAgencia: null, desde: '', hasta: '', tipoGestion: '', tipoDeudor: '',
    idFuncionario: null
  };
  aplicado: Filtro | null = null;
  informe: Informe | null = null;
  ocupado = false;
  error = '';
  aviso = '';
  funcionarioDetalle = '';
  pagina = 1;
  readonly tamano = 50;
  readonly indicadores = [
    ['total_gestiones', 'Total gestiones'], ['creditos_gestionados', 'Créditos gestionados'],
    ['personas_gestionadas', 'Personas gestionadas'], ['usuarios_registradores', 'Funcionarios'],
    ['contactos_efectivos', 'Contactos efectivos'], ['compromisos_pago', 'Compromisos de pago']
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
    { clave: 'contacto_efectivo', titulo: 'Contacto efectivo', moneda: false },
    { clave: 'compromisos_pago', titulo: 'Compromisos', moneda: false },
    { clave: 'valor_compromisos', titulo: 'Valor comprometido', moneda: true },
  ];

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
    this.filtro.tipoGestion = '';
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
    this.funcionarioDetalle = '';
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
        enlace.download = `Gestiones-cobro-${filtro.desde}-${filtro.hasta}.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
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
      tipoGestion: '', tipoDeudor: '', idFuncionario: null };
    this.cambiarAgencia();
  }

  seleccionarFuncionario(usuario: string): void {
    this.funcionarioDetalle = this.funcionarioDetalle === usuario ? '' : usuario;
    this.pagina = 1;
  }

  get detalleFiltrado(): Fila[] {
    const filas = this.informe?.detalle ?? [];
    return this.funcionarioDetalle ? filas.filter(f => f['usuario'] === this.funcionarioDetalle) : filas;
  }

  get paginas(): number {
    return Math.max(1, Math.ceil(this.detalleFiltrado.length / this.tamano));
  }

  get filas(): Fila[] {
    return this.detalleFiltrado.slice((this.pagina - 1) * this.tamano, this.pagina * this.tamano);
  }

  get distribucion(): { nombre: string; cantidad: number }[] {
    const grupos = new Map<string, number>();
    for (const fila of this.informe?.porAgenciaGestion ?? []) {
      const nombre = String(fila['tipo_gestion']);
      grupos.set(nombre, (grupos.get(nombre) ?? 0) + Number(fila['total_gestiones']));
    }
    return Array.from(grupos, ([nombre, cantidad]) => ({ nombre, cantidad }));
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
