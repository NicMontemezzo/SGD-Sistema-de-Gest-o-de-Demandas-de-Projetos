import { Demanda } from './demanda.model';
import { Grupo } from './grupo.model';

export interface ContatoEmpresa {
  responsavel?: string | null;
  email?: string | null;
  telefone?: string | null;
}

/** O que vem preenchido depende do perfil (o aluno só vê o grupo se for dele). */
export interface DemandaDetalhe {
  demanda: Demanda;
  grupoResponsavel: Grupo | null;
  historico: Grupo[];
  grupoDoUsuario: boolean;
  contatoEmpresa: ContatoEmpresa | null;
}
