package com.livraria.sistema.repository;

import com.livraria.sistema.model.TrocaItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TrocaItemRepository extends JpaRepository<TrocaItem, Long> {
    List<TrocaItem> findByPedidoId(Long pedidoId);
}
