import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const CARTERA_MOVIMIENTOS_INTERESES_CAUSADOS_ROUTES: Routes = [{path:'',canActivate:[permisoGuard],data:{permiso:'CARTERA_INFORMES_GENERALES_VIEW'},loadComponent:()=>import('./cartera-movimientos-intereses-causados.component').then(m=>m.CarteraMovimientosInteresesCausadosComponent)}];
