package com.livraria.sistema.controller;
import com.livraria.sistema.model.*;
import com.livraria.sistema.repository.*;
import com.livraria.sistema.service.ChatbotService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import java.util.Map;
@Controller
public class ChatbotController {
 private final ClienteRepository clientes; private final ChatbotService service; private final PreferenciaClienteRepository prefs; private final ChatbotInteracaoRepository interacoes;
 public ChatbotController(ClienteRepository clientes,ChatbotService service,PreferenciaClienteRepository prefs,ChatbotInteracaoRepository interacoes){this.clientes=clientes;this.service=service;this.prefs=prefs;this.interacoes=interacoes;}
 @GetMapping("/chatbot") public String tela(){return "chatbot";}
 record Login(String email){} record Pergunta(String pergunta){} record Pref(String preferencias){} record Feedback(Boolean util){}
 @PostMapping("/api/chatbot/login") @ResponseBody public Map<String,Object> login(@RequestBody Login l,HttpSession s){
 s.removeAttribute("chatCliente"); var c=clientes.findByEmail(l.email()==null?"":l.email().trim()).filter(x->Boolean.TRUE.equals(x.getAtivo())).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Cliente não encontrado ou inativo")); s.setAttribute("chatCliente",c.getId()); return Map.of("nome",c.getNome()); }
 private Long id(HttpSession s){if(!(s.getAttribute("chatCliente") instanceof Long id)||clientes.findById(id).filter(c->Boolean.TRUE.equals(c.getAtivo())).isEmpty()) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);return id;}
 @PostMapping("/api/chatbot/sair") @ResponseBody public void sair(HttpSession s){s.removeAttribute("chatCliente");}
 @GetMapping("/api/chatbot/preferencias") @ResponseBody public Map<String,String> preferencias(HttpSession s){return Map.of("preferencias",prefs.findById(id(s)).map(p->p.preferencias).orElse(""));}
 @PostMapping("/api/chatbot/preferencias") @ResponseBody public void salvar(@RequestBody Pref p,HttpSession s){if(p.preferencias()==null||p.preferencias().length()>500)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);var x=new PreferenciaCliente();x.clienteId=id(s);x.preferencias=p.preferencias();prefs.save(x);}
 @PostMapping("/api/chatbot/pergunta") @ResponseBody public Map<String,Object> perguntar(@RequestBody Pergunta p,HttpSession s){Long cliente=id(s); if(p.pergunta()==null||p.pergunta().isBlank()||p.pergunta().length()>1000)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);var x=service.perguntar(cliente,p.pergunta());return Map.of("id",x.id,"resposta",x.resposta);}
 @PostMapping("/api/chatbot/vitrine") @ResponseBody
 public Map<String, Object> perguntarNaVitrine(@RequestBody Pergunta p, HttpSession s) {
     if (p.pergunta() == null || p.pergunta().isBlank() || p.pergunta().length() > 1000) {
         throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe uma pergunta de até 1000 caracteres.");
     }
     Long cliente = s.getAttribute("chatCliente") == null ? null : id(s);
     var interacao = service.perguntar(cliente, p.pergunta());
     return interacao.id == null ? Map.of("resposta", interacao.resposta)
             : Map.of("resposta", interacao.resposta, "id", interacao.id);
 }

 @ExceptionHandler(ResponseStatusException.class)
 public ResponseEntity<Map<String, String>> erro(ResponseStatusException e) {
     String mensagem = e.getReason() != null ? e.getReason() : switch (e.getStatusCode().value()) {
         case 401 -> "Informe o e-mail de um cliente ativo.";
         case 404 -> "Interação não encontrada.";
         default -> "Confira os dados enviados e tente novamente.";
     };
     return ResponseEntity.status(e.getStatusCode()).body(Map.of("mensagem", mensagem));
 }
 @PostMapping("/api/chatbot/feedback/{id}") @ResponseBody public void feedback(@PathVariable Long id,@RequestBody Feedback f,HttpSession s){Long cliente=id(s);var x=interacoes.findById(id).filter(a->a.clienteId.equals(cliente)).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(f.util()==null)throw new ResponseStatusException(HttpStatus.BAD_REQUEST);x.util=f.util();interacoes.save(x);}
}
