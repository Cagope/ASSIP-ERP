import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const MOVIMIENTOS_POR_VALOR_ROUTES: Routes = [{path:'',loadComponent:()=>import('./cdatmovimientos-por-valor.component').then(m=>m.MovimientosPorValorComponent),canActivate:[permisoGuard],data:{permiso:'CDAT_INFORMES_VIEW'}}];
