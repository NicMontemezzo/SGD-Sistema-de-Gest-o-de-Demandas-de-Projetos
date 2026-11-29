import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MdbModalService } from 'mdb-angular-ui-kit/modal';
import { Subscription, interval, skip } from 'rxjs';
import { Demanda, Pagina, ROTULOS_SITUACAO, SituacaoDemanda } from '../../models/demanda.model';
import { Empresa } from '../../models/empresa.model';
import { Grupo, ROTULOS_STATUS_GRUPO, STATUS_ATIVOS } from '../../models/grupo.model';
import { AuthService } from '../../core/services/auth.service';
import { DemandaService } from '../../core/services/demanda.service';
import { EmpresaService } from '../../core/services/empresa.service';
import { GrupoService } from '../../core/services/grupo.service';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { DemandaFormComponent } from '../demanda-form/demanda-form.component';
import { GrupoFormComponent } from '../grupo-form/grupo-form.component';

const INTERVALO_ATUALIZACAO_MS = 10000;

@Component({
  selector: 'app-demanda-lista',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './demanda-lista.component.html',
  styles: [
    `
      /* demanda que não está mais disponível (escolhida por um grupo ou encerrada) fica cinza */
      tr.indisponivel td {
        color: #9e9e9e;
        background-color: #f3f3f3;
      }
    `
  ]
})
export class DemandaListaComponent implements OnInit, OnDestroy {
  private readonly demandaService = inject(DemandaService);
  private readonly empresaService = inject(EmpresaService);
  private readonly grupoService = inject(GrupoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly modalService = inject(MdbModalService);
  private readonly auth = inject(AuthService);
  private readonly assinaturas = new Subscription();

  readonly tamanhoPagina = 10;
  readonly situacoes = (Object.keys(ROTULOS_SITUACAO) as SituacaoDemanda[]).map(valor => ({
    valor,
    rotulo: ROTULOS_SITUACAO[valor]
  }));
  readonly rotulosGrupo = ROTULOS_STATUS_GRUPO;

  // RN-01: só ADMIN vê os botões. Esconder é só conforto: o back-end continua barrando quem não é ADMIN (403).
  readonly ehAdmin = this.auth.isAdmin();
  readonly ehAluno = this.auth.perfil() === 'ALUNO';
  // a EMPRESA só recebe as próprias demandas (o back-end filtra pelo token)
  readonly ehEmpresa = this.auth.isEmpresa();

  empresas: Empresa[] = [];
  pagina: Pagina<Demanda> | null = null;
  carregando = false;
  meuGrupo: Grupo | null = null;

  filtroTitulo = '';
  filtroSituacao: SituacaoDemanda | '' = '';
  filtroEmpresaId: number | null = null;

  /** O aluno já está num grupo ativo: não pode escolher outra demanda. */
  get grupoAtivo(): boolean {
    return !!this.meuGrupo && STATUS_ATIVOS.includes(this.meuGrupo.status);
  }

  ngOnInit(): void {
    this.empresaService.listar().subscribe(lista => (this.empresas = lista));
    this.carregar(0);

    if (this.ehAluno) {
      this.carregarMeuGrupo();
      // acompanha a análise da coordenação e a resposta do demandante sem precisar recarregar a página
      this.assinaturas.add(interval(INTERVALO_ATUALIZACAO_MS).subscribe(() => this.carregarMeuGrupo(true)));
    }
    if (this.ehAdmin) {
      // pedido novo de grupo (detectado pelo layout): a demanda já aparece cinza na lista
      this.assinaturas.add(this.grupoService.pendentes$.pipe(skip(1)).subscribe(() => this.recarregar(true)));
    }
  }

  ngOnDestroy(): void {
    this.assinaturas.unsubscribe();
  }

  carregar(numeroPagina: number, silencioso = false): void {
    this.carregando = !silencioso;
    this.demandaService
      .listar(numeroPagina, this.tamanhoPagina, {
        titulo: this.filtroTitulo.trim(),
        situacao: this.filtroSituacao,
        empresaId: this.filtroEmpresaId ?? undefined
      })
      .subscribe({
        next: resposta => {
          this.pagina = resposta;
          this.carregando = false;
        },
        // o aviso ao usuário já vem do errorInterceptor
        error: () => (this.carregando = false)
      });
  }

  buscar(): void {
    this.carregar(0);
  }

  limparFiltros(): void {
    this.filtroTitulo = '';
    this.filtroSituacao = '';
    this.filtroEmpresaId = null;
    this.carregar(0);
  }

  irParaPagina(numeroPagina: number): void {
    if (!this.pagina || numeroPagina < 0 || numeroPagina >= this.pagina.totalPages) {
      return;
    }
    this.carregar(numeroPagina);
  }

  rotuloSituacao(situacao: SituacaoDemanda): string {
    return ROTULOS_SITUACAO[situacao] ?? situacao;
  }

  ehDoMeuGrupo(demanda: Demanda): boolean {
    return this.grupoAtivo && this.meuGrupo?.demandaId === demanda.id;
  }

  colegas(grupo: Grupo): string {
    return grupo.membros.map(m => m.nome).join(', ');
  }

  novo(): void {
    this.abrirFormulario(null);
  }

  editar(demanda: Demanda): void {
    this.abrirFormulario(demanda);
  }

  /** O aluno escolhe a demanda e monta o grupo (vira o líder). */
  tenhoInteresse(demanda: Demanda): void {
    const modalRef = this.modalService.open(GrupoFormComponent, { data: { demanda }, modalClass: 'modal-lg' });
    modalRef.onClose.subscribe((grupo?: Grupo) => {
      if (grupo) {
        this.meuGrupo = grupo;
        this.notificacao.sucesso('Pedido enviado! Aguarde a análise da coordenação.');
      }
      // recarrega sempre: outro grupo pode ter escolhido a demanda enquanto o modal estava aberto
      this.recarregar();
    });
  }

  async excluir(demanda: Demanda): Promise<void> {
    const confirmado = await this.notificacao.confirmar(
      `Excluir "${demanda.titulo}"?`,
      'Esta ação não pode ser desfeita.',
      'Sim, excluir'
    );
    if (!confirmado) {
      return;
    }

    this.demandaService.excluir(demanda.id).subscribe({
      next: () => {
        this.notificacao.sucesso('Demanda excluída.');
        // se apagou o último item de uma página que não é a primeira, volta uma página
        const eraUltimoDaPagina = this.pagina?.content.length === 1 && this.pagina.number > 0;
        this.carregar(eraUltimoDaPagina ? this.pagina!.number - 1 : (this.pagina?.number ?? 0));
      },
      // 403, 404 etc. já são avisados pelo errorInterceptor
      error: () => this.recarregar()
    });
  }

  private recarregar(silencioso = false): void {
    this.carregar(this.pagina?.number ?? 0, silencioso);
  }

  private carregarMeuGrupo(silencioso = false): void {
    const anterior = this.meuGrupo?.status;
    this.grupoService.meu(silencioso).subscribe(grupo => {
      this.meuGrupo = grupo;
      // a coordenação ou o demandante responderam: a situação da demanda na lista também mudou
      if (silencioso && grupo && anterior && grupo.status !== anterior) {
        this.recarregar(true);
      }
    });
  }

  private abrirFormulario(demanda: Demanda | null): void {
    const modalRef = this.modalService.open(DemandaFormComponent, {
      data: { demanda },
      modalClass: 'modal-lg'
    });
    modalRef.onClose.subscribe(salva => {
      if (salva) {
        this.notificacao.sucesso(demanda ? 'Demanda atualizada.' : 'Demanda criada.');
      }
      // recarrega sempre: mesmo cancelando, outra pessoa pode ter alterado a demanda (RN-04)
      this.recarregar();
    });
  }
}
