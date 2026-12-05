package com.livraria.sistema.service;

import com.livraria.sistema.model.Livro;

import java.util.Map;

final class SinopsesChatbot {
    private record Obra(String titulo, String autor) {}

    private static final Map<Obra, String> SINOPSES = Map.of(
            // https://www.tolkienestate.com/writing/john-d-rateliff-the-hobbit/
            new Obra("o hobbit", "j r r tolkien"),
            "Bilbo Bolseiro deixa a tranquilidade de casa para acompanhar Thorin e seus companheiros "
                    + "em uma aventura ligada ao tesouro guardado pelo dragão Smaug.",
            // https://www.orwellfoundation.com/the-orwell-foundation/orwell/books-by-orwell/nineteen-eighty-four/
            new Obra("1984", "george orwell"),
            "Winston Smith trabalha reescrevendo registros para que correspondam à versão do Partido. "
                    + "O romance explora a vigilância, a manipulação da informação e o controle do pensamento.",
            // https://digital.bbm.usp.br/handle/bbm/4828
            new Obra("dom casmurro", "machado de assis"),
            "Bento Santiago narra sua relação com Capitu e, sob a influência do ciúme, levanta a suspeita "
                    + "de traição. A narração de Bento deixa a questão em aberto.",
            // https://digital.bbm.usp.br/handle/bbm/4826
            new Obra("memorias postumas de bras cubas", "machado de assis"),
            "Brás Cubas narra as próprias memórias depois de morto. O narrador recorda a sua vida "
                    + "e comenta com ironia as suas ambições e as convenções da sociedade.");

    private SinopsesChatbot() {}

    static String buscar(Livro livro) {
        return SINOPSES.get(new Obra(ChatbotService.normalizar(livro.getTitulo()),
                ChatbotService.normalizar(livro.getAutor())));
    }
}
