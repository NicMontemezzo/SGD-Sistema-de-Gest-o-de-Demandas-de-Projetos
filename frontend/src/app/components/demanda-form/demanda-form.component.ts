import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { MdbModalRef } from 'mdb-angular-ui-kit/modal';
import {
  CURSOS,
  Curso,
  Demanda,
  DemandaRequest,
  ImpactoDemanda,
  ROTULOS_CURSO,
  ROTULOS_IMPACTO,
  ROTULOS_SITUACAO,
  ROTULOS_TIPO_INSTITUICAO,
  TipoInstituicao,
  controladaPorGrupo
} from '../../models/demanda.model';
import { Empresa } from '../../models/empresa.model';
import { AuthService } from '../../core/services/auth.service';
import { DemandaService } from '../../core/services/demanda.service';
import { EmpresaService } from '../../core/services/empresa.service';
import { mascararTelefone } from '../../core/utils/telefone';

@Component({
  selector: 'app-demanda-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './demanda-form.component.html',
  styles: [
    `
      .lista-cursos {
        max-height: 14rem;
        overflow-y: auto;
      }

      /*
       * Três níveis de cor para o texto não virar um bloco só:
       * - nome do campo: cinza escuro (grafite UniAmérica), em negrito;
       * - textos de ajuda: cinza claro;
       * - destaques (seções, perguntas-guia, asterisco): verde UniAmérica.
       * O verde neon da marca (#00e88f) quase some como texto sobre fundo branco,
       * então as letras usam um tom mais fechado do mesmo verde (#00875a), legível.
       */
      .form-label,
      .form-check-label {
        color: var(--uni-grafite);
      }

      .form-label {
        font-weight: 600;
      }

      .form-text {
        color: #6c757d;
        line-height: 1.5;
      }

      .form-text ul {
        color: #868e96;
      }

      .form-text li {
        margin-bottom: 0.15rem;
      }

      .form-text li::marker {
        color: var(--uni-verde-escuro);
      }

      .destaque {
        display: block;
        margin-top: 0.35rem;
        color: #00875a;
        font-weight: 600;
      }

      .secao {
        float: none;
        width: 100%;
        margin-bottom: 0.75rem;
        padding-bottom: 0.25rem;
        border-bottom: 2px solid var(--uni-verde);
        color: #00875a;
        font-family: var(--uni-fonte-titulo);
        font-size: 1.15rem;
        font-weight: 700;
      }

      .contador {
        margin-top: 0.25rem;
        text-align: right;
        font-size: 0.8rem;
        color: #868e96;
      }

      .obrigatorio {
        color: #00875a;
        font-weight: 700;
      }
    `
  ]
})
export class DemandaFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly demandaService = inject(DemandaService);
  private readonly empresaService = inject(EmpresaService);
  private readonly auth = inject(AuthService);
  readonly modalRef = inject<MdbModalRef<DemandaFormComponent>>(MdbModalRef);

  // vem do data do modalService
  demanda: Demanda | null = null;

  /** A empresa cadastra só para ela mesma: não escolhe empresa nem situação. */
  readonly ehEmpresa = this.auth.isEmpresa();

  readonly tiposInstituicao = Object.entries(ROTULOS_TIPO_INSTITUICAO) as [TipoInstituicao, string][];
  readonly impactos = Object.entries(ROTULOS_IMPACTO) as [ImpactoDemanda, string][];
  readonly cursos = CURSOS;
  readonly rotulosCurso = ROTULOS_CURSO;

  empresas: Empresa[] = [];
  salvando = false;
  aviso = '';

  form = this.fb.nonNullable.group({
    titulo: ['', [Validators.required, Validators.minLength(5), Validators.maxLength(120)]],
    tipoInstituicao: [null as TipoInstituicao | null, Validators.required],
    cidade: ['', [Validators.required, Validators.maxLength(100)]],
    responsavelNome: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(150)]],
    responsavelEmail: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
    responsavelWhatsapp: ['', [Validators.required, Validators.pattern(/^\(\d{2}\) 9?\d{4}-\d{4}$/)]],
    cursos: [[] as Curso[]],
    quantidadeGrupos: [1 as number | null, [Validators.required, Validators.min(1), Validators.max(50)]],
    descricao: ['', [Validators.required, Validators.maxLength(1500)]],
    resultadosEsperados: ['', [Validators.required, Validators.maxLength(1500)]],
    impacto: [null as ImpactoDemanda | null, Validators.required],
    expectativaPrazo: ['', [Validators.required, Validators.maxLength(1500)]],
    tecnologias: ['', Validators.maxLength(100)],
    empresaId: [null as number | null],
    situacao: ['DISPONIVEL' as Demanda['situacao']]
  });

  get editando(): boolean {
    return !!this.demanda;
  }

  get situacaoDeGrupo(): boolean {
    return !!this.demanda && controladaPorGrupo(this.demanda.situacao);
  }

  /** Em andamento: o ADMIN só pode encerrar. */
  get emAndamento(): boolean {
    return this.demanda?.situacao === 'ATRIBUIDA';
  }

  get rotuloSituacao(): string {
    return this.demanda ? ROTULOS_SITUACAO[this.demanda.situacao] : '';
  }

  ngOnInit(): void {
    if (!this.ehEmpresa) {
      // a coordenação escolhe a empresa; para a empresa, ela vem do login
      this.form.controls.empresaId.addValidators(Validators.required);
      this.empresaService.listar().subscribe(lista => (this.empresas = lista));
    }

    if (this.demanda) {
      const d = this.demanda;
      this.form.patchValue({
        titulo: d.titulo,
        tipoInstituicao: d.tipoInstituicao,
        cidade: d.cidade ?? '',
        responsavelNome: d.responsavelNome ?? '',
        responsavelEmail: d.responsavelEmail ?? '',
        responsavelWhatsapp: d.responsavelWhatsapp ? mascararTelefone(d.responsavelWhatsapp) : '',
        cursos: [...(d.cursos ?? [])],
        quantidadeGrupos: d.quantidadeGrupos ?? 1,
        descricao: d.descricao,
        resultadosEsperados: d.resultadosEsperados ?? '',
        impacto: d.impacto,
        expectativaPrazo: d.expectativaPrazo ?? '',
        tecnologias: d.tecnologias ?? '',
        empresaId: d.empresaId,
        situacao: d.situacao
      });
      if (d.situacao === 'ENCERRADA') {
        this.form.disable();
        this.aviso = 'Demanda encerrada não pode ser editada.';
      }
    }
  }

  invalido(campo: string): boolean {
    const c = this.form.get(campo);
    return !!c && c.invalid && (c.dirty || c.touched);
  }

  formatarWhatsapp(): void {
    const c = this.form.controls.responsavelWhatsapp;
    c.setValue(mascararTelefone(c.value), { emitEvent: false });
  }

  cursoMarcado(curso: Curso): boolean {
    return this.form.controls.cursos.value.includes(curso);
  }

  alternarCurso(curso: Curso, marcado: boolean): void {
    const atuais = this.form.controls.cursos.value.filter(c => c !== curso);
    this.form.controls.cursos.setValue(marcado ? [...atuais, curso] : atuais);
    this.form.controls.cursos.markAsDirty();
  }

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.salvando = true;

    const v = this.form.getRawValue();
    const dados: DemandaRequest = {
      titulo: v.titulo.trim(),
      descricao: v.descricao.trim(),
      tecnologias: v.tecnologias?.trim() || undefined,
      // a empresa não envia: o back-end usa a empresa do login
      empresaId: this.ehEmpresa ? undefined : (v.empresaId as number),
      situacao: this.ehEmpresa ? undefined : v.situacao,
      versao: this.demanda?.versao,
      tipoInstituicao: v.tipoInstituicao as TipoInstituicao,
      cidade: v.cidade.trim(),
      responsavelNome: v.responsavelNome.trim(),
      responsavelEmail: v.responsavelEmail.trim(),
      responsavelWhatsapp: v.responsavelWhatsapp,
      cursos: v.cursos,
      quantidadeGrupos: v.quantidadeGrupos as number,
      resultadosEsperados: v.resultadosEsperados.trim(),
      impacto: v.impacto as ImpactoDemanda,
      expectativaPrazo: v.expectativaPrazo.trim()
    };

    const chamada = this.demanda
      ? this.demandaService.atualizar(this.demanda.id, dados)
      : this.demandaService.criar(dados);

    chamada.subscribe({
      next: salva => this.modalRef.close(salva),
      // o errorInterceptor já mostra o erro; 404 fecha o modal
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
