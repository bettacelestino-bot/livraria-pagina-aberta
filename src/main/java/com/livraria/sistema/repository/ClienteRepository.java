package com.livraria.sistema.repository;

import com.livraria.sistema.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    // Método para buscar cliente por e-mail (útil para o login)
    Optional<Cliente> findByEmail(String email);

    // Método para buscar cliente por CPF
    Optional<Cliente> findByCpf(String cpf);

    // RF0024 - Consulta de clientes por nome
    List<Cliente> findByNomeContainingIgnoreCase(String nome);

    // RF0024 - Consulta de clientes por e-mail
    List<Cliente> findByEmailContainingIgnoreCase(String email);

}