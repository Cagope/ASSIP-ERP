import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { ActividadGrupoUsuario, ActividadesGrupoUsuariosApi, UsuarioOpcion } from './actividades-grupo-usuarios.api';

@Component({
  selector: 'app-actividades-grupo-usuarios',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './actividades-grupo-usuarios.component.html',
  styleUrl: './actividades-grupo-usuarios.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ActividadesGrupoUsuariosComponent {
  private readonly api = inject(ActividadesGrupoUsuariosApi);
  readonly usuarios = signal<UsuarioOpcion[]>([]);
  readonly seleccionados = signal<number[]>([]);
  readonly filtroUsuario = signal('');
  readonly errorUsuarios = signal('');

  constructor() {
    this.api.usuarios().subscribe({
      next: usuarios => this.usuarios.set(usuarios),
      error: () => this.errorUsuarios.set('No fue posible cargar los usuarios.')
    });
  }

  usuariosFiltrados(): UsuarioOpcion[] {
    const q = this.filtroUsuario().trim().toLowerCase();
    return this.usuarios().filter(u =>
      `${u.username} ${u.nombreCompleto}`.toLowerCase().includes(q)
    );
  }

  alternarUsuario(id: number, checked: boolean): void {
    this.seleccionados.update(actual => checked ? [...actual, id] : actual.filter(x => x !== id));
    this.consultado.set(false);
  }

  readonly actividades = signal<ActividadGrupoUsuario[]>([]);
  readonly desde = signal(new Date(new Date().getFullYear(), new Date().getMonth(), 1).toLocaleDateString('en-CA'));
  readonly hasta = signal(new Date().toLocaleDateString('en-CA'));
  readonly cargando = signal(false);
  readonly consultado = signal(false);
  readonly descargando = signal(false);
  readonly error = signal('');
  readonly pagina = signal(1);
  readonly porPagina = 30;

  consultar(): void {
    if (!this.desde() || !this.hasta() || this.desde() > this.hasta()) {
      this.error.set('Seleccione un rango de fechas válido.');
      return;
    }
    if (this.seleccionados().length < 2) {
      this.error.set('Seleccione al menos dos usuarios.');
      return;
    }
    this.error.set('');
    this.consultado.set(false);
    this.cargando.set(true);
    this.api.consultar(this.seleccionados(), this.desde(), this.hasta())
      .pipe(finalize(() => this.cargando.set(false)))
      .subscribe({
        next: datos => {
          this.actividades.set(datos);
          this.pagina.set(1);
          this.consultado.set(true);
        },
        error: () => this.error.set('No fue posible consultar las actividades.')
      });
  }

  visibles(): ActividadGrupoUsuario[] {
    const inicio = (this.pagina() - 1) * this.porPagina;
    return this.actividades().slice(inicio, inicio + this.porPagina);
  }

  paginas(): number {
    return Math.max(1, Math.ceil(this.actividades().length / this.porPagina));
  }

  exportar(formato: 'excel' | 'pdf'): void {
    if (!this.consultado() || this.descargando()) return;
    this.descargando.set(true);
    this.error.set('');
    this.api.exportar(formato, this.seleccionados(), this.desde(), this.hasta())
      .pipe(finalize(() => this.descargando.set(false)))
      .subscribe({
        next: blob => {
          const url = URL.createObjectURL(blob);
          const enlace = document.createElement('a');
          enlace.href = url;
          enlace.download = `Actividades_Grupo_Usuarios.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
          document.body.appendChild(enlace);
          enlace.click();
          enlace.remove();
          setTimeout(() => URL.revokeObjectURL(url), 1000);
        },
        error: () => this.error.set(`No fue posible exportar ${formato.toUpperCase()}.`)
      });
  }
}
