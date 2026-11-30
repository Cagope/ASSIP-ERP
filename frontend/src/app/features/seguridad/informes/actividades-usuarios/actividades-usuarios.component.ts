import { CommonModule } from '@angular/common';
import { ChangeDetectionStrategy, Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { ActividadUsuario, ActividadesUsuariosApi, UsuarioOpcion } from './actividades-usuarios.api';

@Component({
  selector: 'app-actividades-usuarios',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './actividades-usuarios.component.html',
  styleUrl: './actividades-usuarios.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class ActividadesUsuariosComponent implements OnInit {
  private readonly api = inject(ActividadesUsuariosApi);
  readonly usuarios = signal<UsuarioOpcion[]>([]);
  readonly actividades = signal<ActividadUsuario[]>([]);
  readonly idUsuario = signal<number | null>(null);
  readonly desde = signal(new Date(new Date().getFullYear(), new Date().getMonth(), 1).toLocaleDateString('en-CA'));
  readonly hasta = signal(new Date().toLocaleDateString('en-CA'));
  readonly cargando = signal(false);
  readonly consultado = signal(false);
  readonly descargando = signal(false);
  readonly error = signal('');
  readonly pagina = signal(1);
  readonly porPagina = 30;

  ngOnInit(): void {
    this.api.usuarios().subscribe({
      next: usuarios => this.usuarios.set(usuarios),
      error: () => this.error.set('No fue posible cargar los usuarios.')
    });
  }

  consultar(): void {
    if (this.idUsuario() === null || !this.desde() || !this.hasta() || this.desde() > this.hasta()) {
      this.error.set('Seleccione un usuario y un rango de fechas válido.');
      return;
    }
    this.error.set('');
    this.consultado.set(false);
    this.cargando.set(true);
    this.api.consultar(this.idUsuario()!, this.desde(), this.hasta())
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

  visibles(): ActividadUsuario[] {
    const inicio = (this.pagina() - 1) * this.porPagina;
    return this.actividades().slice(inicio, inicio + this.porPagina);
  }

  paginas(): number {
    return Math.max(1, Math.ceil(this.actividades().length / this.porPagina));
  }

  exportar(formato: 'excel' | 'pdf'): void {
    if (!this.consultado() || this.idUsuario() === null || this.descargando()) return;
    this.descargando.set(true);
    this.error.set('');
    this.api.exportar(formato, this.idUsuario()!, this.desde(), this.hasta())
      .pipe(finalize(() => this.descargando.set(false)))
      .subscribe({
        next: blob => {
          const url = URL.createObjectURL(blob);
          const enlace = document.createElement('a');
          enlace.href = url;
          enlace.download = `Actividades_Usuario_${this.idUsuario()}.${formato === 'excel' ? 'xlsx' : 'pdf'}`;
          document.body.appendChild(enlace);
          enlace.click();
          enlace.remove();
          setTimeout(() => URL.revokeObjectURL(url), 1000);
        },
        error: () => this.error.set(`No fue posible exportar ${formato.toUpperCase()}.`)
      });
  }
}
