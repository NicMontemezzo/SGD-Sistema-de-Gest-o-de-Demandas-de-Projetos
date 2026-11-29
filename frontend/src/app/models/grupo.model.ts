export type StatusGrupo =
  | 'AGUARDANDO_ADMIN'
  | 'AGUARDANDO_DEMANDANTE'
  | 'CONFIRMADO'
  | 'RECUSADO_ADMIN'
  | 'RECUSADO_DEMANDANTE'
  | 'EXPIRADO';

/** Enquanto o grupo está num destes status, os alunos dele não escolhem outra demanda. */
export const STATUS_ATIVOS: StatusGrupo[] = ['AGUARDANDO_ADMIN', 'AGUARDANDO_DEMANDANTE', 'CONFIRMADO'];

export const ROTULOS_STATUS_GRUPO: Record<StatusGrupo, string> = {
  AGUARDANDO_ADMIN: 'Aguardando análise',
  AGUARDANDO_DEMANDANTE: 'Aguardando demandante',
  CONFIRMADO: 'Confirmado',
  RECUSADO_ADMIN: 'Recusado pela coordenação',
  RECUSADO_DEMANDANTE: 'Recusado pelo demandante',
  EXPIRADO: 'Prazo expirado'
};

export interface Aluno {
  login: string;
  nome: string;
  emGrupo: boolean;
}

export interface Grupo {
  id: number;
  nome: string;
  demandaId: number;
  demandaTitulo: string;
  empresaNome: string;
  liderLogin: string;
  liderNome: string;
  membros: Aluno[];
  status: StatusGrupo;
  prazoConfirmacao: string | null;
  criadoEm: string;
}

export interface GrupoRequest {
  demandaId: number;
  nome: string;
  membros: string[];
}
