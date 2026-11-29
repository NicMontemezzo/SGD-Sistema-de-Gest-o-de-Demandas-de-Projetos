// RN-03 + fluxo de grupos: EM_ANALISE, RESERVADA e ATRIBUIDA mudam só pelo pedido do grupo
export type SituacaoDemanda = 'DISPONIVEL' | 'EM_ANALISE' | 'RESERVADA' | 'ATRIBUIDA' | 'ENCERRADA';

export const ROTULOS_SITUACAO: Record<SituacaoDemanda, string> = {
  DISPONIVEL: 'Disponível',
  EM_ANALISE: 'Em análise',
  RESERVADA: 'Aguardando demandante',
  ATRIBUIDA: 'Em andamento', // o demandante aceitou o grupo
  ENCERRADA: 'Encerrada'
};

/** Situações que o formulário de edição não pode alterar (são do fluxo de grupos). */
export function controladaPorGrupo(situacao: SituacaoDemanda): boolean {
  return situacao === 'EM_ANALISE' || situacao === 'RESERVADA' || situacao === 'ATRIBUIDA';
}

export interface Demanda {
  id: number;
  titulo: string;
  descricao: string;
  tecnologias?: string;
  empresaId: number;
  empresaNome: string;
  situacao: SituacaoDemanda;
  versao: number;
}

export interface DemandaRequest {
  titulo: string;
  descricao: string;
  tecnologias?: string;
  empresaId: number;
  situacao?: SituacaoDemanda;
  versao?: number; // obrigatório na edição
}

export interface Pagina<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
