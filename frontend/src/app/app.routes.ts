import { Routes } from '@angular/router';
import { LayoutComponent } from './layout/layout.component';
import { NaoEncontradaComponent } from './pages/nao-encontrada/nao-encontrada.component';
import { DemandaListaComponent } from './components/demanda-lista/demanda-lista.component';
import { adminGuard, authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    title: 'SGD | Entrar',
    loadComponent: () => import('./pages/login/login.component').then((m) => m.LoginComponent)
  },
  {
    // rotas filhas abrem dentro do <router-outlet> do layout (navbar fica fixa)
    path: '',
    component: LayoutComponent,
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    children: [
      { path: '', redirectTo: 'demandas', pathMatch: 'full' },
      { path: 'demandas', title: 'SGD | Demandas', component: DemandaListaComponent },
      {
        // pedidos dos grupos: só a coordenação (ADMIN)
        path: 'solicitacoes',
        title: 'SGD | Solicitações',
        canActivate: [adminGuard],
        loadComponent: () =>
          import('./pages/solicitacoes/solicitacoes.component').then((m) => m.SolicitacoesComponent)
      }
    ]
  },
  { path: '**', title: 'SGD | Página não encontrada', component: NaoEncontradaComponent }
];
