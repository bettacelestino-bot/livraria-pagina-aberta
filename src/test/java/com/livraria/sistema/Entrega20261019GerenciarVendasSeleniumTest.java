package com.livraria.sistema;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.*;

/** Entrega 19/10: demonstração ordenada. Executar SOMENTE em banco local de testes. */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ExtendWith(Entrega20261019GerenciarVendasSeleniumTest.Resultados.class)
@DisplayName("19/10/2026 — Gerenciar Vendas Eletrônicas")
public class Entrega20261019GerenciarVendasSeleniumTest {
    static final String BASE=System.getProperty("baseUrl","http://localhost:8080");
    static final long CLIENTE=Long.getLong("teste.clienteId",1L);
    static final String EMAIL=System.getProperty("teste.email","maria.selenium.teste@email.com");
    static final String LIVRO = System.getProperty("teste.livro", "Memórias Póstumas de Brás Cubas");
    static WebDriver d;
    static WebDriverWait w;
    static JavascriptExecutor js;
    static Long aprovado, reprovado, entregue, trocaParcial, trocaIntegral;
    static final long PAUSA=Long.getLong("teste.pausaMs",3000L);
    private static final List<String> CENARIOS = List.of(
            "01 — Compra aprovada com um cartão",
            "02 — Dois cartões e valor mínimo",
            "03 — Cupom promocional e saldo abaixo de R$ 10",
            "04 — Cupom de troca acima do total",
            "05 — Pagamento reprovado",
            "06 — Expiração do carrinho",
            "07 — Despacho e entrega",
            "08 — Bloqueio de troca antes da entrega",
            "09 — Troca parcial e integral",
            "10 — Autorização e recebimento da troca",
            "11 — Reutilização do cupom de troca");
    private static final Map<Integer, String> RESULTADOS = new HashMap<>();
    private static final List<List<String>> EXIGENCIAS = List.of(
            List.of("Selecionar um cartão", "Validar pagamento e aprovar automaticamente", "Baixar estoque uma única vez"),
            List.of("Selecionar dois cartões", "Bloquear cartão abaixo de R$ 10", "Aceitar a divisão válida e aprovar"),
            List.of("Aplicar um cupom promocional pelo valor integral", "Pagar saldo menor que R$ 10 no cartão", "Confirmar aprovação"),
            List.of("Aplicar cupom de troca acima do total", "Zerar o saldo", "Emitir cupom pela diferença"),
            List.of("Simular recusa da operadora", "Registrar REPROVADA", "Preservar o estoque e liberar a reserva"),
            List.of("Reservar produto com prazo configurado", "Aguardar expiração e remoção dos itens", "Desativar a compra e liberar a reserva"),
            List.of("Consultar venda APROVADA", "Despachar para EM TRANSPORTE", "Confirmar ENTREGUE"),
            List.of("Selecionar pedido fora de ENTREGUE", "Solicitar a troca", "Confirmar que a solicitação foi bloqueada"),
            List.of("Solicitar troca parcial de pedido entregue", "Solicitar troca integral de outro pedido entregue", "Verificar ambos em EM TROCA"),
            List.of("Consultar solicitação de troca", "Autorizar e verificar notificação do cliente", "Confirmar recebimento", "Gerar cupom e repor itens no estoque"),
            List.of("Localizar o cupom da troca", "Aplicar o cupom no checkout", "Finalizar a nova compra"));
    private static int cenarioAtual = -1;
    private static String mensagemAtual = "";

    private static void atualizarPainel() {
        if (d == null || cenarioAtual < 0) return;
        List<String> exigencias = EXIGENCIAS.get(cenarioAtual);
        Map<Integer, String> marcacoes = new HashMap<>();
        String resultado = RESULTADOS.get(cenarioAtual);
        if ("APROVADO".equals(resultado)) {
            for (int i = 0; i < exigencias.size(); i++) marcacoes.put(i, resultado);
        }
        PainelLateralEntrega.mostrar(d, "Entrega 19/10 — " + CENARIOS.get(cenarioAtual),
                exigencias, -1, marcacoes, mensagemAtual, false);
    }

