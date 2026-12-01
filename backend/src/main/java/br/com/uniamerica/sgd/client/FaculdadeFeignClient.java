package br.com.uniamerica.sgd.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/** Cliente HTTP da API da faculdade (rotas provisórias). */
@FeignClient(name = "faculdade", url = "${sgd.faculdade.url}", configuration = FaculdadeFeignConfig.class)
public interface FaculdadeFeignClient {

    @PostMapping("/auth/login")
    FaculdadeLoginResponse autenticar(@RequestBody FaculdadeLoginRequest request);

    @GetMapping("/alunos")
    List<FaculdadeAlunoResponse> listarAlunos();

    record FaculdadeLoginRequest(String login, String senha) {
    }

    record FaculdadeLoginResponse(String login, String nome, String perfil) {
    }

    record FaculdadeAlunoResponse(String login, String nome) {
    }
}
