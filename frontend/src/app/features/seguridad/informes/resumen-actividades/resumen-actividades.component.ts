
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { ResumenActividad, ResumenActividadesApi } from './resumen-actividades.api';

@Component({
  selector: 'app-resumen-actividades',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './resumen-actividades.component.html',
  styleUrl: './resumen-actividades.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ResumenActividadesComponent {
  private readonly api = inject(ResumenActividadesApi);
  readonly desde = signal(this.fechaLocal(new Date(new Date().getFullYear(), new Date().getMonth(), 1)));
  readonly hasta = signal(this.fechaLocal(new Date()));
  readonly datos = signal<ResumenActividad[]>([]);
  readonly filtroUsuario = signal('');
  readonly filtroModulo = signal('');
  readonly filtroActividad = signal('');
  readonly filtrosConsultados = signal({ usuario: '', modulo: '', actividad: '' });
  readonly opcionesModulos = signal<string[]>([]);
  readonly cargando = signal(false);
  readonly consultado = signal(false);
  readonly descargando = signal(false);
  readonly error = signal('');
  readonly pagina = signal(1);
  // Paginar por funcionario para conservar cada bloque completo.
  readonly porPagina = 10;
  readonly grupos = computed(() => {
    const grupos = new Map<number, { idUsuario: number; usuario: string; filas: ResumenActividad[]; subtotal: number }>();
    for (const dato of this.datos()) {
      let grupo = grupos.get(dato.idUsuario);
      if (!grupo) {
        grupo = { idUsuario: dato.idUsuario, usuario: dato.usuario, filas: [], subtotal: 0 };
        grupos.set(dato.idUsuario, grupo);
      }
      grupo.filas.push(dato);
      grupo.subtotal += dato.cantidad;
    }
    return [...grupos.values()].sort((a, b) => a.usuario.localeCompare(b.usuario, 'es'));
  });
  readonly total = computed(() => this.datos().reduce((s, a) => s + a.cantidad, 0));
  readonly usuarios = computed(() => new Set(this.datos().map(a => a.idUsuario)).size);
  readonly modulos = computed(() => new Set(this.datos().map(a => a.modulo)).size);
  readonly paginas = computed(() => Math.max(1, Math.ceil(this.grupos().length / this.porPagina)));
  readonly visibles = computed(() => this.grupos().slice((this.pagina() - 1) * this.porPagina, this.pagina() * this.porPagina));

  private fechaLocal(fecha: Date): string {
    return `${fecha.getFullYear()}-${String(fecha.getMonth() + 1).padStart(2, '0')}-${String(fecha.getDate()).padStart(2, '0')}`;
  }

  consultar(): void {
    if (!this.desde() || !this.hasta() || this.desde() > this.hasta()) {
      this.error.set('Seleccione un rango de fechas válido.');
      return;
    }
    this.error.set('');
    this.consultado.set(false);
    this.cargando.set(true);
    this.api.consultar(this.desde(), this.hasta(), this.filtroUsuario(), this.filtroModulo(), this.filtroActividad()).pipe(finalize(() => this.cargando.set(false))).subscribe({
      next: datos => {
        this.datos.set(datos);
        this.filtrosConsultados.set({
          usuario: this.filtroUsuario().trim(),
          modulo: this.filtroModulo().trim(),
          actividad: this.filtroActividad().trim()
        });
        this.opcionesModulos.update(actual => [...new Set([...actual, ...datos.map(d => d.modulo)])].sort());
        this.pagina.set(1);
        this.consultado.set(true);
      },
      error: () => this.error.set('No fue posible consultar el resumen de actividades.')
    });
  }

  limpiar(): void {
    this.filtroUsuario.set('');
    this.filtroModulo.set('');
    this.filtroActividad.set('');
    this.consultado.set(false);
    this.datos.set([]);
    this.pagina.set(1);
    this.error.set('');
  }

  exportar(formato: 'excel' | 'pdf'): void {
    if (!this.consultado() || this.descargando()) return;
    this.descargando.set(true);
    this.error.set('');
    this.api.exportar(formato, this.desde(), this.hasta(), this.filtrosConsultados().usuario, this.filtrosConsultados().modulo, this.filtrosConsultados().actividad)
      .pipe(finalize(() => this.descargando.set(false)))
      .subscribe({
        next: blob => {
          const url = URL.createObjectURL(blob);
          const enlace = document.createElement('a');
          enlace.href = url;
          enlace.download = `Resumen_Actividades.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
          document.body.appendChild(enlace);
          enlace.click();
          enlace.remove();
          setTimeout(() => URL.revokeObjectURL(url), 1000);
        },
        error: () => this.error.set(`No fue posible exportar ${formato.toUpperCase()}.`)
      });
  }
}
