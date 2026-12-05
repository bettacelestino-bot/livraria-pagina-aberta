package com.livraria.sistema.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class RelatorioVendasService {
    private final JdbcTemplate jdbcTemplate;

    public RelatorioVendasService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> vendasPorCategoria(LocalDate inicio, LocalDate fim) {
        String sql = """
            SELECT YEAR(p.data_pedido) AS ano,
                   MONTH(p.data_pedido) AS mes,
                   COALESCE(NULLIF(LTRIM(RTRIM(l.categoria)), ''), 'Sem categoria') AS categoria,
                   CAST(SUM(CAST(ip.quantidade AS DECIMAL(18,2)) *
                            CAST(ip.preco_unitario AS DECIMAL(18,2))) AS DECIMAL(18,2)) AS total_vendas
            FROM dbo.pedidos p
            JOIN dbo.itens_pedido ip ON ip.pedido_id = p.id
            JOIN dbo.livros l ON l.id = ip.livro_id
            WHERE p.status = 'ENTREGUE'
              AND p.data_pedido >= ?
              AND p.data_pedido < ?
            GROUP BY YEAR(p.data_pedido), MONTH(p.data_pedido),
                     COALESCE(NULLIF(LTRIM(RTRIM(l.categoria)), ''), 'Sem categoria')
            ORDER BY ano, mes, categoria
            """;
        return jdbcTemplate.queryForList(sql, inicio.atStartOfDay(), fim.plusDays(1).atStartOfDay());
    }
}
