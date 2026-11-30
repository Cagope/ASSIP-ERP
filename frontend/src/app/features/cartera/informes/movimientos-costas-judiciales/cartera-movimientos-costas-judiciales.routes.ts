import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const CARTERA_MOVIMIENTOS_COSTAS_JUDICIALES_ROUTES: Routes = [{path:'',canActivate:[permisoGuard],data:{permiso:'CARTERA_INFORMES_GENERALES_VIEW'},loadComponent:()=>import('./cartera-movimientos-costas-judiciales.component').then(m=>m.CarteraMovimientosCostasJudicialesComponent)}];
