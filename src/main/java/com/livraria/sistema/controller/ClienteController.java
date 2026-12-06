package com.livraria.sistema.controller;

import com.livraria.sistema.model.Cliente;
import com.livraria.sistema.model.Endereco;
import com.livraria.sistema.model.Cartao;
import com.livraria.sistema.service.ClienteService;
import com.livraria.sistema.service.EnderecoService;
import com.livraria.sistema.service.CartaoService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.livraria.sistema.service.PedidoService;
import org.springframework.http.ResponseEntity;
import java.util.Map;

@Controller
@RequestMapping("/clientes")
public class ClienteController {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(ClienteController.class);
    
    @Autowired
    private ClienteService clienteService;
    @Autowired
    private EnderecoService enderecoService;
    @Autowired
    private CartaoService cartaoService;
    @Autowired
    private PedidoService pedidoService;

    // 1. CONSULTAR / LISTAR CLIENTES (Atende RF0024)
    @GetMapping
    public String listarClientes() {
        return "redirect:/dashboard";
    }

    // 2. EXIBIR FORMULÁRIO DE CADASTRO (Atende RF0021)
    @GetMapping("/novo")
    public String novoClienteForm(Model model) {
        model.addAttribute("cliente", new Cliente());
        return "cadastro";// Criaremos este HTML para o formulário
    }

    // 3. CADASTRAR OU ALTERAR (Salvar) (Atende RF0021 e RF0022)
    @PostMapping("/salvar")
    @Transactional
    public String salvarCliente(
        @Valid @ModelAttribute("cliente") Cliente cliente,
        BindingResult result,
        @RequestParam("tipoResidencia") String tipoResidencia,
        @RequestParam("tipoLogradouro") String tipoLogradouro,
        @RequestParam("logradouro") String logradouro,
        @RequestParam("numero") String numero,
        @RequestParam("bairro") String bairro,
        @RequestParam("cep") String cep,
        @RequestParam("cidade") String cidade,
        @RequestParam("estado") String estado,
        @RequestParam("pais") String pais,

        @RequestParam("numeroCartao") String numeroCartao,
        @RequestParam("bandeira") String bandeira,
        @RequestParam("cvv") String cvv,
        @RequestParam("nomeImpresso") String nomeImpresso,

        RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "cadastro";
        }
        try {
    // Primeiro salva o cliente para obter seu ID
    Cliente clienteSalvo = clienteService.salvar(cliente);

      // Cria o endereço informado no formulário
     Endereco endereco = new Endereco();
     endereco.setCliente(clienteSalvo);
     endereco.setTipoEndereco("RESIDENCIAL");
     endereco.setNomeEndereco("Residencial Principal");
     endereco.setTipoResidencia(tipoResidencia);
     endereco.setTipoLogradouro(tipoLogradouro);
     endereco.setLogradouro(logradouro);
     endereco.setNumero(numero);
     endereco.setBairro(bairro);
     endereco.setCep(cep);
     endereco.setCidade(cidade);
     endereco.setEstado(estado);
     endereco.setPais(pais);

     // Salva o endereço relacionado ao cliente
     enderecoService.salvar(endereco);
     // Cria o cartão informado no formulário
     Cartao cartao = new Cartao();
     cartao.setCliente(clienteSalvo);
     cartao.setNumeroCartao(numeroCartao);
     cartao.setBandeira(bandeira);
     cartao.setCvv(cvv);
     cartao.setNomeImpresso(nomeImpresso);

// Salva o cartão relacionado ao cliente
cartaoService.salvar(cartao);

     redirectAttributes.addFlashAttribute(
        "mensagem",
        "Cliente salvo com sucesso!"
       );

       redirectAttributes.addAttribute("email", clienteSalvo.getEmail());
       return "redirect:/clientes/consultar";

      } catch (RuntimeException e) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
            LOG.warn("Falha no cadastro de cliente ({})", e.getClass().getSimpleName());
            String mensagem = e instanceof IllegalArgumentException
                    ? e.getMessage()
                    : "Não foi possível concluir o cadastro. Confira os dados e tente novamente.";
            redirectAttributes.addFlashAttribute("erro", mensagem);
            return "redirect:/clientes/novo";
        }
    }
    // RF0024 - CONSULTAR CLIENTE PELO E-MAIL
    @GetMapping("/consultar")
    public String consultarClientePorEmail(
        @RequestParam("email") String email,
        Model model,
    RedirectAttributes redirectAttributes) {

        Cliente cliente = clienteService.buscarPorEmail(email.trim()).orElse(null);

        if (cliente == null) {
        redirectAttributes.addFlashAttribute(
            "erro",
            "Cliente não encontrado!"
        );
        return "redirect:/clientes/novo";
        }

        model.addAttribute("cliente", cliente);

        
      model.addAttribute(
      "enderecos",
        enderecoService.buscarPorCliente(cliente.getId())
            .stream()
            .filter(Endereco::isSalvarNoCadastro)
            .toList()
     );
        model.addAttribute(
       "pedidos",
        pedidoService.buscarPorCliente(cliente.getId())
     );

        return "cliente";
    }

    // 4. EXIBIR FORMULÁRIO DE ALTERAÇÃO (Carregar dados do cliente)
    @GetMapping("/editar/{id}")
    public String editarClienteForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Cliente cliente = clienteService.buscarPorId(id).orElse(null);
        if (cliente == null) {
            redirectAttributes.addFlashAttribute("erro", "Cliente não encontrado!");
            return "redirect:/clientes";
        }
        model.addAttribute("cliente", cliente);
        return "cadastro";
    }

    // 5. INATIVAR / EXCLUIR CLIENTE (Atende RF0023)
    @GetMapping("/deletar/{id}")
    public String deletarCliente(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            clienteService.deletar(id);
            redirectAttributes.addFlashAttribute("mensagem", "Cliente removido com sucesso!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("erro", "Erro ao remover cliente: " + e.getMessage());
        }
        return "redirect:/clientes";
    }

    // RF0023 - ATIVAR / INATIVAR CLIENTE
    @GetMapping("/dashboard/clientes/status/{id}")
    public String alterarStatusCliente(@PathVariable Long id) {

    clienteService.alterarStatus(id);

    return "redirect:/dashboard";
}
    // ==========================================================
