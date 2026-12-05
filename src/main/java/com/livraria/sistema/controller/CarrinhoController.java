package com.livraria.sistema.controller;

import com.livraria.sistema.model.Livro;
import com.livraria.sistema.service.EstoqueService;
import com.livraria.sistema.service.LivroService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Controller
public class CarrinhoController {

    @Autowired
    private LivroService livroService;

    @Autowired
    private EstoqueService estoqueService;

    @GetMapping("/carrinho")
    public String exibirCarrinho() {
        return "carrinho";
    }

    @GetMapping("/carrinho/livro/{id}")
    @ResponseBody
    public Livro buscarLivro(@PathVariable Long id) {

        Optional<Livro> livro = livroService.buscarPorId(id);

        if (livro.isPresent()) {
            return livro.get();
        }

        return null;
    }

    @GetMapping("/carrinho/validar-estoque/{id}")
    @ResponseBody
    public Map<String, Object> validarEstoque(
            @PathVariable Long id,
            @RequestParam Integer quantidade) {

        Map<String, Object> resposta = new HashMap<>();

        Integer estoqueDisponivel =
                estoqueService.consultarQuantidadeDisponivel(id);

        boolean disponivel =
                quantidade > 0 && quantidade <= estoqueDisponivel;

        resposta.put("disponivel", disponivel);
        resposta.put("estoqueDisponivel", estoqueDisponivel);
        resposta.put("quantidadeSolicitada", quantidade);

        return resposta;
    }
}