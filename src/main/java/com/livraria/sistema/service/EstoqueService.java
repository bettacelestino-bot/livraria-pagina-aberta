package com.livraria.sistema.service;

import com.livraria.sistema.model.Estoque;
import com.livraria.sistema.repository.EstoqueRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class EstoqueService {
    @Autowired private EstoqueRepository estoqueRepository;

    public Optional<Estoque> buscarPorLivroId(Long livroId) {
        return estoqueRepository.findByLivroId(livroId);
    }

    public Integer consultarQuantidadeDisponivel(Long livroId) {
        return estoqueRepository.findByLivroId(livroId)
            .map(Estoque::getQuantidade).orElse(0);
    }

    @Transactional
    public void baixarEstoque(Long livroId, Integer quantidade) {
        if (quantidade == null || quantidade <= 0) throw new IllegalArgumentException("Quantidade inválida.");
        Estoque estoque = estoqueRepository.buscarParaAtualizacao(livroId)
            .orElseThrow(() -> new IllegalArgumentException("Estoque não encontrado para livro " + livroId));
        if (estoque.getQuantidade() < quantidade) {
            throw new IllegalArgumentException("Estoque insuficiente para livro " + livroId);
        }
        estoque.setQuantidade(estoque.getQuantidade() - quantidade);
        estoqueRepository.save(estoque);
    }

    @Transactional
    public void devolverEstoque(Long livroId, Integer quantidade) {
        if (quantidade == null || quantidade <= 0) throw new IllegalArgumentException("Quantidade inválida.");
        Estoque estoque = estoqueRepository.buscarParaAtualizacao(livroId)
            .orElseThrow(() -> new IllegalArgumentException("Estoque não encontrado para livro " + livroId));
        estoque.setQuantidade(estoque.getQuantidade() + quantidade);
        estoqueRepository.save(estoque);
    }
}
