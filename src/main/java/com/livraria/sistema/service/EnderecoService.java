package com.livraria.sistema.service;

import com.livraria.sistema.model.Endereco;
import com.livraria.sistema.repository.EnderecoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EnderecoService {

    @Autowired
    private EnderecoRepository enderecoRepository;

    // Salva um endereço no banco de dados
    public Endereco salvar(Endereco endereco) {
        return enderecoRepository.save(endereco);
    }

    // Consulta todos os endereços de um cliente
    public List<Endereco> buscarPorCliente(Long clienteId) {
        return enderecoRepository.findByClienteId(clienteId);

    }

    public java.util.Optional<Endereco> buscarPorId(Long id) {
    return enderecoRepository.findById(id);
}
}

