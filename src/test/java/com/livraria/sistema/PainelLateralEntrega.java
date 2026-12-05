package com.livraria.sistema;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import java.util.List;
import java.util.Map;

/** Painel informativo sobreposto à página, sem modificar os arquivos do site. */
public final class PainelLateralEntrega {
    private PainelLateralEntrega() {}
    private static final String[] ETAPAS = {
        "Abrir vitrine e identificar cliente", "Adicionar dois livros", "Abrir carrinho",
        "Alterar quantidades", "Remover e reinserir livro", "Selecionar endereco",
        "Calcular frete", "Aplicar cupom", "Selecionar dois cartoes",
        "Finalizar compra", "Confirmar resultado"
    };
    public static void mostrar(WebDriver driver, int etapa, String estado) {
        mostrar(driver, "Entrega 05/10 — Criação de Pedido", List.of(ETAPAS), etapa,
                "FALHOU".equals(estado) ? Map.of(etapa, estado) : Map.of(), "", true);
    }

    static void mostrar(WebDriver driver, String titulo, List<String> etapas, int etapa,
                        Map<Integer, String> resultados, String mensagem, boolean sequencial) {
        StringBuilder html = new StringBuilder();
        html.append("<div style='font-size:16px;font-weight:700;margin-bottom:10px'>")
            .append(escapar(titulo)).append("</div>");
        html.append("<div style='font-size:12px;color:#64748b;margin-bottom:12px'>Acompanhamento Selenium em tempo real</div>");
        for (int i=0; i<etapas.size(); i++) {
            String resultado = resultados.getOrDefault(i, sequencial && i < etapa ? "APROVADO" : "");
            String marca = switch (resultado) {
                case "APROVADO" -> "✓";
                case "FALHOU" -> "✗";
                case "PULADO" -> "–";
                default -> i == etapa ? "▶" : "○";
            };
            String cor = switch (marca) {
                case "✓" -> "#15803d";
                case "✗" -> "#b91c1c";
                case "▶" -> "#1d4ed8";
                default -> "#64748b";
            };
            html.append("<div style='padding:7px 0;border-bottom:1px solid #e2e8f0;color:").append(cor).append("'>")
                .append(marca).append(" ").append(escapar(etapas.get(i))).append("</div>");
        }
        if (!mensagem.isBlank()) html.append("<p>").append(escapar(mensagem)).append("</p>");
        ((JavascriptExecutor)driver).executeScript("""
            let p=document.getElementById('painel-entrega-selenium');
            if(!p){p=document.createElement('aside');p.id='painel-entrega-selenium';document.body.appendChild(p);}
            p.setAttribute('style','position:fixed!important;pointer-events:none!important;top:12px!important;right:12px!important;width:285px!important;max-height:92vh!important;overflow:auto!important;z-index:2147483647!important;background:#fff!important;color:#0f172a!important;border:2px solid #2563eb!important;border-radius:12px!important;box-shadow:0 8px 30px #0004!important;padding:15px!important;font:13px Arial,sans-serif!important;');
            p.innerHTML=arguments[0];
        """,html.toString());
    }

    private static String escapar(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
