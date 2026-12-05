package com.livraria.sistema.model;

import jakarta.persistence.*;

@Entity
@Table(name = "trocas_itens")
public class TrocaItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;
    @ManyToOne(optional = false) @JoinColumn(name = "item_pedido_id", nullable = false)
    private ItemPedido itemPedido;
    @Column(nullable = false)
    private Integer quantidade;
    public Long getId() { return id; }
    public Pedido getPedido() { return pedido; }
    public void setPedido(Pedido pedido) { this.pedido = pedido; }
    public ItemPedido getItemPedido() { return itemPedido; }
    public void setItemPedido(ItemPedido itemPedido) { this.itemPedido = itemPedido; }
    public Integer getQuantidade() { return quantidade; }
    public void setQuantidade(Integer quantidade) { this.quantidade = quantidade; }
}
