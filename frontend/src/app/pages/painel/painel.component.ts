import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Subscription, catchError, of, switchMap, timer } from 'rxjs';
import { AuthService } from '../../core/services/auth.service';
import { PainelService } from '../../core/services/painel.service';
import { ROTULOS_SITUACAO, SituacaoDemanda } from '../../models/demanda.model';
import { ROTULOS_STATUS_GRUPO, StatusGrupo } from '../../models/grupo.model';
import { Painel } from '../../models/painel.model';

const INTERVALO_ATUALIZACAO_MS = 10000;
/** Abaixo disto o prazo do demandante fica vermelho. */
const PRAZO_URGENTE_MS = 60 * 60 * 1000;

interface Cartao {
  titulo: string;
  valor: number;
  icone: string;
  /** Rota aberta ao clicar (opcional). */
  link?: string;
  /** Pede atenção (cor de alerta) quando há algo a fazer. */
  alerta?: boolean;
}

interface Barra {
  rotulo: string;
  valor: number;
  percentual: number;
  /** Classe de cor (bg-*) da barra. */
  cor: string;
}

const COR_SITUACAO: Record<SituacaoDemanda, string> = {
  DISPONIVEL: 'bg-success',
  EM_ANALISE: 'bg-warning',
  RESERVADA: 'bg-info',
  ATRIBUIDA: 'bg-dark',
  ENCERRADA: 'bg-secondary'
};

const COR_STATUS_GRUPO: Record<StatusGrupo, string> = {
  AGUARDANDO_ADMIN: 'bg-warning',
  AGUARDANDO_DEMANDANTE: 'bg-info',
  CONFIRMADO: 'bg-success',
  RECUSADO_ADMIN: 'bg-danger',
  RECUSADO_DEMANDANTE: 'bg-danger',
  EXPIRADO: 'bg-secondary'
};

/** Tela inicial: números e andamento do fluxo, de acordo com o perfil. */
@Component({
  selector: 'app-painel',
  imports: [RouterLink, DatePipe],
  templateUrl: './painel.component.html',
  styles: [
    `
      .cartao {
        border-left: 4px solid var(--uni-verde);
      }
      .cartao.alerta {
        border-left-color: #ffa900;
      }
      .cartao-valor {
        font-family: var(--uni-fonte-titulo);
        font-size: 2.4rem;
        font-weight: 700;
        line-height: 1;
      }
    `
  ]
})
export class PainelComponent implements OnInit, OnDestroy {
  private readonly painelService = inject(PainelService);
  private readonly auth = inject(AuthService);
  private readonly assinaturas = new Subscription();

  readonly nome = this.auth.nome() ?? '';
  readonly ehAdmin = this.auth.isAdmin();
  readonly ehEmpresa = this.auth.isEmpresa();
  readonly ehAluno = !this.ehAdmin && !this.ehEmpresa;

  painel: Painel | null = null;
  carregando = true;
  erro = false;
  /** Atualizado a cada consulta; base da contagem regressiva. */
  agora = Date.now();

  cartoes: Cartao[] = [];
  barrasDemandas: Barra[] = [];
  barrasGrupos: Barra[] = [];
  totalDemandas = 0;
  totalGrupos = 0;

  ngOnInit(): void {
    this.assinaturas.add(
      timer(0, INTERVALO_ATUALIZACAO_MS)
        .pipe(switchMap(() => this.painelService.obter().pipe(catchError(() => of(null)))))
        .subscribe(painel => this.aplicar(painel))
    );
  }

  ngOnDestroy(): void {
    this.assinaturas.unsubscribe();
  }

  recarregar(): void {
    this.carregando = true;
    this.painelService
      .obter()
      .pipe(catchError(() => of(null)))
      .subscribe(painel => this.aplicar(painel));
  }

  /** Tempo que falta para o prazo, em texto curto. */
  restante(prazoIso: string): string {
    const ms = Date.parse(prazoIso) - this.agora;
    if (ms <= 0) {
      return 'vencido';
    }
    const minutos = Math.floor(ms / 60000);
    if (minutos < 1) {
      return 'menos de 1 min';
    }
    const horas = Math.floor(minutos / 60);
    const dias = Math.floor(horas / 24);
    if (dias >= 1) {
      return `${dias}d ${horas % 24}h`;
    }
    return horas >= 1 ? `${horas}h ${minutos % 60}min` : `${minutos}min`;
  }

