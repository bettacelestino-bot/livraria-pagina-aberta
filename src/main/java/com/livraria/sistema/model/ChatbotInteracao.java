package com.livraria.sistema.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="chatbot_interacoes")
public class ChatbotInteracao {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public Long clienteId;
 @Column(length=1000,nullable=false) public String pergunta;
 @Column(length=4000,nullable=false) public String resposta;
 @Column(length=2000) public String contexto;
 public Boolean util;
 public LocalDateTime data = LocalDateTime.now();
}
