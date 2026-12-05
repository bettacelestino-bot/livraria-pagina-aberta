package com.livraria.sistema.controller;

import com.livraria.sistema.model.Cartao;
import com.livraria.sistema.model.Cliente;
import com.livraria.sistema.model.Cupom;
import com.livraria.sistema.model.Endereco;
import com.livraria.sistema.model.ItemPedido;
import com.livraria.sistema.model.Livro;
import com.livraria.sistema.model.Pedido;

import com.livraria.sistema.service.CartaoService;
import com.livraria.sistema.service.ClienteService;
import com.livraria.sistema.service.CupomService;
import com.livraria.sistema.service.EnderecoService;
import com.livraria.sistema.service.LivroService;
import com.livraria.sistema.service.PedidoService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.livraria.sistema.model.PagamentoCartao;
import com.livraria.sistema.repository.PagamentoCartaoRepository;

import com.livraria.sistema.model.CupomPedido;
import com.livraria.sistema.repository.CupomPedidoRepository;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.livraria.sistema.service.EstoqueService;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {
    private static final Logger LOG = LoggerFactory.getLogger(PedidoController.class);

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private ClienteService clienteService;

    @Autowired
    private EnderecoService enderecoService;

    @Autowired
    private LivroService livroService;

    @Autowired
    private CupomService cupomService;

    @Autowired
    private CartaoService cartaoService;

    @Autowired
    private PagamentoCartaoRepository pagamentoCartaoRepository;

    @Autowired
    private CupomPedidoRepository cupomPedidoRepository;

    @Autowired
    private EstoqueService estoqueService;
    @Autowired private com.livraria.sistema.service.ReservaCarrinhoService reservaCarrinhoService;
    


    // =====================================================
    // FINALIZAR PEDIDO
    // =====================================================

    @PostMapping("/finalizar")
    @Transactional(rollbackFor = Exception.class)
        public ResponseEntity<?> finalizarPedido(
        @RequestBody Map<String, Object> dados) {

        try {

            // =====================================================
            // CLIENTE E ENDEREÇO
            // =====================================================

            Long clienteId =
                    Long.valueOf(dados.get("clienteId").toString());

            Long enderecoId =
                    Long.valueOf(dados.get("enderecoId").toString());

            Cliente cliente = clienteService
                    .buscarPorId(clienteId)
                    .orElseThrow(() ->
                            new RuntimeException("Cliente não encontrado."));

            Endereco endereco = enderecoService
                    .buscarPorId(enderecoId)
                    .orElseThrow(() ->
                            new RuntimeException("Endereço não encontrado."));

            // O endereço precisa pertencer ao cliente
            if (endereco.getCliente() == null ||
                    !endereco.getCliente().getId().equals(clienteId)) {

                throw new RuntimeException(
                        "O endereço selecionado não pertence ao cliente.");
            }


            // =====================================================
            // ITENS
            // =====================================================

            Object itensObjeto = dados.get("itens");

            if (!(itensObjeto instanceof List<?>)) {
                throw new RuntimeException("Carrinho inválido.");
            }

            List<?> itensRecebidos = (List<?>) itensObjeto;

            if (itensRecebidos.isEmpty()) {
                throw new RuntimeException("O carrinho está vazio.");
            }

            List<ItemPedido> itensPedido = new ArrayList<>();

            double valorProdutos = 0.0;
            int quantidadeTotal = 0;

            for (Object objeto : itensRecebidos) {

                if (!(objeto instanceof Map<?, ?>)) {
                    continue;
                }

                Map<?, ?> itemRecebido = (Map<?, ?>) objeto;

                Long livroId =
                        Long.valueOf(
                                itemRecebido.get("id").toString());

                Integer quantidade =
                        Integer.valueOf(
                                itemRecebido.get("quantidade").toString());

                if (quantidade <= 0) {
                    throw new RuntimeException(
                            "Quantidade inválida.");
                }

                
Livro livro = livroService
        .buscarPorId(livroId)
        .orElseThrow(() ->
                new RuntimeException(
                        "Livro não encontrado: " + livroId));

        // RN0031 - Validar estoque antes de finalizar a compra
        Integer estoqueDisponivel =
        estoqueService.consultarQuantidadeDisponivel(livroId);

        if (estoqueDisponivel == null ||
        quantidade > estoqueDisponivel) {

        throw new RuntimeException(
            "Estoque insuficiente para o livro: "
            + livro.getTitulo()
            + ". Quantidade disponível: "
            + (estoqueDisponivel == null ? 0 : estoqueDisponivel)
         );
        }

        ItemPedido itemPedido = new ItemPedido();


                itemPedido.setLivro(livro);
                itemPedido.setQuantidade(quantidade);
                itemPedido.setPrecoUnitario(livro.getPreco());

                itensPedido.add(itemPedido);

                valorProdutos +=
                        livro.getPreco() * quantidade;

                quantidadeTotal += quantidade;
            }

            if (dados.containsKey("reservaToken")) {
                Map<Long,Integer> itensReservados = new HashMap<>();
                for (ItemPedido item : itensPedido) itensReservados.put(item.getLivro().getId(), item.getQuantidade());
                reservaCarrinhoService.validar(String.valueOf(dados.get("reservaToken")), itensReservados);
            }

            if (itensPedido.isEmpty()) {
                throw new RuntimeException(
                        "Nenhum item válido no carrinho.");
            }


            // =====================================================
            // FRETE - RF0034
            // =====================================================

            /*
             * Critério adotado:
             *
             * SP:
             * R$ 10,00 + R$ 2,00 por unidade.
             *
             * Outros estados:
             * R$ 20,00 + R$ 2,00 por unidade.
             */

            double valorFrete;

            if ("SP".equalsIgnoreCase(endereco.getEstado())) {

                valorFrete =
                        10.0 + (quantidadeTotal * 2.0);

            } else {

                valorFrete =
                        20.0 + (quantidadeTotal * 2.0);
            }

            double valorTotal =
                    valorProdutos + valorFrete;


            // =====================================================
            // CUPONS
            // RN0033 / RN0035 / RN0036
            // =====================================================

            List<Cupom> cuponsUtilizados = new ArrayList<>();

            double valorCupons = 0.0;

            int quantidadePromocionais = 0;

            Object cuponsObjeto = dados.get("cupomIds");

            if (cuponsObjeto instanceof List<?>) {

                List<?> cupomIds = (List<?>) cuponsObjeto;

                for (Object cupomIdObjeto : cupomIds) {

                    Long cupomId =
                            Long.valueOf(cupomIdObjeto.toString());

                    Cupom cupom = cupomService
                            .buscarPorId(cupomId)
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Cupom não encontrado."));

                    if (!Boolean.TRUE.equals(cupom.getAtivo())) {

                        throw new RuntimeException(
                                "O cupom " +
                                cupom.getCodigo() +
                                " não está disponível.");
                    }

                    // Cupom precisa pertencer ao cliente
                    if (cupom.getCliente() == null ||
                            !cupom.getCliente()
                                    .getId()
                                    .equals(clienteId)) {

                        throw new RuntimeException(
                                "O cupom " +
                                cupom.getCodigo() +
                                " não pertence ao cliente.");
                    }

                    // RN0033
                    if ("PROMOCIONAL"
                            .equalsIgnoreCase(cupom.getTipo())) {

                        quantidadePromocionais++;

                        if (quantidadePromocionais > 1) {

                            throw new RuntimeException(
                                    "É permitido utilizar apenas " +
                                    "um cupom promocional.");
                        }
                    }

                    if (cuponsUtilizados.stream().anyMatch(c -> c.getId().equals(cupomId))) {
                        throw new RuntimeException("Cupom duplicado.");
                    }

                    valorCupons += cupom.getValor();

                    cuponsUtilizados.add(cupom);
                }
            }


            // RN0036: nenhum cupom pode ser dispensável.
            long totalCentavos = Math.round(valorTotal * 100);
            long cuponsCentavos = Math.round(valorCupons * 100);
            // Valor efetivamente aplicado ao pedido (exclui o credito de troco).
            double valorCuponsAplicados = Math.min(totalCentavos, cuponsCentavos) / 100.0;
            for (Cupom cupom : cuponsUtilizados) {
                if (cuponsCentavos - Math.round(cupom.getValor() * 100) >= totalCentavos) {
                    throw new RuntimeException("Cupom desnecessário: " + cupom.getCodigo());
                }
            }

            // =====================================================
            // VALOR RESTANTE APÓS CUPONS
            // =====================================================

            double valorRestante =
                    (totalCentavos - cuponsCentavos) / 100.0;

            double valorTrocoCupom = 0.0;

            if (valorRestante < 0) {

                // RN0036
                valorTrocoCupom =
                        Math.abs(valorRestante);

                valorRestante = 0.0;
            }


            // =====================================================
            // CARTÕES
            // RN0034 / RN0035
            // =====================================================

            Object pagamentosObjeto =
                    dados.get("pagamentosCartao");

            double totalPagoCartoes = 0.0;

            int quantidadeCartoes = 0;

            if (pagamentosObjeto instanceof List<?>) {

                List<?> pagamentos =
                        (List<?>) pagamentosObjeto;

                for (Object pagamentoObjeto : pagamentos) {

                    if (!(pagamentoObjeto instanceof Map<?, ?>)) {
                        continue;
                    }

                    Map<?, ?> pagamento =
                            (Map<?, ?>) pagamentoObjeto;

                    Object cartaoIdObjeto = pagamento.get("cartaoId");
                    if (cartaoIdObjeto != null) {
                        Long cartaoId = Long.valueOf(cartaoIdObjeto.toString());
                        Cartao cartao = cartaoService.buscarPorId(cartaoId)
                            .orElseThrow(() -> new RuntimeException("Cartão não encontrado."));
                        if (cartao.getCliente() == null || !cartao.getCliente().getId().equals(clienteId))
                            throw new RuntimeException("O cartão não pertence ao cliente.");
                    } else {
                        String numero = String.valueOf(pagamento.get("numeroCartao")).replaceAll("\\D", "");
                        if (!numero.matches("\\d{13,19}") || pagamento.get("nomeImpresso") == null
                                || String.valueOf(pagamento.get("nomeImpresso")).isBlank()
                                || !List.of("Visa", "Mastercard").contains(String.valueOf(pagamento.get("bandeira")))
                                || !String.valueOf(pagamento.get("cvv")).matches("\\d{3,4}"))
                            throw new RuntimeException("Dados do cartão temporário inválidos.");
                    }
                    double valorCartao = Double.parseDouble(pagamento.get("valor").toString());

                    if (valorCartao <= 0) {

                        throw new RuntimeException(
                                "O valor informado no cartão " +
                                "deve ser maior que zero.");
                    }

                    /*
                     * RN0034:
                     * mínimo R$ 10 por cartão.
                     *
                     * RN0035:
                     * se depois da utilização máxima dos cupons
                     * restar menos de R$ 10, esse valor pode ser
                     * pago no cartão.
                     */

                    boolean excecaoMenorQueDez =
                            valorCuponsAplicados > 0 &&
                            valorRestante > 0 &&
                            valorRestante < 10 &&
                            Math.abs(valorCartao -
                                    valorRestante) < 0.01;

                    if (valorCartao < 10 &&
                            !excecaoMenorQueDez) {

                        throw new RuntimeException(
                                "Cada cartão deve receber " +
                                "no mínimo R$ 10,00, exceto " +
                                "na situação prevista pela RN0035.");
                    }

                    totalPagoCartoes += valorCartao;

                    quantidadeCartoes++;
                }
            }


            // =====================================================
            // CONFERÊNCIA DO PAGAMENTO
            // =====================================================

            if (valorRestante > 0) {

                if (quantidadeCartoes == 0) {

                    throw new RuntimeException(
                            "Selecione pelo menos um cartão " +
                            "para completar o pagamento.");
                }

                if (Math.abs(
                        totalPagoCartoes -
                        valorRestante) > 0.01) {

                    throw new RuntimeException(
                            String.format(
                                    "O valor pago nos cartões " +
                                    "deve ser R$ %.2f.",
                                    valorRestante));
                }

            } else {

                // Compra totalmente coberta por cupons
                if (totalPagoCartoes > 0.01) {

                    throw new RuntimeException(
                            "Os cupons já cobrem o valor " +
                            "total da compra. Não é necessário " +
                            "utilizar cartão.");
                }
            }


            // =====================================================
            // SALVAR PEDIDO - RF0038
            // =====================================================

            Pedido pedido = new Pedido();

            pedido.setCliente(cliente);
            pedido.setEnderecoEntrega(endereco);
            pedido.setValorProdutos(valorProdutos);
            pedido.setValorFrete(valorFrete);
            pedido.setValorTotal(valorTotal);
            // Valores financeiros após aplicação dos cupons
            pedido.setValorCupons(valorCuponsAplicados);
            pedido.setValorPago(totalPagoCartoes);
            pedido.setValorTrocoCupom(valorTrocoCupom);
            pedido.setStatus("EM PROCESSAMENTO");


            Pedido pedidoSalvo =
                    pedidoService.salvarPedido(
                            pedido,
                            itensPedido);

        
         // Registrar os cartões utilizados no pedido
         if (pagamentosObjeto instanceof List<?>) {

                for (Object objeto : (List<?>) pagamentosObjeto) {

         if (!(objeto instanceof Map<?, ?>)) {
            continue;
         }

                Map<?, ?> dadosPagamento = (Map<?, ?>) objeto;

         Double valor = Double.valueOf(dadosPagamento.get("valor").toString());
         PagamentoCartao pagamento = new PagamentoCartao();
         pagamento.setPedido(pedidoSalvo);
         pagamento.setValor(valor);
         if (dadosPagamento.get("cartaoId") != null) {
             Long cartaoId = Long.valueOf(dadosPagamento.get("cartaoId").toString());
             Cartao cartao = cartaoService.buscarPorId(cartaoId)
                 .orElseThrow(() -> new RuntimeException("Cartão não encontrado."));
             pagamento.setCartao(cartao);
         } else {
             String numero = String.valueOf(dadosPagamento.get("numeroCartao")).replaceAll("\\D", "");
             pagamento.setNumeroFinalTemporario(numero.substring(numero.length() - 4));
         }
                pagamentoCartaoRepository.save(pagamento);
                }
            }

            // =====================================================
            // CONSUMIR CUPONS UTILIZADOS
            // =====================================================

            
                Pedido pedidoProcessado = pedidoService.processarPagamento(pedidoSalvo.getId());
                boolean pagamentoRecusado = "REPROVADA".equals(pedidoProcessado.getStatus());
                long saldoAplicacao = totalCentavos;
                for (Cupom cupom : pagamentoRecusado ? List.<Cupom>of() : cuponsUtilizados) {

                CupomPedido cupomPedido = new CupomPedido();

                cupomPedido.setPedido(pedidoSalvo);
                cupomPedido.setCupom(cupom);
                long aplicado = Math.min(Math.round(cupom.getValor() * 100), saldoAplicacao);
                cupomPedido.setValorAplicado(aplicado / 100.0);
                saldoAplicacao -= aplicado;

                cupomPedidoRepository.save(cupomPedido);

                 // Impede reutilização do cupom
                cupom.setAtivo(false);
                cupomService.salvar(cupom);
         }



            // =====================================================
            // RN0036
            // GERAR CUPOM DE TROCA COM A DIFERENÇA
            // =====================================================

            Cupom novoCupomTroca = null;

            if (!pagamentoRecusado && valorTrocoCupom > 0.009) {

                novoCupomTroca = new Cupom();

                novoCupomTroca.setCliente(cliente);

                novoCupomTroca.setCodigo(
                        "TROCA-" +
                        pedidoSalvo.getId() +
                        "-" +
                        System.currentTimeMillis());

                novoCupomTroca.setValor(
                        Math.round(valorTrocoCupom * 100.0)
                                / 100.0);

                novoCupomTroca.setTipo("TROCA");
                novoCupomTroca.setAtivo(true);

                novoCupomTroca =
                        cupomService.salvar(novoCupomTroca);
            }


            Long pedidoIdRegistrado = pedidoProcessado.getId();
            String statusRegistrado = pedidoProcessado.getStatus();
            String tokenReserva = dados.get("reservaToken") instanceof String token ? token : null;
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    if (tokenReserva != null) reservaCarrinhoService.liberar(tokenReserva);
                    LOG.info("op=pedido_criado pedidoId={} clienteId={} status={}",
                            pedidoIdRegistrado, clienteId, statusRegistrado);
                }
            });

            // =====================================================
            // RESPOSTA
            // =====================================================

            Map<String, Object> resposta =
                    new HashMap<>();

            resposta.put("sucesso", true);

            resposta.put(
                    "pedidoId",
                    pedidoSalvo.getId());

            resposta.put(
                    "status",
                    pedidoProcessado.getStatus());

            resposta.put(
                    "valorProdutos",
                    valorProdutos);

            resposta.put(
                    "valorFrete",
                    valorFrete);

            resposta.put(
                    "valorTotal",
                    valorTotal);

            resposta.put(
                    "valorCupons",
                    valorCuponsAplicados);

            resposta.put(
                    "valorPagoCartoes",
                    totalPagoCartoes);

            resposta.put(
                    "valorTrocoCupom",
                    valorTrocoCupom);

            if (novoCupomTroca != null) {

                resposta.put(
                        "novoCupomTroca",
                        novoCupomTroca.getCodigo());
            }

            return ResponseEntity.ok(resposta);


        
        } catch (Exception e) {

       // Marca a transação para desfazer todas as gravações
       // caso ocorra algum erro durante a finalização.
          org.springframework.transaction.interceptor
            .TransactionAspectSupport
            .currentTransactionStatus()
            .setRollbackOnly();

          Map<String, Object> erro = new HashMap<>();

          erro.put("sucesso", false);
         erro.put("mensagem", e.getMessage());

            return ResponseEntity
            .badRequest()
            .body(erro);
      }

    }


    // =====================================================
    // CALCULAR FRETE E TOTAL
    // =====================================================

    @PostMapping("/calcular")
    public ResponseEntity<?> calcularPedido(
            @RequestBody Map<String, Object> dados) {

        try {

            Long enderecoId =
                    Long.valueOf(
                            dados.get("enderecoId").toString());

            Endereco endereco =
                    enderecoService
                            .buscarPorId(enderecoId)
                            .orElseThrow(() ->
                                    new RuntimeException(
                                            "Endereço não encontrado."));

            Object itensObjeto =
                    dados.get("itens");

            if (!(itensObjeto instanceof List<?>)) {

                throw new RuntimeException(
                        "Itens do carrinho inválidos.");
            }

            List<?> itensRecebidos =
                    (List<?>) itensObjeto;

            if (itensRecebidos.isEmpty()) {

                throw new RuntimeException(
                        "Carrinho vazio.");
            }

            double valorProdutos = 0.0;
            int quantidadeTotal = 0;

            for (Object objeto : itensRecebidos) {

                if (!(objeto instanceof Map<?, ?>)) {
                    continue;
                }

                Map<?, ?> item =
                        (Map<?, ?>) objeto;

                Long livroId =
                        Long.valueOf(
                                item.get("id").toString());

                Integer quantidade =
                        Integer.valueOf(
                                item.get("quantidade").toString());

                if (quantidade <= 0) {

                    throw new RuntimeException(
                            "Quantidade inválida.");
                }

                Livro livro =
                        livroService
                                .buscarPorId(livroId)
                                .orElseThrow(() ->
                                        new RuntimeException(
                                                "Livro não encontrado."));

                valorProdutos +=
                        livro.getPreco() * quantidade;

                quantidadeTotal += quantidade;
            }


            // RF0034
            double valorFrete;

            if ("SP".equalsIgnoreCase(
                    endereco.getEstado())) {

                valorFrete =
                        10.0 +
                        (quantidadeTotal * 2.0);

            } else {

                valorFrete =
                        20.0 +
                        (quantidadeTotal * 2.0);
            }


            double valorTotal =
                    valorProdutos +
                    valorFrete;


            Map<String, Object> resposta =
                    new HashMap<>();

            resposta.put(
                    "valorProdutos",
                    valorProdutos);

            resposta.put(
                    "valorFrete",
                    valorFrete);

            resposta.put(
                    "valorTotal",
                    valorTotal);

            return ResponseEntity.ok(resposta);


        } catch (Exception e) {

            Map<String, Object> erro =
                    new HashMap<>();

            erro.put("sucesso", false);

            erro.put(
                    "mensagem",
                    e.getMessage());

            return ResponseEntity
                    .badRequest()
                    .body(erro);
        }
    }

    // =====================================================
