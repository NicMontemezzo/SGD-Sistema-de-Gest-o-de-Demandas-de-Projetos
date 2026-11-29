import { DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { EmpresaService } from '../../core/services/empresa.service';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { EmpresaDetalhe, ROTULOS_STATUS_EMPRESA, StatusEmpresa } from '../../models/empresa.model';

type Aba = StatusEmpresa | 'TODAS';

/** Tela do ADMIN: confere e aprova os cadastros das empresas; reprova, desativa ou reativa com motivo. */
@Component({
  selector: 'app-empresas',
  standalone: true,
  imports: [DatePipe],
  templateUrl: './empresas.component.html'
})
export class EmpresasComponent implements OnInit {
  private readonly empresaService = inject(EmpresaService);
  private readonly notificacao = inject(NotificacaoService);

  readonly rotulos = ROTULOS_STATUS_EMPRESA;
  readonly abas: { valor: Aba; rotulo: string }[] = [
    { valor: 'PENDENTE', rotulo: 'Aguardando análise' },
    { valor: 'APROVADA', rotulo: 'Aprovadas' },
    { valor: 'REPROVADA', rotulo: 'Reprovadas' },
    { valor: 'DESATIVADA', rotulo: 'Desativadas' },
    { valor: 'TODAS', rotulo: 'Todas' }
  ];

  empresas: EmpresaDetalhe[] = [];
  aba: Aba = 'PENDENTE';
  carregando = true;

  get visiveis(): EmpresaDetalhe[] {
    return this.aba === 'TODAS' ? this.empresas : this.empresas.filter(e => e.status === this.aba);
  }

  contar(aba: Aba): number {
    return aba === 'TODAS' ? this.empresas.length : this.empresas.filter(e => e.status === aba).length;
  }

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.empresaService.listarCadastros().subscribe({
      next: lista => {
        this.empresas = lista;
        this.carregando = false;
      },
      error: () => (this.carregando = false)
    });
  }

  corStatus(status: StatusEmpresa): string {
    switch (status) {
      case 'APROVADA':
        return 'badge-success';
      case 'PENDENTE':
        return 'badge-warning';
      case 'REPROVADA':
        return 'badge-danger';
      default:
        return 'badge-secondary';
    }
  }

  async aprovar(empresa: EmpresaDetalhe): Promise<void> {
    const reativar = empresa.status !== 'PENDENTE';
    const ok = await this.notificacao.confirmar(
      reativar ? `Reativar ${empresa.nome}?` : `Aprovar ${empresa.nome}?`,
      reativar
        ? 'A empresa volta a entrar no sistema.'
        : `Confira o CNPJ ${empresa.cnpj} e os dados do responsável antes. A empresa passa a entrar com ${empresa.email}.`,
      reativar ? 'Sim, reativar' : 'Sim, aprovar'
    );
    if (ok) {
      this.empresaService.aprovar(empresa.id).subscribe({
        next: () => {
          this.notificacao.sucesso(reativar ? 'Empresa reativada.' : 'Cadastro aprovado.');
          this.carregar();
        },
        error: () => this.carregar()
      });
    }
  }

  async reprovar(empresa: EmpresaDetalhe): Promise<void> {
    const motivo = await this.notificacao.pedirTexto(
      `Reprovar ${empresa.nome}?`,
      'Motivo (a empresa vê este texto ao tentar entrar)',
      'Reprovar'
    );
    if (motivo) {
      this.empresaService.reprovar(empresa.id, motivo).subscribe({
        next: () => {
          this.notificacao.sucesso('Cadastro reprovado.');
          this.carregar();
        },
        error: () => this.carregar()
      });
    }
  }

  async desativar(empresa: EmpresaDetalhe): Promise<void> {
    const motivo = await this.notificacao.pedirTexto(
      `Desativar ${empresa.nome}?`,
      'Motivo (só a coordenação vê; a empresa deixa de entrar)',
      'Desativar'
    );
    if (motivo) {
      this.empresaService.desativar(empresa.id, motivo).subscribe({
        next: () => {
          this.notificacao.sucesso('Empresa desativada.');
          this.carregar();
        },
        error: () => this.carregar()
      });
    }
  }
}