// ADICIONAR NOVO ENDEREÇO DE ENTREGA
// Permite que um cliente tenha vários endereços
// ==========================================================
@PostMapping("/{id}/enderecos/entrega")
public String adicionarEnderecoEntrega(
        @PathVariable Long id,
        @RequestParam("nomeEndereco") String nomeEndereco,
        @RequestParam("tipoResidencia") String tipoResidencia,
        @RequestParam("tipoLogradouro") String tipoLogradouro,
        @RequestParam("logradouro") String logradouro,
        @RequestParam("numero") String numero,
        @RequestParam("bairro") String bairro,
        @RequestParam("cep") String cep,
        @RequestParam("cidade") String cidade,
        @RequestParam("estado") String estado,
        @RequestParam("pais") String pais,
        RedirectAttributes redirectAttributes) {

    Cliente cliente = clienteService.buscarPorId(id).orElse(null);

    if (cliente == null) {
        redirectAttributes.addFlashAttribute(
                "erro",
                "Cliente não encontrado!"
        );
        return "redirect:/clientes";
    }

    Endereco endereco = new Endereco();

    endereco.setCliente(cliente);
    endereco.setTipoEndereco("ENTREGA");
    endereco.setNomeEndereco(nomeEndereco);
    endereco.setTipoResidencia(tipoResidencia);
    endereco.setTipoLogradouro(tipoLogradouro);
    endereco.setLogradouro(logradouro);
    endereco.setNumero(numero);
    endereco.setBairro(bairro);
    endereco.setCep(cep);
    endereco.setCidade(cidade);
    endereco.setEstado(estado);
    endereco.setPais(pais);

    enderecoService.salvar(endereco);

    redirectAttributes.addFlashAttribute(
            "mensagem",
            "Endereço de entrega adicionado com sucesso!"
    );

    redirectAttributes.addAttribute(
            "email",
            cliente.getEmail()
    );

    return "redirect:/clientes/consultar";
}

@PostMapping("/{id}/enderecos/checkout")
@ResponseBody
public org.springframework.http.ResponseEntity<?> adicionarEnderecoCheckout(
        @PathVariable Long id,
        @RequestBody java.util.Map<String, Object> dados) {

    try {
        Cliente cliente = clienteService.buscarPorId(id)
                .orElseThrow(() ->
                        new RuntimeException("Cliente não encontrado."));

        String[] campos = {
            "nomeEndereco", "tipoResidencia", "tipoLogradouro",
            "logradouro", "numero", "bairro", "cep",
            "cidade", "estado", "pais"
        };

        for (String campo : campos) {
            if (dados.get(campo) == null ||
                    dados.get(campo).toString().isBlank()) {
                throw new IllegalArgumentException(
                        "Preencha o campo: " + campo);
            }
        }

        Endereco endereco = new Endereco();

        endereco.setCliente(cliente);
        endereco.setTipoEndereco("ENTREGA");
        endereco.setNomeEndereco(dados.get("nomeEndereco").toString());
        endereco.setTipoResidencia(dados.get("tipoResidencia").toString());
        endereco.setTipoLogradouro(dados.get("tipoLogradouro").toString());
        endereco.setLogradouro(dados.get("logradouro").toString());
        endereco.setNumero(dados.get("numero").toString());
        endereco.setBairro(dados.get("bairro").toString());
        endereco.setCep(dados.get("cep").toString());
        endereco.setCidade(dados.get("cidade").toString());
        endereco.setEstado(dados.get("estado").toString());
        endereco.setPais(dados.get("pais").toString());

        boolean salvarNoCadastro = Boolean.TRUE.equals(
                dados.get("salvarNoCadastro"));

        endereco.setSalvarNoCadastro(salvarNoCadastro);

        Endereco salvo = enderecoService.salvar(endereco);
        LOG.info("op=endereco_checkout_criado enderecoId={} clienteId={} salvoNoPerfil={}",
                salvo.getId(), id, salvarNoCadastro);

        return org.springframework.http.ResponseEntity.ok(
                java.util.Map.of(
                        "id", salvo.getId(),
                        "nomeEndereco", salvo.getNomeEndereco(),
                        "salvarNoCadastro", salvo.isSalvarNoCadastro()
                )
        );

    } catch (Exception e) {
        return org.springframework.http.ResponseEntity
                .badRequest()
                .body(java.util.Map.of("mensagem", e.getMessage()));
    }
}

