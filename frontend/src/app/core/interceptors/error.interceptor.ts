import { HttpContextToken, HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';

import { ErrorResponse } from '../../models/error-response.model';
import { AuthService } from '../services/auth.service';
import { NotificacaoService } from '../services/notificacao.service';

/** Desliga o alerta automático de uma requisição. */
export const SILENCIAR_ERRO = new HttpContextToken<boolean>(() => false);

const ROTA_LOGIN = '/login';
const MENSAGEM_PADRAO = 'Não foi possível concluir a operação.';
/** Mensagem genérica do 403 no back-end. */
const MENSAGEM_ACESSO_NEGADO_API = 'Acesso negado';

/** Evita avisos repetidos de 401. */
let encerrandoSessao = false;

/** Mostra os erros da API e relança. */
export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const notificacao = inject(NotificacaoService);
  const router = inject(Router);
  const auth = inject(AuthService);

  return next(req).pipe(
    catchError((erro: unknown) => {
      if (erro instanceof HttpErrorResponse) {
        // 401 fora do login: sessão acabou (mesmo nas silenciosas)
        const sessaoEncerrada = erro.status === 401 && !ehRequisicaoDeLogin(req.url);
        if (sessaoEncerrada) {
          encerrarSessao(notificacao, router, auth);
        } else if (!req.context.get(SILENCIAR_ERRO)) {
          tratar(erro, notificacao);
        }
      }
      return throwError(() => erro);
    })
  );
};

function encerrarSessao(notificacao: NotificacaoService, router: Router, auth: AuthService): void {
  if (encerrandoSessao || router.url.startsWith(ROTA_LOGIN)) {
    return;
  }
  encerrandoSessao = true;
  const retorno = router.url;
  auth.logout();
  notificacao.aviso('Sua sessão expirou. Faça login novamente.', 'Sessão encerrada');
  router
    .navigate([ROTA_LOGIN], { queryParams: { retorno } })
    .finally(() => (encerrandoSessao = false));
}

function tratar(erro: HttpErrorResponse, notificacao: NotificacaoService): void {
  const corpo = lerCorpo(erro);
  const mensagem = corpo?.message || MENSAGEM_PADRAO;

  switch (erro.status) {
    case 0:
      notificacao.erro('Não foi possível conectar ao servidor. Verifique sua conexão.', [], 'Servidor indisponível');
      break;
    case 400:
      notificacao.erro(mensagem, corpo?.details ?? [], 'Dados inválidos');
      break;
    case 401:
      // 401 do login
      notificacao.erro(mensagem, [], 'Falha no login');
      break;
    case 403:
      // empresa não aprovada: mostra o motivo do back-end
      notificacao.aviso(
        corpo?.message && corpo.message !== MENSAGEM_ACESSO_NEGADO_API
          ? corpo.message
          : 'Você não tem permissão para realizar esta ação.',
        'Acesso negado'
      );
      break;
    case 404:
      notificacao.aviso(mensagem, 'Não encontrado');
      break;
    case 409:
      notificacao.aviso(mensagem, 'Conflito');
      break;
    case 503:
      notificacao.erro(mensagem, [], 'Serviço indisponível');
      break;
    default:
      if (erro.status >= 500) {
        notificacao.erro('Erro interno no servidor. Tente novamente mais tarde.', [], 'Erro no servidor');
      } else {
        notificacao.erro(mensagem);
      }
  }
}

function lerCorpo(erro: HttpErrorResponse): ErrorResponse | null {
  const corpo = erro.error;
  return corpo && typeof corpo === 'object' && 'message' in corpo ? (corpo as ErrorResponse) : null;
}

function ehRequisicaoDeLogin(url: string): boolean {
  return url.includes('/auth/login');
}
