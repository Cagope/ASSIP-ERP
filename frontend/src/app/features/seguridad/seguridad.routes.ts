// src/app/features/seguridad/seguridad.routes.ts

import { Routes } from '@angular/router';

import { permisoGuard } from '../../core/auth/permiso.guard';

import { USUARIOS_ROUTES } from './usuarios/usuarios.routes';
import { ROLES_ROUTES } from './roles/roles.routes';
import { PERMISOS_ROUTES } from './permisos/permisos.routes';
import { ResumenActividadesComponent } from './informes/resumen-actividades/resumen-actividades.component';
import { ActividadesModuloComponent } from './informes/actividades-modulo/actividades-modulo.component';
import { ActividadesGrupoUsuariosComponent } from './informes/actividades-grupo-usuarios/actividades-grupo-usuarios.component';
import { ActividadesGeneralesComponent } from './informes/actividades-generales/actividades-generales.component';
import { ActividadesUsuariosComponent } from './informes/actividades-usuarios/actividades-usuarios.component';
import { USUARIOS_ROLES_PERMISOS_ROUTES } from './informes/usuarios-roles-permisos/usuarios-roles-permisos.routes';

export const SEGURIDAD_ROUTES: Routes = [

  // =========================================================
  // USUARIOS
  // =========================================================

  {
    path: 'usuarios',
    canActivate: [permisoGuard],
    data: {
      permiso: 'USUARIOS_VIEW'
    },
    children: USUARIOS_ROUTES
  },

  // =========================================================
  // ROLES
  // =========================================================

  {
    path: 'roles',
    children: ROLES_ROUTES
  },

  // =========================================================
  // PERMISOS
  // =========================================================

  {
    path: 'permisos',
    children: PERMISOS_ROUTES
  },

  {
    path: 'informes/usuarios-roles-permisos',
    canActivate: [permisoGuard],
    data: { permiso: 'USUARIOS_VIEW' },
    children: USUARIOS_ROLES_PERMISOS_ROUTES
  },
  {
    path: 'informes/resumen-actividades',
    canActivate: [permisoGuard],
    data: { permiso: 'USUARIOS_VIEW' },
    component: ResumenActividadesComponent
  },
  {
    path: 'informes/actividades-generales',
    canActivate: [permisoGuard],
    data: { permiso: 'USUARIOS_VIEW' },
    component: ActividadesGeneralesComponent
  },
  {
    path: 'informes/actividades-modulo',
    canActivate: [permisoGuard],
    data: { permiso: 'USUARIOS_VIEW' },
    component: ActividadesModuloComponent
  },
  {
    path: 'informes/actividades-grupo-usuarios',
    canActivate: [permisoGuard],
    data: { permiso: 'USUARIOS_VIEW' },
    component: ActividadesGrupoUsuariosComponent
  },
  {
    path: 'informes/actividades-usuarios',
    canActivate: [permisoGuard],
    data: { permiso: 'USUARIOS_VIEW' },
    component: ActividadesUsuariosComponent
  }

];
