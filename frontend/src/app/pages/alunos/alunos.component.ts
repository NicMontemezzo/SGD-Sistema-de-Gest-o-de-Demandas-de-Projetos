import { DatePipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MdbModalService } from 'mdb-angular-ui-kit/modal';
import { AlunoFormComponent } from '../../components/aluno-form/aluno-form.component';
import { AlunoService } from '../../core/services/aluno.service';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { AlunoCadastro } from '../../models/aluno.model';
import { CURSOS, Curso, ROTULOS_CURSO } from '../../models/demanda.model';

/** ADMIN: CRUD de alunos (cada aluno ligado ao seu curso). */
@Component({
  selector: 'app-alunos',
  standalone: true,
  imports: [DatePipe, FormsModule],
  templateUrl: './alunos.component.html'
})
export class AlunosComponent implements OnInit {
  private readonly alunoService = inject(AlunoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly modalService = inject(MdbModalService);

  readonly rotulosCurso = ROTULOS_CURSO;
  readonly cursos = [...CURSOS].sort((a, b) => ROTULOS_CURSO[a].localeCompare(ROTULOS_CURSO[b]));

  alunos: AlunoCadastro[] = [];
  carregando = true;
  filtroBusca = '';
  filtroCurso: Curso | '' = '';

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando = true;
    this.alunoService.listar(this.filtroBusca.trim(), this.filtroCurso).subscribe({
      next: lista => {
        this.alunos = lista;
        this.carregando = false;
      },
      error: () => (this.carregando = false)
    });
  }

  limparFiltros(): void {
    this.filtroBusca = '';
    this.filtroCurso = '';
    this.carregar();
  }

  novo(): void {
    this.abrirFormulario(null);
  }

  editar(aluno: AlunoCadastro): void {
    this.abrirFormulario(aluno);
  }

  async excluir(aluno: AlunoCadastro): Promise<void> {
    const ok = await this.notificacao.confirmar(
      `Excluir ${aluno.nome}?`,
      'O aluno deixa de ver as demandas até ser cadastrado de novo.',
      'Sim, excluir'
    );
    if (!ok) {
      return;
    }
    this.alunoService.excluir(aluno.id).subscribe({
      next: () => {
        this.notificacao.sucesso('Aluno excluído.');
        this.carregar();
      },
      error: () => this.carregar()
    });
  }

  private abrirFormulario(aluno: AlunoCadastro | null): void {
    const modalRef = this.modalService.open(AlunoFormComponent, { data: { aluno } });
    modalRef.onClose.subscribe(salvo => {
      if (salvo) {
        this.notificacao.sucesso(aluno ? 'Aluno atualizado.' : 'Aluno cadastrado.');
      }
      this.carregar();
    });
  }
}
