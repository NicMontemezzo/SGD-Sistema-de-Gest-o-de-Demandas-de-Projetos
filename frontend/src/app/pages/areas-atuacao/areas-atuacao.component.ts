import { CommonModule } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MdbModalService } from 'mdb-angular-ui-kit/modal';
import { AreaAtuacaoService } from '../../core/services/area-atuacao.service';
import { NotificacaoService } from '../../core/services/notificacao.service';
import { AreaAtuacaoFormComponent } from '../../components/area-atuacao-form/area-atuacao-form.component';
import { AreaAtuacao } from '../../models/area-atuacao.model';

@Component({
  selector: 'app-areas-atuacao',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './areas-atuacao.component.html'
})
export class AreasAtuacaoComponent implements OnInit {
  private readonly areaService = inject(AreaAtuacaoService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly modalService = inject(MdbModalService);

  areas: AreaAtuacao[] = [];
  filtroNome = '';
  carregando = false;

  get visiveis(): AreaAtuacao[] {
    const termo = this.filtroNome.trim().toLowerCase();
    return termo ? this.areas.filter(a => a.nome.toLowerCase().includes(termo)) : this.areas;
  }

  ngOnInit(): void {
    this.carregar();
  }

  carregar(): void {
    this.carregando = true;
    this.areaService.listar().subscribe({
      next: lista => {
        this.areas = lista;
        this.carregando = false;
      },
      error: () => (this.carregando = false)
    });
  }

  limparFiltro(): void {
    this.filtroNome = '';
  }

  nova(): void {
    this.abrirFormulario(null);
  }

  editar(area: AreaAtuacao): void {
    this.abrirFormulario(area);
  }

  async desativar(area: AreaAtuacao): Promise<void> {
    const confirmado = await this.notificacao.confirmar(
      `Desativar "${area.nome}"?`,
      'A área deixa de ser oferecida em novas demandas. O histórico é mantido.',
      'Sim, desativar'
    );
    if (confirmado) {
      this.areaService.desativar(area.id).subscribe({
        next: () => {
          this.notificacao.sucesso('Área desativada.');
          this.carregar();
        },
        error: () => this.carregar()
      });
    }
  }

  private abrirFormulario(area: AreaAtuacao | null): void {
    const modalRef = this.modalService.open(AreaAtuacaoFormComponent, {
      data: { area },
      modalClass: 'modal-lg'
    });
    modalRef.onClose.subscribe(salva => {
      if (salva) {
        this.notificacao.sucesso(area ? 'Área atualizada.' : 'Área criada.');
      }
      this.carregar();
    });
  }
}
