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
    // público
    path: 'cadastro',
    title: 'SGD | Cadastro de empresa',
    loadComponent: () =>
      import('./pages/cadastro-empresa/cadastro-empresa.component').then((m) => m.CadastroEmpresaComponent)
  },
  {
    // rotas filhas dentro do layout
    path: '',
    component: LayoutComponent,
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    children: [
      { path: '', redirectTo: 'demandas', pathMatch: 'full' },
      { path: 'demandas', title: 'SGD | Demandas', component: DemandaListaComponent },
      {
        // só ADMIN
        path: 'solicitacoes',
        title: 'SGD | Solicitações',
        canActivate: [adminGuard],
        loadComponent: () =>
          import('./pages/solicitacoes/solicitacoes.component').then((m) => m.SolicitacoesComponent)
      },
      {
        // só ADMIN
        path: 'empresas',
        title: 'SGD | Empresas',
        canActivate: [adminGuard],
        loadComponent: () => import('./pages/empresas/empresas.component').then((m) => m.EmpresasComponent)
      },
      {
        // só ADMIN
        path: 'alunos',
        title: 'SGD | Alunos',
        canActivate: [adminGuard],
        loadComponent: () => import('./pages/alunos/alunos.component').then((m) => m.AlunosComponent)
      },
      {
        // só ADMIN
        path: 'areas-atuacao',
        title: 'SGD | Áreas de atuação',
        canActivate: [adminGuard],
        loadComponent: () =>
          import('./pages/areas-atuacao/areas-atuacao.component').then((m) => m.AreasAtuacaoComponent)
      },
      {
        // só EMPRESA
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
