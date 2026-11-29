import { Routes } from '@angular/router';
import { LayoutComponent } from './layout/layout.component';
import { NaoEncontradaComponent } from './pages/nao-encontrada/nao-encontrada.component';
import { DemandaListaComponent } from './components/demanda-lista/demanda-lista.component';
import { adminGuard, authGuard, empresaGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    title: 'SGD | Entrar',
    loadComponent: () => import('./pages/login/login.component').then((m) => m.LoginComponent)
  },
  {
    // público: a empresa se cadastra e espera a coordenação aprovar
    path: 'cadastro',
    title: 'SGD | Cadastro de empresa',
    loadComponent: () =>
      import('./pages/cadastro-empresa/cadastro-empresa.component').then((m) => m.CadastroEmpresaComponent)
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
      },
      {
        // cadastros das empresas: só a coordenação (ADMIN)
        path: 'empresas',
        title: 'SGD | Empresas',
        canActivate: [adminGuard],
        loadComponent: () => import('./pages/empresas/empresas.component').then((m) => m.EmpresasComponent)
      },
      {
        // grupos aprovados para as demandas da empresa: só a EMPRESA
        path: 'pedidos',
        title: 'SGD | Pedidos dos grupos',
        canActivate: [empresaGuard],
        loadComponent: () =>
          import('./pages/pedidos-empresa/pedidos-empresa.component').then((m) => m.PedidosEmpresaComponent)
      }
    ]
  },
  { path: '**', title: 'SGD | Página não encontrada', component: NaoEncontradaComponent }
];
