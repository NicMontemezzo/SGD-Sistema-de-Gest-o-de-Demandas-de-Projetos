// RN-03; EM_ANALISE, RESERVADA e ATRIBUIDA são do fluxo de grupos
export type SituacaoDemanda = 'DISPONIVEL' | 'EM_ANALISE' | 'RESERVADA' | 'ATRIBUIDA' | 'ENCERRADA';

export const ROTULOS_SITUACAO: Record<SituacaoDemanda, string> = {
  DISPONIVEL: 'Disponível',
  EM_ANALISE: 'Em análise',
  RESERVADA: 'Aguardando demandante',
  ATRIBUIDA: 'Em andamento', // o demandante aceitou o grupo
  ENCERRADA: 'Encerrada'
};

/** Situações do fluxo de grupos. */
export function controladaPorGrupo(situacao: SituacaoDemanda): boolean {
  return situacao === 'EM_ANALISE' || situacao === 'RESERVADA' || situacao === 'ATRIBUIDA';
}

export type TipoInstituicao =
  | 'EMPRESA_PRIVADA'
  | 'ASSOCIACAO_ONG'
  | 'PREFEITURA_MUNICIPAL'
  | 'GOVERNO_ESTADUAL'
  | 'OUTRA';

export const ROTULOS_TIPO_INSTITUICAO: Record<TipoInstituicao, string> = {
  EMPRESA_PRIVADA: 'Empresa privada',
  ASSOCIACAO_ONG: 'Associação/ONG',
  PREFEITURA_MUNICIPAL: 'Prefeitura Municipal',
  GOVERNO_ESTADUAL: 'Governo Estadual',
  OUTRA: 'Outra'
};

export type ImpactoDemanda = 'BAIXO' | 'MEDIO' | 'ALTO';

export const ROTULOS_IMPACTO: Record<ImpactoDemanda, string> = {
  BAIXO: 'Baixo',
  MEDIO: 'Médio',
  ALTO: 'Alto'
};

/** Mesma ordem do enum Curso do back-end. */
export const ROTULOS_CURSO = {
  ADMINISTRACAO: 'Administração',
  AGRONOMIA: 'Agronomia',
  ANALISE_DESENVOLVIMENTO_SISTEMAS: 'Análise e Desenvolvimento de Sistemas',
  ARQUITETURA_URBANISMO: 'Arquitetura e Urbanismo',
  BIOMEDICINA: 'Biomedicina',
  CIENCIAS_BIOLOGICAS: 'Ciências Biológicas',
  CIENCIAS_CONTABEIS: 'Ciências Contábeis',
  JORNALISMO: 'Jornalismo',
  MIDIAS_DIGITAIS_SOCIAIS: 'Mídias Digitais e Sociais',
  PUBLICIDADE_PROPAGANDA: 'Publicidade e Propaganda',
  DIREITO: 'Direito',
  EDUCACAO_FISICA: 'Educação Física',
  ENFERMAGEM: 'Enfermagem',
  ENGENHARIA_AMBIENTAL: 'Engenharia Ambiental',
  ENGENHARIA_CIVIL: 'Engenharia Civil',
  ENGENHARIA_PRODUCAO: 'Engenharia de Produção',
  ENGENHARIA_SOFTWARE: 'Engenharia de Software',
  FARMACIA: 'Farmácia',
  FISIOTERAPIA: 'Fisioterapia',
  MEDICINA_VETERINARIA: 'Medicina Veterinária',
  NUTRICAO: 'Nutrição',
  PEDAGOGIA: 'Pedagogia',
  PSICOLOGIA: 'Psicologia',
  ENGENHARIA_ALIMENTOS: 'Engenharia de Alimentos',
  RADIOLOGIA: 'Radiologia',
  SERVICOS_SOCIAIS: 'Serviços Sociais',
  GASTRONOMIA: 'Gastronomia',
  GESTAO_RECURSOS_HUMANOS: 'Gestão de Recursos Humanos',
  GESTAO_FINANCEIRA: 'Gestão Financeira',
  PROCESSOS_GERENCIAIS: 'Processos Gerenciais',
  MARKETING: 'Marketing',
  DESIGN_GRAFICO_DIGITAL: 'Design Gráfico Digital',
  EMPREENDEDORISMO_DIGITAL: 'Empreendedorismo Digital',
  GESTAO_STARTUPS: 'Gestão de Startups',
  SISTEMAS_INFORMACAO: 'Sistemas de Informação',
  JOGOS_DIGITAIS: 'Jogos Digitais',
  COMPUTACAO_NUVEM: 'Computação em Nuvem',
  CIENCIAS_COMPUTACAO: 'Ciências da Computação',
  SISTEMAS_INTERNET: 'Sistemas para Internet',
  ENGENHARIA_COMPUTACAO: 'Engenharia de Computação',
  LOGISTICA: 'Logística'
} as const;

export type Curso = keyof typeof ROTULOS_CURSO;

export const CURSOS = Object.keys(ROTULOS_CURSO) as Curso[];

export interface Demanda {
  id: number;
  titulo: string;
  /** Problema/Demanda. */
  descricao: string;
  tecnologias?: string;
  empresaId: number;
  empresaNome: string;
  situacao: SituacaoDemanda;
  versao: number;
  // formulário completo; podem vir nulos nas demandas antigas
  tipoInstituicao: TipoInstituicao | null;
  cidade: string | null;
  responsavelNome: string | null;
  responsavelEmail: string | null;
  responsavelWhatsapp: string | null;
  cursos: Curso[];
  quantidadeGrupos: number | null;
  resultadosEsperados: string | null;
  impacto: ImpactoDemanda | null;
  expectativaPrazo: string | null;
  /** true: a própria empresa cadastrou; false: a coordenação. */
  criadaPelaEmpresa: boolean;
}

export interface DemandaRequest {
  titulo: string;
  descricao: string;
  tecnologias?: string;
  /** Obrigatório para a coordenação; a empresa não envia (o back-end usa a empresa logada). */
  empresaId?: number;
  situacao?: SituacaoDemanda;
  versao?: number; // obrigatório na edição
  tipoInstituicao: TipoInstituicao;
  cidade: string;
  responsavelNome: string;
  responsavelEmail: string;
  responsavelWhatsapp: string;
  cursos: Curso[];
  quantidadeGrupos: number;
  resultadosEsperados: string;
  impacto: ImpactoDemanda;
  expectativaPrazo: string;
}

export interface Pagina<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
