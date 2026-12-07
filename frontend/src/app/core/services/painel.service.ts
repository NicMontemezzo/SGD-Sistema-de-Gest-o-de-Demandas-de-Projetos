import { HttpClient, HttpContext } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Painel } from '../../models/painel.model';
import { SILENCIAR_ERRO } from '../interceptors/error.interceptor';

@Injectable({ providedIn: 'root' })
export class PainelService {
  private readonly http = inject(HttpClient);

  /** Resumo da tela inicial. Silencioso: a tela mostra o próprio aviso de erro. */
  obter(): Observable<Painel> {
    return this.http.get<Painel>(`${environment.apiUrl}/painel`, {
      context: new HttpContext().set(SILENCIAR_ERRO, true)
    });
  }
}
