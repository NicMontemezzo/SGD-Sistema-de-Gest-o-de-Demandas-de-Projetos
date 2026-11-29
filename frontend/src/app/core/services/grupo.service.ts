import { HttpClient, HttpContext, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Aluno, Grupo, GrupoRequest, StatusGrupo } from '../../models/grupo.model';
import { SILENCIAR_ERRO } from '../interceptors/error.interceptor';

@Injectable({ providedIn: 'root' })
export class GrupoService {
  private readonly http = inject(HttpClient);
  private readonly api = `${environment.apiUrl}/grupos`;

  /**
   * Pedidos aguardando o ADMIN, atualizados pelo layout de tempos em tempos.
   * As telas do ADMIN escutam para se atualizar sozinhas quando chega um pedido novo.
   */
  readonly pendentes$ = new BehaviorSubject<Grupo[]>([]);

  listarAlunos(): Observable<Aluno[]> {
    return this.http.get<Aluno[]>(`${environment.apiUrl}/alunos`);
  }

  criar(dados: GrupoRequest): Observable<Grupo> {
    return this.http.post<Grupo>(this.api, dados);
  }

  /** Grupo mais recente do aluno logado, ou null se ele ainda não tem (204). */
  meu(silencioso = false): Observable<Grupo | null> {
    return this.http
      .get<Grupo>(`${this.api}/meu`, { observe: 'response', context: this.contexto(silencioso) })
      .pipe(map(resposta => resposta.body ?? null));
  }

  listar(status: StatusGrupo[] = [], silencioso = false): Observable<Grupo[]> {
    let params = new HttpParams();
    status.forEach(s => (params = params.append('status', s)));
    return this.http.get<Grupo[]>(this.api, { params, context: this.contexto(silencioso) });
  }

  /** Pedidos pelas demandas da empresa logada (só os já aprovados pela coordenação). */
  listarDaEmpresa(silencioso = false): Observable<Grupo[]> {
    return this.http.get<Grupo[]>(`${this.api}/empresa`, { context: this.contexto(silencioso) });
  }

  aprovar(id: number, prazoMinutos: number): Observable<Grupo> {
    return this.http.patch<Grupo>(`${this.api}/${id}/aprovar`, { prazoMinutos });
  }

  /** O demandante aceitou o grupo. */
  confirmar(id: number): Observable<Grupo> {
    return this.http.patch<Grupo>(`${this.api}/${id}/confirmar`, {});
  }

  /** Recusa da coordenação (antes de aprovar) ou do demandante (depois de aprovar). */
  recusar(id: number): Observable<Grupo> {
    return this.http.patch<Grupo>(`${this.api}/${id}/recusar`, {});
  }

  // consultas automáticas (de tempos em tempos) não mostram alerta de erro a cada falha
  private contexto(silencioso: boolean): HttpContext {
    return new HttpContext().set(SILENCIAR_ERRO, silencioso);
  }
}
