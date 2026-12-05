package com.livraria.sistema.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne
    @JoinColumn(name = "endereco_id", nullable = false)
    private Endereco enderecoEntrega;

    @Column(nullable = false)
    private Double valorProdutos;

    @Column(nullable = false)
    private Double valorFrete;

    @Column(nullable = false)
    private Double valorTotal;

    @Column(name = "valor_cupons")
    private Double valorCupons = 0.0;

    @Column(name = "valor_pago")
    private Double valorPago = 0.0;

    @Column(name = "valor_troco_cupom")
    private Double valorTrocoCupom = 0.0;

    @Column(nullable = false)
    private String status;

    @Column(name = "estoque_baixado")
    private Boolean estoqueBaixado;

    @Column(name = "troca_autorizada_em")
    private LocalDateTime trocaAutorizadaEm;

    public LocalDateTime getTrocaAutorizadaEm() {
        return trocaAutorizadaEm;
    }

    public void setTrocaAutorizadaEm(LocalDateTime trocaAutorizadaEm) {
        this.trocaAutorizadaEm = trocaAutorizadaEm;
    }

    @Column(nullable = false)
    private LocalDateTime dataPedido;

    @PrePersist
    public void prePersist() {
        if (dataPedido == null) {
            dataPedido = LocalDateTime.now();
        }

        if (status == null || status.isBlank()) {
            status = "EM PROCESSAMENTO";
        }
    }

    public Long getId() {
        return id;
    }

    public boolean isEstoqueBaixado() {
        return Boolean.TRUE.equals(estoqueBaixado);
    }

    public void setEstoqueBaixado(boolean estoqueBaixado) {
        this.estoqueBaixado = estoqueBaixado;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Endereco getEnderecoEntrega() {
        return enderecoEntrega;
    }

    public void setEnderecoEntrega(Endereco enderecoEntrega) {
        this.enderecoEntrega = enderecoEntrega;
    }

    public Double getValorProdutos() {
        return valorProdutos;
    }

    public void setValorProdutos(Double valorProdutos) {
        this.valorProdutos = valorProdutos;
    }

    public Double getValorFrete() {
        return valorFrete;
    }

    public void setValorFrete(Double valorFrete) {
        this.valorFrete = valorFrete;
    }

    public Double getValorTotal() {
        return valorTotal;
    }

    public void setValorTotal(Double valorTotal) {
        this.valorTotal = valorTotal;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getDataPedido() {
        return dataPedido;
    }

    public void setDataPedido(LocalDateTime dataPedido) {
        this.dataPedido = dataPedido;
    }

    public Double getValorCupons() {
    return valorCupons;
    }

    public void setValorCupons(Double valorCupons) {
    this.valorCupons = valorCupons;
    }

    public Double getValorPago() {
    return valorPago;
    }

    public void setValorPago(Double valorPago) {
    this.valorPago = valorPago;
    }

    public Double getValorTrocoCupom() {
    return valorTrocoCupom;
    }

    public void setValorTrocoCupom(Double valorTrocoCupom) {
    this.valorTrocoCupom = valorTrocoCupom;
    }


}

