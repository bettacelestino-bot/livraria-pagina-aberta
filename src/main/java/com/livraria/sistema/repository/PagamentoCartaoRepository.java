
package com.livraria.sistema.repository;

import com.livraria.sistema.model.PagamentoCartao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PagamentoCartaoRepository
        extends JpaRepository<PagamentoCartao, Long> {
    List<PagamentoCartao> findByPedidoId(Long pedidoId);
}
