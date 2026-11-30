import { Injectable } from '@angular/core';
import Swal from 'sweetalert2';

/** Mensagens para o usuário com SweetAlert2. Use sempre este service, nunca o Swal direto. */
@Injectable({ providedIn: 'root' })
export class NotificacaoService {
  private readonly corConfirmar = '#232228';
  private readonly corCancelar = '#707a84';
  private readonly corPerigo = '#dc4c64';

  /** Toast discreto no canto da tela, que some sozinho. */
  sucesso(mensagem: string): void {
    Swal.fire({
      toast: true,
      position: 'top-end',
      icon: 'success',
      title: mensagem,
      showConfirmButton: false,
      timer: 3000,
      timerProgressBar: true
    });
  }

  /** Erro com lista opcional de detalhes (ex.: campos inválidos de um 400). */
  erro(mensagem: string, detalhes: string[] = [], titulo = 'Ops!'): void {
    Swal.fire({
      icon: 'error',
      title: titulo,
      html: this.montarHtml(mensagem, detalhes),
      confirmButtonText: 'OK',
      confirmButtonColor: this.corConfirmar
    });
  }

  aviso(mensagem: string, titulo = 'Atenção'): void {
    Swal.fire({
      icon: 'warning',
      title: titulo,
      text: mensagem,
      confirmButtonText: 'OK',
      confirmButtonColor: this.corConfirmar
    });
  }

  /**
   * Pergunta de confirmação. Resolve true se o usuário confirmar.
   * Ex.: if (await this.notificacao.confirmar('Excluir demanda?', 'Esta ação não pode ser desfeita.')) { ... }
   */
  async confirmar(titulo: string, texto = '', textoConfirmar = 'Sim, confirmar'): Promise<boolean> {
    const resultado = await Swal.fire({
      icon: 'question',
      title: titulo,
      text: texto,
      showCancelButton: true,
      confirmButtonText: textoConfirmar,
      cancelButtonText: 'Cancelar',
      confirmButtonColor: this.corPerigo,
      cancelButtonColor: this.corCancelar,
      reverseButtons: true,
      focusCancel: true
    });
    return resultado.isConfirmed;
  }

  /**
   * Pede um texto obrigatório (ex.: motivo da reprovação). Resolve null se o usuário cancelar.
   * Ex.: const motivo = await this.notificacao.pedirTexto('Reprovar cadastro', 'Motivo');
   */
  async pedirTexto(titulo: string, rotulo: string, textoConfirmar = 'Confirmar', minimo = 5): Promise<string | null> {
    const resultado = await Swal.fire({
      title: titulo,
      input: 'textarea',
      inputLabel: rotulo,
      inputAttributes: { maxlength: '500' },
      showCancelButton: true,
      confirmButtonText: textoConfirmar,
      cancelButtonText: 'Cancelar',
      confirmButtonColor: this.corPerigo,
      cancelButtonColor: this.corCancelar,
      reverseButtons: true,
      inputValidator: valor =>
        !valor || valor.trim().length < minimo ? `Escreva pelo menos ${minimo} caracteres.` : undefined
    });
    return resultado.isConfirmed ? (resultado.value as string).trim() : null;
  }

  private montarHtml(mensagem: string, detalhes: string[]): string {
    const texto = this.escapar(mensagem);
    if (detalhes.length === 0) {
      return texto;
    }
    const itens = detalhes.map((detalhe) => `<li>${this.escapar(detalhe)}</li>`).join('');
    return `${texto}<ul class="text-start mt-3 mb-0">${itens}</ul>`;
  }

  /** Evita que texto vindo da API seja interpretado como HTML. */
  private escapar(texto: string): string {
    const div = document.createElement('div');
    div.textContent = texto;
    return div.innerHTML;
  }
}
