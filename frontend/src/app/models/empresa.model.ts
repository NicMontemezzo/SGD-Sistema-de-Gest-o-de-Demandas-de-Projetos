/** Empresa aprovada, como aparece no formulário e no filtro de demandas. */
export interface Empresa {
  id: number;
  nome: string;
  cnpj?: string;
}

export type StatusEmpresa = 'PENDENTE' | 'APROVADA' | 'REPROVADA' | 'DESATIVADA';

export const ROTULOS_STATUS_EMPRESA: Record<StatusEmpresa, string> = {
  PENDENTE: 'Aguardando análise',
  APROVADA: 'Aprovada',
  REPROVADA: 'Reprovada',
  DESATIVADA: 'Desativada'
};

/** Cadastro completo, para a coordenação avaliar. */
export interface EmpresaDetalhe {
  id: number;
  nome: string;
  cnpj: string;
  responsavel: string | null;
  email: string | null;
  telefone: string | null;
  status: StatusEmpresa;
  motivoStatus: string | null;
  cadastradaEm: string | null;
  avaliadaPor: string | null;
  avaliadaEm: string | null;
}

export interface CadastroEmpresaRequest {
  nome: string;
  cnpj: string;
  responsavel: string;
  email: string;
  telefone: string;
  senha: string;
}
