package com.livraria.sistema.service;

import com.livraria.sistema.model.Cliente;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.livraria.sistema.repository.ClienteRepository;
import java.time.LocalDate;

import java.util.List;
import java.util.Optional;

@Service
public class ClienteService {

    @Autowired
    private ClienteRepository clienteRepository;

    // Listar todos os clientes cadastrados
    public List<Cliente> listarTodos() {
        return clienteRepository.findAll();
    }

    // Buscar cliente por ID
    public Optional<Cliente> buscarPorId(Long id) {
        return clienteRepository.findById(id);
    }

    // Salvar ou atualizar um cliente com validação de duplicidade
    public Cliente salvar(Cliente cliente) {
        // Verifica se já existe cliente com o mesmo e-mail
        Optional.ofNullable(cliente.getEmail()).ifPresent(email -> {
            clienteRepository.findByEmail(email).ifPresent(c -> {
                if (cliente.getId() == null || !c.getId().equals(cliente.getId())) {
                    throw new IllegalArgumentException("E-mail já cadastrado no sistema!");
                }
            });
        });

        // Verifica se já existe cliente com o mesmo CPF
        Optional.ofNullable(cliente.getCpf()).ifPresent(cpf -> {
            clienteRepository.findByCpf(cpf).ifPresent(c -> {
                if (cliente.getId() == null || !c.getId().equals(cliente.getId())) {
                    throw new IllegalArgumentException("CPF já cadastrado no sistema!");
                }
            });
        });

        return clienteRepository.save(cliente);
    }
    // RF0024 - Consultar cliente pelo e-mail
    public Optional<Cliente> buscarPorEmail(String email) {
        return clienteRepository.findByEmail(email);
    }

    // Deletar cliente por ID
    public void deletar(Long id) {
        clienteRepository.deleteById(id);
    
    }

    // RF0023 - Alterar status do cliente
    public Cliente alterarStatus(Long id) {

    Cliente cliente = clienteRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Cliente não encontrado!"));

    // Se estiver ativo, inativa.
    // Se estiver inativo, ativa novamente.
    cliente.setAtivo(!cliente.getAtivo());

    return clienteRepository.save(cliente);
}

// RF0024 - CONSULTAR CLIENTES POR NOME OU E-MAIL
public List<Cliente> consultarPorNomeOuEmail(String termo) {

    // Se não foi informado nenhum termo,
    // retorna todos os clientes
    if (termo == null || termo.trim().isEmpty()) {
        return clienteRepository.findAll();
    }

    termo = termo.trim();

    // Primeiro procura pelo nome
    List<Cliente> clientesPorNome =
            clienteRepository.findByNomeContainingIgnoreCase(termo);

    // Depois procura pelo e-mail
    List<Cliente> clientesPorEmail =
            clienteRepository.findByEmailContainingIgnoreCase(termo);

    // Junta os resultados sem duplicar o mesmo cliente
    for (Cliente cliente : clientesPorEmail) {

        boolean jaExiste = clientesPorNome.stream()
                .anyMatch(c -> c.getId().equals(cliente.getId()));

        if (!jaExiste) {
            clientesPorNome.add(cliente);
        }
    }

    return clientesPorNome;
}

// ==========================================================
// RF0022 - ALTERAR DADOS DO CLIENTE
// ==========================================================
public Cliente alterarDados(
        Long id,
        String nome,
        String email,
        String telefone,
        String genero,
        LocalDate dataNascimento) {

    Cliente cliente = clienteRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Cliente não encontrado!"));

    // Verifica se o novo e-mail já pertence a outro cliente
    clienteRepository.findByEmail(email).ifPresent(clienteExistente -> {

        if (!clienteExistente.getId().equals(id)) {
            throw new RuntimeException("E-mail já cadastrado para outro cliente!");
        }
    });

    cliente.setNome(nome);
    cliente.setEmail(email);
    cliente.setTelefone(telefone);
    cliente.setGenero(genero);
    cliente.setDataNascimento(dataNascimento);

    return clienteRepository.save(cliente);
}

}
