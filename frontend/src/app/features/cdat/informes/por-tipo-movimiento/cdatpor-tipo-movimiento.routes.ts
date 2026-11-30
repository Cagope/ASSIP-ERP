import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const POR_TIPO_MOVIMIENTO_ROUTES: Routes = [{path:'',loadComponent:()=>import('./cdatpor-tipo-movimiento.component').then(m=>m.PorTipoMovimientoComponent),canActivate:[permisoGuard],data:{permiso:'CDAT_INFORMES_VIEW'}}];