    private static void abrirPagina(String url) {
        d.get(url);
        atualizarPainel();
    }

    public static class Resultados implements TestWatcher {
        @Override public void testSuccessful(ExtensionContext c) { registrar(c, "APROVADO"); }
        @Override public void testFailed(ExtensionContext c, Throwable causa) { registrar(c, "FALHOU"); }
        @Override public void testAborted(ExtensionContext c, Throwable causa) { registrar(c, "PULADO"); }
        @Override public void testDisabled(ExtensionContext c, Optional<String> motivo) { registrar(c, "PULADO"); }

        private void registrar(ExtensionContext contexto, String resultado) {
            int indice = contexto.getRequiredTestMethod().getAnnotation(Order.class).value() - 1;
            RESULTADOS.put(indice, resultado);
            mensagemAtual = resultado;
            try {
                atualizarPainel();
            } catch (WebDriverException erro) {
                System.out.println("Não foi possível atualizar o painel: " + erro.getMessage());
            }
        }
    }
    static void pausa(){try{Thread.sleep(PAUSA);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
    static void mostrar(String mensagem){
        System.out.println("   >> " + mensagem);
        mensagemAtual = mensagem;
        atualizarPainel();
        pausa();
    }
    static void etapa(int n,String descricao){cenarioAtual=n-1;String titulo=String.format("CENARIO %02d/11 - %s",n,descricao);System.out.printf("%n========== %s ==========%n",titulo);mostrar(titulo);}
    @BeforeAll static void abrir(){d=new ChromeDriver();d.manage().window().maximize();w=new WebDriverWait(d,Duration.ofSeconds(20));js=(JavascriptExecutor)d;abrirPagina(BASE);js.executeScript("localStorage.setItem('clienteLogado',JSON.stringify({id:arguments[0],nome:'Maria Teste Selenium',email:arguments[1]}))",CLIENTE,EMAIL);}
    @AfterAll static void fechar(){if(d!=null){try{Thread.sleep(5000);}catch(InterruptedException ignored){}d.quit();}}
    static Object run(String script,Object... args){return js.executeScript(script,args);}
    static String alerta(){Alert a=w.until(x->{try{return x.switchTo().alert();}catch(NoAlertPresentException e){return null;}});String s=a.getText();a.accept();pausa();return s;}
    static void limpar(){abrirPagina(BASE);run("localStorage.removeItem('carrinho');localStorage.removeItem('enderecoCheckout')");d.navigate().refresh();atualizarPainel();}
    static int escolherLivro(){
        return escolherLivro(1);
    }
    static int escolherLivro(int quantidade){
        abrirPagina(BASE);
        List<WebElement> campos=d.findElements(By.cssSelector("input[id^='quantidade-']"));
        for(WebElement campo:campos){
            try{
                String titulo = campo.findElement(By.xpath("./ancestor::div[contains(@class,'card')][1]"))
                        .findElement(By.tagName("h3")).getText();
                if (!LIVRO.equalsIgnoreCase(titulo)) continue;
                int id=Integer.parseInt(campo.getAttribute("id").replace("quantidade-",""));
                Object resposta=run("var x=new XMLHttpRequest();x.open('GET','/carrinho/validar-estoque/'+arguments[0]+'?quantidade='+arguments[1],false);x.send();return JSON.parse(x.responseText).disponivel",id,quantidade);
                if(Boolean.TRUE.equals(resposta))return id;
            }catch(Exception ignored){}
        }
        fail("Livro de teste sem estoque para " + quantidade + " unidade(s): " + LIVRO);
        return -1;
    }
    static void adicionar(int id){adicionar(id, 1);}
    static void adicionar(int id,int quantidade){mostrar("Adicionando livro " + id + " ao carrinho");abrirPagina(BASE);WebElement e=w.until(ExpectedConditions.visibilityOfElementLocated(By.id("quantidade-"+id)));e.clear();e.sendKeys(String.valueOf(quantidade));e.findElement(By.xpath("./ancestor::div[contains(@class,'card')]")).findElement(By.tagName("button")).click();String mensagem=alerta();assertTrue(mensagem.toLowerCase().contains("adicionad"),mensagem);pausa();}
    static void checkout(int quantidade){limpar();int escolhido=escolherLivro(quantidade);mostrar("Selecionando livro disponivel no estoque: ID " + escolhido);adicionar(escolhido,quantidade);abrirPagina(BASE+"/carrinho");w.until(x->x.findElements(By.id("endereco-entrega-select")).size()>0);w.until(x->new Select(x.findElement(By.id("endereco-entrega-select"))).getOptions().size()>1);new Select(d.findElement(By.id("endereco-entrega-select"))).selectByIndex(1);w.until(x->run("return window.checkoutCalculado ? window.checkoutCalculado.totalPagar : null")!=null);pausa();}
    static double total(){return ((Number)run("return window.checkoutCalculado.totalPagar")).doubleValue();}
    static void aguardarSaldo(double esperado) {
        w.until(x -> {
            Object saldo = run("return window.checkoutCalculado?.totalPagar");
            return saldo instanceof Number valor
                    && Math.round(valor.doubleValue() * 100) == Math.round(esperado * 100);
        });
    }
    static List<WebElement> cartoes(){w.until(x->!x.findElements(By.cssSelector("input[name='cartao-checkout']")).isEmpty());return d.findElements(By.cssSelector("input[name='cartao-checkout']"));}
    static void pagar(int indice,double valor){mostrar("Preenchendo cartao " + (indice+1) + " com R$ " + String.format(Locale.forLanguageTag("pt-BR"),"%.2f",valor));WebElement c=cartoes().get(indice);if(!c.isSelected())run("arguments[0].click()",c);String id=c.getAttribute("value");WebElement campo=d.findElement(By.cssSelector(".valor-cartao-checkout[data-cartao-id='"+id+"']"));run("arguments[0].value=arguments[1];arguments[0].dispatchEvent(new Event('input',{bubbles:true}));arguments[0].dispatchEvent(new Event('change',{bubbles:true}))",campo,String.format(Locale.US,"%.2f",valor));pausa();}
    static String clicarFinalizar(){mostrar("Finalizando pedido e verificando resposta do sistema");run("document.querySelector('button.btn-finalizar[onclick*=finalizarCompra]').click()");return alerta();}
    static long pedido(String mensagem){Matcher m=Pattern.compile("Pedido #(\\d+)").matcher(mensagem);assertTrue(m.find(),mensagem);return Long.parseLong(m.group(1));}
    static long comprar(int quantidade){checkout(quantidade);pagar(0,total());String s=clicarFinalizar();assertTrue(s.contains("finalizado com sucesso"),s);return pedido(s);}
    @SuppressWarnings("unchecked") static Map<String,Object> request(String metodo,String rota,String json){Object r=((JavascriptExecutor)d).executeAsyncScript("var done=arguments[arguments.length-1];fetch(arguments[0],{method:arguments[1],headers:{'Content-Type':'application/json'},body:arguments[2]||undefined}).then(async r=>({http:r.status,body:await r.json()})).then(done).catch(e=>done({http:0,body:{mensagem:String(e)}}))",rota,metodo,json);return (Map<String,Object>)r;}
    @SuppressWarnings("unchecked") static List<Map<String,Object>> lista(String rota){Map<String,Object> r=request("GET",rota,null);assertEquals(200,((Number)r.get("http")).intValue(),r.toString());return (List<Map<String,Object>>)r.get("body");}
    static String status(long id){return lista("/pedidos/listar").stream().filter(p->((Number)p.get("id")).longValue()==id).map(p->String.valueOf(p.get("status"))).findFirst().orElse("NAO ENCONTRADO");}
    static int estoque(Object livroId) {
        Map<String, Object> resposta = request("GET", "/carrinho/validar-estoque/" + livroId + "?quantidade=1", null);
        assertEquals(200, ((Number) resposta.get("http")).intValue());
        return ((Number) ((Map<?, ?>) resposta.get("body")).get("estoqueDisponivel")).intValue();
    }
    static void consultarPedidoNoPainel(long id) {
        if (!d.getCurrentUrl().contains("/dashboard")) abrirPagina(BASE + "/dashboard");
        WebElement pesquisa = w.until(ExpectedConditions.elementToBeClickable(By.id("filtro-pedido-admin")));
        pesquisa.clear();
        pesquisa.sendKeys(Long.toString(id), Keys.ENTER);
        w.until(ExpectedConditions.visibilityOfElementLocated(
                By.xpath("//tbody[@id='tabela-pedidos-admin']/tr[td[1][normalize-space(.)='#" + id + "']]")));
    }

    static void mudar(long id, String novo) {
        consultarPedidoNoPainel(id);
        mostrar("Alterar pedido " + id + " para " + novo + " no painel administrativo");
        By seletor = By.id("select-status-" + id);
        w.until(driver -> {
            try {
                new Select(driver.findElement(seletor)).selectByValue(novo);
                return true;
            } catch (org.openqa.selenium.NoSuchElementException | StaleElementReferenceException erro) {
                return false;
            }
        });
        By salvar = By.cssSelector("button[onclick='alterarStatusPedidoCombo(" + id + ")']");
        WebElement botao = w.until(ExpectedConditions.elementToBeClickable(salvar));
        js.executeScript("arguments[0].click()", botao);
        assertTrue(alerta().contains("alterado para: " + novo));
        assertEquals(novo, status(id));
    }
    static void garantirAprovado(long id){assertEquals("APROVADA",status(id),"O sistema deve aprovar automaticamente o pedido");}
    static String itensJson(long id,boolean todos){List<Map<String,Object>> itens=lista("/pedidos/"+id+"/itens");assertFalse(itens.isEmpty());StringJoiner j=new StringJoiner(",","[","]");for(Map<String,Object> item:itens){j.add("{\"itemPedidoId\":"+item.get("itemPedidoId")+",\"quantidade\":"+(todos?item.get("quantidade"):1)+"}");if(!todos)break;}return j.toString();}
    static void troca(long id,boolean todos){String body="{\"clienteId\":"+CLIENTE+",\"itens\":"+itensJson(id,todos)+"}";Map<String,Object> r=request("POST","/pedidos/"+id+"/troca",body);assertEquals(200,((Number)r.get("http")).intValue(),r.toString());assertEquals("EM TROCA",status(id));}
    @Test @Order(1) void compraUmCartao() {
        etapa(1, "Compra aprovada com um cartão");
        int livroId = escolherLivro(2);
        int estoqueInicial = estoque(livroId);
        aprovado = comprar(2);
        garantirAprovado(aprovado);
        assertEquals(estoqueInicial - 2, estoque(livroId), "O sistema deve baixar duas unidades na aprovação");
    }
    @Test @Order(2) void doisCartoesMinimo(){etapa(2,"Dois cartoes e bloqueio abaixo de R$10");checkout(1);assumeTrue(cartoes().size()>=2,"Sao necessarios dois cartoes cadastrados");double t=total();assertTrue(t>=20);pagar(0,5);pagar(1,t-5);assertTrue(clicarFinalizar().contains("R$ 10"),"Deveria bloquear valor abaixo de R$10");pagar(0,10);pagar(1,t-10);long id=pedido(clicarFinalizar());garantirAprovado(id);}
    private static WebElement cupomDaMassa(String prefixo, String tipo, long valorCentavos) {
        By seletor = By.cssSelector("input[name='cupom-checkout'][data-codigo^='" + prefixo
                + "'][data-tipo='" + tipo + "']");
        return new WebDriverWait(d, Duration.ofSeconds(20))
                .withMessage("Prepare os cupons com src/test/resources/sql/cupons-entrega-1910.sql")
                .until(driver -> driver.findElements(seletor).stream()
                        .filter(c -> Math.round(Double.parseDouble(c.getAttribute("data-valor")) * 100) == valorCentavos)
                        .findFirst().orElse(null));
    }

    @Test @Order(3) void promocionalMenosDeDez() {
        etapa(3, "Cupom promocional e saldo abaixo de R$10");
        checkout(1);
        long bruto = Math.round(((Number) run("return window.checkoutCalculado.valorTotal")).doubleValue() * 100);
        WebElement cupom = cupomDaMassa("SEL-1910-03-", "PROMOCIONAL", bruto - 500);
        run("arguments[0].click()", cupom);
        aguardarSaldo(5);
        pagar(0, total());
        garantirAprovado(pedido(clicarFinalizar()));
    }

    @Test @Order(4) void cupomMaiorQueCompra() {
        etapa(4, "Cupom de troca acima do total e diferença");
        checkout(1);
        long bruto = Math.round(((Number) run("return window.checkoutCalculado.valorTotal")).doubleValue() * 100);
        WebElement cupom = cupomDaMassa("SEL-1910-04-", "TROCA", bruto + 1000);
        run("arguments[0].click()", cupom);
        aguardarSaldo(0);
        String resultado = clicarFinalizar();
        assertTrue(resultado.contains("Novo cupom de troca:"), resultado);
        assertTrue(resultado.contains("Valor: R$ 10.00"), resultado);
        garantirAprovado(pedido(resultado));
    }
    @Test @Order(5) void pagamentoReprovado() {
        etapa(5, "Cartão terminado em 0000");
        int livroId = escolherLivro();
        int anterior = estoque(livroId);
        checkout(1);
        String token = (String) run("return localStorage.getItem('reservaCarrinhoToken')");
        List<WebElement> disponiveis = cartoes();
        int indice = -1;
        for (int i = 0; i < disponiveis.size(); i++) {
            if (disponiveis.get(i).findElement(By.xpath("./parent::label")).getText().contains("0000")) {
                indice = i;
                break;
            }
        }
        assertTrue(indice >= 0, "Cadastre um cartão fictício terminado em 0000");
        pagar(indice, total());
        reprovado = pedido(clicarFinalizar());
        assertEquals("REPROVADA", status(reprovado));
        assertEquals(anterior, estoque(livroId));
        w.until(driver -> Boolean.FALSE.equals(((Map<?, ?>) request(
                "GET", "/carrinho/reserva/" + token, null).get("body")).get("ativo")));
    }
    @Test @Order(6) void expiracaoCarrinho() {
        etapa(6, "Expiração do bloqueio do carrinho");
        limpar();
        adicionar(escolherLivro());
        abrirPagina(BASE + "/carrinho");
        assertTrue(d.findElement(By.id("painel-entrega-selenium")).getText().contains("Aguardar expiração e remoção dos itens"));
        long prazo = ((Number) run("return Number(localStorage.getItem('carrinhoExpiraEm'))")).longValue();
        assertTrue(prazo > System.currentTimeMillis(), "A reserva deve ter um prazo futuro");
        String token = (String) run("return localStorage.getItem('reservaCarrinhoToken')");
        assertNotNull(token);
        assertEquals(Boolean.TRUE, ((Map<?, ?>) request("GET", "/carrinho/reserva/" + token, null).get("body")).get("ativo"));
        new WebDriverWait(d, Duration.ofMillis(prazo - System.currentTimeMillis() + 10000))
            .until(ExpectedConditions.textToBePresentInElementLocated(
                By.id("aviso-prazo-carrinho"), "Bloqueio expirado"));
        assertNull(run("return localStorage.getItem('carrinho')"));
        assertFalse(d.findElement(By.cssSelector("button[onclick='finalizarCompra()']")).isEnabled());
        assertEquals(Boolean.FALSE, ((Map<?, ?>) request("GET", "/carrinho/reserva/" + token, null).get("body")).get("ativo"));
    }
    @Test @Order(7) void fluxoAdministrador(){etapa(7,"Administrador: APROVADA, EM TRANSPORTE, ENTREGUE");assumeTrue(aprovado!=null,"Compra inicial indisponivel");assertEquals("APROVADA",status(aprovado));abrirPagina(BASE+"/dashboard");pausa();mudar(aprovado,"EM TRANSPORTE");mudar(aprovado,"ENTREGUE");entregue=aprovado;}
    @Test @Order(8) void impedirTrocaAntesEntrega(){etapa(8,"Bloquear troca de pedido nao entregue");assumeTrue(reprovado!=null,"Pedido reprovado nao disponivel");String body="{\"clienteId\":"+CLIENTE+",\"itens\":"+itensJson(reprovado,false)+"}";Map<String,Object> r=request("POST","/pedidos/"+reprovado+"/troca",body);assertEquals(400,((Number)r.get("http")).intValue(),r.toString());}
    @Test @Order(9) void trocaParcialEIntegral(){etapa(9,"Troca parcial e integral");assumeTrue(entregue!=null,"Pedido entregue nao disponivel");trocaParcial=entregue;
        assertTrue(lista("/pedidos/"+trocaParcial+"/itens").stream()
                .mapToInt(item -> ((Number)item.get("quantidade")).intValue()).sum() > 1);
        troca(trocaParcial,false);
        long outro=comprar(2);garantirAprovado(outro);mudar(outro,"EM TRANSPORTE");mudar(outro,"ENTREGUE");trocaIntegral=outro;troca(trocaIntegral,true);}
    @Test @Order(10) void fluxoTroca() {
        etapa(10, "Autorização, recebimento, cupom e estoque");
        assertNotNull(trocaParcial);
        consultarPedidoNoPainel(trocaParcial);
        assertEquals("EM TROCA", status(trocaParcial));
        By itensTroca = By.cssSelector("button[onclick='visualizarItensTrocaAdmin(" + trocaParcial + ")']");
        js.executeScript("arguments[0].click()", w.until(ExpectedConditions.elementToBeClickable(itensTroca)));
        assertTrue(alerta().contains(LIVRO));
        assertEquals(1, new Select(d.findElement(By.id("select-status-" + trocaParcial))).getOptions().size(),
                "O administrador só pode autorizar uma troca solicitada");
        assertFalse(lista("/pedidos/" + trocaParcial + "/troca/itens").isEmpty());
        Object livroId = lista("/pedidos/" + trocaParcial + "/itens").get(0).get("livroId");
        int anterior = estoque(livroId);
        mudar(trocaParcial, "TROCA AUTORIZADA");
        abrirPagina(BASE + "/clientes/consultar?email=" + java.net.URLEncoder.encode(EMAIL, java.nio.charset.StandardCharsets.UTF_8));
        assertTrue(d.findElement(By.cssSelector(".notificacao-troca[data-pedido-id='" + trocaParcial + "']"))
                .getText().contains("Sua troca foi autorizada"));
        abrirPagina(BASE + "/dashboard");
        mudar(trocaParcial, "TROCADO");
        assertEquals(anterior + 1, estoque(livroId));
        assertTrue(lista("/cupons/cliente/" + CLIENTE).stream()
                .anyMatch(cupom -> ("DEVOLUCAO-" + trocaParcial).equals(cupom.get("codigo"))));
    }
    @Test @Order(11) void reutilizarCupomTroca() {
        etapa(11, "Usar cupom de troca na nova compra");
        assumeTrue(trocaParcial != null, "Cupom não gerado");
        checkout(1);
        By seletor = By.cssSelector("input[name='cupom-checkout'][data-codigo='DEVOLUCAO-" + trocaParcial + "']");
        WebElement cupom = w.until(ExpectedConditions.presenceOfElementLocated(seletor));
        double esperado = Math.max(0, total() - Double.parseDouble(cupom.getAttribute("data-valor")));
        run("arguments[0].click()", cupom);
        aguardarSaldo(esperado);
        if (total() > 0) pagar(0, total());
        String mensagem = clicarFinalizar();
        assertTrue(mensagem.contains("finalizado com sucesso"), mensagem);
    }
}
