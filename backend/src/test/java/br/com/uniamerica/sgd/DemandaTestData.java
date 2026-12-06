package br.com.uniamerica.sgd;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Campos do formulário completo da demanda (V5), para os corpos JSON dos testes de integração. */
public final class DemandaTestData {

    private DemandaTestData() {
    }

    /** Mapa mutável: o teste acrescenta título, descrição, empresa etc. */
    public static Map<String, Object> formularioCompleto() {
        Map<String, Object> m = new HashMap<>();
        m.put("tipoInstituicao", "EMPRESA_PRIVADA");
        m.put("cidade", "Foz do Iguaçu");
        m.put("responsavelNome", "Maria Souza");
        m.put("responsavelEmail", "maria@exemplo.com");
        m.put("responsavelWhatsapp", "(45) 99999-8888");
        m.put("cursos", List.of("ENGENHARIA_SOFTWARE", "ADMINISTRACAO"));
        m.put("quantidadeGrupos", 2);
        m.put("resultadosEsperados", "Um sistema funcionando");
        m.put("impacto", "MEDIO");
        m.put("expectativaPrazo", "1 semestre");
        return m;
    }

    /** Formulário completo mais os campos informados. */
    public static Map<String, Object> formularioCompleto(Map<String, Object> campos) {
        Map<String, Object> m = formularioCompleto();
        m.putAll(campos);
        return m;
    }
}
