import { Component, inject } from '@angular/core';
import { MdbModalRef } from 'mdb-angular-ui-kit/modal';
import {
  Demanda,
  ROTULOS_CURSO,
  ROTULOS_IMPACTO,
  ROTULOS_SITUACAO,
  ROTULOS_TIPO_INSTITUICAO
} from '../../models/demanda.model';

/** Modal só de leitura com o formulário completo da demanda. */
@Component({
  selector: 'app-demanda-detalhe',
  standalone: true,
  templateUrl: './demanda-detalhe.component.html',
  styles: [
    `
      .texto-longo {
        white-space: pre-line;
      }
    `
  ]
})
export class DemandaDetalheComponent {
  readonly modalRef = inject<MdbModalRef<DemandaDetalheComponent>>(MdbModalRef);

  // vem do data do modalService
  demanda!: Demanda;

  readonly rotulosCurso = ROTULOS_CURSO;
  readonly rotulosImpacto = ROTULOS_IMPACTO;
  readonly rotulosSituacao = ROTULOS_SITUACAO;
  readonly rotulosTipo = ROTULOS_TIPO_INSTITUICAO;

  /** Link do WhatsApp (wa.me) com DDI 55. */
  get linkWhatsapp(): string | null {
    const digitos = this.demanda.responsavelWhatsapp?.replace(/\D/g, '');
    return digitos ? `https://wa.me/55${digitos}` : null;
  }

  fechar(): void {
    this.modalRef.close();
  }
}
