package com.livraria.sistema.controller;

import com.livraria.sistema.service.RelatorioVendasService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/relatorios")
public class RelatorioVendasController {
    private final RelatorioVendasService service;

    public RelatorioVendasController(RelatorioVendasService service) {
        this.service = service;
    }

    @GetMapping("/vendas-categoria")
    public ResponseEntity<?> vendasPorCategoria(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim) {
        if (fim.isBefore(inicio)) {
            return ResponseEntity.badRequest().body(Map.of("mensagem", "A data final deve ser igual ou posterior à inicial."));
        }
        if (ChronoUnit.MONTHS.between(inicio.withDayOfMonth(1), fim.withDayOfMonth(1)) > 59) {
            return ResponseEntity.badRequest().body(Map.of("mensagem", "Selecione um intervalo de até 60 meses."));
        }
        return ResponseEntity.ok(service.vendasPorCategoria(inicio, fim));
    }
}
