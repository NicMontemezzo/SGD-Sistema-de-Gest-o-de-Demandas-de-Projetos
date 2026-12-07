import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { MdbModalRef } from 'mdb-angular-ui-kit/modal';
import { AreaAtuacaoService } from '../../core/services/area-atuacao.service';
import { AreaAtuacao, AreaAtuacaoRequest } from '../../models/area-atuacao.model';

@Component({
  selector: 'app-area-atuacao-form',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './area-atuacao-form.component.html'
})
export class AreaAtuacaoFormComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly areaService = inject(AreaAtuacaoService);
  readonly modalRef = inject<MdbModalRef<AreaAtuacaoFormComponent>>(MdbModalRef);

  area: AreaAtuacao | null = null;
  salvando = false;

  form = this.fb.nonNullable.group({
    nome: ['', [Validators.required, Validators.maxLength(100)]],
    descricao: ['', Validators.maxLength(500)]
  });

  get editando(): boolean {
    return !!this.area;
  }

  ngOnInit(): void {
    if (this.area) {
      this.form.patchValue({
        nome: this.area.nome,
        descricao: this.area.descricao ?? ''
      });
    }
  }

  invalido(campo: string): boolean {
    const c = this.form.get(campo);
    return !!c && c.invalid && (c.dirty || c.touched);
  }

  salvar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.salvando = true;

    const v = this.form.getRawValue();
    const dados: AreaAtuacaoRequest = {
      nome: v.nome.trim(),
      descricao: v.descricao.trim() || undefined
    };

    const chamada = this.area
      ? this.areaService.atualizar(this.area.id, dados)
      : this.areaService.criar(dados);

    chamada.subscribe({
      next: salva => this.modalRef.close(salva),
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
