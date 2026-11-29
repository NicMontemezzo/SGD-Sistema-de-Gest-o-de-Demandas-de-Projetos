import { DatePipe } from '@angular/common';
import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { Subscription, interval } from 'rxjs';
import { GrupoService } from '../../core/services/grupo.service';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { Grupo, StatusGrupo } from '../../models/grupo.model';

const INTERVALO_ATUALIZACAO_MS = 15000;

/** Rótulos do ponto de vista da empresa (para ela, "demandante" é ela mesma). */
const ROTULOS: Partial<Record<StatusGrupo, string>> = {
  CONFIRMADO: 'Aceito',
  RECUSADO_DEMANDANTE: 'Recusado',
  EXPIRADO: 'Prazo expirado'
};

/** Tela da EMPRESA: grupos que a coordenação aprovou para as demandas dela, para aceitar ou recusar. */
@Component({
  selector: 'app-pedidos-empresa',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './pedidos-empresa.component.html'
})
export class PedidosEmpresaComponent implements OnInit, OnDestroy {
  private readonly grupoService = inject(GrupoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly assinaturas = new Subscription();

  readonly rotulos = ROTULOS;

  grupos: Grupo[] = [];
  carregando = true;
  agora = Date.now();

  get aguardando(): Grupo[] {
    return this.grupos.filter(g => g.status === 'AGUARDANDO_DEMANDANTE');
  }

  get respondidos(): Grupo[] {
    return this.grupos.filter(g => g.status !== 'AGUARDANDO_DEMANDANTE');
  }

  ngOnInit(): void {
    this.carregar();
    this.assinaturas.add(interval(1000).subscribe(() => (this.agora = Date.now())));
    // pedido novo aprovado pela coordenação ou prazo vencido: atualiza sozinho
    this.assinaturas.add(interval(INTERVALO_ATUALIZACAO_MS).subscribe(() => this.carregar(true)));
  }

  ngOnDestroy(): void {
    this.assinaturas.unsubscribe();
  }

  carregar(silencioso = false): void {
    this.grupoService.listarDaEmpresa(silencioso).subscribe({
      next: lista => {
        this.grupos = lista;
        this.carregando = false;
      },
      error: () => (this.carregando = false)
    });
  }

  integrantes(grupo: Grupo): string {
    return [`${grupo.liderNome} (líder)`, ...grupo.membros.map(m => m.nome)].join(', ');
  }

  /** Tempo que falta para o prazo vencer, ex.: "23 h 59 min" ou "45 s". */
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
    return status === 'CONFIRMADO' ? 'badge-success' : 'badge-secondary';
  }

  async aceitar(grupo: Grupo): Promise<void> {
    const ok = await this.notificacao.confirmar(
      `Aceitar o ${grupo.nome}?`,
      `O grupo fica com a demanda "${grupo.demandaTitulo}" e ela passa para "Em andamento".`,
      'Sim, aceitar'
    );
    if (ok) {
      this.grupoService.confirmar(grupo.id).subscribe({
        next: () => {
          this.notificacao.sucesso(`Grupo aceito. "${grupo.demandaTitulo}" está em andamento.`);
          this.carregar(true);
        },
        error: () => this.carregar(true)
      });
    }
  }

  async recusar(grupo: Grupo): Promise<void> {
    const ok = await this.notificacao.confirmar(
      `Recusar o ${grupo.nome}?`,
      `A demanda "${grupo.demandaTitulo}" volta a ficar disponível para outros grupos.`,
      'Sim, recusar'
    );
    if (ok) {
      this.grupoService.recusar(grupo.id).subscribe({
        next: () => {
          this.notificacao.sucesso('Grupo recusado. A demanda está disponível de novo.');
          this.carregar(true);
        },
        error: () => this.carregar(true)
      });
    }
  }
}
