import { Component, OnInit, inject } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MdbModalRef } from 'mdb-angular-ui-kit/modal';
import { AlunoService } from '../../core/services/aluno.service';
import { AlunoCadastro, AlunoFaculdade } from '../../models/aluno.model';
import { CURSOS, Curso, ROTULOS_CURSO } from '../../models/demanda.model';

/** Modal da coordenação: escolhe o aluno da faculdade e o curso dele. */
@Component({
  selector: 'app-aluno-form',
  standalone: true,
  imports: [ReactiveFormsModule],
  templateUrl: './aluno-form.component.html'
})
export class AlunoFormComponent implements OnInit {
  private readonly alunoService = inject(AlunoService);
  private readonly fb = inject(FormBuilder);
  readonly modalRef = inject<MdbModalRef<AlunoFormComponent>>(MdbModalRef);

  // vem do data do modalService; null = novo cadastro
  aluno: AlunoCadastro | null = null;

  readonly rotulosCurso = ROTULOS_CURSO;
  // em ordem alfabética para achar mais rápido
  readonly cursos = [...CURSOS].sort((a, b) => ROTULOS_CURSO[a].localeCompare(ROTULOS_CURSO[b]));

  alunosFaculdade: AlunoFaculdade[] = [];
  carregando = false;
  salvando = false;

  readonly form = this.fb.nonNullable.group({
    login: ['', Validators.required],
    curso: [null as Curso | null, Validators.required]
  });

  get editando(): boolean {
    return !!this.aluno;
  }

  ngOnInit(): void {
    if (this.aluno) {
      // na edição só o curso muda
      this.form.setValue({ login: this.aluno.login, curso: this.aluno.curso });
      this.form.controls.login.disable();
      return;
    }
    this.carregando = true;
    this.alunoService.listarDaFaculdade().subscribe({
      next: lista => {
        this.alunosFaculdade = lista.sort((a, b) => a.nome.localeCompare(b.nome));
        this.carregando = false;
      },
      error: () => (this.carregando = false)
    });
  }

  invalido(campo: 'login' | 'curso'): boolean {
    const c = this.form.controls[campo];
    return c.invalid && (c.touched || c.dirty);
  }

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.salvando = true;
    const v = this.form.getRawValue();
    const dados = { login: v.login, curso: v.curso as Curso, versao: this.aluno?.versao };

    const chamada = this.aluno
      ? this.alunoService.atualizar(this.aluno.id, dados)
      : this.alunoService.criar(dados);

    chamada.subscribe({
      next: salvo => this.modalRef.close(salvo),
      // o errorInterceptor já mostra o erro; 404 (excluído por outra pessoa) fecha o modal
      error: (e: HttpErrorResponse) => {
        this.salvando = false;
        if (e.status === 404 && this.editando) {
          this.modalRef.close();
        }
      }
    });
  }

  cancelar(): void {
    this.modalRef.close();
  }
}
