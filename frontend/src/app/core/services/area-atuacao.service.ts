import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { AreaAtuacao, AreaAtuacaoRequest } from '../../models/area-atuacao.model';

@Injectable({ providedIn: 'root' })
export class AreaAtuacaoService {
  private readonly http = inject(HttpClient);
  private readonly api = `${environment.apiUrl}/areas-atuacao`;

  listar(): Observable<AreaAtuacao[]> {
    return this.http.get<AreaAtuacao[]>(this.api);
  }

  criar(dados: AreaAtuacaoRequest): Observable<AreaAtuacao> {
    return this.http.post<AreaAtuacao>(this.api, dados);
  }

  atualizar(id: number, dados: AreaAtuacaoRequest): Observable<AreaAtuacao> {
    return this.http.put<AreaAtuacao>(`${this.api}/${id}`, dados);
  }

  desativar(id: number): Observable<void> {
    return this.http.patch<void>(`${this.api}/${id}/desativar`, {});
  }
}
