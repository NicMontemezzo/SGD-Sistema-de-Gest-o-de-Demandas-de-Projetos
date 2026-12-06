import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { MdbModalService } from 'mdb-angular-ui-kit/modal';
import { Subscription, interval, skip } from 'rxjs';
import { Curso, Demanda, Pagina, ROTULOS_CURSO, ROTULOS_SITUACAO, SituacaoDemanda } from '../../models/demanda.model';
import { Empresa } from '../../models/empresa.model';
import { Grupo, ROTULOS_STATUS_GRUPO, STATUS_ATIVOS } from '../../models/grupo.model';
import { AlunoService } from '../../core/services/aluno.service';
import { AuthService } from '../../core/services/auth.service';
import { DemandaService } from '../../core/services/demanda.service';
import { EmpresaService } from '../../core/services/empresa.service';
import { GrupoService } from '../../core/services/grupo.service';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { DemandaDetalheComponent } from '../demanda-detalhe/demanda-detalhe.component';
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
      /* indisponível fica cinza */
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
  private readonly alunoService = inject(AlunoService);
  private readonly assinaturas = new Subscription();

  readonly tamanhoPagina = 10;
  readonly situacoes = (Object.keys(ROTULOS_SITUACAO) as SituacaoDemanda[]).map(valor => ({
    valor,
    rotulo: ROTULOS_SITUACAO[valor]
  }));
  readonly rotulosGrupo = ROTULOS_STATUS_GRUPO;

  // RN-01: só ADMIN edita e exclui; ADMIN e EMPRESA criam (o back-end também barra)
  readonly ehAdmin = this.auth.isAdmin();
  readonly ehAluno = this.auth.perfil() === 'ALUNO';
  // o back-end filtra pelo token
  readonly ehEmpresa = this.auth.isEmpresa();

  empresas: Empresa[] = [];
  pagina: Pagina<Demanda> | null = null;
  carregando = false;
  meuGrupo: Grupo | null = null;
  /** Aluno: curso cadastrado pela coordenação (undefined = ainda carregando). */
  meuCurso: Curso | null | undefined = undefined;
  readonly rotulosCurso = ROTULOS_CURSO;

  filtroTitulo = '';
  filtroSituacao: SituacaoDemanda | '' = '';
  filtroEmpresaId: number | null = null;

  /** Aluno em grupo ativo não escolhe outra demanda. */
  get grupoAtivo(): boolean {
    return !!this.meuGrupo && STATUS_ATIVOS.includes(this.meuGrupo.status);
  }

  ngOnInit(): void {
    this.empresaService.listar().subscribe(lista => (this.empresas = lista));
    this.carregar(0);

    if (this.ehAluno) {
      this.alunoService.meuCurso().subscribe(curso => (this.meuCurso = curso));
      this.carregarMeuGrupo();
      // acompanha o pedido sem recarregar a página
      this.assinaturas.add(interval(INTERVALO_ATUALIZACAO_MS).subscribe(() => this.carregarMeuGrupo(true)));
    }
    if (this.ehAdmin) {
      // pedido novo: recarrega a lista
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

  detalhes(demanda: Demanda): void {
    this.modalService.open(DemandaDetalheComponent, { data: { demanda }, modalClass: 'modal-lg' });
  }

  /** O aluno monta o grupo e vira líder. */
  tenhoInteresse(demanda: Demanda): void {
    const modalRef = this.modalService.open(GrupoFormComponent, { data: { demanda }, modalClass: 'modal-lg' });
    modalRef.onClose.subscribe((grupo?: Grupo) => {
      if (grupo) {
        this.meuGrupo = grupo;
        this.notificacao.sucesso('Pedido enviado! Aguarde a análise da coordenação.');
      }
      // outro grupo pode ter pegado a demanda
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
        // apagou o último da página: volta uma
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
      // status mudou: recarrega a lista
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
      // recarrega sempre (RN-04)
      this.recarregar();
    });
  }
}
