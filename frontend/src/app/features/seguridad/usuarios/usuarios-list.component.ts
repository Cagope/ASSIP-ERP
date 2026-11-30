// src/app/features/seguridad/usuarios/usuarios-list.component.ts

import {
  Component,
  OnInit,
  inject,
  signal,
  computed,
  ChangeDetectionStrategy
} from '@angular/core';



import { FormsModule } from '@angular/forms';

import {
  Router
} from '@angular/router';

import {
  UsuariosApi
} from './usuarios.api';

import {
  Usuario
} from './usuarios.models';

import {
  HeaderActionsComponent
} from '../../../shared/header-actions/header-actions.component';

@Component({
  selector: 'app-usuarios-list',
  standalone: true,
  imports: [
    HeaderActionsComponent,
    FormsModule
],
  templateUrl: './usuarios-list.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrls: ['./usuarios-list.component.scss'],
})
export class UsuariosListComponent implements OnInit {

  private readonly api =
    inject(UsuariosApi);

  private readonly router =
    inject(Router);

  usuarios =
    signal<Usuario[]>([]);

  cargando =
    signal<boolean>(false);

  // Filtros editables del formulario.
  filtroUsuario = '';
  filtroDocumento = '';
  filtroNombres = '';
  filtroPrimerApellido = '';
  filtroSegundoApellido = '';

  // Criterios aplicados únicamente al pulsar BUSCAR.
  private readonly criterios = signal({
    usuario: '',
    documento: '',
    nombres: '',
    primerApellido: '',
    segundoApellido: ''
  });

  private normalizar(valor: string | null | undefined): string {
    return (valor ?? '')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLocaleLowerCase('es-CO')
      .trim();
  }

  readonly usuariosFiltrados = computed(() => {
    const filtros = this.criterios();
    return this.usuarios().filter(usuario =>
      this.normalizar(usuario.username).includes(filtros.usuario) &&
      this.normalizar(usuario.documento).includes(filtros.documento) &&
      this.normalizar(usuario.nombres).includes(filtros.nombres) &&
      this.normalizar(usuario.primerApellido).includes(filtros.primerApellido) &&
      this.normalizar(usuario.segundoApellido).includes(filtros.segundoApellido)
    );
  });

  buscar(): void {
    this.criterios.set({
      usuario: this.normalizar(this.filtroUsuario),
      documento: this.normalizar(this.filtroDocumento),
      nombres: this.normalizar(this.filtroNombres),
      primerApellido: this.normalizar(this.filtroPrimerApellido),
      segundoApellido: this.normalizar(this.filtroSegundoApellido)
    });
  }

  limpiar(): void {
    this.filtroUsuario = '';
    this.filtroDocumento = '';
    this.filtroNombres = '';
    this.filtroPrimerApellido = '';
    this.filtroSegundoApellido = '';
    this.buscar();
  }


  ngOnInit(): void {
    this.cargar();
  }

  /**
   * Carga el listado administrativo de usuarios.
   */
  cargar(): void {

    this.cargando.set(true);

    this.api.listar().subscribe({

      next: usuarios => {

        this.usuarios.set(
          usuarios
        );

        this.cargando.set(false);
      },

      error: err => {

        console.error(
          'Error cargando usuarios:',
          err
        );

        this.cargando.set(false);
      }
    });
  }

  /**
   * Abre la creación de un usuario.
   */
  nuevo(): void {

    this.router.navigate([
      '/seguridad/usuarios/nuevo'
    ]);
  }

  /**
   * Abre la edición del usuario seleccionado.
   */
  editar(
    idUsuario: number | undefined
  ): void {

    if (idUsuario == null) {

      console.error(
        'El usuario no tiene identificador.'
      );

      return;
    }

    this.router.navigate([
      '/seguridad/usuarios',
      idUsuario
    ]);
  }

  /**
   * Construye el texto de roles que se muestra
   * en el listado.
   */
  nombresRoles(
    usuario: Usuario
  ): string {

    if (!usuario.roles?.length) {
      return 'Sin rol';
    }

    return usuario.roles
      .map(rol => rol.nombreRol)
      .join(', ');
  }
}
