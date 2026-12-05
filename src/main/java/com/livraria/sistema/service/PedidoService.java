package com.livraria.sistema.service;

import com.livraria.sistema.model.ItemPedido;
import com.livraria.sistema.model.Pedido;
import com.livraria.sistema.model.TrocaItem;
import com.livraria.sistema.model.Cupom;
import com.livraria.sistema.repository.TrocaItemRepository;
import com.livraria.sistema.repository.CupomRepository;
import com.livraria.sistema.model.PagamentoCartao;
import com.livraria.sistema.repository.PagamentoCartaoRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import com.livraria.sistema.repository.ItemPedidoRepository;
import com.livraria.sistema.repository.PedidoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;

@Service
public class PedidoService {
    @org.springframework.beans.factory.annotation.Value("${livraria.vendas.aprovacao-automatica:true}")
    private boolean aprovacaoAutomatica;
    @Autowired private PedidoRepository pedidoRepository;
    @Autowired private ItemPedidoRepository itemPedidoRepository;
    @Autowired private EstoqueService estoqueService;
    @Autowired private TrocaItemRepository trocaItemRepository;
    @Autowired private CupomRepository cupomRepository;
    @Autowired private PagamentoCartaoRepository pagamentoCartaoRepository;

    @Transactional
    public Pedido salvarPedido(Pedido pedido, List<ItemPedido> itens) {
        pedido.setStatus("EM PROCESSAMENTO");
        Pedido salvo = pedidoRepository.save(pedido);
        for (ItemPedido item : itens) {
            item.setPedido(salvo);
            itemPedidoRepository.save(item);
        }
        return salvo;
    }

    public List<Pedido> listarTodos() { return pedidoRepository.findAll(); }

    public List<Pedido> buscarPorCliente(Long clienteId) {
        return pedidoRepository.findByClienteIdOrderByDataPedidoDesc(clienteId);
    }

    private static final Map<String, List<String>> TRANSICOES = Map.ofEntries(
        Map.entry("EM PROCESSAMENTO", List.of("APROVADA", "REPROVADA")),
        Map.entry("APROVADA", List.of("EM TRANSPORTE")),
        Map.entry("EM TRANSPORTE", List.of("ENTREGUE")),
        Map.entry("ENTREGUE", List.of()),
        Map.entry("EM TROCA", List.of("TROCA AUTORIZADA")),
        Map.entry("TROCA AUTORIZADA", List.of("TROCADO")),
        // Compatibilidade com pedidos antigos; sem nova baixa no estoque.
        Map.entry("PAGAMENTO REALIZADO", List.of("EM TRANSPORTE")),
        Map.entry("EM TRÂNSITO", List.of("ENTREGUE")),
        Map.entry("TROCA SOLICITADA", List.of("TROCA AUTORIZADA")),
        Map.entry("TROCA ACEITA", List.of("TROCADO"))
    );

    public List<String> proximosStatus(String atual) {
        if (aprovacaoAutomatica && "EM PROCESSAMENTO".equals(atual)) return List.of();
        return TRANSICOES.getOrDefault(atual, List.of());
    }

