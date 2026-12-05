package com.livraria.sistema.repository;

import com.livraria.sistema.model.Cupom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CupomRepository extends JpaRepository<Cupom, Long> {

    List<Cupom> findByClienteIdAndAtivoTrue(Long clienteId);

    Optional<Cupom> findByCodigoAndAtivoTrue(String codigo);
}