  urgente(prazoIso: string): boolean {
    return Date.parse(prazoIso) - this.agora < PRAZO_URGENTE_MS;
  }

  private aplicar(painel: Painel | null): void {
    this.carregando = false;
    this.agora = Date.now();
    if (!painel) {
      // mantém o último painel bom na tela; só avisa se nunca carregou
      this.erro = true;
      return;
    }
    this.erro = false;
    this.painel = painel;
    this.montar(painel);
  }

  private montar(p: Painel): void {
    const d = p.demandasPorSituacao;
    const g = p.gruposPorStatus;
    this.totalDemandas = Object.values(d).reduce((soma, n) => soma + n, 0);
    this.totalGrupos = Object.values(g).reduce((soma, n) => soma + (n ?? 0), 0);

    this.barrasDemandas = (Object.keys(ROTULOS_SITUACAO) as SituacaoDemanda[]).map(s => ({
      rotulo: ROTULOS_SITUACAO[s],
      valor: d[s] ?? 0,
      percentual: this.percentual(d[s] ?? 0, this.totalDemandas),
      cor: COR_SITUACAO[s]
    }));
    this.barrasGrupos = (Object.keys(ROTULOS_STATUS_GRUPO) as StatusGrupo[]).map(s => ({
      rotulo: ROTULOS_STATUS_GRUPO[s],
      valor: g[s] ?? 0,
      percentual: this.percentual(g[s] ?? 0, this.totalGrupos),
      cor: COR_STATUS_GRUPO[s]
    }));

    if (this.ehAdmin) {
      const analise = g.AGUARDANDO_ADMIN ?? 0;
      const empresas = p.empresasPorStatus.PENDENTE ?? 0;
      this.cartoes = [
        { titulo: 'Demandas', valor: this.totalDemandas, icone: 'fa-folder-open', link: '/demandas' },
        { titulo: 'Disponíveis', valor: d.DISPONIVEL ?? 0, icone: 'fa-check-circle', link: '/demandas' },
        { titulo: 'Grupos para analisar', valor: analise, icone: 'fa-users', link: '/solicitacoes', alerta: analise > 0 },
        { titulo: 'Aguardando demandante', valor: g.AGUARDANDO_DEMANDANTE ?? 0, icone: 'fa-hourglass-half' },
        { titulo: 'Empresas pendentes', valor: empresas, icone: 'fa-building', link: '/empresas', alerta: empresas > 0 },
        { titulo: 'Alunos em grupos', valor: p.alunosEmGrupos, icone: 'fa-user-graduate' }
      ];
    } else if (this.ehEmpresa) {
      const responder = g.AGUARDANDO_DEMANDANTE ?? 0;
      this.cartoes = [
        { titulo: 'Minhas demandas', valor: this.totalDemandas, icone: 'fa-folder-open', link: '/demandas' },
        { titulo: 'Disponíveis', valor: d.DISPONIVEL ?? 0, icone: 'fa-check-circle', link: '/demandas' },
        { titulo: 'Pedidos para responder', valor: responder, icone: 'fa-inbox', link: '/pedidos', alerta: responder > 0 },
        { titulo: 'Em andamento', valor: d.ATRIBUIDA ?? 0, icone: 'fa-play-circle' }
      ];
    } else {
      this.cartoes = [
        { titulo: 'Demandas disponíveis', valor: d.DISPONIVEL ?? 0, icone: 'fa-check-circle', link: '/demandas' },
        { titulo: 'Em andamento', valor: d.ATRIBUIDA ?? 0, icone: 'fa-play-circle' },
        { titulo: 'Total de demandas', valor: this.totalDemandas, icone: 'fa-folder-open' }
      ];
    }
  }

  private percentual(valor: number, total: number): number {
    return total > 0 ? Math.round((valor / total) * 100) : 0;
  }
}
