// EMPRESA vem do cadastro no SGD
export type Perfil = 'ADMIN' | 'ALUNO' | 'EMPRESA';

export interface LoginRequest {
  login: string;
  senha: string;
}

export interface LoginResponse {
  token: string;
  nome: string;
  perfil: Perfil;
}
