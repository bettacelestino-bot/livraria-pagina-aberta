package com.livraria.sistema.service;

import com.livraria.sistema.model.Cartao;
import com.livraria.sistema.repository.CartaoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CartaoService {

    @Autowired
    private CartaoRepository cartaoRepository;

    public Cartao salvar(Cartao cartao) {
        return cartaoRepository.save(cartao);
    }

    public List<Cartao> buscarPorCliente(Long clienteId) {
        return cartaoRepository.findByClienteId(clienteId);
    }

    public Optional<Cartao> buscarPorId(Long id) {
        return cartaoRepository.findById(id);
    }
}