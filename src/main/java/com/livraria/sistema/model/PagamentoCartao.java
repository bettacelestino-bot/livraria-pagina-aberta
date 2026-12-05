
package com.livraria.sistema.model;

import jakarta.persistence.*;

@Entity
@Table(name = "pagamentos_cartao")
public class PagamentoCartao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "pedido_id", nullable = false)
    private Pedido pedido;

    @ManyToOne(optional = true)
    @JoinColumn(name = "cartao_id", nullable = true)
    private Cartao cartao;

    @Column(name = "numero_final_temporario", length = 4)
    private String numeroFinalTemporario;

    public String getNumeroFinalTemporario() { return numeroFinalTemporario; }
    public void setNumeroFinalTemporario(String numeroFinalTemporario) { this.numeroFinalTemporario = numeroFinalTemporario; }

    @Column(name = "valor", nullable = false)
    private Double valor;

    public PagamentoCartao() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Pedido getPedido() {
        return pedido;
    }

    public void setPedido(Pedido pedido) {
        this.pedido = pedido;
    }

    public Cartao getCartao() {
        return cartao;
    }

    public void setCartao(Cartao cartao) {
        this.cartao = cartao;
    }

    public Double getValor() {
        return valor;
    }

    public void setValor(Double valor) {
        this.valor = valor;
    }
}
