import { DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';
import { DemandaService } from '../../core/services/demanda.service';
import { DemandaDetalhe } from '../../models/demanda-detalhe.model';
import { ROTULOS_SITUACAO, SituacaoDemanda } from '../../models/demanda.model';
import { ROTULOS_STATUS_GRUPO, StatusGrupo } from '../../models/grupo.model';

/** Etapas da demanda, na ordem do fluxo. */
const ETAPAS: SituacaoDemanda[] = ['DISPONIVEL', 'EM_ANALISE', 'RESERVADA', 'ATRIBUIDA', 'ENCERRADA'];

type EstadoEtapa = 'feita' | 'atual' | 'futura';

/** Página de uma demanda: andamento, descrição, empresa, grupo responsável e histórico de pedidos. */
@Component({
  selector: 'app-demanda-detalhe',
  imports: [RouterLink, DatePipe],
  templateUrl: './demanda-detalhe.component.html',
  styles: [
    `
      .descricao {
        white-space: pre-line;
      }
      .etapas {
        display: flex;
        flex-wrap: wrap;
        gap: 0.5rem 0;
      }
      .etapa {
        flex: 1 1 0;
        min-width: 110px;
        text-align: center;
        position: relative;
      }
      /* linha ligando as bolinhas */
      .etapa:not(:first-child)::before {
        content: '';
        position: absolute;
        top: 14px;
        right: 50%;
        width: 100%;
        height: 3px;
        background: #dfe2e5;
        z-index: 0;
      }
      .etapa.feita:not(:first-child)::before,
      .etapa.atual:not(:first-child)::before {
        background: var(--uni-verde);
      }
      .bolinha {
        position: relative;
        z-index: 1;
        display: inline-flex;
        align-items: center;
        justify-content: center;
        width: 30px;
        height: 30px;
        border-radius: 50%;
        background: #dfe2e5;
        color: #707a84;
        font-size: 0.8rem;
        font-weight: 700;
      }
      .etapa.feita .bolinha {
        background: var(--uni-verde);
        color: var(--uni-preto);
      }
      .etapa.atual .bolinha {
        background: var(--uni-grafite);
        color: #fff;
        box-shadow: 0 0 0 4px rgba(0, 232, 143, 0.35);
      }
      .etapa.atual .rotulo {
        font-weight: 700;
      }
    `
  ]
})
export class DemandaDetalheComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly demandaService = inject(DemandaService);
  private readonly auth = inject(AuthService);

  readonly ehAdmin = this.auth.isAdmin();
  readonly ehEmpresa = this.auth.isEmpresa();
  readonly ehAluno = !this.ehAdmin && !this.ehEmpresa;
  readonly etapas = ETAPAS;
  readonly rotulosSituacao = ROTULOS_SITUACAO;
  readonly rotulosGrupo = ROTULOS_STATUS_GRUPO;

  detalhe: DemandaDetalhe | null = null;
  carregando = true;
  erro = false;

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.carregando = true;
    this.erro = false;
    this.demandaService.detalhar(id).subscribe({
      next: detalhe => {
        this.detalhe = detalhe;
        this.carregando = false;
      },
      // o aviso (404, 403...) já vem do errorInterceptor
      error: () => {
        this.carregando = false;
        this.erro = true;
      }
    });
  }

  /** Cada bolinha do andamento: já passou, é a atual ou ainda vem. */
  estado(etapa: SituacaoDemanda): EstadoEtapa {
    const atual = ETAPAS.indexOf(this.detalhe?.demanda.situacao ?? 'DISPONIVEL');
    const indice = ETAPAS.indexOf(etapa);
    if (indice < atual) {
      return 'feita';
    }
    return indice === atual ? 'atual' : 'futura';
  }

  /** "Java, Angular" vira etiquetas. */
  get tecnologias(): string[] {
    return (this.detalhe?.demanda.tecnologias ?? '')
      .split(/[,;]/)
      .map(t => t.trim())
      .filter(t => t.length > 0);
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

  nomes(membros: { nome: string }[]): string {
    return membros.map(m => m.nome).join(', ');
  }
}
