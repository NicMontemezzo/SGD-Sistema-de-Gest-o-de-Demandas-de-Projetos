import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AlunoCadastro, AlunoCadastroRequest, AlunoFaculdade } from '../../models/aluno.model';
import { Curso } from '../../models/demanda.model';

/** CRUD de alunos (ADMIN) e curso do aluno logado. */
@Injectable({ providedIn: 'root' })
export class AlunoService {
  private readonly http = inject(HttpClient);
  private readonly api = `${environment.apiUrl}/alunos`;

  listar(busca = '', curso: Curso | '' = ''): Observable<AlunoCadastro[]> {
    let params = new HttpParams();
    if (busca) {
      params = params.set('busca', busca);
    }
    if (curso) {
      params = params.set('curso', curso);
    }
    return this.http.get<AlunoCadastro[]>(`${this.api}/cadastros`, { params });
  }

  criar(dados: AlunoCadastroRequest): Observable<AlunoCadastro> {
    return this.http.post<AlunoCadastro>(`${this.api}/cadastros`, dados);
  }

  atualizar(id: number, dados: AlunoCadastroRequest): Observable<AlunoCadastro> {
    return this.http.put<AlunoCadastro>(`${this.api}/cadastros/${id}`, dados);
  }

  excluir(id: number): Observable<void> {
    return this.http.delete<void>(`${this.api}/cadastros/${id}`);
  }

  /** Alunos da API da faculdade (para escolher no formulário). */
  listarDaFaculdade(): Observable<AlunoFaculdade[]> {
    return this.http.get<AlunoFaculdade[]>(`${this.api}/faculdade`);
  }

  /** Curso do aluno logado; null se a coordenação ainda não cadastrou. */
  meuCurso(): Observable<Curso | null> {
    return this.http.get<{ curso: Curso | null }>(`${this.api}/meu-curso`).pipe(map(r => r.curso));
  }
}
