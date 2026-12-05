package com.livraria.sistema.controller;

import com.livraria.sistema.service.ReservaCarrinhoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/carrinho/reserva")
public class ReservaCarrinhoController {
    @Autowired private ReservaCarrinhoService service;
    @PostMapping
    public ResponseEntity<?> reservar(@RequestBody Map<String,Object> dados) {
        try {
            String token=String.valueOf(dados.get("token"));
            Map<Long,Integer> itens=new HashMap<>();
            for(Object o:(List<?>)dados.get("itens")) {
                Map<?,?> i=(Map<?,?>)o;
                itens.put(Long.valueOf(i.get("id").toString()),Integer.valueOf(i.get("quantidade").toString()));
            }
            return ResponseEntity.ok(service.atualizar(token,itens,!Boolean.FALSE.equals(dados.get("renovarPrazo"))));
        } catch(Exception e) { return ResponseEntity.badRequest().body(Map.of("mensagem",e.getMessage()==null?"Reserva inválida":e.getMessage())); }
    }
    @GetMapping("/{token}") public Map<String,Object> consultar(@PathVariable String token) {return service.consultar(token);}
    @DeleteMapping("/{token}") public void liberar(@PathVariable String token) {service.liberar(token);}
}
