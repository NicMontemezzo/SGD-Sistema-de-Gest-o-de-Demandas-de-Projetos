import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { MdbModalService } from 'mdb-angular-ui-kit/modal';
import { Subscription, interval, skip } from 'rxjs';
import { AprovarGrupoComponent } from '../../components/aprovar-grupo/aprovar-grupo.component';
import { GrupoService } from '../../core/services/grupo.service';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { Grupo, ROTULOS_STATUS_GRUPO, StatusGrupo } from '../../models/grupo.model';

/** Tela do ADMIN: pedidos dos grupos pelas demandas (analisar, dar prazo, registrar a resposta do demandante). */
@Component({
  selector: 'app-solicitacoes',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './solicitacoes.component.html'
})
export class SolicitacoesComponent implements OnInit, OnDestroy {
  private readonly grupoService = inject(GrupoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly modalService = inject(MdbModalService);
  private readonly assinaturas = new Subscription();

  readonly rotulos = ROTULOS_STATUS_GRUPO;

  grupos: Grupo[] = [];
  carregando = true;
  agora = Date.now();

  get aguardandoAdmin(): Grupo[] {
    return this.grupos.filter(g => g.status === 'AGUARDANDO_ADMIN');
  }

  get aguardandoDemandante(): Grupo[] {
    return this.grupos.filter(g => g.status === 'AGUARDANDO_DEMANDANTE');
  }

  get historico(): Grupo[] {
    return this.grupos
      .filter(g => g.status !== 'AGUARDANDO_ADMIN' && g.status !== 'AGUARDANDO_DEMANDANTE')
      .reverse();
  }

  ngOnInit(): void {
    this.carregar();
    // relógio da contagem regressiva do prazo
    this.assinaturas.add(interval(1000).subscribe(() => (this.agora = Date.now())));
    // pedido novo detectado pelo layout, ou prazo vencido no servidor: recarrega sozinho
    this.assinaturas.add(this.grupoService.pendentes$.pipe(skip(1)).subscribe(() => this.carregar(true)));
    this.assinaturas.add(interval(15000).subscribe(() => this.carregar(true)));
  }

  ngOnDestroy(): void {
    this.assinaturas.unsubscribe();
  }

  carregar(silencioso = false): void {
    this.grupoService.listar([], silencioso).subscribe({
      next: lista => {
        this.grupos = lista;
        this.carregando = false;
      },
      error: () => (this.carregando = false)
    });
  }

  nomes(grupo: Grupo): string {
    return grupo.membros.map(m => m.nome).join(', ');
  }

  /** Tempo que falta para o prazo do demandante vencer, ex.: "23 h 59 min" ou "45 s". */
  restante(grupo: Grupo): string {
    const ms = grupo.prazoConfirmacao ? new Date(grupo.prazoConfirmacao).getTime() - this.agora : 0;
    if (ms <= 0) {
      return 'vencendo...';
    }
    const s = Math.floor(ms / 1000);
    const d = Math.floor(s / 86400);
    const h = Math.floor((s % 86400) / 3600);
    const m = Math.floor((s % 3600) / 60);
    if (d > 0) return `${d} d ${h} h`;
    if (h > 0) return `${h} h ${m} min`;
    if (m > 0) return `${m} min ${s % 60} s`;
    return `${s} s`;
  }

  corStatus(status: StatusGrupo): string {
    switch (status) {
      case 'CONFIRMADO':
        return 'badge-success';
      case 'AGUARDANDO_ADMIN':
      case 'AGUARDANDO_DEMANDANTE':
        return 'badge-warning';
      default:
        return 'badge-secondary';
    }
  }

  aprovar(grupo: Grupo): void {
    const modalRef = this.modalService.open(AprovarGrupoComponent, { data: { grupo } });
    modalRef.onClose.subscribe((prazoMinutos?: number) => {
      if (!prazoMinutos) {
        return;
      }
      this.grupoService.aprovar(grupo.id, prazoMinutos).subscribe({
        next: () => {
          this.notificacao.sucesso(`${grupo.nome} aprovado. Aguardando o demandante.`);
          this.atualizarTudo();
        },
        error: () => this.atualizarTudo()
      });
    });
  }

  async recusarPedido(grupo: Grupo): Promise<void> {
    const ok = await this.notificacao.confirmar(
      `Recusar o pedido do ${grupo.nome}?`,
      `A demanda "${grupo.demandaTitulo}" volta a ficar disponível para outros grupos.`,
      'Sim, recusar'
    );
    if (ok) {
      this.grupoService.recusar(grupo.id).subscribe({
        next: () => {
          this.notificacao.sucesso('Pedido recusado. A demanda está disponível de novo.');
          this.atualizarTudo();
        },
        error: () => this.atualizarTudo()
      });
    }
  }

  async demandanteAceitou(grupo: Grupo): Promise<void> {
    const ok = await this.notificacao.confirmar(
      'O demandante aceitou o grupo?',
      `A demanda "${grupo.demandaTitulo}" fica com o ${grupo.nome}.`,
      'Sim, aceitou'
    );
    if (ok) {
      this.grupoService.confirmar(grupo.id).subscribe({
        next: () => {
          this.notificacao.sucesso(`Demanda em andamento com o ${grupo.nome}.`);
          this.atualizarTudo();
        },
        error: () => this.atualizarTudo()
      });
    }
  }

  async demandanteRecusou(grupo: Grupo): Promise<void> {
    const ok = await this.notificacao.confirmar(
      'O demandante recusou o grupo?',
      `A demanda "${grupo.demandaTitulo}" volta a ficar disponível para outros grupos.`,
      'Sim, recusou'
    );
    if (ok) {
      this.grupoService.recusar(grupo.id).subscribe({
        next: () => {
          this.notificacao.sucesso('A demanda está disponível de novo.');
          this.atualizarTudo();
        },
        error: () => this.atualizarTudo()
      });
    }
  }

  private atualizarTudo(): void {
    this.carregar(true);
    // atualiza também o sino da barra de navegação
    this.grupoService.listar(['AGUARDANDO_ADMIN'], true).subscribe(lista => this.grupoService.pendentes$.next(lista));
  }
}
