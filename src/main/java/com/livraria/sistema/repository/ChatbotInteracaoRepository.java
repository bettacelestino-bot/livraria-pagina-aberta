package com.livraria.sistema.repository;
import com.livraria.sistema.model.ChatbotInteracao;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatbotInteracaoRepository extends JpaRepository<ChatbotInteracao,Long> {
    List<ChatbotInteracao> findTop40ByClienteIdAndUtilIsNotNullOrderByIdDesc(Long clienteId);
}
