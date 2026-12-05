package com.livraria.sistema.model;
import jakarta.persistence.*;
@Entity @Table(name="chatbot_preferencias")
public class PreferenciaCliente {
 @Id public Long clienteId;
 @Column(length=500) public String preferencias;
}
