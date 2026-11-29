// ADMIN e ALUNO vêm da API da faculdade; EMPRESA se cadastra no SGD e a coordenação aprova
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
