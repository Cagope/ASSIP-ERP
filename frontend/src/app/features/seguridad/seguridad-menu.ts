// ========================================================
// 🔐 Menú del esquema Seguridad
// --------------------------------------------------------
// Este archivo pertenece exclusivamente al módulo SEGURIDAD.
// Aquí se definen las opciones del submenú visible en el panel lateral.
// ========================================================

export const seguridadMenu = {
  title: 'Seguridad',
  items: [

    // =====================================================
    // USUARIOS
    // =====================================================

    {
      label: 'Usuarios',
      route: '/seguridad/usuarios',
      permiso: 'USUARIOS_VIEW'
    },

    // =====================================================
    // ROLES
    // =====================================================

    {
      label: 'Roles',
      route: '/seguridad/roles',
      permiso: 'ROLES_VIEW'
    },

    // =====================================================
    // PERMISOS
    // =====================================================

    {
      label: 'Permisos',
      route: '/seguridad/permisos',
      permiso: 'PERMISOS_VIEW'
    },

    {
      label: 'Informes',
      children: [
        {
          label: 'Usuarios, Roles y Permisos',
          route: '/seguridad/informes/usuarios-roles-permisos',
          permiso: 'USUARIOS_VIEW'
        },
        {
          label: 'Resumen de Actividades',
          route: '/seguridad/informes/resumen-actividades',
          permiso: 'USUARIOS_VIEW'
        },
        {
          label: 'Actividades Generales',
          route: '/seguridad/informes/actividades-generales',
          permiso: 'USUARIOS_VIEW'
        },
        {
          label: 'Actividades por Módulo',
          route: '/seguridad/informes/actividades-modulo',
          permiso: 'USUARIOS_VIEW'
        },
        {
          label: 'Actividades por Grupo de Usuarios',
          route: '/seguridad/informes/actividades-grupo-usuarios',
          permiso: 'USUARIOS_VIEW'
        },
        {
          label: 'Actividades de Usuarios',
          route: '/seguridad/informes/actividades-usuarios',
          permiso: 'USUARIOS_VIEW'
        }
      ]
    }

  ],
};
