import { SituacaoDemanda } from './demanda.model';
import { StatusEmpresa } from './empresa.model';
import { StatusGrupo } from './grupo.model';

/** Grupo aprovado pela coordenação que espera a resposta do demandante. */
export interface PrazoPendente {
  grupoId: number;
  grupoNome: string;
  demandaTitulo: string;
  empresaNome: string;
  prazoConfirmacao: string;
}

/** O que vem preenchido depende do perfil (ADMIN vê tudo, EMPRESA só o dela, ALUNO só as demandas). */
export interface Painel {
  demandasPorSituacao: Record<SituacaoDemanda, number>;
  gruposPorStatus: Partial<Record<StatusGrupo, number>>;
  empresasPorStatus: Partial<Record<StatusEmpresa, number>>;
  alunosEmGrupos: number;
  proximosPrazos: PrazoPendente[];
}
