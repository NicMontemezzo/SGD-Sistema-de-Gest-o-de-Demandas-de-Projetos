import { Curso } from './demanda.model';

/** Aluno cadastrado pela coordenação, ligado a um curso. */
export interface AlunoCadastro {
  id: number;
  login: string;
  nome: string;
  curso: Curso;
  criadoEm: string;
  versao: number;
}

export interface AlunoCadastroRequest {
  login: string;
  curso: Curso;
  versao?: number; // obrigatório na edição
}

/** Aluno da API da faculdade; cadastrado: já tem curso no SGD. */
export interface AlunoFaculdade {
  login: string;
  nome: string;
  cadastrado: boolean;
}
