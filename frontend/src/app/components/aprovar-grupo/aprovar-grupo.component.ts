import { DatePipe } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MdbModalRef } from 'mdb-angular-ui-kit/modal';
import { Grupo } from '../../models/grupo.model';

type Opcao = '24h' | '48h' | 'personalizado';
type Unidade = 'minutos' | 'horas' | 'dias';

const MINUTOS_POR_UNIDADE: Record<Unidade, number> = { minutos: 1, horas: 60, dias: 1440 };
const PRAZO_MAXIMO_MINUTOS = 43200; // 30 dias, igual ao back-end

/** Modal do ADMIN: aprova o grupo e define quanto tempo o demandante tem para aceitar. Fecha com os minutos. */
@Component({
  selector: 'app-aprovar-grupo',
  standalone: true,
  imports: [FormsModule, DatePipe],
  templateUrl: './aprovar-grupo.component.html'
})
export class AprovarGrupoComponent {
  readonly modalRef = inject<MdbModalRef<AprovarGrupoComponent>>(MdbModalRef);

  // preenchido pelo modalService.open(AprovarGrupoComponent, { data: { grupo } })
  grupo!: Grupo;

  opcao: Opcao = '24h';
  quantidade = 30;
  unidade: Unidade = 'minutos';

  get minutos(): number {
    switch (this.opcao) {
      case '24h':
        return 24 * 60;
      case '48h':
        return 48 * 60;
      default:
        return Math.round((Number(this.quantidade) || 0) * MINUTOS_POR_UNIDADE[this.unidade]);
    }
  }

  get valido(): boolean {
    return this.minutos >= 1 && this.minutos <= PRAZO_MAXIMO_MINUTOS;
  }

  /** Data e hora em que o prazo vai vencer, para o ADMIN conferir antes de confirmar. */
  get venceEm(): Date {
    return new Date(Date.now() + this.minutos * 60_000);
  }

  confirmar(): void {
    if (this.valido) {
      this.modalRef.close(this.minutos);
    }
  }

  cancelar(): void {
    this.modalRef.close();
  }
}
