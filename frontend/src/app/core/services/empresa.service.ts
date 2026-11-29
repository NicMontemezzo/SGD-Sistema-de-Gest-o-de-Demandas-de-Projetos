import { HttpClient, HttpContext, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CadastroEmpresaRequest, Empresa, EmpresaDetalhe, StatusEmpresa } from '../../models/empresa.model';
import { SILENCIAR_ERRO } from '../interceptors/error.interceptor';

@Injectable({ providedIn: 'root' })
export class EmpresaService {
  private readonly http = inject(HttpClient);
  private readonly api = `${environment.apiUrl}/empresas`;

  /** Só as aprovadas (formulário e filtro de demandas). */
  listar(): Observable<Empresa[]> {
    return this.http.get<Empresa[]>(this.api);
  }

  /** Cadastro público: a empresa fica aguardando a coordenação. */
  cadastrar(dados: CadastroEmpresaRequest): Observable<EmpresaDetalhe> {
    return this.http.post<EmpresaDetalhe>(`${this.api}/cadastro`, dados);
  }

  /** Cadastros para a coordenação (ADMIN); sem status, todos. */
  listarCadastros(status: StatusEmpresa[] = [], silencioso = false): Observable<EmpresaDetalhe[]> {
    let params = new HttpParams();
    status.forEach(s => (params = params.append('status', s)));
    return this.http.get<EmpresaDetalhe[]>(`${this.api}/cadastros`, {
      params,
      context: new HttpContext().set(SILENCIAR_ERRO, silencioso)
    });
  }

  /** Aprova o cadastro ou reativa a empresa. */
  aprovar(id: number): Observable<EmpresaDetalhe> {
    return this.http.patch<EmpresaDetalhe>(`${this.api}/${id}/aprovar`, {});
  }

  reprovar(id: number, motivo: string): Observable<EmpresaDetalhe> {
    return this.http.patch<EmpresaDetalhe>(`${this.api}/${id}/reprovar`, { motivo });
  }

  desativar(id: number, motivo: string): Observable<EmpresaDetalhe> {
    return this.http.patch<EmpresaDetalhe>(`${this.api}/${id}/desativar`, { motivo });
  }
}
