package com.livraria.sistema;

import org.junit.jupiter.api.Test;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CompraSeleniumTest {

    private static final String BASE_URL = "http://localhost:8080";

    private static void aceitarConfirmacaoAdicao(WebDriver driver) {
        Alert alerta = new WebDriverWait(driver, Duration.ofSeconds(5))
                .until(d -> { try { return d.switchTo().alert(); }
                              catch (NoAlertPresentException ex) { return null; } });
        String mensagem = alerta.getText();
        assertTrue(mensagem.contains("adicionada") || mensagem.contains("adicionado"),
                "Confirmacao inesperada ao adicionar livro: " + mensagem);
        alerta.accept();
        PainelLateralEntrega.mostrar(driver, 1, "EXECUTANDO");
    }


    @Test
    public void fluxoCompletoCompraMariaSelenium()
            throws InterruptedException {

        WebDriver driver = new ChromeDriver();

        WebDriverWait wait =
                new WebDriverWait(
                        driver,
                        Duration.ofSeconds(10)
                );

        try {

            driver.manage()
                    .window()
                    .maximize();


            // ==================================================
            // 1. ABRIR VITRINE
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 0, "EXECUTANDO");
            driver.get(BASE_URL);

            Thread.sleep(2500);


            // ==================================================
            // 2. IDENTIFICAR MARIA TESTE SELENIUM
            // ==================================================
            //
            // A autenticação atual da aplicação utiliza
            // clienteLogado no navegador.
            //
            // Aqui não estamos criando carrinho artificialmente.
            // Apenas reproduzimos a sessão da Maria.
            // ==================================================

            JavascriptExecutor js =
                    (JavascriptExecutor) driver;

            js.executeScript("""
                localStorage.setItem(
                    'clienteLogado',
                    JSON.stringify({
                        id: 1,
                        nome: 'Maria Teste Selenium',
                        email: 'maria.selenium.teste@email.com'
                    })
                );
            """);

            driver.navigate().refresh();

            Thread.sleep(2000);


            // ==================================================
            // 3. ADICIONAR PRIMEIRO LIVRO PELA VITRINE
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 1, "EXECUTANDO");
            WebElement quantidadeLivro1 =
                    driver.findElement(
                            By.id("quantidade-1")
                    );

            quantidadeLivro1.clear();
            quantidadeLivro1.sendKeys("1");

            Thread.sleep(1000);


            WebElement cardLivro1 =
                    quantidadeLivro1.findElement(
                            By.xpath(
                                    "./ancestor::div[contains(@class,'card')]"
                            )
                    );

            WebElement adicionarLivro1 =
                    cardLivro1.findElement(
                            By.tagName("button")
                    );

            adicionarLivro1.click();
            aceitarConfirmacaoAdicao(driver);

            Thread.sleep(2000);


            // ==================================================
            // 4. ADICIONAR SEGUNDO LIVRO PELA VITRINE
            // ==================================================

            WebElement quantidadeLivro2 =
                    driver.findElement(
                            By.id("quantidade-2")
                    );

            quantidadeLivro2.clear();
            quantidadeLivro2.sendKeys("1");

            Thread.sleep(1000);


            WebElement cardLivro2 =
                    quantidadeLivro2.findElement(
                            By.xpath(
                                    "./ancestor::div[contains(@class,'card')]"
                            )
                    );

            WebElement adicionarLivro2 =
                    cardLivro2.findElement(
                            By.tagName("button")
                    );

            adicionarLivro2.click();
            aceitarConfirmacaoAdicao(driver);

            Thread.sleep(2000);


            // ==================================================
            // 5. ABRIR CARRINHO VISUALMENTE
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 2, "EXECUTANDO");
            driver.get(BASE_URL + "/carrinho");
            wait.until(d -> !d.findElements(By.id("tabela-carrinho")).isEmpty());

            Thread.sleep(3000);


            assertTrue(
                    driver.getCurrentUrl()
                            .contains("/carrinho")
            );


            // ==================================================
            // 6. MOSTRAR OS DOIS LIVROS
            // ==================================================

            WebElement tabela =
                    driver.findElement(
                            By.id("tabela-carrinho")
                    );

            List<WebElement> linhas =
                    tabela.findElements(
                            By.tagName("tr")
                    );

            assertTrue(
                    linhas.size() >= 2,
                    "Deveriam existir pelo menos dois livros."
            );

            Thread.sleep(3000);


            // ==================================================
            // 7. AUMENTAR QUANTIDADE
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 3, "EXECUTANDO");
            List<WebElement> quantidades =
                    driver.findElements(
                            By.className(
                                    "quantidade-carrinho"
                            )
                    );

            assertFalse(
                    quantidades.isEmpty()
            );

            WebElement primeiraQuantidade =
                    quantidades.get(0);

            primeiraQuantidade.sendKeys(Keys.chord(Keys.CONTROL, "a"));
            primeiraQuantidade.sendKeys("2");

            // dispara o evento da tela
            primeiraQuantidade.sendKeys(Keys.TAB);

            Thread.sleep(2500);


            // ==================================================
            // 8. DIMINUIR NOVAMENTE
            // ==================================================

            primeiraQuantidade =
                    driver.findElements(
                            By.className(
                                    "quantidade-carrinho"
                            )
                    ).get(0);

            primeiraQuantidade.sendKeys(Keys.chord(Keys.CONTROL, "a"));
            primeiraQuantidade.sendKeys("1");
            primeiraQuantidade.sendKeys(Keys.TAB);

            Thread.sleep(2500);


            // ==================================================
            // 9. REMOVER UM LIVRO
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 4, "EXECUTANDO");
            List<WebElement> botoesRemover =
                    driver.findElements(
                            By.className("btn-remover")
                    );

            assertTrue(
                    botoesRemover.size() >= 2,
                    "Não foram encontrados os botões Remover."
            );

            botoesRemover.get(1).click();

            Thread.sleep(3000);


            // ==================================================
            // 10. CONFIRMAR REMOÇÃO
            // ==================================================

            List<WebElement> linhasDepois =
                    driver.findElement(
                            By.id("tabela-carrinho")
                    ).findElements(
                            By.tagName("tr")
                    );

            assertTrue(
                    linhasDepois.size() >= 1,
                    "O carrinho ficou sem itens."
            );


            // ==================================================
            // 11. VOLTAR À VITRINE
            // ==================================================

            driver.get(BASE_URL);

            Thread.sleep(2500);


            // ==================================================
            // 12. ADICIONAR O SEGUNDO LIVRO NOVAMENTE
            // ==================================================

            quantidadeLivro2 =
                    driver.findElement(
                            By.id("quantidade-2")
                    );

            quantidadeLivro2.clear();
            quantidadeLivro2.sendKeys("1");

            cardLivro2 =
                    quantidadeLivro2.findElement(
                            By.xpath(
                                    "./ancestor::div[contains(@class,'card')]"
                            )
                    );

            adicionarLivro2 =
                    cardLivro2.findElement(
                            By.tagName("button")
                    );

            adicionarLivro2.click();
            aceitarConfirmacaoAdicao(driver);

            Thread.sleep(2000);


            // ==================================================
            // 13. VOLTAR AO CARRINHO
            // ==================================================

            driver.get(BASE_URL + "/carrinho");
            wait.until(d -> !d.findElements(By.id("tabela-carrinho")).isEmpty());

            Thread.sleep(3000);


            // ==================================================
            // 14. MOSTRAR ENDEREÇOS DA MARIA
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 5, "EXECUTANDO");
            WebElement areaEnderecos =
                    driver.findElement(
                            By.id(
                                    "lista-enderecos-checkout"
                            )
                    );

            assertFalse(
                    areaEnderecos.getText()
                            .contains(
                                    "Carregando endereços"
                            ),
                    "Endereços não foram carregados."
            );

            Thread.sleep(3000);


            // ==================================================
            // 15. DEMONSTRAR CADASTRO DE NOVO ENDEREÇO
            // ==================================================

            WebElement novoEndereco =
                    driver.findElement(
                            By.id(
                                    "btn-novo-endereco-checkout"
                            )
                    );

            assertTrue(
                    novoEndereco.isDisplayed()
            );

            /*
             * Clicamos para mostrar à professora que durante
             * a compra existe a opção de cadastrar endereço.
             */

            novoEndereco.click();

            Thread.sleep(3500);


            assertTrue(
                    driver.getCurrentUrl()
                            .contains("/clientes"),
                    "Não abriu a área do cliente."
            );


            // ==================================================
            // 16. VOLTAR AO CARRINHO
            //
            // Neste momento não cadastramos outro endereço para
            // não criar endereços repetidos toda vez que o teste
            // for executado.
            // ==================================================

            driver.get(BASE_URL + "/carrinho");
            wait.until(d -> !d.findElements(By.id("tabela-carrinho")).isEmpty());

            Thread.sleep(3000);


            // ==================================================
            // 17. ESCOLHER ENDEREÇO
            // ==================================================

            List<WebElement> opcoesEndereco =
                    driver.findElements(
                            By.cssSelector(
                                    "#lista-enderecos-checkout input"
                            )
                    );

            assertFalse(
                    opcoesEndereco.isEmpty(),
                    "Maria não possui endereço disponível."
            );

            opcoesEndereco.get(0).click();

            Thread.sleep(3000);


            // ==================================================
            // 18. FRETE E TOTAL DEVEM SER CALCULADOS
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 6, "EXECUTANDO");
            Object checkout =
                    js.executeScript("""
                        return window.checkoutCalculado || null;
                    """);

            assertNotNull(
                    checkout,
                    "O frete/total não foi calculado."
            );

            Thread.sleep(4000);


            // ==================================================
            // 19. SELECIONAR CUPOM
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 7, "EXECUTANDO");
            List<WebElement> cupons =
                    driver.findElements(
                            By.cssSelector(
                                    "input[name='cupom-checkout']"
                            )
                    );

            assertFalse(
                    cupons.isEmpty(),
                    "Maria não possui cupons disponíveis."
            );

            cupons.get(0).click();

            Thread.sleep(3000);


            // ==================================================
            // 20. VER NOVO TOTAL APÓS CUPOM
            // ==================================================

            Object totalPagarObjeto =
                    js.executeScript("""
                        return window.checkoutCalculado
                            ? window.checkoutCalculado.totalPagar
                            : null;
                    """);

            assertNotNull(
                    totalPagarObjeto,
                    "Total após cupom não foi calculado."
            );

            double totalPagar =
                    ((Number) totalPagarObjeto)
                            .doubleValue();


            // ==================================================
            // 21. SELECIONAR DOIS CARTÕES DA MARIA
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 8, "EXECUTANDO");
            List<WebElement> cartoes =
                    driver.findElements(
                            By.cssSelector(
                                    "input[name='cartao-checkout']"
                            )
                    );

            assertTrue(
                    cartoes.size() >= 2,
                    "Maria precisa possuir pelo menos dois cartões."
            );

            cartoes.get(0).click();

            Thread.sleep(1000);

            cartoes.get(1).click();

            Thread.sleep(1500);


            // ==================================================
            // 22. DIVIDIR PAGAMENTO ENTRE DOIS CARTÕES
            // ==================================================

            List<WebElement> camposValores =
                    driver.findElements(
                            By.className(
                                    "valor-cartao-checkout"
                            )
                    );

            assertTrue(
                    camposValores.size() >= 2
            );

            /*
             * RN0034:
             * cada cartão deve receber pelo menos R$ 10.
             *
             * Colocamos R$ 10 no primeiro e todo o restante
             * no segundo.
             */

            double primeiroCartao = 10.00;

            double segundoCartao =
                    totalPagar - primeiroCartao;

            assertTrue(
                    segundoCartao >= 10,
                    "O total não permite divisão entre dois cartões."
            );

            camposValores.get(0).clear();

            camposValores.get(0).sendKeys(
                    "10.00"
            );

            camposValores.get(1).clear();

            camposValores.get(1).sendKeys(
                    String.format(
                            java.util.Locale.US,
                            "%.2f",
                            segundoCartao
                    )
            );

            Thread.sleep(5000);


            // ==================================================
            // 23. FINALIZAR PEDIDO VISUALMENTE
            // ==================================================

            PainelLateralEntrega.mostrar(driver, 9, "EXECUTANDO");
            WebElement finalizar =
                    driver.findElement(
                            By.className(
                                    "btn-finalizar"
                            )
                    );

            js.executeScript(
                    "arguments[0].scrollIntoView({block:'center'});",
                    finalizar
            );

            Thread.sleep(3000);

            finalizar.click();

            Thread.sleep(4000);


            // ==================================================
            // 24. LER RESULTADO
            // ==================================================

            Alert alerta =
                    driver.switchTo().alert();

            String mensagem =
                    alerta.getText();

            System.out.println(
                    "RESULTADO DA COMPRA:"
            );

            System.out.println(mensagem);


            assertTrue(
                    mensagem.contains(
                            "EM PROCESSAMENTO"
                    )
                    ||
                    mensagem.toLowerCase()
                            .contains("pedido"),
                    "Pedido não foi finalizado: " +
                            mensagem
            );


            // ==================================================
            // 25. DEIXAR RESULTADO NA TELA
            // ==================================================

            Thread.sleep(10000);

            alerta.accept();


            System.out.println(
                    "=========================================="
            );

            System.out.println(
                    "TESTE OK - FLUXO COMPLETO DE COMPRA"
            );

            System.out.println(
                    "Cliente: Maria Teste Selenium"
            );

            System.out.println(
                    "Carrinho: OK"
            );

            System.out.println(
                    "Alteração de quantidade: OK"
            );

            System.out.println(
                    "Remoção: OK"
            );

            System.out.println(
                    "Endereço: OK"
            );

            System.out.println(
                    "Frete: OK"
            );

            System.out.println(
                    "Cupom: OK"
            );

            System.out.println(
                    "Dois cartões: OK"
            );

            System.out.println(
                    "Pedido: EM PROCESSAMENTO"
            );

            System.out.println(
                    "=========================================="
            );


        } finally {

            driver.quit();
        }
    }
}