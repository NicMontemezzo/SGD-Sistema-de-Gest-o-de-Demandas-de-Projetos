import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Subscription, switchMap, timer } from 'rxjs';
import { AuthService } from '../core/services/auth.service';
import { GrupoService } from '../core/services/grupo.service';
import { Grupo } from '../models/grupo.model';

interface Aviso {
  id: number;
  texto: string;
}

const INTERVALO_NOTIFICACOES_MS = 10000;
const DURACAO_AVISO_MS = 10000;

/**
 * Navbar (MDB) com o usuário logado e o botão Sair. As páginas abrem no <router-outlet>.
 * Para o ADMIN, consulta de tempos em tempos os pedidos novos dos grupos e mostra no sino e num aviso.
 */
@Component({
  selector: 'app-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './layout.component.html',
  styleUrl: './layout.component.scss'
})
export class LayoutComponent implements OnInit, OnDestroy {
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly grupoService = inject(GrupoService);
  private assinatura?: Subscription;

  // nome e perfil gravados pelo auth.service no login
  readonly nome = this.auth.nome() ?? '';
  readonly ehAdmin = this.auth.isAdmin();
  readonly perfil = this.ehAdmin ? 'Administrador' : 'Aluno';

  pendentes: Grupo[] = [];
  avisos: Aviso[] = [];
  sinoAberto = false;
  private readonly jaAvisados = new Set<number>();

  ngOnInit(): void {
    if (!this.ehAdmin) {
      return;
    }
    this.assinatura = timer(0, INTERVALO_NOTIFICACOES_MS)
      .pipe(switchMap(() => this.grupoService.listar(['AGUARDANDO_ADMIN'], true)))
      .subscribe({
        next: lista => {
          this.pendentes = lista;
          lista.filter(g => !this.jaAvisados.has(g.id)).forEach(g => this.avisar(g));
          this.grupoService.pendentes$.next(lista);
        }
      });
  }

  ngOnDestroy(): void {
    this.assinatura?.unsubscribe();
  }

  /** "O Grupo Y, liderado pelo aluno X, quer a demanda Z." */
  mensagem(g: Grupo): string {
    return `O ${g.nome}, liderado pelo aluno ${g.liderNome}, quer a demanda "${g.demandaTitulo}".`;
  }

  abrirSolicitacoes(): void {
    this.sinoAberto = false;
    this.avisos = [];
    this.router.navigate(['/solicitacoes']);
  }

  fecharAviso(aviso: Aviso): void {
    this.avisos = this.avisos.filter(a => a !== aviso);
  }

  sair(): void {
    this.auth.logout();
    this.router.navigate(['/login']);
  }

  private avisar(g: Grupo): void {
    this.jaAvisados.add(g.id);
    const aviso: Aviso = { id: g.id, texto: this.mensagem(g) };
    this.avisos = [...this.avisos, aviso].slice(-3);
    setTimeout(() => this.fecharAviso(aviso), DURACAO_AVISO_MS);
  }
}
