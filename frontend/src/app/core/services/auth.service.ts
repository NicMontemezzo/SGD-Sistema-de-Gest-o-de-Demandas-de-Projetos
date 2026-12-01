import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { environment } from '../../../environments/environment';
import { LoginRequest, LoginResponse, Perfil } from '../../models/login.model';

const CHAVE_TOKEN = 'sgd.token';
const CHAVE_NOME = 'sgd.nome';
const CHAVE_PERFIL = 'sgd.perfil';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  /** sessionStorage: um login por aba. */
  private readonly sessao = sessionStorage;

  login(request: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${environment.apiUrl}/auth/login`, request).pipe(
      tap((resposta) => this.guardar(resposta))
    );
  }

  logout(): void {
    this.sessao.removeItem(CHAVE_TOKEN);
    this.sessao.removeItem(CHAVE_NOME);
    this.sessao.removeItem(CHAVE_PERFIL);
  }

  token(): string | null {
    return this.sessao.getItem(CHAVE_TOKEN);
  }

  nome(): string | null {
    return this.sessao.getItem(CHAVE_NOME);
  }

  perfil(): Perfil | null {
    return this.sessao.getItem(CHAVE_PERFIL) as Perfil | null;
  }

  /** Há token e não expirou. */
  autenticado(): boolean {
    const token = this.token();
    if (!token) {
      return false;
    }
    if (this.expirado(token)) {
      this.logout();
      return false;
    }
    return true;
  }

  isAdmin(): boolean {
    return this.perfil() === 'ADMIN';
  }

  isEmpresa(): boolean {
    return this.perfil() === 'EMPRESA';
  }

  /** Lê o exp do JWT (só para a tela). */
  private expirado(token: string): boolean {
    try {
      const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      const { exp } = JSON.parse(atob(payload)) as { exp?: number };
      return typeof exp === 'number' && exp * 1000 <= Date.now();
    } catch {
      return true;
    }
  }

  private guardar(resposta: LoginResponse): void {
    this.sessao.setItem(CHAVE_TOKEN, resposta.token);
    this.sessao.setItem(CHAVE_NOME, resposta.nome);
    this.sessao.setItem(CHAVE_PERFIL, resposta.perfil);
  }
}
