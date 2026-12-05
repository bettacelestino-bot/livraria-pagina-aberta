package com.livraria.sistema.repository;

import com.livraria.sistema.model.Estoque;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.List;

@Repository
public interface EstoqueRepository extends JpaRepository<Estoque, Long> {
    Optional<Estoque> findByLivroId(Long livroId);

    @Query("select e from Estoque e join fetch e.livro where e.quantidade > 0")
    List<Estoque> buscarDisponiveisParaChatbot();

    @Query("select e from Estoque e join fetch e.livro l where e.quantidade > 0 and l.id in :ids")
    List<Estoque> confirmarDisponiveisParaChatbot(@Param("ids") List<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Estoque e where e.livro.id = :livroId")
    Optional<Estoque> buscarParaAtualizacao(@Param("livroId") Long livroId);
}
