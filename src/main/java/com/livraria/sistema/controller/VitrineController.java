package com.livraria.sistema.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.livraria.sistema.service.LivroService;

@Controller
public class VitrineController {

    @Autowired
    private LivroService livroService;

    @GetMapping("/")
    public String paginaInicial(@RequestParam(value = "termo", required = false) String termo, Model model) {
        model.addAttribute("livros", livroService.buscar(termo));
        return "index"; // Renderiza o index.html na pasta templates
    }
}