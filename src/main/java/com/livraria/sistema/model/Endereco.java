package com.livraria.sistema.model;

import jakarta.persistence.*;

@Entity
@Table(name = "enderecos")
public class Endereco {
    
    // Indica se o endereço deve aparecer no cadastro
    // da cliente para utilização em futuras compras.
    @Column(name = "salvar_no_cadastro", nullable = false)
    private boolean salvarNoCadastro = true;

    public boolean isSalvarNoCadastro() {
        return salvarNoCadastro;
    }

    public void setSalvarNoCadastro(boolean salvarNoCadastro) {
        this.salvarNoCadastro = salvarNoCadastro;
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Cada endereço pertence a um cliente
    @ManyToOne
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    // Finalidade do endereço: RESIDENCIAL, ENTREGA ou COBRANCA
    @Column(name = "tipo_endereco", nullable = false, length = 20)
    private String tipoEndereco;

    // Nome curto para identificar o endereço
    // Ex.: "Minha Casa", "Trabalho", "Casa da Mãe"
    @Column(name = "nome_endereco", length = 50)
    private String nomeEndereco;

    @Column(name = "tipo_residencia", nullable = false, length = 30)
    private String tipoResidencia;

    // Tipo do logradouro: Rua, Avenida, Travessa etc.
    @Column(name = "tipo_logradouro", nullable = false, length = 30)
    private String tipoLogradouro;

    @Column(nullable = false, length = 150)
    private String logradouro;

    @Column(nullable = false, length = 20)
    private String numero;

    @Column(nullable = false, length = 100)
    private String bairro;

    @Column(nullable = false, length = 10)
    private String cep;

    @Column(nullable = false, length = 100)
    private String cidade;

    @Column(nullable = false, length = 2)
    private String estado;

    @Column(nullable = false, length = 100)
    private String pais;

    public Endereco() {
    }

    public Long getId() {
        return id;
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

    public String getTipoResidencia() {
        return tipoResidencia;
    }

    public void setTipoResidencia(String tipoResidencia) {
        this.tipoResidencia = tipoResidencia;
    }

    public String getLogradouro() {
        return logradouro;
    }

    public void setLogradouro(String logradouro) {
        this.logradouro = logradouro;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getBairro() {
        return bairro;
    }

    public void setBairro(String bairro) {
        this.bairro = bairro;
    }

    public String getCep() {
        return cep;
    }

    public void setCep(String cep) {
        this.cep = cep;
    }

    public String getCidade() {
        return cidade;
    }

    public void setCidade(String cidade) {
        this.cidade = cidade;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getPais() {
        return pais;
    }

    public void setPais(String pais) {
        this.pais = pais;
    }
    // Getter e Setter - Tipo do Endereço
    public String getTipoEndereco() {
    return tipoEndereco;
    }

    public void setTipoEndereco(String tipoEndereco) {
    this.tipoEndereco = tipoEndereco;
    }

    // Getter e Setter - Nome do Endereço
    public String getNomeEndereco() {
    return nomeEndereco;
    }

    public void setNomeEndereco(String nomeEndereco) {
    this.nomeEndereco = nomeEndereco;
    }

    // Getter e Setter - Tipo do Logradouro
    public String getTipoLogradouro() {
    return tipoLogradouro;
    }

    public void setTipoLogradouro(String tipoLogradouro) {
    this.tipoLogradouro = tipoLogradouro;
    }

    // Campo opcional conforme RN0023
    @Column(length = 255)
    private String observacoes;

    public String getObservacoes() {
    return observacoes;
    }

    public void setObservacoes(String observacoes) {
    this.observacoes = observacoes;
    }

}
    

