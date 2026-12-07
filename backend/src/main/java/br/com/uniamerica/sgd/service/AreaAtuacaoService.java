package br.com.uniamerica.sgd.service;

import br.com.uniamerica.sgd.dto.AreaAtuacaoRequest;
import br.com.uniamerica.sgd.dto.AreaAtuacaoResponse;
import br.com.uniamerica.sgd.entity.AreaAtuacao;
import br.com.uniamerica.sgd.exception.ConflitoException;
import br.com.uniamerica.sgd.exception.RecursoNaoEncontradoException;
import br.com.uniamerica.sgd.repository.AreaAtuacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AreaAtuacaoService {

    private final AreaAtuacaoRepository areaAtuacaoRepository;

    @Transactional(readOnly = true)
    public List<AreaAtuacaoResponse> listar() {
        return areaAtuacaoRepository.findAll().stream().map(AreaAtuacaoResponse::from).toList();
    }

    @Transactional
    public AreaAtuacaoResponse criar(AreaAtuacaoRequest request) {
        String nome = request.nome().trim();

        if (areaAtuacaoRepository.existsByNomeIgnoreCase(nome)) {
            throw new ConflitoException("Já existe uma área de atuação cadastrada com este nome.");
        }

        AreaAtuacao areaAtuacao = new AreaAtuacao();
        areaAtuacao.setNome(nome);
        areaAtuacao.setDescricao(
                request.descricao() == null ? null : request.descricao().trim()
        );

        AreaAtuacao salva = areaAtuacaoRepository.save(areaAtuacao);
        return AreaAtuacaoResponse.from(salva);
    }

    @Transactional
    public AreaAtuacaoResponse atualizar(Long id, AreaAtuacaoRequest request) {
        AreaAtuacao areaAtuacao = areaAtuacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Área de atuação não encontrada com id: " + id
                ));

        String nome = request.nome().trim();
        if (areaAtuacaoRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new ConflitoException("Já existe uma área de atuação cadastrada com este nome.");
        }

        areaAtuacao.setNome(nome);
        areaAtuacao.setDescricao(
                request.descricao() == null ? null : request.descricao().trim()
        );

        return AreaAtuacaoResponse.from(areaAtuacaoRepository.save(areaAtuacao));
    }

    @Transactional
    public void desativar(Long id) {
        AreaAtuacao areaAtuacao = areaAtuacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Área de atuação não encontrada com id: " + id
                ));

        areaAtuacao.setAtivo(false);
        areaAtuacaoRepository.save(areaAtuacao);
    }
}