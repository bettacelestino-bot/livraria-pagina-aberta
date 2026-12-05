package com.livraria.sistema.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.util.*;

@Service
public class ReservaCarrinhoService {
    @Autowired private EstoqueService estoque;
    @Value("${livraria.carrinho.reserva-segundos:120}") private long prazoSegundos;
    private static class Reserva {
        final Map<Long,Integer> itens = new HashMap<>();
        Instant expira;
    }
    private final Map<String,Reserva> reservas = new HashMap<>();
    private void limpar() { reservas.values().removeIf(r -> r.expira == null || !r.expira.isAfter(Instant.now())); }
    public synchronized Map<String,Object> atualizar(String token, Map<Long,Integer> itens, boolean renovarPrazo) {
        limpar();
        if(token == null || !token.matches("[a-zA-Z0-9-]{10,100}")) throw new IllegalArgumentException("Identificador de carrinho inválido");
        if(itens == null || itens.isEmpty()) { reservas.remove(token); return Map.of("ativo",false); }
        if (!renovarPrazo && !reservas.containsKey(token)) throw new IllegalArgumentException("Reserva do carrinho expirada.");
        for(var e:itens.entrySet()) {
            if(e.getKey()==null || e.getValue()==null || e.getValue()<1) throw new IllegalArgumentException("Quantidade inválida");
            int outros=reservas.entrySet().stream().filter(r -> !r.getKey().equals(token)).mapToInt(r -> r.getValue().itens.getOrDefault(e.getKey(),0)).sum();
            if(e.getValue()+outros > estoque.consultarQuantidadeDisponivel(e.getKey())) throw new IllegalArgumentException("Estoque indisponível para livro " + e.getKey());
        }
        Reserva r=reservas.computeIfAbsent(token,k->new Reserva());
        r.itens.clear();
        r.itens.putAll(itens);
        if (renovarPrazo) r.expira = Instant.now().plusSeconds(prazoSegundos);
        return Map.of("ativo",true,"expiraEm",r.expira.toString(),"prazoSegundos",prazoSegundos);
    }
    public synchronized Map<String,Object> consultar(String token) {
        limpar(); Reserva r=reservas.get(token);
        return r==null ? Map.of("ativo",false) : Map.of("ativo",true,"expiraEm",r.expira.toString(),"itens",new HashMap<>(r.itens));
    }
    public synchronized void validar(String token, Map<Long,Integer> itens) {
        limpar(); Reserva r=reservas.get(token);
        if(r==null || !r.itens.equals(itens)) throw new IllegalArgumentException("Reserva do carrinho expirada ou divergente. Adicione os itens novamente.");
    }
    public synchronized void liberar(String token) { reservas.remove(token); }
}
