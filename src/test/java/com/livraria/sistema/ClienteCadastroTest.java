package com.livraria.sistema;

import org.junit.jupiter.api.Test;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.Select;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;


public class ClienteCadastroTest {


    // ==========================================================
    // RF0021 - CADASTRAR CLIENTE
    // Teste automatizado do cadastro completo do cliente
    // ==========================================================
    @Test
    public void RF0021_deveCadastrarClienteComDadosValidos() {

        WebDriver driver = new ChromeDriver();

        try {

            // --------------------------------------------------
            // Gera e-mail e CPF diferentes a cada execução
            // Isso evita conflito com dados já existentes
            // --------------------------------------------------
            long identificador = System.currentTimeMillis();

            String emailTeste =
                    "cliente" + identificador + "@teste.com";

            String cpfTeste = String.valueOf(identificador);

            cpfTeste =
                    cpfTeste.substring(cpfTeste.length() - 11);


            // --------------------------------------------------
            // 1. Abre a tela de cadastro
            // --------------------------------------------------
            driver.get(
                    "http://localhost:8080/clientes/novo"
            );

            driver.manage().window().maximize();


            // --------------------------------------------------
            // 2. DADOS PESSOAIS
            // --------------------------------------------------

            driver.findElement(By.id("cad-nome"))
                    .sendKeys("Ana Teste Selenium");

            driver.findElement(By.id("cad-email"))
                    .sendKeys(emailTeste);


            Select genero = new Select(
                    driver.findElement(
                            By.id("cad-genero")
                    )
            );

            genero.selectByVisibleText("Feminino");


            driver.findElement(
                    By.id("cad-nascimento")
            ).sendKeys("10/05/1990");


            driver.findElement(
                    By.id("cad-cpf")
            ).sendKeys(cpfTeste);


            driver.findElement(
                    By.id("cad-telefone")
            ).sendKeys("11999999999");


            driver.findElement(
                    By.id("cad-senha")
            ).sendKeys("Teste@123");


            // --------------------------------------------------
            // 3. ENDEREÇO
            // --------------------------------------------------

            driver.findElement(
                    By.id("end-tipo-res")
            ).sendKeys("Casa");


            driver.findElement(
                    By.id("end-tipo-logradouro")
            ).sendKeys("Praça");


            driver.findElement(
                    By.id("end-logradouro")
            ).sendKeys("Rua das Flores");


            driver.findElement(
                    By.id("end-numero")
            ).sendKeys("100");


            driver.findElement(
                    By.id("end-bairro")
            ).sendKeys("Centro");


            driver.findElement(
                    By.id("cad-cep")
            ).sendKeys("01001000");


            driver.findElement(
                    By.id("end-cidade")
            ).sendKeys("São Paulo");


            driver.findElement(
                    By.id("end-estado")
            ).sendKeys("SP");


            driver.findElement(
                    By.id("end-pais")
            ).clear();

            driver.findElement(
                    By.id("end-pais")
            ).sendKeys("Brasil");


            // --------------------------------------------------
            // 4. CARTÃO
            // --------------------------------------------------

            driver.findElement(
                    By.id("cartao-num")
            ).sendKeys("4111111111111111");


            Select bandeira = new Select(
                    driver.findElement(
                            By.id("cartao-bandeira")
                    )
            );

            bandeira.selectByVisibleText("Visa");


            driver.findElement(
                    By.id("cartao-cvv")
            ).sendKeys("123");


            driver.findElement(
                    By.id("cartao-nome")
            ).sendKeys("ANA TESTE SELENIUM");


            // --------------------------------------------------
            // 5. FINALIZA O CADASTRO
            // --------------------------------------------------

            driver.findElement(
                    By.cssSelector(
                            "button[type='submit']"
                    )
            ).click();


            // --------------------------------------------------
            // 6. RF0021 - VALIDAÇÃO
            // --------------------------------------------------

            Thread.sleep(8000);


            assertTrue(

                    driver.getCurrentUrl()
                            .contains("/clientes"),

                    "RF0021 FALHOU: o sistema não " +
                    "redirecionou após o cadastro."
            );


            System.out.println(
                    "RF0021 OK - Cliente cadastrado " +
                    "com sucesso."
            );


            // Mantém a tela aberta para visualização
            Thread.sleep(8000);


        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

        } finally {

            driver.quit();
        }
    }



