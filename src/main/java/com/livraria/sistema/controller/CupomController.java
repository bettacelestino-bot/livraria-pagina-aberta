package com.livraria.sistema.controller;

import com.livraria.sistema.model.Cupom;
import com.livraria.sistema.service.CupomService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/cupons")
public class CupomController {

    @Autowired
    private CupomService cupomService;

    @GetMapping("/cliente/{clienteId}")
    public List<Cupom> listarCuponsDoCliente(
            @PathVariable Long clienteId) {

        return cupomService.buscarCuponsAtivosDoCliente(clienteId);
    }
}