    @Transactional
    public Pedido atualizarStatus(Long pedidoId, String novoStatus) {
        Pedido pedido = pedidoRepository.buscarParaAtualizacao(pedidoId)
            .orElseThrow(() -> new IllegalArgumentException("Pedido não encontrado."));
        String atual = pedido.getStatus();
        if (novoStatus == null || !proximosStatus(atual).contains(novoStatus)) {
            throw new IllegalArgumentException("Transição não permitida: " + atual + " → " + novoStatus);
        }
        if ("EM PROCESSAMENTO".equals(atual) && "APROVADA".equals(novoStatus)
                && !pedido.isEstoqueBaixado()) {
            List<ItemPedido> itens = itemPedidoRepository.findByPedidoId(pedidoId);
            if (itens.isEmpty()) throw new IllegalArgumentException("Pedido sem itens.");
            for (ItemPedido item : itens) {
                estoqueService.baixarEstoque(item.getLivro().getId(), item.getQuantidade());
            }
            pedido.setEstoqueBaixado(true);
        }
        if ("EM PROCESSAMENTO".equals(atual) && "REPROVADA".equals(novoStatus)
                && pedido.isEstoqueBaixado()) {
            for (ItemPedido item : itemPedidoRepository.findByPedidoId(pedidoId)) {
                estoqueService.devolverEstoque(item.getLivro().getId(), item.getQuantidade());
            }
            pedido.setEstoqueBaixado(false);
        }
        if ("TROCA AUTORIZADA".equals(novoStatus)) {
            pedido.setTrocaAutorizadaEm(java.time.LocalDateTime.now());
        }
        if ("TROCA AUTORIZADA".equals(atual) && "TROCADO".equals(novoStatus)) {
            List<TrocaItem> trocas = trocaItemRepository.findByPedidoId(pedidoId);
            if (trocas.isEmpty()) throw new IllegalArgumentException("Pedido sem itens de troca registrados.");
            long valorCentavos = 0;
            for (TrocaItem troca : trocas) {
                ItemPedido item = troca.getItemPedido();
                estoqueService.devolverEstoque(item.getLivro().getId(), troca.getQuantidade());
                valorCentavos += Math.round(item.getPrecoUnitario() * 100) * troca.getQuantidade();
            }
            Cupom cupom = new Cupom();
            cupom.setCliente(pedido.getCliente());
            cupom.setCodigo("DEVOLUCAO-" + pedidoId);
            cupom.setTipo("TROCA");
            cupom.setValor(valorCentavos / 100.0);
            cupom.setAtivo(true);
            cupomRepository.save(cupom);
        }
        pedido.setStatus(novoStatus);
        return pedidoRepository.save(pedido);
    }
    @Transactional
    public Pedido solicitarTroca(Long pedidoId, Long clienteId, Map<Long, Integer> quantidades) {
        Pedido pedido = pedidoRepository.findById(pedidoId)
            .orElseThrow(() -> new IllegalArgumentException("Pedido não encontrado."));
        if (!pedido.getCliente().getId().equals(clienteId))
            throw new IllegalArgumentException("Pedido não pertence ao cliente.");
        if (!"ENTREGUE".equals(pedido.getStatus()))
            throw new IllegalArgumentException("Somente pedidos entregues podem ser trocados.");
        if (quantidades == null || quantidades.isEmpty())
            throw new IllegalArgumentException("Selecione os itens da troca.");
        List<ItemPedido> itens = itemPedidoRepository.findByPedidoId(pedidoId);
        Set<Long> ids = new HashSet<>();
        List<TrocaItem> trocas = new ArrayList<>();
        for (ItemPedido item : itens) {
            Integer qtd = quantidades.get(item.getId());
            if (qtd == null) continue;
            if (qtd <= 0 || qtd > item.getQuantidade())
                throw new IllegalArgumentException("Quantidade inválida para item " + item.getId());
            TrocaItem troca = new TrocaItem();
            troca.setPedido(pedido);
            troca.setItemPedido(item);
            troca.setQuantidade(qtd);
            trocas.add(troca);
            ids.add(item.getId());
        }
        if (trocas.isEmpty() || ids.size() != quantidades.size())
            throw new IllegalArgumentException("Item não encontrado no pedido.");
        trocaItemRepository.saveAll(trocas);
        pedido.setStatus("EM TROCA");
        return pedidoRepository.save(pedido);
    }

    public List<ItemPedido> listarItens(Long pedidoId) {
        return itemPedidoRepository.findByPedidoId(pedidoId);
    }

    public List<TrocaItem> consultarItensTroca(Long pedidoId) {
        return trocaItemRepository.findByPedidoId(pedidoId);
    }

    /** Simulador acadêmico: cartão terminado em 0000 é recusado.
     * A operação é transacional e só pode ocorrer uma vez por pedido.
     */
    @Transactional
    public Pedido processarPagamento(Long pedidoId) {
        Pedido pedido = pedidoRepository.buscarParaAtualizacao(pedidoId)
            .orElseThrow(() -> new IllegalArgumentException("Pedido não encontrado."));
        if (!"EM PROCESSAMENTO".equals(pedido.getStatus()) || pedido.isEstoqueBaixado())
            throw new IllegalArgumentException("Pagamento já processado.");
        List<PagamentoCartao> pagamentos = pagamentoCartaoRepository.findByPedidoId(pedidoId);
        double soma = 0;
        boolean recusado = false;
        for (PagamentoCartao p : pagamentos) {
            if (p.getCartao() != null && (p.getCartao().getCliente() == null
                    || !p.getCartao().getCliente().getId().equals(pedido.getCliente().getId())))
                throw new IllegalArgumentException("Cartão não pertence ao cliente.");
            if (p.getCartao() == null && p.getNumeroFinalTemporario() == null)
                throw new IllegalArgumentException("Dados do cartão temporário ausentes.");
            if (p.getValor() == null || p.getValor() <= 0)
                throw new IllegalArgumentException("Pagamento com valor inválido.");
            soma += p.getValor();
            String numero = p.getCartao() == null ? p.getNumeroFinalTemporario() : p.getCartao().getNumeroCartao();
            if (numero == null || numero.replaceAll("\\D", "").endsWith("0000"))
                recusado = true;
        }
        double restante = Math.max(0, pedido.getValorTotal() - pedido.getValorCupons());
        if (Math.abs(soma - restante) > 0.01)
            throw new IllegalArgumentException("Soma dos pagamentos não corresponde ao valor devido.");
        pedido.setStatus(recusado ? "REPROVADA" : aprovacaoAutomatica ? "APROVADA" : "EM PROCESSAMENTO");
        if ("APROVADA".equals(pedido.getStatus())) {
            List<ItemPedido> itens = itemPedidoRepository.findByPedidoId(pedidoId);
            if (itens.isEmpty()) throw new IllegalArgumentException("Pedido sem itens.");
            for (ItemPedido item : itens)
                estoqueService.baixarEstoque(item.getLivro().getId(), item.getQuantidade());
            pedido.setEstoqueBaixado(true);
        }
        return pedidoRepository.save(pedido);
    }

}
