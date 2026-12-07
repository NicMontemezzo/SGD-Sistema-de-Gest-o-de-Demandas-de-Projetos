export interface AreaAtuacao {
  id: number;
  nome: string;
  descricao: string | null;
  ativo: boolean;
}

export interface AreaAtuacaoRequest {
  nome: string;
  descricao?: string;
}
