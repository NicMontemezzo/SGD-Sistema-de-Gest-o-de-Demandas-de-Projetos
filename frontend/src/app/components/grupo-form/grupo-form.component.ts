import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MdbModalRef } from 'mdb-angular-ui-kit/modal';
import { Demanda } from '../../models/demanda.model';
import { Aluno } from '../../models/grupo.model';
import { AuthService } from '../../core/services/auth.service';
import { GrupoService } from '../../core/services/grupo.service';

/** Modal do aluno: escolhe a demanda, vira líder e seleciona os colegas do grupo. */
@Component({
  selector: 'app-grupo-form',
  standalone: true,
  imports: [FormsModule],
  templateUrl: './grupo-form.component.html'
})
export class GrupoFormComponent implements OnInit {
  private readonly grupoService = inject(GrupoService);
  private readonly auth = inject(AuthService);
  readonly modalRef = inject<MdbModalRef<GrupoFormComponent>>(MdbModalRef);

  // preenchido pelo modalService.open(GrupoFormComponent, { data: { demanda } })
  demanda!: Demanda;

  readonly maximoColegas = 4;
  readonly lider = this.auth.nome() ?? '';

  alunos: Aluno[] = [];
  selecionados = new Set<string>();
  nomeGrupo = '';
  carregando = true;
  enviando = false;
  tentouEnviar = false;

  ngOnInit(): void {
    this.nomeGrupo = `Grupo de ${this.lider.split(' ')[0]}`.trim();
    this.grupoService.listarAlunos().subscribe({
      next: lista => {
        this.alunos = lista;
        this.carregando = false;
      },
      error: () => (this.carregando = false)
    });
  }

  alternar(aluno: Aluno): void {
    if (this.selecionados.has(aluno.login)) {
      this.selecionados.delete(aluno.login);
    } else if (this.selecionados.size < this.maximoColegas) {
      this.selecionados.add(aluno.login);
    }
  }

  bloqueado(aluno: Aluno): boolean {
    return aluno.emGrupo || (!this.selecionados.has(aluno.login) && this.selecionados.size >= this.maximoColegas);
  }

  get nomeValido(): boolean {
    const nome = this.nomeGrupo.trim();
    return nome.length >= 3 && nome.length <= 80;
  }

  get valido(): boolean {
    return this.nomeValido && this.selecionados.size >= 1;
  }

  enviar(): void {
    this.tentouEnviar = true;
    if (!this.valido) {
      return;
    }
    this.enviando = true;
    this.grupoService
      .criar({ demandaId: this.demanda.id, nome: this.nomeGrupo.trim(), membros: [...this.selecionados] })
      .subscribe({
        next: grupo => this.modalRef.close(grupo),
        // 409 (demanda já escolhida, colega em outro grupo) já é avisado pelo errorInterceptor
        error: () => (this.enviando = false)
      });
  }

  cancelar(): void {
    this.modalRef.close();
  }
}