// LISTAR PEDIDOS PARA O ADMINISTRADOR
// =====================================================

@GetMapping("/listar")
public ResponseEntity<?> listarPedidos() {

    List<Map<String, Object>> resultado = new ArrayList<>();

    for (Pedido pedido : pedidoService.listarTodos()) {

        Map<String, Object> dados = new HashMap<>();

        dados.put("id", pedido.getId());
        dados.put("cliente",
                pedido.getCliente().getEmail());
        dados.put("valorTotal", pedido.getValorTotal());
        dados.put("status", pedido.getStatus());
        dados.put("proximosStatus", pedidoService.proximosStatus(pedido.getStatus()));

        resultado.add(dados);
    }

    return ResponseEntity.ok(resultado);
 }

        @PutMapping("/{id}/status")
        public ResponseEntity<?> atualizarStatusPedido(
        @PathVariable Long id,
        @RequestBody Map<String, String> dados) {

    try {
        String novoStatus = dados.get("status");

        Pedido pedido = pedidoService.atualizarStatus(id, novoStatus);

        Map<String, Object> resposta = new HashMap<>();
        resposta.put("sucesso", true);
        resposta.put("id", pedido.getId());
        resposta.put("status", pedido.getStatus());

        return ResponseEntity.ok(resposta);

    } catch (IllegalArgumentException e) {

        Map<String, Object> erro = new HashMap<>();
        erro.put("sucesso", false);
        erro.put("mensagem", e.getMessage());

        return ResponseEntity.badRequest().body(erro);
    }
 }

    // Solicitação de troca parcial ou integral, vinculada ao cliente e aos itens.
    @PostMapping("/{id}/troca")
    public ResponseEntity<?> solicitarTroca(@PathVariable Long id, @RequestBody Map<String, Object> dados) {
        try {
            Long clienteId = Long.valueOf(dados.get("clienteId").toString());
            Object itensObj = dados.get("itens");
            if (!(itensObj instanceof List<?> lista))
                throw new IllegalArgumentException("Informe a lista de itens.");
            Map<Long, Integer> quantidades = new HashMap<>();
            for (Object obj : lista) {
                if (!(obj instanceof Map<?, ?> item))
                    throw new IllegalArgumentException("Item inválido.");
                Long itemId = Long.valueOf(item.get("itemPedidoId").toString());
                Integer quantidade = Integer.valueOf(item.get("quantidade").toString());
                if (quantidades.putIfAbsent(itemId, quantidade) != null)
                    throw new IllegalArgumentException("Item duplicado na solicitação.");
            }
            Pedido pedido = pedidoService.solicitarTroca(id, clienteId, quantidades);
            return ResponseEntity.ok(Map.of("sucesso", true, "pedidoId", pedido.getId(), "status", pedido.getStatus()));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("sucesso", false, "mensagem", e.getMessage()));
        }
    }

    @GetMapping("/{id}/itens")
    public ResponseEntity<?> listarItensPedido(@PathVariable Long id) {
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (ItemPedido item : pedidoService.listarItens(id)) {
            resultado.add(Map.of("itemPedidoId", item.getId(), "livroId", item.getLivro().getId(),
                "titulo", item.getLivro().getTitulo(), "quantidade", item.getQuantidade(),
                "precoUnitario", item.getPrecoUnitario()));
        }
        return ResponseEntity.ok(resultado);
    }

    @GetMapping("/{id}/troca/itens")
    public ResponseEntity<?> consultarItensTroca(@PathVariable Long id) {
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (com.livraria.sistema.model.TrocaItem troca : pedidoService.consultarItensTroca(id)) {
            resultado.add(Map.of(
                "itemPedidoId", troca.getItemPedido().getId(),
                "titulo", troca.getItemPedido().getLivro().getTitulo(),
                "quantidade", troca.getQuantidade(),
                "precoUnitario", troca.getItemPedido().getPrecoUnitario()));
        }
        return ResponseEntity.ok(resultado);
    }

}
