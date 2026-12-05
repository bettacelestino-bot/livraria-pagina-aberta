package com.livraria.sistema;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.*;
import java.time.Duration;
import java.util.*;
import java.util.regex.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Oito cenários da entrega de 05/10. Executa compras na base local.
 * Inicie a aplicação com mvn spring-boot:run -Dspring-boot.run.profiles=entrega-0510.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ExtendWith(Entrega20261005CriacaoPedidoSeleniumTest.Painel.class)
@DisplayName("05/10/2026 — Criação de Pedido")
public class Entrega20261005CriacaoPedidoSeleniumTest {
    private static final String BASE = System.getProperty("baseUrl", "http://localhost:8081");
    private static final String EMAIL = System.getProperty("teste.email", "maria.selenium.teste@email.com");
    private static final int CLIENTE = Integer.getInteger("teste.clienteId", 1);
    private static WebDriver d;
    private static WebDriverWait wait;
    private static JavascriptExecutor js;
    private static final List<String> PEDIDOS = new ArrayList<>();
    private static final List<List<String>> EXIGENCIAS = List.of(
            List.of("Adicionar dois livros ao carrinho", "Alterar a quantidade na visualização", "Remover um livro e atualizar a reserva"),
            List.of("Selecionar endereço cadastrado", "Calcular o frete", "Pagar com cartão cadastrado"),
            List.of("Cadastrar e salvar novo endereço", "Cadastrar e salvar novo cartão", "Finalizar com os novos dados"),
            List.of("Selecionar dois cartões", "Bloquear valor abaixo de R$ 10", "Finalizar com os dois cartões válidos"),
            List.of("Aplicar cupom pelo valor integral", "Pagar saldo positivo inferior a R$ 10 no cartão", "Finalizar o pedido"),
            List.of("Aplicar cupom superior ao total", "Confirmar saldo zero", "Emitir cupom com o valor exato da diferença"),
            List.of("Finalizar com endereço e pagamento", "Obter o número do pedido", "Confirmar EM PROCESSAMENTO na consulta"),
            List.of("Cadastrar cartão para uso avulso", "Usar o cartão na compra", "Conferir que ele não aparece após recarregar"));
    private int cenario;