    // ==========================================================
    // RF0024 - CONSULTAR CLIENTE
    // Valida a consulta de cliente por nome no Painel ADM
    // ==========================================================
    @Test
    public void RF0024_deveConsultarClientePorNome()
            throws InterruptedException {

        WebDriver driver = new ChromeDriver();

        try {

            // --------------------------------------------------
            // 1. Acessa o Painel Administrativo
            // --------------------------------------------------

            driver.get(
                    "http://localhost:8080/dashboard"
            );

            driver.manage().window().maximize();

            Thread.sleep(3000);


            // --------------------------------------------------
            // 2. Localiza o campo de consulta
            // --------------------------------------------------

            WebElement campoConsulta =
                    driver.findElement(
                            By.id("filtro-cliente-admin")
                    );


            // --------------------------------------------------
            // 3. Pesquisa por Maria
            // --------------------------------------------------

            campoConsulta.clear();

            campoConsulta.sendKeys("Maria");


            // --------------------------------------------------
            // 4. Envia o formulário
            // --------------------------------------------------

            campoConsulta.submit();

            Thread.sleep(8000);


            // --------------------------------------------------
            // 5. Obtém o resultado apresentado na página
            // --------------------------------------------------

            String pagina =
                    driver.getPageSource();


            // --------------------------------------------------
            // 6. RF0024 - VALIDAÇÃO POSITIVA
            //
            // Maria foi pesquisada, portanto deve aparecer
            // --------------------------------------------------

            assertTrue(

                    pagina.contains(
                            "Maria Teste Selenium"
                    ),

                    "RF0024 FALHOU: Maria não " +
                    "apareceu na consulta."
            );


            // --------------------------------------------------
            // 7. RF0024 - VALIDAÇÃO DO FILTRO
            //
            // Ana não corresponde à pesquisa por Maria
            // --------------------------------------------------

            assertFalse(

                    pagina.contains(
                            "Ana Teste Selenium"
                    ),

                    "RF0024 FALHOU: a consulta " +
                    "retornou cliente fora do filtro."
            );


            System.out.println(
                    "RF0024 OK - Consulta de cliente " +
                    "por nome realizada com sucesso."
            );


            // Mantém o resultado na tela para apresentação
            Thread.sleep(8000);


        } finally {

            driver.quit();
        }
    }
    // ==========================================================
// RF0022 - ALTERAR CLIENTE
// Valida a alteração dos dados de um cliente pelo Painel ADM
// ==========================================================
@Test
public void RF0022_deveAlterarCliente() throws InterruptedException {

    WebDriver driver = new ChromeDriver();

    try {

        // --------------------------------------------------
        // 1. Acessa o Painel Administrativo
        // --------------------------------------------------
        driver.get("http://localhost:8080/dashboard");
        driver.manage().window().maximize();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 2. Pesquisa a cliente Maria
        // --------------------------------------------------
        WebElement campoConsulta =
                driver.findElement(
                        By.id("filtro-cliente-admin")
                );

        campoConsulta.clear();
        campoConsulta.sendKeys("Maria");
        campoConsulta.submit();

        Thread.sleep(8000);


        // --------------------------------------------------
        // 3. Clica no botão ALTERAR da Maria
        // --------------------------------------------------
        WebElement botaoAlterar =
                driver.findElement(
                        By.linkText("Alterar")
                );

        botaoAlterar.click();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 4. Verifica se abriu a tela de alteração
        // --------------------------------------------------
        assertTrue(
                driver.getCurrentUrl()
                        .contains("/dashboard/clientes/editar/"),

                "RF0022 FALHOU: a tela de alteração não foi aberta."
        );


        // --------------------------------------------------
        // 5. Altera o telefone
        //
        // Alternamos entre dois números para que o teste possa
        // ser executado várias vezes.
        // --------------------------------------------------
        WebElement campoTelefone =
                driver.findElement(
                        By.id("editar-telefone")
                );

        String telefoneAtual =
                campoTelefone.getAttribute("value");

        String novoTelefone;

        if ("11911112222".equals(telefoneAtual)) {
            novoTelefone = "11933334444";
        } else {
            novoTelefone = "11911112222";
        }

        campoTelefone.clear();
        campoTelefone.sendKeys(novoTelefone);


        // --------------------------------------------------
        // 6. Salva a alteração
        // --------------------------------------------------
        driver.findElement(
                By.id("btn-salvar-alteracao")
        ).click();

        Thread.sleep(8000);


        // --------------------------------------------------
        // 7. Verifica a mensagem de sucesso
        // --------------------------------------------------
        String paginaDashboard =
                driver.getPageSource();

        assertTrue(
                paginaDashboard.contains(
                        "Cliente alterado com sucesso!"
                ),

                "RF0022 FALHOU: a mensagem de sucesso não apareceu."
        );


        // --------------------------------------------------
        // 8. Pesquisa Maria novamente
        // --------------------------------------------------
        WebElement novaConsulta =
                driver.findElement(
                        By.id("filtro-cliente-admin")
                );

        novaConsulta.clear();
        novaConsulta.sendKeys("Maria");
        novaConsulta.submit();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 9. Abre novamente a tela de alteração
        // --------------------------------------------------
        driver.findElement(
                By.linkText("Alterar")
        ).click();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 10. Confirma que o telefone foi persistido
        //     no banco de dados
        // --------------------------------------------------
        String telefoneSalvo =
                driver.findElement(
                        By.id("editar-telefone")
                ).getAttribute("value");


        assertTrue(
                novoTelefone.equals(telefoneSalvo),

                "RF0022 FALHOU: o telefone alterado não foi persistido."
        );


        System.out.println(
                "RF0022 OK - Cliente alterado e alteração persistida com sucesso."
        );


        // Mantém o resultado visível para apresentação
        Thread.sleep(8000);


    } finally {

        driver.quit();
    }
}
    // ==========================================================
// RF0023 - INATIVAR / ATIVAR CLIENTE
// Valida a alteração do status do cliente pelo Painel ADM
// ==========================================================
@Test
public void RF0023_deveInativarEAtivarCliente()
        throws InterruptedException {

    WebDriver driver = new ChromeDriver();

    try {

        // --------------------------------------------------
        // 1. Acessa o Painel Administrativo
        // --------------------------------------------------
        driver.get("http://localhost:8080/dashboard");
        driver.manage().window().maximize();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 2. Pesquisa a cliente Maria
        // --------------------------------------------------
        WebElement campoConsulta =
                driver.findElement(
                        By.id("filtro-cliente-admin")
                );

        campoConsulta.clear();
        campoConsulta.sendKeys("Maria");
        campoConsulta.submit();

        Thread.sleep(8000);


        // --------------------------------------------------
        // 3. Descobre o status atual da cliente
        // --------------------------------------------------
        String paginaAntes =
                driver.getPageSource();

        boolean estavaAtiva =
                paginaAntes.contains("Inativar");


        // --------------------------------------------------
        // 4. Se estiver inativa, ativa primeiro.
        //
        // Isso deixa o teste preparado para ser executado
        // várias vezes.
        // --------------------------------------------------
        if (!estavaAtiva) {

            driver.findElement(
                    By.linkText("Ativar")
            ).click();

            Thread.sleep(3000);


            // Pesquisa Maria novamente
            WebElement consultaNovamente =
                    driver.findElement(
                            By.id("filtro-cliente-admin")
                    );

            consultaNovamente.clear();
            consultaNovamente.sendKeys("Maria");
            consultaNovamente.submit();

            Thread.sleep(3000);
        }


        // --------------------------------------------------
        // 5. RF0023 - INATIVA A CLIENTE
        // --------------------------------------------------
        driver.findElement(
                By.linkText("Inativar")
        ).click();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 6. Pesquisa Maria novamente
        // --------------------------------------------------
        WebElement consultaInativa =
                driver.findElement(
                        By.id("filtro-cliente-admin")
                );

        consultaInativa.clear();
        consultaInativa.sendKeys("Maria");
        consultaInativa.submit();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 7. Confirma que ficou INATIVA
        // --------------------------------------------------
        String paginaInativa =
                driver.getPageSource();

        assertTrue(
                paginaInativa.contains("Inativo"),

                "RF0023 FALHOU: o cliente não foi inativado."
        );
        // Pausa para demonstrar visualmente o cliente INATIVO
        // e o botão ATIVAR durante a apresentação
        Thread.sleep(10000);

        assertTrue(
                paginaInativa.contains("Ativar"),

                "RF0023 FALHOU: o botão Ativar não apareceu."
        );


        // --------------------------------------------------
        // 8. ATIVA NOVAMENTE
        //
        // Assim o teste não deixa Maria inativa ao terminar.
        // --------------------------------------------------
        driver.findElement(
                By.linkText("Ativar")
        ).click();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 9. Pesquisa Maria novamente
        // --------------------------------------------------
        WebElement consultaAtiva =
                driver.findElement(
                        By.id("filtro-cliente-admin")
                );

        consultaAtiva.clear();
        consultaAtiva.sendKeys("Maria");
        consultaAtiva.submit();

        Thread.sleep(3000);


        // --------------------------------------------------
        // 10. Confirma que voltou para ATIVA
        // --------------------------------------------------
        String paginaAtiva =
                driver.getPageSource();

        assertTrue(
                paginaAtiva.contains("Ativo"),

                "RF0023 FALHOU: o cliente não foi reativado."
        );

        assertTrue(
                paginaAtiva.contains("Inativar"),

                "RF0023 FALHOU: o botão Inativar não reapareceu."
        );


        System.out.println(
                "RF0023 OK - Cliente inativado e reativado com sucesso."
        );


        // Mantém o resultado visível para apresentação
        Thread.sleep(8000);


    } finally {

        driver.quit();
    }
}
}