// ==========================================================
// CONSULTAR CLIENTE POR E-MAIL PARA O CHECKOUT
// ==========================================================
@GetMapping("/api/por-email")
@ResponseBody
public Map<String, Object> buscarClienteCheckout(@RequestParam("email") String email) {
    return clienteService.buscarPorEmail(email.trim())
            .<Map<String, Object>>map(cliente -> Map.of(
                    "id", cliente.getId(),
                    "nome", cliente.getNome(),
                    "email", cliente.getEmail()))
            .orElseGet(Map::of);
}
// ==========================================================
// LISTAR ENDEREÇOS DO CLIENTE PARA O CHECKOUT
// ==========================================================

@GetMapping("/{id}/enderecos")
@ResponseBody
public java.util.List<Endereco> listarEnderecosCheckout(
        @PathVariable Long id) {

    return enderecoService.buscarPorCliente(id)
            .stream()
            .filter(Endereco::isSalvarNoCadastro)
            .sorted(java.util.Comparator.comparing(Endereco::getId))
            .toList();
}


@GetMapping("/{id}/cartoes")
@ResponseBody
public java.util.List<Cartao> listarCartoesCheckout(@PathVariable Long id) {
    return cartaoService.buscarPorCliente(id);
}

@PostMapping("/{id}/cartoes")
public String adicionarCartao(
        @PathVariable Long id,
        @RequestParam("numeroCartao") String numeroCartao,
        @RequestParam("nomeImpresso") String nomeImpresso,
        @RequestParam("bandeira") String bandeira,
        @RequestParam("cvv") String cvv,
        RedirectAttributes redirectAttributes) {

    Cliente cliente = clienteService.buscarPorId(id).orElse(null);

    if (cliente == null) {
        redirectAttributes.addFlashAttribute(
                "erro",
                "Cliente não encontrado!"
        );
        return "redirect:/clientes";
    }

    Cartao cartao = new Cartao();

    cartao.setCliente(cliente);
    cartao.setNumeroCartao(numeroCartao);
    cartao.setNomeImpresso(nomeImpresso);
    cartao.setBandeira(bandeira);
    cartao.setCvv(cvv);

    cartaoService.salvar(cartao);

    redirectAttributes.addFlashAttribute(
            "mensagem",
            "Cartão adicionado com sucesso!"
    );

    redirectAttributes.addAttribute(
            "email",
            cliente.getEmail()
    );

    return "redirect:/clientes/consultar";
}
    @PostMapping("/{id}/cartoes/checkout")
    @ResponseBody
    public ResponseEntity<?> adicionarCartaoCheckout(
        @PathVariable Long id,
        @RequestParam String numeroCartao,
        @RequestParam String nomeImpresso,
        @RequestParam String bandeira,
        @RequestParam String cvv) {

    String numero = numeroCartao.replaceAll("\\D", "");
    if (!numero.matches("\\d{13,19}") || nomeImpresso.isBlank()
            || !java.util.List.of("Visa", "Mastercard").contains(bandeira)
            || !cvv.matches("\\d{3,4}")) {
        return ResponseEntity.badRequest().body(Map.of(
                "sucesso", false, "mensagem", "Dados do cartão inválidos."));
    }

    Cliente cliente = clienteService.buscarPorId(id).orElse(null);

    if (cliente == null) {
        return ResponseEntity.badRequest()
                .body(Map.of("sucesso", false,
                             "mensagem", "Cliente não encontrado."));
    }

    Cartao cartao = new Cartao();
    cartao.setCliente(cliente);
    cartao.setNumeroCartao(numero);
    cartao.setNomeImpresso(nomeImpresso);
    cartao.setBandeira(bandeira);
    cartao.setCvv(cvv);

    Cartao salvo = cartaoService.salvar(cartao);
    LOG.info("op=cartao_checkout_criado cartaoId={} clienteId={}", salvo.getId(), id);

    return ResponseEntity.ok(Map.of(
            "sucesso", true,
            "cartaoId", salvo.getId(),
            "mensagem", "Cartão cadastrado com sucesso."
    ));
    }
}