    @BeforeAll static void iniciar() {
        d = new ChromeDriver(); d.manage().window().maximize();
        wait = new WebDriverWait(d, Duration.ofSeconds(18)); js = (JavascriptExecutor)d;
        d.get(BASE);
        js.executeScript("localStorage.setItem('clienteLogado', JSON.stringify({id:arguments[0],nome:'Maria Teste Selenium',email:arguments[1]}));localStorage.removeItem('carrinho');localStorage.removeItem('enderecoCheckout');", CLIENTE, EMAIL);
        d.navigate().refresh();
    }
    @AfterAll static void encerrar() { if (d != null) d.quit(); }
    @BeforeEach void limparCarrinho(TestInfo teste) {
        cenario = teste.getTestMethod().orElseThrow().getAnnotation(Order.class).value() - 1;
        d.get(BASE);
        js.executeScript("localStorage.removeItem('carrinho');localStorage.removeItem('enderecoCheckout');");
        d.navigate().refresh();
        pausa(900);
    }
    private static void pausa(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } }
    private void anunciar(String mensagem) { System.out.println("\n>>> " + mensagem); pausa(1400); }
    private void etapa(int n) {
        mostrarPainel(cenario, "Cenário em execução");
        pausa(1300);
    }
    private static void mostrarPainel(int cenario, String estado) {
        List<String> exigencias = EXIGENCIAS.get(cenario);
        Map<Integer, String> marcacoes = new HashMap<>();
        if ("APROVADO".equals(estado)) {
            for (int i = 0; i < exigencias.size(); i++) marcacoes.put(i, estado);
        }
        PainelLateralEntrega.mostrar(d, "Entrega 05/10 — " + Painel.NOMES[cenario],
                exigencias, -1, marcacoes, estado, false);
    }
    private Object eval(String s) { return js.executeScript(s); }
    private void aceitarAdicao() {
        Alert a = wait.until(x -> {try{return x.switchTo().alert();}catch(NoAlertPresentException e){return null;}});
        String texto=a.getText(); a.accept();
        assertTrue(texto.toLowerCase().contains("adicionad"),"Falha ao adicionar: "+texto);
    }
    // O parametro 1 representa Microbiologia; 2 representa Memorias Postumas de Bras Cubas.
    // Nao depende mais dos IDs fixos dos livros no banco de dados.
    private void adicionar(int livro, int quantidade) {
        d.get(BASE); pausa(850);
        List<WebElement> campos = wait.until(x -> {
            List<WebElement> encontrados = x.findElements(By.cssSelector("input[id^='quantidade-']"));
            return encontrados.isEmpty() ? null : encontrados;
        });
        WebElement escolhido = null;
        for (WebElement campo : campos) {
            WebElement card = campo.findElement(By.xpath("./ancestor::div[contains(@class,'card')][1]"));
            String titulo = card.getText().toLowerCase(Locale.ROOT);
            boolean microbiologia = titulo.contains("microbiologia");
            boolean memorias = titulo.contains("memórias póstumas de brás cubas") || titulo.contains("memorias postumas de bras cubas");
            if ((livro == 1 && microbiologia) ||
                (livro == 2 && memorias)) {
                WebElement botao = card.findElement(By.tagName("button"));
                if (botao.isEnabled()) { escolhido = campo; break; }
            }
        }
        assertNotNull(escolhido, livro == 1
            ? "Livro Microbiologia nao encontrado ou indisponivel na vitrine"
            : "Livro Memorias Postumas de Bras Cubas nao encontrado ou indisponivel na vitrine");
        WebElement card = escolhido.findElement(By.xpath("./ancestor::div[contains(@class,'card')][1]"));
        System.out.println("Livro selecionado: " + card.getText().replace('\n', ' '));
        escolhido.clear();
        escolhido.sendKeys(String.valueOf(quantidade));
        card.findElement(By.tagName("button")).click();
        aceitarAdicao(); pausa(1100);
    }
    private void carrinho() {
        d.get(BASE+"/carrinho"); pausa(1100);
        wait.until(x -> !x.findElements(By.id("tabela-carrinho")).isEmpty());
        wait.until(x -> !x.findElements(By.id("endereco-entrega-select")).isEmpty());
    }
    private void selecionarEndereco() {
        WebElement sel=wait.until(ExpectedConditions.presenceOfElementLocated(By.id("endereco-entrega-select")));
        wait.until(x -> new Select(x.findElement(By.id("endereco-entrega-select"))).getOptions().size()>1);
        new Select(sel).selectByIndex(1);
        aguardarCalculo();
    }
    private double aguardarCalculo() {
        Object total=wait.until(x -> ((JavascriptExecutor)x).executeScript("return window.checkoutCalculado ? window.checkoutCalculado.totalPagar : null"));
        return ((Number)total).doubleValue();
    }
    private List<WebElement> cartoes() {
        wait.until(x -> !x.findElements(By.cssSelector("input[name='cartao-checkout']")).isEmpty());
        return d.findElements(By.cssSelector("input[name='cartao-checkout']"));
    }
    private void marcarCartao(int i,double valor) {
        WebElement c=cartoes().get(i);
        if(!c.isSelected()) js.executeScript("arguments[0].click()",c);
        String id=c.getAttribute("value");
        WebElement campo=d.findElement(By.cssSelector(".valor-cartao-checkout[data-cartao-id='"+id+"']"));
        js.executeScript("arguments[0].value=arguments[1];arguments[0].dispatchEvent(new Event('input',{bubbles:true}));arguments[0].dispatchEvent(new Event('change',{bubbles:true}));",campo,String.format(Locale.US,"%.2f",valor));
    }
    private String finalizar() {
        WebElement botao=d.findElement(By.cssSelector("button.btn-finalizar[onclick*='finalizarCompra']"));
        js.executeScript("arguments[0].click()",botao);
        Alert a=wait.until(x -> {try{return x.switchTo().alert();}catch(NoAlertPresentException e){return null;}});
        String texto=a.getText();a.accept();
        assertTrue(texto.contains("finalizado com sucesso"),"Compra não aprovada: "+texto);
        Matcher m=Pattern.compile("Pedido #(\\d+)").matcher(texto);
        assertTrue(m.find(),"Número do pedido ausente: "+texto);
        PEDIDOS.add(m.group(1));
        return texto;
    }
    private void preparar(int livro) { etapa(0);adicionar(livro,1);etapa(2);carrinho();etapa(5);selecionarEndereco(); }
    private List<WebElement> cupons() {
        wait.until(x -> !x.findElements(By.cssSelector("input[name='cupom-checkout']")).isEmpty());
        return d.findElements(By.cssSelector("input[name='cupom-checkout']"));
    }
    private void marcarCupom(WebElement c) {
        double anterior = ((Number)eval("return window.checkoutCalculado?.totalPagar ?? -1")).doubleValue();
        js.executeScript("arguments[0].click()",c);
        wait.until(x -> { Object v=((JavascriptExecutor)x).executeScript("return window.checkoutCalculado?.totalPagar ?? -1"); return v instanceof Number && Math.abs(((Number)v).doubleValue()-anterior)>0.001; });
        pausa(1500);
    }
    private double cupomValor(WebElement c) { return Double.parseDouble(c.getAttribute("data-valor")); }

    @Test @Order(1) @DisplayName("01 - Dois livros e alteracao de quantidades")
    void carrinhoComDoisLivros() {
        anunciar("CENARIO 1 - Dois livros e quantidades"); etapa(1);adicionar(1,1);adicionar(2,1);carrinho();etapa(3);
        assertEquals(2,d.findElements(By.className("quantidade-carrinho")).size(),"Devem existir dois livros");
        WebElement q=d.findElements(By.className("quantidade-carrinho")).get(0);
        q.sendKeys(Keys.chord(Keys.CONTROL,"a"));q.sendKeys("2",Keys.TAB);
        wait.until(x -> {
            try {
                List<WebElement> campos = x.findElements(By.className("quantidade-carrinho"));
                return !campos.isEmpty() && "2".equals(campos.get(0).getAttribute("value"));
            } catch (StaleElementReferenceException e) { return false; }
        });
        assertEquals("2",wait.until(x -> {
            try { return x.findElements(By.className("quantidade-carrinho")).get(0).getAttribute("value"); }
            catch (StaleElementReferenceException e) { return null; }
        }));
        d.findElements(By.cssSelector("button[onclick^='removerItemCarrinho']")).get(0).click();
        wait.until(ExpectedConditions.numberOfElementsToBe(By.className("quantidade-carrinho"), 1));
        Object reservaAtualizada = js.executeAsyncScript("""
                const done = arguments[arguments.length - 1];
                const token = localStorage.getItem('reservaCarrinhoToken');
                const [item] = JSON.parse(localStorage.getItem('carrinho'));
                fetch('/carrinho/reserva/' + encodeURIComponent(token))
                    .then(r => r.json())
                    .then(r => done(r.ativo && Object.keys(r.itens).length === 1
                        && r.itens[item.id] === item.quantidade))
                    .catch(() => done(false));
                """);
        assertEquals(Boolean.TRUE, reservaAtualizada, "A reserva deve conter somente o livro restante");
    }

    @Test @Order(2) @DisplayName("02 - Compra com endereco e cartao ja cadastrados")
    void compraComDadosCadastrados() {
        anunciar("CENARIO 2 - Endereco e cartao existentes"); preparar(1);etapa(8);double total=aguardarCalculo();assertTrue(total>=10,"Total insuficiente para cartão");
        marcarCartao(0,total);etapa(9);String resultado=finalizar();
        assertTrue(resultado.contains("Pedido #"));
    }

    @Test @Order(3) @DisplayName("03 - Novo endereco e cartao incorporados ao perfil")
    void novosDadosDuranteCompra() {
        anunciar("CENARIO 3 - Cadastrar endereco e cartao"); adicionar(2,1);carrinho();etapa(5);
        String unico=String.valueOf(System.currentTimeMillis());
        WebElement details=d.findElement(By.id("novo-endereco-checkout"));js.executeScript("arguments[0].open=true",details);
        WebElement f=d.findElement(By.id("form-endereco-checkout"));
        Map<String,String> campos=new LinkedHashMap<>();
        campos.put("nomeEndereco","Selenium "+unico);campos.put("tipoResidencia","Casa");campos.put("tipoLogradouro","Rua");
        campos.put("logradouro","Rua Teste Selenium");campos.put("numero","123");campos.put("bairro","Centro");
        campos.put("cep","08550000");campos.put("cidade","Poa");campos.put("estado","SP");campos.put("pais","Brasil");
        campos.forEach((k,v)->{WebElement e=f.findElement(By.cssSelector("[name='"+k+"']"));e.clear();e.sendKeys(v);});
        WebElement salvar=f.findElement(By.name("salvarNoCadastro"));if(!salvar.isSelected())salvar.click();
        f.findElement(By.cssSelector("button[type='submit']")).click();
        Alert a=wait.until(x->{try{return x.switchTo().alert();}catch(NoAlertPresentException e){return null;}});
        String msg=a.getText();a.accept();assertTrue(msg.contains("cadastrado"),msg);
        wait.until(x -> new Select(x.findElement(By.id("endereco-entrega-select"))).getOptions().stream().anyMatch(o->o.getText().contains(unico)));
        assertTrue(new Select(d.findElement(By.id("endereco-entrega-select"))).getFirstSelectedOption().getText().contains(unico));
        etapa(8);
        js.executeScript("document.getElementById('novo-cartao-checkout').open=true");
        WebElement fc=d.findElement(By.id("form-cartao-checkout"));
        String numero="41111111"+unico.substring(unico.length()-8);
        fc.findElement(By.name("numeroCartao")).sendKeys(numero);
        fc.findElement(By.name("nomeImpresso")).sendKeys("MARIA TESTE "+unico.substring(unico.length()-5));
        new Select(fc.findElement(By.name("bandeira"))).selectByValue("Visa");
        fc.findElement(By.name("cvv")).sendKeys("123");
        fc.findElement(By.cssSelector("button[type='submit']")).click();
        Alert b=wait.until(x->{try{return x.switchTo().alert();}catch(NoAlertPresentException e){return null;}});
        String msg2=b.getText();b.accept();assertTrue(msg2.contains("sucesso"),msg2);
        String final4=numero.substring(numero.length()-4);
        wait.until(x -> x.findElement(By.id("selecao-cartoes-carrinho")).getText().contains(final4));
        assertTrue(d.findElement(By.id("selecao-cartoes-carrinho")).getText().contains(final4));
        double total=aguardarCalculo();assertTrue(total>=10);
        List<WebElement> cards=cartoes();int novo=-1;
        for(int i=0;i<cards.size();i++)if(cards.get(i).findElement(By.xpath("./parent::label")).getText().contains(final4))novo=i;
        assertTrue(novo>=0,"Cartão novo não apareceu na lista");marcarCartao(novo,total);
        etapa(9);finalizar();
        // O checkout esvazia o carrinho ao finalizar. Para consultar o perfil
        // novamente pela interface, e necessario colocar um item no carrinho.
        adicionar(1, 1);
        carrinho();
        wait.until(x -> x.findElement(By.id("selecao-cartoes-carrinho")).getText().contains(final4));
        wait.until(x -> x.findElement(By.id("endereco-entrega-select")).getText().contains(unico));
    }

    @Test @Order(4) @DisplayName("04 - Dois cartoes: bloqueio abaixo de R$10 e pagamento valido")
    void regraMinimaDoisCartoes() {
        anunciar("CENARIO 4 - Dois cartoes e minimo R$10"); preparar(1);etapa(8);double total=aguardarCalculo();assertTrue(total>=20,"Precisa de R$20 ou mais para dois cartões");
        assertTrue(cartoes().size()>=2,"Dois cartões cadastrados necessários");
        marcarCartao(0,5);marcarCartao(1,total-5);
        js.executeScript("document.querySelector('button.btn-finalizar[onclick*=finalizarCompra]').click()");
        Alert a=wait.until(x->{try{return x.switchTo().alert();}catch(NoAlertPresentException e){return null;}});
        String aviso=a.getText();a.accept();assertTrue(aviso.contains("R$ 10"),"Bloqueio de mínimo não ocorreu: "+aviso);
        marcarCartao(0,10);marcarCartao(1,total-10);etapa(9);finalizar();
    }

    @Test @Order(5) @DisplayName("05 - Cupom e excecao RN0035: saldo inferior a R$10")
    void excecaoPagamentoComCupom() {
        anunciar("CENARIO 5 - RN0035: cupom e saldo inferior a R$10"); preparar(2);etapa(7);
        double total=( (Number)eval("return window.checkoutCalculado.valorTotal") ).doubleValue();
        WebElement escolhido=null;
        for (WebElement c : cupons()) {
            long saldoCentavos = Math.round(total * 100) - Math.round(cupomValor(c) * 100);
            if (saldoCentavos > 0 && saldoCentavos < 1000) {
                escolhido = c;
                break;
            }
        }
        assertNotNull(escolhido,"Massa de dados insuficiente: precisa de cupom que deixe saldo entre R$0,01 e R$9,99; total="+total);
        long esperado = Math.round(total * 100) - Math.round(cupomValor(escolhido) * 100);
        marcarCupom(escolhido);
        wait.until(x -> {
            Object valor = eval("return window.checkoutCalculado?.totalPagar");
            return valor instanceof Number numero && Math.round(numero.doubleValue() * 100) == esperado;
        });
        double saldo=aguardarCalculo();
        assertTrue(saldo>0 && saldo<10,"Exceção não foi configurada: "+saldo);
        etapa(8);marcarCartao(0,saldo);etapa(9);finalizar();
    }

    @Test @Order(6) @DisplayName("06 - Cupons superiores ao total geram cupom de diferenca")
    void cupomDeDiferenca() {
        anunciar("CENARIO 6 - Cupom acima do total e troco"); preparar(2);etapa(7);
        double total=((Number)eval("return window.checkoutCalculado.valorTotal")).doubleValue();
        WebElement maior=null;
        for (WebElement c : cupons()) {
            if (Math.round(cupomValor(c) * 100) > Math.round(total * 100)) {
                maior = c;
                break;
            }
        }
        assertNotNull(maior,"Massa de dados insuficiente: nenhum cupom supera o total R$"+total);
        double excedente=cupomValor(maior)-total;marcarCupom(maior);
        wait.until(x -> {
            Object valor = eval("return window.checkoutCalculado?.totalPagar");
            return valor instanceof Number numero && Math.round(numero.doubleValue() * 100) == 0;
        });
        etapa(9);String resultado=finalizar();
        assertTrue(resultado.contains("Novo cupom de troca:"),"Cupom de diferença não foi emitido: "+resultado);
        String valorEsperado = String.format(java.util.Locale.ROOT, "Valor: R$ %.2f", excedente);
        assertTrue(resultado.contains(valorEsperado), "Diferença esperada: " + valorEsperado + ". " + resultado);
    }

    @Test @Order(7) @DisplayName("07 - Pedido finalizado registrado EM PROCESSAMENTO")
    void pedidoPersistido() {
        anunciar("CENARIO 7 - Status do pedido apos pagamento"); preparar(1);etapa(8);marcarCartao(0,aguardarCalculo());etapa(9);
        String resultado=finalizar();
        assertTrue(resultado.contains("Status: EM PROCESSAMENTO"),
            "A entrega de 05/10 deve manter o pedido em processamento. Confira o perfil entrega-0510. " + resultado);
        assertFalse(PEDIDOS.isEmpty(),"Pedido não recebeu identificador");
        long pedidoId = Long.parseLong(PEDIDOS.get(PEDIDOS.size() - 1));
        Object status = js.executeAsyncScript("""
                const id = arguments[0], done = arguments[arguments.length - 1];
                fetch('/pedidos/listar')
                    .then(r => { if (!r.ok) throw Error(r.status); return r.json(); })
                    .then(pedidos => done(pedidos.find(pedido => pedido.id === id)?.status ?? null))
                    .catch(erro => done(String(erro)));
                """, pedidoId);
        assertEquals("EM PROCESSAMENTO", status, "Status persistido do pedido " + pedidoId);
    }

    @Test @Order(8) @DisplayName("08 - Cartão novo usado apenas nesta compra")
    void cartaoTemporario() {
        preparar(1);
        d.findElement(By.cssSelector("#novo-cartao-checkout summary")).click();
        WebElement formulario = d.findElement(By.id("form-cartao-checkout"));
        String nomeImpresso = "CARTAO TEMPORARIO TESTE " + System.currentTimeMillis();
        formulario.findElement(By.name("numeroCartao")).sendKeys("4111111111110098");
        formulario.findElement(By.name("nomeImpresso")).sendKeys(nomeImpresso);
        new Select(formulario.findElement(By.name("bandeira"))).selectByValue("Visa");
        formulario.findElement(By.name("cvv")).sendKeys("123");
        WebElement salvar = formulario.findElement(By.name("salvarNoCadastro"));
        if (salvar.isSelected()) salvar.click();
        assertFalse(salvar.isSelected(), "O cartão deve ser adicionado apenas para esta compra");
        formulario.findElement(By.cssSelector("button[type='submit']")).click();
        By temporario = By.cssSelector("input[name='cartao-checkout'][value^='temporario-']");
        WebElement cartao = wait.until(ExpectedConditions.presenceOfElementLocated(temporario));
        assertTrue(cartao.findElement(By.xpath("./parent::label")).getText().contains("Uso nesta compra"));
        js.executeScript("arguments[0].click()", cartao);
        WebElement valor = d.findElement(By.cssSelector(
                ".valor-cartao-checkout[data-cartao-id^='temporario-']"));
        valor.sendKeys(String.format(Locale.US, "%.2f", aguardarCalculo()));
        String resultado = finalizar();
        assertTrue(resultado.contains("Status: EM PROCESSAMENTO"), resultado);
        // Um carrinho vazio não carrega os cartões do perfil.
        adicionar(1, 1);
        carrinho();
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector("input[name='cartao-checkout']:not([value^='temporario-'])")));
        assertTrue(d.findElements(temporario).isEmpty(), "O cartão temporário não pode aparecer na próxima compra");
        assertFalse(d.findElement(By.id("selecao-cartoes-carrinho")).getText().contains(nomeImpresso),
                "O cartão temporário não pode ter sido salvo no perfil");
    }

    public static class Painel implements BeforeAllCallback, TestWatcher {
        private static final String[] NOMES = {
            "01 - Carrinho: dois livros, alteracao e remocao",
            "02 - Compra com endereço e cartão cadastrados",
            "03 - Novo endereco e cartao incorporados ao perfil",
            "04 - Dois cartoes e valor minimo",
            "05 - Cupom e cartao abaixo de R$ 10",
            "06 - Cupom de diferenca",
            "07 - Pedido finalizado EM PROCESSAMENTO",
            "08 - Cartão novo usado apenas nesta compra"
        };
        private static final Map<Integer,String> ESTADOS = new TreeMap<>();
        private static final Path DESTINO = Paths.get("target", "entrega05-outubro-2026.html");
        @Override public void beforeAll(ExtensionContext context) {
            ESTADOS.clear();
            escrever();
            System.out.println("PAINEL DA ENTREGA 05/10: " + DESTINO.toAbsolutePath());
        }
        @Override public void testSuccessful(ExtensionContext c) { registrar(c, "APROVADO"); }
        @Override public void testFailed(ExtensionContext c, Throwable causa) { registrar(c, "FALHOU: " + causa.getClass().getSimpleName()); }
        @Override public void testDisabled(ExtensionContext c, Optional<String> motivo) { registrar(c, "NAO EXECUTADO: " + motivo.orElse("desabilitado")); }
        @Override public void testAborted(ExtensionContext c, Throwable causa) { registrar(c, "INTERROMPIDO"); }
        private static synchronized void registrar(ExtensionContext c, String estado) {
            int ordem = c.getRequiredTestMethod().getAnnotation(Order.class).value();
            ESTADOS.put(ordem, estado);
            if (d != null) {
                try { mostrarPainel(ordem - 1, estado); }
                catch (WebDriverException ex) { System.out.println("Painel lateral indisponível: " + ex.getMessage()); }
            }
            escrever();
        }
        private static synchronized void escrever() {
            StringBuilder s = new StringBuilder("<!doctype html><html lang='pt-BR'><meta charset='UTF-8'>" +
                "<meta http-equiv='refresh' content='2'><title>Entrega 05/10 - Selenium</title>" +
                "<style>body{font-family:Arial,sans-serif;max-width:850px;margin:35px auto;background:#f5f7fa;color:#182337}" +
                "h1{margin-bottom:5px}.sub{color:#667085}.linha{display:flex;justify-content:space-between;gap:18px;padding:17px;margin:9px 0;background:white;border-radius:10px;box-shadow:0 1px 4px #ddd}" +
                ".ok{color:#087443}.erro{color:#b42318}.neutro{color:#667085}small{display:block;margin-top:18px;color:#667085}</style>" +
                "<h1>Entrega 05/10/2026 — Criação de Pedido</h1><p class='sub'>Resultados reais do JUnit/Selenium • atualização a cada 2 segundos</p>");
            for(int i=1;i<=NOMES.length;i++) {
                String estado=ESTADOS.getOrDefault(i,"AGUARDANDO");
                String css=estado.equals("APROVADO")?"ok":estado.startsWith("FALHOU")?"erro":"neutro";
                s.append("<div class='linha'><span>").append(NOMES[i-1]).append("</span><strong class='")
                 .append(css).append("'>").append(escapar(estado)).append("</strong></div>");
            }
            s.append("<small>NAO EXECUTADO não significa aprovado. O teste 02 cria um pedido real na base local.</small></html>");
            try { Files.createDirectories(DESTINO.getParent()); Files.writeString(DESTINO,s.toString(),StandardCharsets.UTF_8); }
            catch(Exception ex) { System.err.println("Falha ao gravar painel: " + ex.getMessage()); }
        }
        private static String escapar(String v) { return v.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;"); }
    }
}
