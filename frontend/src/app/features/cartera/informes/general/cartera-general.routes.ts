import { Routes } from '@angular/router';
import { permisoGuard } from '../../../../core/auth/permiso.guard';
export const CARTERA_GENERAL_ROUTES: Routes = [{path:'',canActivate:[permisoGuard],data:{permiso:'CARTERA_INFORMES_GENERALES_VIEW'},loadComponent:()=>import('./cartera-general.component').then(m=>m.CarteraGeneralComponent)}];
