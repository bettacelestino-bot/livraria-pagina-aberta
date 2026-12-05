package com.livraria.sistema.controller;

import com.livraria.sistema.model.Cliente;
import com.livraria.sistema.service.ClienteService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
public class AdminController {

    @Autowired
    private ClienteService clienteService;


    // ==========================================================
    // RF0024 - CONSULTAR CLIENTES PELO ADMINISTRADOR
    // Pesquisa realizada diretamente no SQL Server
    // ==========================================================
    @GetMapping("/dashboard")
    public String exibirDashboard(
            @RequestParam(value = "termo", required = false) String termo,
            Model model) {

        List<Cliente> clientes =
                clienteService.consultarPorNomeOuEmail(termo);

        model.addAttribute("clientes", clientes);

        // Mantém o que foi pesquisado no campo
        model.addAttribute("termo", termo);

        return "admin";
    }


    // ==========================================================
    // RF0023 - ATIVAR / INATIVAR CLIENTE
    // ==========================================================
    @GetMapping("/dashboard/clientes/status/{id}")
    public String alterarStatusCliente(@PathVariable Long id) {

        clienteService.alterarStatus(id);

        return "redirect:/dashboard";
    }

    // ==========================================================
// RF0022 - EXIBIR TELA DE ALTERAÇÃO DO CLIENTE
// ==========================================================
@GetMapping("/dashboard/clientes/editar/{id}")
public String exibirEdicaoCliente(
        @PathVariable Long id,
        Model model,
        RedirectAttributes redirectAttributes) {

    Cliente cliente = clienteService.buscarPorId(id).orElse(null);

    if (cliente == null) {
        redirectAttributes.addFlashAttribute(
                "erro",
                "Cliente não encontrado!"
        );

        return "redirect:/dashboard";
    }

    model.addAttribute("cliente", cliente);

    return "cliente-editar";
}


// ==========================================================
// RF0022 - SALVAR ALTERAÇÃO DO CLIENTE
// ==========================================================
@PostMapping("/dashboard/clientes/editar/{id}")
public String salvarAlteracaoCliente(
        @PathVariable Long id,
        @RequestParam("nome") String nome,
        @RequestParam("email") String email,
        @RequestParam("telefone") String telefone,
        @RequestParam("genero") String genero,
        @RequestParam("dataNascimento")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate dataNascimento,
        RedirectAttributes redirectAttributes) {

    try {

        clienteService.alterarDados(
                id,
                nome,
                email,
                telefone,
                genero,
                dataNascimento
        );

        redirectAttributes.addFlashAttribute(
                "mensagem",
                "Cliente alterado com sucesso!"
        );

    } catch (RuntimeException e) {

        redirectAttributes.addFlashAttribute(
                "erro",
                e.getMessage()
        );
    }

    return "redirect:/dashboard";
}
}