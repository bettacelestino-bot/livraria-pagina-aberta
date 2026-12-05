
const cartoesTemporariosCheckout = new Map();

// Reserva temporária no servidor. Identificador único por navegador.
function tokenReservaCarrinho() {
    let token=localStorage.getItem('reservaCarrinhoToken');
    if(!token) { token='carrinho-'+crypto.randomUUID();localStorage.setItem('reservaCarrinhoToken',token); }
    return token;
}
async function sincronizarReservaCarrinho(itens, renovarPrazo = true) {
    const resposta=await fetch('/carrinho/reserva',{method:'POST',headers:{'Content-Type':'application/json'},
        body:JSON.stringify({token:tokenReservaCarrinho(),itens,renovarPrazo})});
    const resultado=await resposta.json();
    if(!resposta.ok) throw new Error(resultado.mensagem||'Não foi possível reservar o estoque.');
    if(resultado.expiraEm) {
        localStorage.setItem(CHAVE_PRAZO_CARRINHO,String(Date.parse(resultado.expiraEm)));
        localStorage.removeItem(CHAVE_CARRINHO_EXPIRADO);
    }
    return resultado;
}
// Bloqueio temporário de carrinho (interface). Prazo de teste configurável.
const PRAZO_CARRINHO_MS = 2 * 60 * 1000;
const CHAVE_PRAZO_CARRINHO = 'carrinhoExpiraEm';
const CHAVE_CARRINHO_EXPIRADO = 'carrinhoExpirado';
function renovarPrazoCarrinho() {
    localStorage.setItem(CHAVE_PRAZO_CARRINHO, String(Date.now() + PRAZO_CARRINHO_MS));
    localStorage.removeItem(CHAVE_CARRINHO_EXPIRADO);
}
function verificarPrazoCarrinho() {
    const itens = JSON.parse(localStorage.getItem('carrinho') || '[]');
    const limite = Number(localStorage.getItem(CHAVE_PRAZO_CARRINHO) || 0);
    if (itens.length && !limite) { renovarPrazoCarrinho(); return false; }
    if (itens.length && Date.now() >= limite) {
        cartoesTemporariosCheckout.clear();
        localStorage.removeItem('carrinho');
        localStorage.removeItem(CHAVE_PRAZO_CARRINHO);
        localStorage.setItem(CHAVE_CARRINHO_EXPIRADO, 'true');
        fetch('/carrinho/reserva/' + encodeURIComponent(tokenReservaCarrinho()), {method:'DELETE'}).catch(console.error);
        return true;
    }
    return false;
}
function atualizarAvisoPrazoCarrinho() {
    const aviso = document.getElementById('aviso-prazo-carrinho');
    if (!aviso) return;
    const expirouAgora = verificarPrazoCarrinho();
    if (expirouAgora) { atualizarContadorCarrinho(); carregarCarrinhoCheckout(); }
    const itens = JSON.parse(localStorage.getItem('carrinho') || '[]');
    const expirado = localStorage.getItem(CHAVE_CARRINHO_EXPIRADO) === 'true';
    const segundos = Math.max(0, Math.ceil((Number(localStorage.getItem(CHAVE_PRAZO_CARRINHO) || 0) - Date.now()) / 1000));
    aviso.textContent = expirado ? 'Bloqueio expirado: os itens foram retirados do carrinho. Adicione-os novamente para comprar.' :
        itens.length ? `Reserva do carrinho: ${Math.floor(segundos / 60)}m ${String(segundos % 60).padStart(2,'0')}s restantes.` : 'Carrinho vazio.';
    document.querySelectorAll('button[onclick="finalizarCompra()"], button[type="submit"].btn-finalizar').forEach(botao => {
        if (botao.getAttribute('onclick') === 'finalizarCompra()') botao.disabled = !itens.length || expirado;
    });
}
document.addEventListener('DOMContentLoaded', () => {
    atualizarAvisoPrazoCarrinho();
    if (document.getElementById('aviso-prazo-carrinho')) setInterval(atualizarAvisoPrazoCarrinho, 1000);
});

// =========================================================================
// VALIDAÇÃO DE SESSÃO NO CARRINHO
// =========================================================================
function verificarAutenticacaoCarrinho() {
    let clienteLogado = localStorage.getItem('clienteLogado');
    if (!clienteLogado) {
        return false;
    }
    return true;
}

// =========================================================================
// 1. INICIALIZAÇÃO LIMPA DO LOCALSTORAGE (Caminhos de imagem para o Spring Boot)
// =========================================================================
document.addEventListener("DOMContentLoaded", () => {
    let livrosIniciais = [
    { 
        id: 1, 
        titulo: "Engenharia de Software Moderna", 
        autor: "Marco Tulio Valente", 
        categoria: "Tecnologia", 
        preco: 120.00, 
        capa: "/img/eng.png" 
    },
    { 
        id: 2, 
        titulo: "Arquitetura Limpa", 
        autor: "Robert C. Martin", 
        categoria: "Tecnologia", 
        preco: 95.50, 
        capa: "/img/arq.png" 
    },
    { 
        id: 3, 
        titulo: "Dom Casmurro", 
        autor: "Machado de Assis", 
        categoria: "Ficção", 
        preco: 45.00, 
        capa: "/img/dom.png" 
    },
    { 
        id: 4, 
        titulo: "Dicionário de Epidemiologia", 
        autor: "Carlos Henrique Mudado Maletta", 
        categoria: "Acadêmicos", 
        preco: 89.90, 
        capa: "/img/epi.png" 
    }
];
    
    if (!localStorage.getItem('livrosEstoque')) {
        localStorage.setItem('livrosEstoque', JSON.stringify(livrosIniciais));
    }
    if (!localStorage.getItem('clientesCadastrados')) {
        localStorage.setItem('clientesCadastrados', JSON.stringify([]));
    }
    if (!localStorage.getItem('pedidosGeral')) {
        localStorage.setItem('pedidosGeral', JSON.stringify([]));
    }
    if (!localStorage.getItem('cuponsCliente')) {
        let cuponsIniciais = [
            { codigo: "BEMVINDO10", desconto: 10, tipo: "Promocional" },
            { codigo: "TROCA2026", desconto: 25, tipo: "Troca" }
        ];
        localStorage.setItem('cuponsCliente', JSON.stringify(cuponsIniciais));
    }
    
    // Funções de inicialização de tela
    if (typeof carregarLivrosVitrine === 'function' && document.getElementById('grid-livros')) {
        carregarLivrosVitrine();
    }
    atualizarMenuNavegacaoAuth();
    atualizarContadorCarrinho();
});

function sairCliente() {
    localStorage.removeItem('clienteLogado');
    window.location.href = "/";
}

// =========================================================================
// 2. VITRINE E CHATBOT DE RECOMENDAÇÃO
// =========================================================================
function carregarLivrosVitrine() {
    let grid = document.getElementById('grid-livros');
    if (!grid) return;
    let livros = JSON.parse(localStorage.getItem('livrosEstoque')) || [];
    let html = '';
    livros.forEach(l => {
        html += `
            <div class="card" style="display: flex; flex-direction: column; justify-content: space-between; border-top: 6px solid #2563eb; text-align: center; background: white; padding: 20px; border-radius: 8px; box-shadow: 0 4px 6px rgba(0,0,0,0.1);">
                <div style="width: 100%; display: flex; justify-content: center; align-items: center; background: #f8fafc; height: 210px; border-radius: 6px; margin-bottom: 12px; overflow: hidden;">
                    <img src="${l.capa || ''}" alt="${l.titulo}" style="max-width: 100%; max-height: 200px; object-fit: contain; display: block;">
                </div>
                <div>
                    <h3 style="font-size: 1.1rem; margin-bottom: 5px; color: #1e293b;">${l.titulo}</h3>
                    <p style="font-size: 0.9rem; color: #475569; margin: 4px 0;"><strong>Autor:</strong> ${l.autor}</p>
                    <p style="font-size: 0.9rem; color: #475569; margin: 4px 0;"><strong>Categoria:</strong> ${l.categoria}</p>
                    <p style="color: #16a34a; font-size: 1.4rem; font-weight: bold; margin: 10px 0;">R$ ${parseFloat(l.preco).toFixed(2)}</p>
                </div>
                <button onclick="adicionarAoCarrinho(${l.id})" style="margin-top: 15px; width: 100%; background: #2563eb; color: white; border: none; padding: 10px; border-radius: 6px; cursor: pointer; font-weight: bold;">Adicionar ao Carrinho</button>
            </div>
        `;
    });
    grid.innerHTML = html;
}

function filtrarLivros() {
    let inputBusca = document.getElementById('input-busca');
    if (!inputBusca) return;
    let termo = inputBusca.value.toLowerCase();
    let livros = JSON.parse(localStorage.getItem('livrosEstoque')) || [];
    let grid = document.getElementById('grid-livros');
    if (!grid) return;

    let filtrados = livros.filter(l => l.titulo.toLowerCase().includes(termo) || l.autor.toLowerCase().includes(termo) || l.categoria.toLowerCase().includes(termo));
    let html = '';
    filtrados.forEach(l => {
        html += `
            <div class="card" style="display: flex; flex-direction: column; justify-content: space-between; border-top: 6px solid #2563eb; text-align: center; background: white; padding: 20px; border-radius: 8px; box-shadow: 0 4px 6px rgba(0,0,0,0.1);">
                <div style="width: 100%; display: flex; justify-content: center; align-items: center; background: #f8fafc; height: 210px; border-radius: 6px; margin-bottom: 12px; overflow: hidden;">
                    <img src="${l.capa || ''}" alt="${l.titulo}" style="max-width: 100%; max-height: 200px; object-fit: contain; display: block;">
                </div>
                <div>
                    <h3 style="font-size: 1.1rem; margin-bottom: 5px; color: #1e293b;">${l.titulo}</h3>
                    <p style="font-size: 0.9rem; color: #475569; margin: 4px 0;"><strong>Autor:</strong> ${l.autor}</p>
                    <p style="font-size: 0.9rem; color: #475569; margin: 4px 0;"><strong>Categoria:</strong> ${l.categoria}</p>
                    <p style="color: #16a34a; font-size: 1.4rem; font-weight: bold; margin: 10px 0;">R$ ${parseFloat(l.preco).toFixed(2)}</p>
                </div>
                <button onclick="adicionarAoCarrinho(${l.id})" style="margin-top: 15px; width: 100%; background: #2563eb; color: white; border: none; padding: 10px; border-radius: 6px; cursor: pointer; font-weight: bold;">Adicionar ao Carrinho</button>
            </div>
        `;
    });
    grid.innerHTML = filtrados.length > 0 ? html : '<p style="grid-column: 1 / -1; text-align: center; color: #64748b;">Nenhum livro encontrado.</p>';
}

async function enviarMensagemChatbot() {
    const input = document.getElementById('chat-input');
    const box = document.getElementById('chat-mensagens');
    if (!input || input.disabled || !input.value.trim()) return;
    const pergunta = input.value.trim();
    const mensagem = document.createElement('div');
    mensagem.textContent = 'Você: ' + pergunta;
    box.append(mensagem);
    const resposta = document.createElement('div');
    resposta.style.whiteSpace = 'pre-wrap';
    resposta.textContent = 'Bot: Consultando...';
    box.append(resposta);
    box.scrollTop = box.scrollHeight;
    input.value = '';
    input.disabled = true;
    try {
        const r = await fetch('/api/chatbot/vitrine', {
            method: 'POST',
            headers: {'Content-Type': 'application/json; charset=UTF-8'},
            body: JSON.stringify({pergunta})
        });
        const dados = await r.json();
        resposta.textContent = 'Bot: ' + (r.ok ? dados.resposta : dados.mensagem || 'Tente novamente.');
    } catch {
        resposta.textContent = 'Bot: Falha ao consultar o assistente. Tente novamente.';
    } finally {
        input.disabled = false;
        box.scrollTop = box.scrollHeight;
    }
}

function abrirChatbotFlutuante() {
    let janela = document.getElementById('janela-chat-conteudo');
    let botao = document.getElementById('btn-abre-chat');
    if (janela) janela.style.display = 'block';
    if (botao) botao.style.display = 'none';
}

function fecharChatbotFlutuante() {
    let janela = document.getElementById('janela-chat-conteudo');
    let botao = document.getElementById('btn-abre-chat');
    if (janela) janela.style.display = 'none';
    if (botao) botao.style.display = 'flex';
}

function toggleChatbotFlutuante() {
    let janela = document.getElementById('janela-chat-conteudo');
    let botao = document.getElementById('btn-abre-chat');
    if (!janela) return;

    if (janela.style.display === 'none' || janela.style.display === '') {
        janela.style.display = 'block';
        if (botao) botao.style.display = 'none';
    } else {
        janela.style.display = 'none';
        if (botao) botao.style.display = 'flex';
    }
}


// =========================================================================
// 3. API DOS CORREIOS E CADASTRO REAL DE CLIENTE
// =========================================================================
async function buscarCepCorreios() {
    let cepInput = document.getElementById('cad-cep');
    let enderecoInput = document.getElementById('end-logradouro');
    let bairroInput = document.getElementById('end-bairro');
    let cidadeInput = document.getElementById('end-cidade');
    let estadoInput = document.getElementById('end-estado');
    if (!cepInput) return;

    let cepLimpo = cepInput.value.replace(/\D/g, '');
    if (cepLimpo.length !== 8) return;

    try {
        let resposta = await fetch(`https://viacep.com.br/ws/${cepLimpo}/json/`);
        let dados = await resposta.json();
        if (!dados.erro) {
            if (enderecoInput) enderecoInput.value = dados.logradouro || '';
            if (bairroInput) bairroInput.value = dados.bairro || '';
            if (cidadeInput) cidadeInput.value = dados.localidade || '';
            if (estadoInput) estadoInput.value = dados.uf || '';
        } else {
            alert("CEP não encontrado.");
        }
    } catch (e) {
        console.error("Erro ao buscar CEP", e);
    }
}

function realizarCadastroEIrParaPerfil(event) {
    event.preventDefault();
    let nome = document.getElementById('cad-nome').value.trim();
    let email = document.getElementById('cad-email').value.trim();
    let cpf = document.getElementById('cad-cpf').value.trim();
    let telefone = document.getElementById('cad-telefone').value.trim();
    let logradouro = document.getElementById('end-logradouro').value.trim();
    let numero = document.getElementById('end-numero').value.trim();
    let cidade = document.getElementById('end-cidade').value.trim();
    let estado = document.getElementById('end-estado').value.trim();
    let cartaoNum = document.getElementById('cartao-num').value.trim();
    let bandeira = document.getElementById('cartao-bandeira').value;

    let enderecoCompleto = `${logradouro}, nº ${numero} - ${cidade}/${estado}`;
    let cartaoCompleto = `${bandeira} Final ${cartaoNum.slice(-4) || '1234'}`;

    let novoCliente = {
        nome, email, cpf, telefone,
        endereco: enderecoCompleto,
        enderecos: [enderecoCompleto],
        cartoes: [cartaoCompleto],
        ativo: true
    };

    let clientes = JSON.parse(localStorage.getItem('clientesCadastrados')) || [];
    let existenteIndex = clientes.findIndex(c => c.email === email);
    if (existenteIndex >= 0) {
        clientes[existenteIndex] = novoCliente;
    } else {
        clientes.push(novoCliente);
    }
    localStorage.setItem('clientesCadastrados', JSON.stringify(clientes));
    localStorage.setItem('clienteLogado', JSON.stringify(novoCliente));

    alert("Cadastro realizado com sucesso!");
    window.location.href = "/clientes/perfil"; // Apontando para o endpoint Spring Boot correspondente
}

async function acessoRapidoPorEmail() {

    const campoEmail = document.getElementById(
        'input-acesso-rapido-email'
    );

    if (!campoEmail || !campoEmail.value.trim()) {
        alert("Por favor, digite o seu e-mail.");
        return;
    }

    const email = campoEmail.value.trim().toLowerCase();

    try {

        // Consulta o cliente no banco pelo Spring Boot
        const resposta = await fetch(
            `/clientes/api/por-email?email=${encodeURIComponent(email)}`
        );

        if (!resposta.ok) {
            throw new Error("Não foi possível consultar o cliente.");
        }

        const cliente = await resposta.json();

        if (!cliente || !cliente.id) {
            alert("E-mail não encontrado nos cadastros.");
            return;
        }

        // Registra a mesma identificação utilizada pelo carrinho
        const clienteSessao = {
            id: cliente.id,
            nome: cliente.nome,
            email: cliente.email
        };

        localStorage.setItem(
            'clienteLogado',
            JSON.stringify(clienteSessao)
        );

        alert(`Bem-vindo de volta, ${cliente.nome}!`);

        // Abre o perfil da cliente identificada
        window.location.href =
            `/clientes/consultar?email=${encodeURIComponent(cliente.email)}`;

    } catch (erro) {

        console.error("Erro ao acessar o perfil:", erro);

        alert("Ocorreu um erro ao consultar o cadastro.");
    }
}

// =========================================================================
// 4. PERFIL DO CLIENTE
// =========================================================================
function atualizarMenuNavegacaoAuth() {
    let linkCliente = document.getElementById('link-painel-cliente');
    if (!linkCliente) return;

    let clienteLogado = JSON.parse(localStorage.getItem('clienteLogado'));

    if (clienteLogado && clienteLogado.email) {

        linkCliente.href =
            "/clientes/consultar?email=" +
            encodeURIComponent(clienteLogado.email);

        linkCliente.innerText = "Meu Perfil";
        linkCliente.style.background = "transparent";
        linkCliente.style.color = "inherit";
        linkCliente.style.padding = "0";

        // Cria o botão Sair ao lado de Meu Perfil
        let linkSair = document.getElementById('link-sair-cliente');

        if (!linkSair) {
        linkSair = document.createElement('a');
        linkSair.id = 'link-sair-cliente';
        linkSair.href = "#";
        linkSair.innerText = "Sair";

        linkSair.onclick = function(event) {
        event.preventDefault();
        sairCliente();
    };

    linkSair.style.color = "inherit";
    linkSair.style.fontWeight = "bold";
    linkSair.style.cursor = "pointer";

    linkCliente.insertAdjacentElement('afterend', linkSair);
}


    } else {

        linkCliente.href = "/clientes/novo";
        linkCliente.innerText = "Entrar / Cadastrar";
        linkCliente.style.background = "#2563eb";
        linkCliente.style.color = "white";
        linkCliente.style.padding = "6px 12px";
        linkCliente.style.borderRadius = "6px";
        linkCliente.style.fontWeight = "bold";

        let linkSair = document.getElementById('link-sair-cliente');

        if (linkSair) {
        linkSair.remove();
        }
    }
}

function carregarTelaPerfilCliente() {
    let cliente = JSON.parse(localStorage.getItem('clienteLogado'));
    if (!cliente) return;

    if (document.getElementById('perfil-nome')) document.getElementById('perfil-nome').value = cliente.nome || '';
    if (document.getElementById('perfil-email')) document.getElementById('perfil-email').value = cliente.email || '';
    if (document.getElementById('perfil-cpf')) document.getElementById('perfil-cpf').value = cliente.cpf || '';
    if (document.getElementById('perfil-telefone')) document.getElementById('perfil-telefone').value = cliente.telefone || '';
    if (document.getElementById('perfil-genero')) document.getElementById('perfil-genero').value = cliente.genero || '';
    if (document.getElementById('perfil-nascimento')) document.getElementById('perfil-nascimento').value = cliente.nascimento || '';
    if (document.getElementById('perfil-endereco')) document.getElementById('perfil-endereco').value = cliente.endereco || '';

    let boxEnd = document.getElementById('lista-enderecos-cliente');
    if (boxEnd) {
        boxEnd.innerHTML = (cliente.enderecos || []).map(e => `<div style="padding: 10px; background: #f8fafc; border: 1px solid #cbd5e1; border-radius: 8px; margin-bottom: 8px;">📍 ${e}</div>`).join('');
    }

    let boxCart = document.getElementById('lista-cartoes-cliente');
    if (boxCart) {
        boxCart.innerHTML = (cliente.cartoes || []).map(c => `<div style="padding: 10px; background: #f8fafc; border: 1px solid #cbd5e1; border-radius: 8px; margin-bottom: 8px;">💳 ${c}</div>`).join('');
    }

    let cupons = JSON.parse(localStorage.getItem('cuponsCliente')) || [];
    let boxCup = document.getElementById('lista-cupons-cliente');
    if (boxCup) {
        boxCup.innerHTML = cupons.map(cp => `<div style="padding: 10px; background: #f0fdf4; border: 1px solid #16a34a; border-radius: 8px; margin-bottom: 8px;">🎟️ Cupom <strong>${cp.codigo}</strong> (${cp.tipo}) - Desconto: ${cp.desconto}%</div>`).join('');
    }

    carregarPedidosCliente();
}

function salvarAlteracoesPerfil(event) {
    event.preventDefault();
    let cliente = JSON.parse(localStorage.getItem('clienteLogado')) || {};
    
    let emailIdentificador = cliente.email;
    if (!emailIdentificador) {
        alert("Erro: Sessão do cliente não encontrada.");
        return;
    }

    cliente.nome = document.getElementById('perfil-nome').value;
    cliente.cpf = document.getElementById('perfil-cpf').value;
    cliente.telefone = document.getElementById('perfil-telefone').value;
    cliente.genero = document.getElementById('perfil-genero').value;
    cliente.nascimento = document.getElementById('perfil-nascimento').value;
    
    let inputEndPrincipal = document.getElementById('perfil-endereco');
    if (inputEndPrincipal) {
        cliente.endereco = inputEndPrincipal.value;
    }
    
    localStorage.setItem('clienteLogado', JSON.stringify(cliente));

    let clientes = JSON.parse(localStorage.getItem('clientesCadastrados')) || [];
    let idx = clientes.findIndex(c => c.email === emailIdentificador);
    if (idx >= 0) {
        clientes[idx] = cliente;
        localStorage.setItem('clientesCadastrados', JSON.stringify(clientes));
    } else {
        clientes.push(cliente);
        localStorage.setItem('clientesCadastrados', JSON.stringify(clientes));
    }

    alert("Dados atualizados com sucesso!");
    carregarTelaPerfilCliente();
}

function inativarMinhaConta() {
    if (!confirm("Tem certeza que deseja inativar a sua conta? Você será desconectado.")) {
        return;
    }

    let clienteLogado = JSON.parse(localStorage.getItem('clienteLogado'));
    if (!clienteLogado) return;

    let clientes = JSON.parse(localStorage.getItem('clientesCadastrados')) || [];
    let idx = clientes.findIndex(c => c.email === clienteLogado.email);
    if (idx >= 0) {
        clientes[idx].ativo = false;
        localStorage.setItem('clientesCadastrados', JSON.stringify(clientes));
    }

    localStorage.removeItem('clienteLogado');
    alert("Conta inativada com sucesso.");
    window.location.href = "/";
}

function adicionarNovoEndereco() {
    let novo = document.getElementById('novo-endereco').value.trim();
    if (!novo) return;
    let cliente = JSON.parse(localStorage.getItem('clienteLogado'));
    if (!cliente.enderecos) cliente.enderecos = [];
    cliente.enderecos.push(novo);
    localStorage.setItem('clienteLogado', JSON.stringify(cliente));
    
    let clientes = JSON.parse(localStorage.getItem('clientesCadastrados')) || [];
    let idx = clientes.findIndex(c => c.email === cliente.email);
    if (idx >= 0) {
        clientes[idx] = cliente;
        localStorage.setItem('clientesCadastrados', JSON.stringify(clientes));
    }

    document.getElementById('novo-endereco').value = "";
    alert("Endereço adicionado com sucesso!");
    carregarTelaPerfilCliente();
}

function adicionarNovoCartao() {
    let novo = document.getElementById('novo-cartao').value.trim();
    if (!novo) {
        alert("Digite as informações do cartão antes de adicionar.");
        return;
    }
    let cliente = JSON.parse(localStorage.getItem('clienteLogado'));
    if (!cliente) return;
    
    if (!cliente.cartoes) cliente.cartoes = [];
    cliente.cartoes.push(novo);
    localStorage.setItem('clienteLogado', JSON.stringify(cliente));

    let clientes = JSON.parse(localStorage.getItem('clientesCadastrados')) || [];
    let idx = clientes.findIndex(c => c.email === cliente.email);
    if (idx >= 0) {
        clientes[idx] = cliente;
        localStorage.setItem('clientesCadastrados', JSON.stringify(clientes));
    }

    document.getElementById('novo-cartao').value = "";
    alert("Cartão adicionado com sucesso!");
    carregarTelaPerfilCliente();
}

function cancelarPedidoCliente(idPedido) {
    let pedidos = JSON.parse(localStorage.getItem('pedidosGeral')) || [];
    let pedido = pedidos.find(p => p.id === idPedido);
    if (pedido) {
        pedido.status = "CANCELADO";
        localStorage.setItem('pedidosGeral', JSON.stringify(pedidos));
        alert(`Pedido #${idPedido} cancelado com sucesso.`);
        carregarTelaPerfilCliente();
    }
}

function confirmarRecebimentoPedido(idPedido) {
    let pedidos = JSON.parse(localStorage.getItem('pedidosGeral')) || [];
    let pedido = pedidos.find(p => p.id === idPedido);
    if (pedido) {
        pedido.status = "ENTREGUE";
        localStorage.setItem('pedidosGeral', JSON.stringify(pedidos));
        alert(`Recebimento do pedido #${idPedido} confirmado!`);
        carregarTelaPerfilCliente();
    }
}

function solicitarTrocaItem(idPedido) {
    let pedidos = JSON.parse(localStorage.getItem('pedidosGeral')) || [];
    let pedido = pedidos.find(p => p.id === idPedido);
    if (pedido) {
        pedido.status = "TROCA SOLICITADA";
        localStorage.setItem('pedidosGeral', JSON.stringify(pedidos));
        alert(`Solicitação de troca enviada para o pedido #${idPedido}. Um cupom de troca será gerado.`);
        
        let cupons = JSON.parse(localStorage.getItem('cuponsCliente')) || [];
        cupons.push({ codigo: `TROCA-${idPedido}`, desconto: 100, tipo: "Troca" });
        localStorage.setItem('cuponsCliente', JSON.stringify(cupons));
        
        carregarTelaPerfilCliente();
    }
}

function carregarPedidosCliente() {
    // Os pedidos e seus status já são carregados
    // pelo Spring Boot e exibidos no cliente.html.
    return;
}

// =========================================================================
// 5. CARRINHO, CHECKOUT E LOGIN DISFARÇADO
// =========================================================================
async function adicionarAoCarrinho(idLivro, quantidadeAdicionar = 1) {

    try {
        // Converte a quantidade informada na vitrine para número inteiro
        quantidadeAdicionar = parseInt(quantidadeAdicionar);

        // Não permite quantidade inválida, zero ou negativa
        if (isNaN(quantidadeAdicionar) || quantidadeAdicionar < 1) {
            alert("Informe uma quantidade válida.");
            return;
        }

        // Busca os dados atuais do livro no banco
        const respostaLivro = await fetch(`/carrinho/livro/${idLivro}`);

        if (!respostaLivro.ok) {
            alert("Não foi possível localizar o livro.");
            return;
        }

        const livro = await respostaLivro.json();

        if (!livro || !livro.id) {
            alert("Livro não encontrado.");
            return;
        }

        // Recupera o carrinho atual
        let carrinho = JSON.parse(localStorage.getItem('carrinho')) || [];
        let item = carrinho.find(i => i.id === livro.id);

        // Soma a quantidade já existente no carrinho com a nova quantidade escolhida
        let quantidadeAtual = item ? item.quantidade : 0;
        let novaQuantidade = quantidadeAtual + quantidadeAdicionar;

        // Consulta o estoque real no backend
        const respostaEstoque = await fetch(
            `/carrinho/validar-estoque/${livro.id}?quantidade=${novaQuantidade}`
        );

        if (!respostaEstoque.ok) {
            alert("Não foi possível consultar a disponibilidade do produto.");
            return;
        }

        const estoque = await respostaEstoque.json();

        // Impede quantidade superior ao estoque disponível
        if (!estoque.disponivel) {

            if (estoque.estoqueDisponivel <= 0) {
                alert("Produto sem disponibilidade no momento.");
            } else {
                alert(
                    `Sem disponibilidade para a quantidade solicitada. ` +
                    `Estoque disponível: ${estoque.estoqueDisponivel} unidade(s).`
                );
            }

            return;
        }

        // Estoque disponível: adiciona ou atualiza o item
        if (item) {
            item.quantidade = novaQuantidade;
        } else {
            carrinho.push({
                id: livro.id,
                titulo: livro.titulo,
                autor: livro.autor,
                categoria: livro.categoria,
                preco: livro.preco,
                capa: livro.capa,
                quantidade: quantidadeAdicionar
            });
        }

        await sincronizarReservaCarrinho(carrinho);
        localStorage.setItem('carrinho', JSON.stringify(carrinho));

        atualizarContadorCarrinho();

        alert(
            `${quantidadeAdicionar} unidade(s) de "${livro.titulo}" adicionada(s) ao carrinho!`
        );

    } catch (erro) {
        console.error("Erro ao adicionar livro ao carrinho:", erro);
        alert("Ocorreu um erro ao adicionar o livro ao carrinho.");
    }
}

function atualizarContadorCarrinho() {
    let carrinho = JSON.parse(localStorage.getItem('carrinho')) || [];
    let total = carrinho.reduce((sum, i) => sum + i.quantidade, 0);
    let els = document.querySelectorAll('#contador-carrinho');
    els.forEach(el => el.innerText = total);
}

function carregarCarrinhoCheckout() {
    verificarPrazoCarrinho();
    let carrinho = JSON.parse(localStorage.getItem('carrinho')) || [];
    let tbody = document.getElementById('tabela-carrinho');
    if (!tbody) return;

    if (carrinho.length === 0) {
        tbody.innerHTML = '<tr><td colspan="3" style="text-align: center; color: #64748b; padding: 20px;">Seu carrinho está vazio.</td></tr>';
        if (document.getElementById('valor-total')) document.getElementById('valor-total').innerText = '0,00';
        return;
    }

    let subtotal = 0;
let html = '';

carrinho.forEach(i => {
    let totalItem = i.preco * i.quantidade;
    subtotal += totalItem;

    html += `
        <tr>
            <td>
                <strong>${i.titulo}</strong>
            </td>

            <td>
                R$ ${i.preco.toFixed(2)}
            </td>

            <td>
    <div style="display:flex; align-items:center; justify-content:center; gap:8px;">

        <button type="button"
                onclick="alterarQuantidadeCarrinho(${i.id}, ${i.quantidade - 1})"
                style="
                    width:36px !important;
                    min-width:36px !important;
                    height:36px !important;
                    min-height:36px !important;
                    padding:0 !important;
                    margin:0 !important;
                    display:flex !important;
                    align-items:center !important;
                    justify-content:center !important;
                    background:#64748b !important;
                    color:#ffffff !important;
                    border:none !important;
                    border-radius:6px !important;
                    cursor:pointer !important;
                    font-size:20px !important;
                    font-weight:bold !important;
                    line-height:1 !important;">
            &minus;
        </button>

        <input
            type="number"
            class="quantidade-carrinho"
            value="${i.quantidade}"
            min="1"
            step="1"
            onchange="alterarQuantidadeCarrinho(${i.id}, this.value)"
            style="
                width:55px !important;
                height:36px !important;
                margin:0 !important;
                padding:2px !important;
                text-align:center !important;
                box-sizing:border-box !important;"
        >

        <button type="button"
                onclick="alterarQuantidadeCarrinho(${i.id}, ${i.quantidade + 1})"
                style="
                    width:36px !important;
                    min-width:36px !important;
                    height:36px !important;
                    min-height:36px !important;
                    padding:0 !important;
                    margin:0 !important;
                    display:flex !important;
                    align-items:center !important;
                    justify-content:center !important;
                    background:#2563eb !important;
                    color:#ffffff !important;
                    border:none !important;
                    border-radius:6px !important;
                    cursor:pointer !important;
                    font-size:20px !important;
                    font-weight:bold !important;
                    line-height:1 !important;">
            +
        </button>

    </div>
</td>

            <td>
                R$ ${totalItem.toFixed(2)}
            </td>

            <td>
                <button
                    class="btn-remover"
                    onclick="removerItemCarrinho(${i.id})">
                    Remover
                </button>
            </td>
        </tr>
    `;
});

tbody.innerHTML = html;

    if (document.getElementById('valor-total')) {
        document.getElementById('valor-total').innerText = subtotal.toFixed(2);
    }

    if (document.getElementById('endereco-entrega-select')?.value) {
        atualizarResumoCheckout();
    }

    let secaoPagamento = document.querySelector('.secao-pagamento') || document.querySelector('main') || document.body;
    
    let painelCartoesCarrinho = document.getElementById('selecao-cartoes-carrinho');
    if (!painelCartoesCarrinho) {
        painelCartoesCarrinho = document.createElement('div');
        painelCartoesCarrinho.id = 'selecao-cartoes-carrinho';
        painelCartoesCarrinho.style.cssText = "background: #f8fafc; border: 1px solid #cbd5e1; padding: 15px; border-radius: 8px; margin: 15px 0;";
        secaoPagamento.prepend(painelCartoesCarrinho);
    }

    let clienteLogado = JSON.parse(localStorage.getItem('clienteLogado'));
    if (!clienteLogado) {
        let painelDisfarcado = document.getElementById('painel-auth-carrinho');
        if (!painelDisfarcado) {
            painelDisfarcado = document.createElement('div');
            painelDisfarcado.id = 'painel-auth-carrinho';
            secaoPagamento.prepend(painelDisfarcado);
        }
        painelDisfarcado.style.display = 'block';
        painelDisfarcado.innerHTML = `
            <div style="background: #fef3c7; border: 1px solid #f59e0b; padding: 15px; border-radius: 8px; margin-bottom: 15px;">
                <p style="font-weight: bold; color: #92400e; margin-bottom: 8px;">🔒 Identificação necessária para finalizar:</p>
                <div style="display: flex; gap: 10px; margin-bottom: 8px; align-items: center; width: 100%;">
                    <input type="email" id="login-disf-email" placeholder="Informe seu e-mail cadastrado" style="flex: 1; width: auto; padding: 10px; border: 1px solid #cbd5e0; border-radius: 4px; font-size: 1rem; box-sizing: border-box;">
                    <button type="button" onclick="loginDisfarcarCarrinho()" style="background: #2563eb; color: white; border: none; padding: 10px 20px; border-radius: 4px; cursor: pointer; font-weight: bold; white-space: nowrap;">Entrar</button>
                </div>
                <p style="font-size: 0.85rem; margin:0;"><a href="/clientes/novo" style="color: #2563eb; font-weight: bold;">Não tem cadastro? Clique aqui para se cadastrar.</a></p>
            </div>
        `;
    } else {
        let painelDisfarcado = document.getElementById('painel-auth-carrinho');
        if (painelDisfarcado) painelDisfarcado.style.display = 'none';
    }

    carregarCuponsNoCarrinho();
    carregarCartoesNoCarrinho();
    carregarEnderecosCheckout();
}

async function carregarEnderecosCheckout() {

    const lista = document.getElementById('lista-enderecos-checkout');

    if (!lista) return;

    const clienteLogado = JSON.parse(localStorage.getItem('clienteLogado'));

    if (!clienteLogado || !clienteLogado.id) {
        lista.innerHTML = `
            <p style="color:#92400e;">
                Identifique-se para selecionar o endereço de entrega.
            </p>
        `;
        return;
    }

    try {

        const resposta = await fetch(
            `/clientes/${clienteLogado.id}/enderecos`
        );

        if (!resposta.ok) {
            lista.innerHTML = `
                <p style="color:#dc2626;">
                    Não foi possível carregar os endereços.
                </p>
            `;
            return;
        }

        const enderecos = await resposta.json();

        if (!enderecos || enderecos.length === 0) {
            lista.innerHTML = `
                <p style="color:#64748b;">
                    Nenhum endereço cadastrado.
                </p>
            `;
            return;
        }

       let html = `
    <label for="endereco-entrega-select"
           style="display:block; font-weight:bold; margin-bottom:6px;">
        Endereço cadastrado:
    </label>

    <select id="endereco-entrega-select"
            onchange="selecionarEnderecoCheckout(this.value)"
            style="
                width:100%;
                padding:10px;
                border:1px solid #cbd5e1;
                border-radius:6px;
                background:white;
                font-size:0.95rem;
                box-sizing:border-box;
            ">

        <option value="">Selecione o endereço de entrega</option>
`;

enderecos.forEach(endereco => {

    html += `
        <option value="${endereco.id}">
            ${endereco.nomeEndereco || 'Endereço'} -
            ${endereco.logradouro}, ${endereco.numero} -
            ${endereco.bairro} -
            ${endereco.cidade}/${endereco.estado} -
            CEP ${endereco.cep}
        </option>
    `;
});

html += `</select>`;

lista.innerHTML = html;

    } catch (erro) {

        console.error("Erro ao carregar endereços:", erro);

        lista.innerHTML = `
            <p style="color:#dc2626;">
                Erro ao carregar os endereços.
            </p>
        `;
    }
}




function selecionarEnderecoCheckout(idEndereco) {
    calcularFreteCheckout();
}

async function calcularFreteCheckout() {
    const selectEndereco = document.getElementById('endereco-entrega-select');

    if (!selectEndereco || !selectEndereco.value) {
        window.checkoutCalculado = null;
        return;
    }

    const cliente = JSON.parse(localStorage.getItem('clienteLogado'));
    const carrinho = JSON.parse(localStorage.getItem('carrinho')) || [];

    if (!cliente || !cliente.id || carrinho.length === 0) {
        window.checkoutCalculado = null;
        return;
    }

    const dadosCalculo = {
        clienteId: cliente.id,
        enderecoId: Number(selectEndereco.value),
        itens: carrinho.map(item => ({
            id: item.id,
            quantidade: item.quantidade
        }))
    };

    try {
        const resposta = await fetch('/pedidos/calcular', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(dadosCalculo)
        });

        const resultado = await resposta.json();

        if (!resposta.ok) {
            throw new Error(resultado.mensagem || 'Erro ao calcular frete.');
        }

        await atualizarResumoCheckout();

        console.log('Cálculo do checkout:', resultado);

    } catch (erro) {
        window.checkoutCalculado = null;
        console.error('Erro no cálculo do frete:', erro);
        alert(erro.message);
    }
}



async function alterarQuantidadeCarrinho(idLivro, novaQuantidade) {

    novaQuantidade = Number(novaQuantidade);

    if (!Number.isInteger(novaQuantidade) || novaQuantidade < 1) {
        alert("Informe uma quantidade válida.");
        carregarCarrinhoCheckout();
        return;
    }

    try {
        // Consulta o estoque real no backend
        const respostaEstoque = await fetch(
            `/carrinho/validar-estoque/${idLivro}?quantidade=${novaQuantidade}`
        );

        if (!respostaEstoque.ok) {
            alert("Não foi possível consultar a disponibilidade do produto.");
            carregarCarrinhoCheckout();
            return;
        }

        const estoque = await respostaEstoque.json();

        // Não permite quantidade superior ao estoque
        if (!estoque.disponivel) {

            if (estoque.estoqueDisponivel <= 0) {
                alert("Produto sem disponibilidade no momento.");
            } else {
                alert(
                    `Sem disponibilidade para a quantidade solicitada. ` +
                    `Estoque disponível: ${estoque.estoqueDisponivel} unidade(s).`
                );
            }

            carregarCarrinhoCheckout();
            return;
        }

        // Atualiza a quantidade no carrinho
        let carrinho = JSON.parse(localStorage.getItem('carrinho')) || [];

        let item = carrinho.find(i => Number(i.id) === Number(idLivro));

        if (!item) {
            alert("Item não encontrado no carrinho.");
            carregarCarrinhoCheckout();
            return;
        }

        item.quantidade = novaQuantidade;

        await sincronizarReservaCarrinho(carrinho, false);
        localStorage.setItem('carrinho', JSON.stringify(carrinho));

        // Atualiza contador, subtotal dos itens e total do pedido
        atualizarContadorCarrinho();
        carregarCarrinhoCheckout();

    } catch (erro) {
        console.error("Erro ao alterar quantidade do carrinho:", erro);
        alert("Ocorreu um erro ao alterar a quantidade.");
        carregarCarrinhoCheckout();
    }
}

async function removerItemCarrinho(idLivro) {
    let carrinho = JSON.parse(localStorage.getItem('carrinho')) || [];

    carrinho = carrinho.filter(
        i => Number(i.id) !== Number(idLivro)
    );

    try {
        await sincronizarReservaCarrinho(carrinho, false);
    } catch (erro) {
        alert("Não foi possível atualizar a reserva: " + erro.message);
        return;
    }
    localStorage.setItem('carrinho', JSON.stringify(carrinho));
    if (!carrinho.length) {
        cartoesTemporariosCheckout.clear();
        localStorage.removeItem(CHAVE_PRAZO_CARRINHO);
    }

    atualizarContadorCarrinho();
    carregarCarrinhoCheckout();
}

async function loginDisfarcarCarrinho() {

    let campoEmail = document.getElementById('login-disf-email');

    if (!campoEmail) {
        alert("Campo de e-mail não encontrado.");
        return;
    }

    let emailInput = campoEmail.value.trim();

    if (!emailInput) {
        alert("Digite o e-mail.");
        return;
    }

    try {

        const resposta = await fetch(
            `/clientes/api/por-email?email=${encodeURIComponent(emailInput)}`
        );

        if (!resposta.ok) {
            alert("Não foi possível consultar o cliente.");
            return;
        }

        const clienteEncontrado = await resposta.json();

        if (clienteEncontrado && clienteEncontrado.id) {

            // Guarda apenas os dados necessários para identificar
            // o cliente durante o checkout
            const clienteSessao = {
                id: clienteEncontrado.id,
                nome: clienteEncontrado.nome,
                email: clienteEncontrado.email
            };

            localStorage.setItem(
                'clienteLogado',
                JSON.stringify(clienteSessao)
            );

            alert(`Bem-vindo de volta, ${clienteEncontrado.nome}!`);

            location.reload();

        } else {

            alert("E-mail não encontrado. Por favor, faça o cadastro.");

            window.location.href = "/clientes/novo";
        }

    } catch (erro) {

        console.error("Erro ao identificar cliente:", erro);

        alert("Ocorreu um erro ao consultar o cliente.");
    }
}

async function carregarCuponsNoCarrinho() {

    const boxCupons = document.getElementById('lista-cupons-disponiveis');

    if (!boxCupons) return;

    const cliente = JSON.parse(localStorage.getItem('clienteLogado'));

    if (!cliente || !cliente.id) {
        boxCupons.innerHTML =
            "<em>Identifique-se para consultar seus cupons.</em>";
        return;
    }

    try {

        const resposta = await fetch(`/cupons/cliente/${cliente.id}`);

        if (!resposta.ok) {
            throw new Error("Não foi possível consultar os cupons.");
        }

        const cupons = await resposta.json();

        if (!cupons || cupons.length === 0) {
            boxCupons.innerHTML =
                "<em>Nenhum cupom disponível no momento.</em>";
            return;
        }

        let html = `
            <strong>🏷️ Cupons disponíveis:</strong>
            <div style="
                display:flex;
                gap:8px;
                flex-wrap:wrap;
                margin-top:10px;">
        `;

        cupons.forEach(cp => {

            const tipo =
                cp.tipo === 'PROMOCIONAL'
                    ? 'Promocional'
                    : 'Troca';

            html += `
                <label style="
                    border:1px solid #cbd5e1;
                    border-radius:6px;
                    padding:8px 12px;
                    cursor:pointer;
                    background:#f8fafc;">

                    <input
                        type="checkbox"
                        name="cupom-checkout"
                        value="${cp.id}"
                        data-codigo="${cp.codigo}"
                        data-valor="${cp.valor}"
                        data-tipo="${cp.tipo}"
                        style="
                            width:18px;
                            height:18px;
                            margin-right:6px;
                            vertical-align:middle;">

                    <strong>${cp.codigo}</strong>
                    - R$ ${Number(cp.valor).toFixed(2)}
                    (${tipo})

                </label>
            `;
        });

        html += "</div>";

        boxCupons.innerHTML = html;

    } catch (erro) {

        console.error("Erro ao carregar cupons:", erro);

        boxCupons.innerHTML =
            "<em>Erro ao consultar os cupons.</em>";
    }
}

function adicionarCupomMultiplo(codigo) {
    let inputCupom = document.getElementById('input-cupons-multiplos');
    if (!inputCupom) return;

    let cuponsAtuais = inputCupom.value.trim();
    if (cuponsAtuais === "") {
        inputCupom.value = codigo;
    } else {
        let lista = cuponsAtuais.split(',').map(c => c.trim());
        if (!lista.includes(codigo)) {
            inputCupom.value = cuponsAtuais + ", " + codigo;
        }
    }
    alert(`Cupom ${codigo} adicionado ao carrinho!`);
}

async function carregarCartoesNoCarrinho() {
    const boxCartoes = document.getElementById('selecao-cartoes-carrinho');
    if (!boxCartoes) return;

    const cliente = JSON.parse(localStorage.getItem('clienteLogado'));

    if (!cliente || !cliente.id) {
        boxCartoes.innerHTML =
            "<strong>💳 Pagamento com Cartão:</strong><br>" +
            "<em>Identifique-se para selecionar um cartão.</em>";
        return;
    }

    try {
        const resposta = await fetch(`/clientes/${cliente.id}/cartoes`);

        if (!resposta.ok) {
            throw new Error("Não foi possível consultar os cartões.");
        }

        const cartoes = await resposta.json();
        for (const [id, cartao] of cartoesTemporariosCheckout) {
            if (cartao.clienteId === cliente.id) {
                cartoes.push({id, numeroCartao: cartao.numeroCartao,
                    bandeira: cartao.bandeira, nomeImpresso: 'Uso nesta compra'});
            }
        }

        if (!cartoes || cartoes.length === 0) {
            boxCartoes.innerHTML =
                "<strong>💳 Pagamento com Cartão:</strong><br>" +
                "<em>Nenhum cartão cadastrado no perfil.</em>";
            return;
        }

        let html =
            "<strong>💳 Selecione um ou mais cartões para pagamento:</strong>" +
            "<div style='margin-top:10px;'>";

        cartoes.forEach(cartao => {

            const numero = cartao.numeroCartao || "";
            const finalCartao = numero.length >= 4
                ? numero.slice(-4)
                : numero;

            html += `
                <label style="
                    display:block;
                    margin-bottom:8px;
                    padding:8px;
                    border:1px solid #cbd5e1;
                    border-radius:6px;
                    cursor:pointer;
                ">
                    <input
                    type="checkbox"
                    name="cartao-checkout"
                    value="${cartao.id}"
                    style="
                     width:18px;
                  height:18px;
                margin:0 10px 0 0;
                    padding:0;
                vertical-align:middle;
                accent-color:#2563eb;
                                 "
                >

                    ${cartao.bandeira}
                    •••• ${finalCartao}
                    - ${cartao.nomeImpresso}

                    <input
                        type="number"
                        class="valor-cartao-checkout"
                        data-cartao-id="${cartao.id}"
                        min="0"
                        step="0.01"
                        placeholder="Valor R$"
                        style="
                            margin-left:10px;
                            width:110px;
                            padding:5px;
                        "
                    >
                </label>
            `;
        });

        html += "</div>";

        boxCartoes.innerHTML = html;

        boxCartoes.addEventListener('input', atualizarValorPagamentoCartoes);
        boxCartoes.addEventListener('change', atualizarValorPagamentoCartoes);

    } catch (erro) {
        console.error("Erro ao carregar cartões:", erro);

        boxCartoes.innerHTML =
            "<strong>💳 Pagamento com Cartão:</strong><br>" +
            "<em>Erro ao consultar os cartões.</em>";
    }
}
async function ajustarCarrinhoAoEstoque(carrinho) {
    const conferidos = await Promise.all(carrinho.map(async item => {
        const resposta = await fetch(`/carrinho/validar-estoque/${item.id}?quantidade=${item.quantidade}`);
        if (!resposta.ok) throw new Error('Não foi possível conferir o estoque.');
        const {estoqueDisponivel} = await resposta.json();
        return {...item, quantidade: Math.min(item.quantidade, estoqueDisponivel)};
    }));
    if (conferidos.every((item, i) => item.quantidade === carrinho[i].quantidade)) return false;

    const atualizados = conferidos.filter(item => item.quantidade > 0);
    await sincronizarReservaCarrinho(atualizados, false);
    localStorage.setItem('carrinho', JSON.stringify(atualizados));
    if (!atualizados.length) {
        localStorage.removeItem(CHAVE_PRAZO_CARRINHO);
        cartoesTemporariosCheckout.clear();
    }
    atualizarContadorCarrinho();
    carregarCarrinhoCheckout();
    atualizarAvisoPrazoCarrinho();
    alert('O estoque mudou. As quantidades foram ajustadas e os livros indisponíveis foram removidos. Confira o carrinho antes de finalizar.');
    return true;
}

async function finalizarCompra() {
    if (verificarPrazoCarrinho() || !JSON.parse(localStorage.getItem('carrinho') || '[]').length) {
        atualizarAvisoPrazoCarrinho();
        alert('O carrinho está vazio ou o prazo de bloqueio expirou.');
        return;
    }
    // =====================================================
// CUPONS SELECIONADOS
// =====================================================

const cuponsSelecionados =
    document.querySelectorAll('input[name="cupom-checkout"]:checked');

const cupomIds =
    Array.from(cuponsSelecionados)
        .map(cupom => Number(cupom.value));


// =====================================================
// VALOR QUE PRECISA SER PAGO NOS CARTÕES
// =====================================================

if (!window.checkoutCalculado) {
    alert("Aguarde o cálculo do frete e do total da compra.");
    return;
}

const erroCupons = erroCuponsCheckout(cuponsSelecionados, window.checkoutCalculado.valorTotal);
if (erroCupons) { alert(erroCupons); return; }
const totalPagar = Number(window.checkoutCalculado.totalPagar);


const cartoesSelecionados = document.querySelectorAll(
    'input[name="cartao-checkout"]:checked'
);

const pagamentosCartao = [];


for (const checkbox of cartoesSelecionados) {
    const campoValor = document.querySelector(
        `.valor-cartao-checkout[data-cartao-id="${checkbox.value}"]`
    );

    const valor = Number(campoValor?.value || 0);

    const excecaoMenorQueDez =
        cupomIds.length > 0 &&
        totalPagar > 0 &&
        totalPagar < 10 &&
        Math.abs(valor - totalPagar) < 0.01;

    if (
        !Number.isFinite(valor) ||
        valor <= 0 ||
        (valor < 10 && !excecaoMenorQueDez)
    ) {
        alert(
            "Cada cartão deve receber pelo menos R$ 10,00, " +
            "exceto quando o saldo total restante for inferior a R$ 10,00."
        );
        return;
    }

    const temporario = cartoesTemporariosCheckout.get(checkbox.value);
    pagamentosCartao.push(temporario
        ? {numeroCartao: temporario.numeroCartao, nomeImpresso: temporario.nomeImpresso,
            bandeira: temporario.bandeira, cvv: temporario.cvv, valor}
        : {cartaoId: Number(checkbox.value), valor});
}


const totalPagoCartoes = pagamentosCartao.reduce(
    (total, pagamento) => total + pagamento.valor,
    0
);



// =====================================================
// CONFERÊNCIA DO PAGAMENTO
// =====================================================

if (totalPagar > 0) {

    if (pagamentosCartao.length === 0) {
        alert("Selecione pelo menos um cartão para completar o pagamento.");
        return;
    }

    if (Math.abs(totalPagoCartoes - totalPagar) > 0.01) {

        alert(
            "O valor informado nos cartões deve ser igual ao total a pagar.\n\n" +
            "Total a pagar: R$ " + totalPagar.toFixed(2) + "\n" +
            "Informado nos cartões: R$ " + totalPagoCartoes.toFixed(2)
        );

        return;
    }
}
    const clienteLogado = JSON.parse(localStorage.getItem('clienteLogado'));

    if (!clienteLogado || !clienteLogado.id) {
        alert("Você precisa estar identificado para finalizar o pedido.");
        return;
    }

    const carrinho = JSON.parse(localStorage.getItem('carrinho')) || [];

    if (carrinho.length === 0) {
        alert("Seu carrinho está vazio!");
        return;
    }

   
// Endereço selecionado no checkout
const selectEndereco = document.getElementById('endereco-entrega-select');

if (!selectEndereco || !selectEndereco.value) {
    alert("Selecione o endereço de entrega.");
    return;
}

const enderecoId = Number(selectEndereco.value);


    // Prepara somente ID e quantidade.
    // O preço será obtido novamente no banco pelo backend.
    const itens = carrinho.map(item => ({
        id: item.id,
        quantidade: item.quantidade
    }));

    
    const dadosPedido = {
    clienteId: clienteLogado.id,
    reservaToken: tokenReservaCarrinho(),
    enderecoId: Number(enderecoId),
    itens: itens,
    cupomIds: cupomIds,
    pagamentosCartao: pagamentosCartao
    };


    try {
        if (await ajustarCarrinhoAoEstoque(carrinho)) return;
        const estadoReserva = await fetch('/carrinho/reserva/' + encodeURIComponent(tokenReservaCarrinho())).then(r=>r.json());
        if (!estadoReserva.ativo) {
            alert('Reserva expirada. Adicione os livros novamente.');
            return;
        }

        const resposta = await fetch('/pedidos/finalizar', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify(dadosPedido)
        });

        const resultado = await resposta.json();

        if (!resposta.ok || !resultado.sucesso) {
            if (await ajustarCarrinhoAoEstoque(carrinho)) return;
            alert(
                "Não foi possível finalizar o pedido: " +
                (resultado.mensagem || "erro desconhecido.")
            );
            return;
        }

        // Só limpa o carrinho depois de o banco confirmar a gravação
        fetch('/carrinho/reserva/' + encodeURIComponent(tokenReservaCarrinho()), {method:'DELETE'}).catch(console.error);
        localStorage.removeItem('carrinho');
        localStorage.removeItem('enderecoCheckout');
        cartoesTemporariosCheckout.clear();

        atualizarContadorCarrinho();

        alert(
            `Pedido #${resultado.pedidoId} finalizado com sucesso!\n\n` +
            `Produtos: R$ ${Number(resultado.valorProdutos).toFixed(2)}\n` +
            `Frete: R$ ${Number(resultado.valorFrete).toFixed(2)}\n` +
            `Total antes dos descontos: R$ ${Number(resultado.valorTotal).toFixed(2)}\n` +
            `Desconto dos cupons: R$ ${Number(resultado.valorCupons ?? window.checkoutCalculado?.valorCupons ?? 0).toFixed(2)}\n` +
            `Total pago: R$ ${Number(resultado.valorPagoCartoes ?? window.checkoutCalculado?.totalPagar ?? 0).toFixed(2)}\n\n` +
            `Status: ${resultado.status}` +
            (resultado.novoCupomTroca ? `\n\nNovo cupom de troca: ${resultado.novoCupomTroca}\nValor: R$ ${Number(resultado.valorTrocoCupom).toFixed(2)}` : "")
        );

        window.location.href =
            `/clientes/consultar?email=${encodeURIComponent(clienteLogado.email)}`;

    } catch (erro) {

        console.error("Erro ao finalizar pedido:", erro);

        alert(
            "Ocorreu um erro ao finalizar o pedido. " +
            "O carrinho não foi apagado."
        );
    }
}

// =========================================================================
// 6. PAINEL DO ADMINISTRADOR E RELATÓRIOS
// =========================================================================
function carregarTabelaClientesAdmin() {
    let tbody = document.getElementById('tabela-clientes-admin');
    if (!tbody) return;
    
    let clientes = JSON.parse(localStorage.getItem('clientesCadastrados')) || [];
    if (clientes.length === 0) {
        tbody.innerHTML = '<tr><td colspan="5" style="text-align: center; color: #64748b; padding: 20px;">Nenhum cliente cadastrado no momento.</td></tr>';
        return;
    }

    let html = '';
    clientes.forEach(c => {
        let ativo = c.ativo !== false;
        let statusBadge = ativo ? '<span style="color:#16a34a; font-weight:bold;">Ativo</span>' : '<span style="color:#dc2626; font-weight:bold;">Inativo</span>';
        let botaoAcao = ativo 
            ? `<button onclick="toggleClienteAdmin('${c.email}')" style="background:#dc2626; padding:8px 16px; font-size:0.95rem; width:auto; margin:0;">Inativar</button>`
            : `<button onclick="toggleClienteAdmin('${c.email}')" style="background:#2563eb; padding:8px 16px; font-size:0.95rem; width:auto; margin:0;">Ativar</button>`;

        html += `
            <tr>
                <td>${c.nome || 'Não informado'}</td>
                <td>${c.email || 'Não informado'}</td>
                <td>${c.endereco || c.enderecos?.[0] || 'Não informado'}</td>
                <td>${statusBadge}</td>
                <td style="text-align: center;">${botaoAcao}</td>
            </tr>
        `;
    });
    tbody.innerHTML = html;
}

// ==========================================================
// RF0024 - CONSULTA DE CLIENTES POR NOME OU E-MAIL
// Filtra os clientes carregados do SQL Server pelo Thymeleaf
// ==========================================================
    function filtrarClientesAdmin() {

    const campoFiltro = document.getElementById("filtro-cliente-admin");
    const tabela = document.getElementById("tabela-clientes-admin");

    if (!campoFiltro || !tabela) {
        return;
    }

    const termo = campoFiltro.value.toLowerCase().trim();
    const linhas = tabela.querySelectorAll("tr");

    let encontrouCliente = false;

    linhas.forEach(linha => {

        // Ignora a mensagem de "nenhum cliente"
        if (linha.id === "mensagem-sem-cliente") {
            return;
        }

        const colunas = linha.querySelectorAll("td");

        if (colunas.length < 2) {
            return;
        }

        const nome = colunas[0].textContent.toLowerCase();
        const email = colunas[1].textContent.toLowerCase();

        const corresponde =
            nome.includes(termo) ||
            email.includes(termo);

        if (corresponde) {
            linha.style.display = "";
            encontrouCliente = true;
        } else {
            linha.style.display = "none";
        }
    });

    // Remove mensagem anterior de pesquisa sem resultado
    const mensagemAnterior =
        document.getElementById("mensagem-pesquisa-sem-resultado");

    if (mensagemAnterior) {
        mensagemAnterior.remove();
    }

    // Se digitou algo e nenhum cliente correspondeu
    if (termo !== "" && !encontrouCliente) {

        const linhaMensagem = document.createElement("tr");

        linhaMensagem.id = "mensagem-pesquisa-sem-resultado";

        linhaMensagem.innerHTML = `
            <td colspan="5" style="text-align: center;">
                Nenhum cliente encontrado com esse nome ou e-mail.
            </td>
        `;

        tabela.appendChild(linhaMensagem);
    }
}


function toggleClienteAdmin(email) {
    let clientes = JSON.parse(localStorage.getItem('clientesCadastrados')) || [];
    let cli = clientes.find(c => c.email === email);
    if (cli) {
        cli.ativo = cli.ativo === false ? true : false;
        localStorage.setItem('clientesCadastrados', JSON.stringify(clientes));
        filtrarClientesAdmin();
    }
}


async function carregarPedidosAdmin() {
    const tbody = document.getElementById('tabela-pedidos-admin');
    if (!tbody) return;

    try {
        const resposta = await fetch('/pedidos/listar');

        if (!resposta.ok) {
            throw new Error('Erro ao consultar pedidos.');
        }

        const pedidos = await resposta.json();

        if (pedidos.length === 0) {
            tbody.innerHTML = '<tr><td colspan="5" style="text-align:center; padding:20px;">Nenhum pedido registrado.</td></tr>';
            return;
        }

        let html = '';

        pedidos.forEach(p => {
            const optionsHtml = (p.proximosStatus || []).map(st => `
                <option value="${st}" ${p.status === st ? 'selected' : ''}>
                    ${st}
                </option>
            `).join('');

            html += `
                <tr>
                    <td>#${p.id}</td>
                    <td>${p.cliente || 'Cliente'}</td>
                    <td>R$ ${Number(p.valorTotal || 0).toFixed(2)}</td>
                    <td>
                        <strong style="color:#2563eb;">
                            ${p.status}
                        </strong>
                    </td>
                    <td style="text-align:center;">
                        ${p.status === 'EM TROCA' || p.status === 'TROCA AUTORIZADA' ? `<button type="button" onclick="visualizarItensTrocaAdmin(${p.id})" style="width:auto;background:#475569;padding:8px;">Ver itens da troca</button>` : ''}
                        ${(p.proximosStatus || []).length ? `
                        <select id="select-status-${p.id}" style="padding:8px; width:auto;">
                            ${optionsHtml}
                        </select>
                        <button type="button" onclick="alterarStatusPedidoCombo(${p.id})"
                                style="background:#16a34a; padding:8px 14px; width:auto;">
                            Salvar
                        </button>` : 'Sem ações disponíveis'}
                    </td>
                </tr>
            `;
        });

        tbody.innerHTML = html;

    } catch (erro) {
        console.error('Erro ao carregar pedidos:', erro);

        tbody.innerHTML =
            '<tr><td colspan="5">Erro ao carregar pedidos do banco de dados.</td></tr>';
    }
}


async function alterarStatusPedidoCombo(id) {
    const selectEl = document.getElementById(`select-status-${id}`);
    if (!selectEl) return;

    const novoStatus = selectEl.value;

    try {
        const resposta = await fetch(`/pedidos/${id}/status`, {
            method: 'PUT',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                status: novoStatus
            })
        });

        const resultado = await resposta.json();

        if (!resposta.ok || !resultado.sucesso) {
            throw new Error(
                resultado.mensagem || 'Erro ao atualizar o status.'
            );
        }

        alert(`Status do pedido #${id} alterado para: ${resultado.status}`);

        await carregarPedidosAdmin();

    } catch (erro) {
        console.error('Erro ao atualizar pedido:', erro);
        alert(erro.message);
        await carregarPedidosAdmin();
    }
}


let graficoVendasCategoria = null;

async function gerarGraficoGerencialAdmin() {
    const inicio = document.getElementById('grafico-data-inicio')?.value;
    const fim = document.getElementById('grafico-data-fim')?.value;
    const mensagem = document.getElementById('grafico-mensagem');
    const canvas = document.getElementById('grafico-vendas-categoria');

    if (!inicio || !fim || !mensagem || !canvas) return;

    if (fim < inicio) {
        mensagem.textContent = 'A data final não pode ser anterior à inicial.';
        return;
    }

    mensagem.textContent = 'Consultando vendas entregues no SQL Server...';
    const inicioConsulta = performance.now();

    try {
        const url = `/api/admin/relatorios/vendas-categoria?inicio=${encodeURIComponent(inicio)}&fim=${encodeURIComponent(fim)}`;

        const resposta = await fetch(url);
        const dados = await resposta.json();

        if (!resposta.ok) {
            throw new Error(dados.mensagem || 'Erro ao consultar vendas.');
        }

        if (typeof Chart === 'undefined') {
            throw new Error('Biblioteca Chart.js não foi carregada.');
        }

        const meses = [];
        const dataInicial = new Date(`${inicio}T12:00:00`);
        const dataFinal = new Date(`${fim}T12:00:00`);

        for (
            let d = new Date(dataInicial.getFullYear(), dataInicial.getMonth(), 1);
            d <= new Date(dataFinal.getFullYear(), dataFinal.getMonth(), 1);
            d.setMonth(d.getMonth() + 1)
        ) {
            meses.push(
                `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
            );
        }

        const categorias = [
            ...new Set(dados.map(d => String(d.categoria)))
        ].sort();

        // Controle de seleção inserido sem alterar o admin.html.
        let painelCategorias = document.getElementById('grafico-filtro-categorias');
        if (!painelCategorias) {
            painelCategorias = document.createElement('fieldset');
            painelCategorias.id = 'grafico-filtro-categorias';
            painelCategorias.style.cssText = 'border:1px solid #cbd5e1;border-radius:8px;padding:10px 14px;margin:12px 0;';
            painelCategorias.innerHTML = '<legend style="font-weight:bold">Categorias para comparar</legend><div id="grafico-opcoes-categorias" style="display:flex;flex-wrap:wrap;gap:12px"></div>';
            canvas.parentElement.insertAdjacentElement('beforebegin', painelCategorias);
        }
        const opcoes = document.getElementById('grafico-opcoes-categorias');
        const selecaoAnterior = new Map(
            [...opcoes.querySelectorAll('input[type="checkbox"]')].map(c => [c.value, c.checked])
        );
        opcoes.replaceChildren();
        for (const categoria of categorias) {
            const rotulo = document.createElement('label');
            const caixa = document.createElement('input');
            caixa.type = 'checkbox';
            caixa.value = categoria;
            caixa.checked = selecaoAnterior.get(categoria) ?? true;
            caixa.addEventListener('change', () => gerarGraficoGerencialAdmin());
            rotulo.append(caixa, document.createTextNode(categoria));
            opcoes.append(rotulo);
        }
        const categoriasSelecionadas = categorias.filter(categoria =>
            opcoes.querySelectorAll('input[type="checkbox"]:checked').length &&
            [...opcoes.querySelectorAll('input[type="checkbox"]:checked')].some(c => c.value === categoria)
        );

        const valores = new Map(
            dados.map(d => [
                `${d.ano}-${String(d.mes).padStart(2, '0')}|${d.categoria}`,
                Number(d.total_vendas)
            ])
        );

        const cores = [
            '#2563eb', '#16a34a', '#dc2626', '#9333ea',
            '#ea580c', '#0891b2', '#ca8a04', '#be185d'
        ];

        const datasets = categoriasSelecionadas.map((categoria, indice) => ({
            label: categoria,
            data: meses.map(mes =>
                valores.get(`${mes}|${categoria}`) ?? 0
            ),
            borderColor: cores[indice % cores.length],
            backgroundColor: cores[indice % cores.length],
            tension: 0.2,
            fill: false
        }));

        if (graficoVendasCategoria) {
            graficoVendasCategoria.destroy();
        }

        graficoVendasCategoria = new Chart(canvas, {
            type: 'line',
            data: {
                labels: meses.map(m => {
                    const [ano, mes] = m.split('-');
                    return `${mes}/${ano}`;
                }),
                datasets: datasets
            },
            options: {
                responsive: true,
                maintainAspectRatio: false,
                interaction: {
                    mode: 'index',
                    intersect: false
                },
                plugins: {
                    legend: {
                        position: 'bottom',
                        labels: { font: { size: 16, weight: 'bold' } }
                    },
                    tooltip: {
                        titleFont: { size: 16 },
                        bodyFont: { size: 16 },
                        footerFont: { size: 16 },
                        callbacks: {
                            label: c =>
                                `${c.dataset.label}: ${Number(c.parsed.y).toLocaleString('pt-BR', {
                                    style: 'currency',
                                    currency: 'BRL'
                                })}`
                        }
                    }
                },
                scales: {
                    y: {
                        beginAtZero: true,
                        title: {
                            display: true,
                            text: 'Vendas (R$)',
                            font: { size: 16, weight: 'bold' }
                        },
                        ticks: {
                            font: { size: 14 },
                            callback: v =>
                                Number(v).toLocaleString('pt-BR', {
                                    style: 'currency',
                                    currency: 'BRL'
                                })
                        }
                    },
                    x: {
                        title: {
                            display: true,
                            text: 'Mês / ano',
                            font: { size: 16, weight: 'bold' }
                        },
                        ticks: {
                            font: { size: 14 }
                        }
                    }
                }
            }
        });

        const total = dados
            .filter(d => categoriasSelecionadas.includes(String(d.categoria)))
            .reduce((soma, d) => soma + Number(d.total_vendas), 0);
        const tempoMs = Math.round(performance.now() - inicioConsulta);

        mensagem.textContent = categoriasSelecionadas.length
            ? `${categoriasSelecionadas.length} categoria(s) selecionada(s). Consulta e gráfico: ${tempoMs} ms. Total em vendas entregues: ${total.toLocaleString('pt-BR', {
                style: 'currency',
                currency: 'BRL'
            })}.`
            : categorias.length ? 'Selecione pelo menos uma categoria.' : 'Não há pedidos ENTREGUE no período selecionado.';

    } catch (erro) {
        mensagem.textContent = erro.message;
        console.error('Falha no gráfico de vendas:', erro);
    }
}

function irParaCadastroEnderecoCheckout() {

    const cliente = JSON.parse(localStorage.getItem('clienteLogado'));

    if (!cliente || !cliente.email) {
        alert("Identifique-se antes de cadastrar um endereço.");
        return;
    }

    localStorage.setItem('retornarAoCarrinho', 'true');

    window.location.href =
        `/clientes/consultar?email=${encodeURIComponent(cliente.email)}#novo-endereco`;
}

function erroCuponsCheckout(cupons, total) {
    const lista = Array.from(cupons);
    if (lista.filter(c => c.dataset.tipo === 'PROMOCIONAL').length > 1) {
        return 'É permitido utilizar apenas um cupom promocional.';
    }
    const valores = lista.map(c => Math.round(Number(c.dataset.valor) * 100));
    const soma = valores.reduce((a, b) => a + b, 0);
    if (valores.some(v => soma - v >= Math.round(total * 100))) {
        return 'Há cupom desnecessário selecionado. Retire um dos cupons.';
    }
    return null;
}

async function atualizarResumoCheckout(cupomAlterado = null) {

    const cliente = JSON.parse(localStorage.getItem('clienteLogado'));
    const carrinho = JSON.parse(localStorage.getItem('carrinho')) || [];
    const enderecoId = document.getElementById('endereco-entrega-select')?.value;

    if (!cliente || !cliente.id || carrinho.length === 0 || !enderecoId) {
        window.checkoutCalculado = null;
        return;
    }

    const itens = carrinho.map(item => ({
        id: item.id,
        quantidade: item.quantidade
    }));

    try {

        const resposta = await fetch('/pedidos/calcular', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                enderecoId: Number(enderecoId),
                itens: itens
            })
        });

        const resultado = await resposta.json();

        if (!resposta.ok) {
            console.error(resultado);
            return;
        }

        let cuponsSelecionados = Array.from(document.querySelectorAll('input[name="cupom-checkout"]:checked'));
        const erroCupons = erroCuponsCheckout(cuponsSelecionados, Number(resultado.valorTotal));
        if (erroCupons) {
            if (cupomAlterado && cupomAlterado.checked) {
                cupomAlterado.checked = false;
            }
            cuponsSelecionados = Array.from(document.querySelectorAll('input[name="cupom-checkout"]:checked'));
            while (erroCuponsCheckout(cuponsSelecionados, Number(resultado.valorTotal))) {
                cuponsSelecionados.pop().checked = false;
            }
            alert(erroCupons);
        }
        const valorCupons = cuponsSelecionados.reduce((soma, c) => soma + Math.round(Number(c.dataset.valor) * 100), 0) / 100;

        const totalComDesconto =
            Math.max(0, Number(resultado.valorTotal) - valorCupons);

        const resumo = document.getElementById('resumo-checkout');

        if (resumo) {

            resumo.innerHTML = `
                <div><strong>Produtos:</strong>
                    R$ ${Number(resultado.valorProdutos).toFixed(2)}
                </div>

                <div><strong>Frete:</strong>
                    R$ ${Number(resultado.valorFrete).toFixed(2)}
                </div>

                <div><strong>Cupons:</strong>
                    - R$ ${valorCupons.toFixed(2)}
                </div>

                <hr>

                <div style="font-size:1.2rem;">
                    <strong>Total a pagar:</strong>
                    R$ ${totalComDesconto.toFixed(2)}
                </div>
            `;
        }

        // Guardamos apenas para exibição/uso temporário.
        // O backend continuará sendo responsável pela validação final.
        window.checkoutCalculado = {
            valorProdutos: Number(resultado.valorProdutos),
            valorFrete: Number(resultado.valorFrete),
            valorTotal: Number(resultado.valorTotal),
            valorCupons: valorCupons,
            totalPagar: totalComDesconto
        };

        } catch (erro) {

        console.error("Erro ao calcular checkout:", erro);
    }

} // Fim da função atualizarResumoCheckout()
    
async function salvarEnderecoCheckout(event) {
    event.preventDefault();

    const form = event.currentTarget;
    const botao = form.querySelector('button[type="submit"]');
    const cliente = JSON.parse(localStorage.getItem('clienteLogado'));

    if (!cliente || !cliente.id) {
        alert('Faça login para cadastrar o endereço.');
        return;
    }

    const dados = Object.fromEntries(new FormData(form).entries());

    dados.salvarNoCadastro =
        form.elements['salvarNoCadastro'].checked;

    botao.disabled = true;

    try {
        const resposta = await fetch(
            `/clientes/${cliente.id}/enderecos/checkout`,
            {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json'
                },
                body: JSON.stringify(dados)
            }
        );

        const resultado = await resposta.json();

        if (!resposta.ok) {
            throw new Error(
                resultado.mensagem || 'Erro ao salvar endereço.'
            );
        }

        const lista = document.getElementById(
            'lista-enderecos-checkout'
        );

        const select = document.getElementById(
            'endereco-entrega-select'
        );

        if (!lista || !select) {
            throw new Error(
                'Não foi possível localizar a seleção de endereços.'
            );
        }

        const enderecoTexto = [
            dados.nomeEndereco,
            `${dados.logradouro}, ${dados.numero}`,
            dados.bairro,
            `${dados.cidade}/${dados.estado}`,
            `CEP ${dados.cep}`
        ].join(' - ');

        const opcao = new Option(
            enderecoTexto,
            String(resultado.id)
        );

        select.add(opcao);
        select.value = String(resultado.id);
        localStorage.setItem('enderecoCheckout', String(resultado.id));

        form.reset();

        document.getElementById(
            'novo-endereco-checkout'
        ).open = false;

        if (typeof calcularFreteCheckout === 'function') {
            await calcularFreteCheckout();
        }

        alert('Endereço cadastrado e selecionado para esta compra!');

        } catch (erro) {
        console.error('Erro ao salvar endereço:', erro);
        alert(erro.message);
    } finally {
        botao.disabled = false;
    }
}


document.addEventListener('change', function (event) {

    // Atualiza o resumo quando um cupom é marcado ou desmarcado
    if (event.target.matches('input[name="cupom-checkout"]')) {
        atualizarResumoCheckout(event.target);
    }

    // Atualiza o endereço selecionado e recalcula o pedido
    if (event.target.matches('#endereco-entrega-select')) {
        localStorage.setItem(
            'enderecoCheckout',
            event.target.value
        );

        atualizarResumoCheckout();
    }

});

// =====================================================
// ATUALIZAR VALOR TOTAL DOS CARTÕES SELECIONADOS
// =====================================================

function atualizarValorPagamentoCartoes() {
    let total = 0;

    document.querySelectorAll('input[name="cartao-checkout"]:checked')
        .forEach(checkbox => {
            const campo = document.querySelector(
                `.valor-cartao-checkout[data-cartao-id="${checkbox.value}"]`
            );

            total += Number(campo?.value || 0);
        });

    const campoTotal = document.getElementById('valor-pagamento-cartoes');

    if (campoTotal) {
        campoTotal.value = total.toFixed(2);
    }
}


// =====================================================
// CADASTRAR NOVO CARTÃO DURANTE O CHECKOUT
// =====================================================

async function salvarCartaoCheckout(event) {
    event.preventDefault();

    const cliente = JSON.parse(
        localStorage.getItem("clienteLogado")
    );

    if (!cliente || !cliente.id) {
        alert("Faça login primeiro.");
        return;
    }

    const formulario = document.getElementById("form-cartao-checkout");

    if (!formulario) {
        alert("Formulário de cartão não encontrado.");
        return;
    }

    try {
        const dados = new FormData(formulario);
        if (!dados.has('salvarNoCadastro')) {
            const numeroCartao = dados.get('numeroCartao').replace(/\D/g, '');
            const nomeImpresso = dados.get('nomeImpresso').trim();
            const bandeira = dados.get('bandeira');
            const cvv = dados.get('cvv').trim();
            if (!/^\d{13,19}$/.test(numeroCartao) || !nomeImpresso ||
                !['Visa', 'Mastercard'].includes(bandeira) || !/^\d{3,4}$/.test(cvv)) {
                throw new Error('Confira os dados do cartão.');
            }
            cartoesTemporariosCheckout.set('temporario-' + crypto.randomUUID(),
                {clienteId: cliente.id, numeroCartao, nomeImpresso, bandeira, cvv});
            await carregarCartoesNoCarrinho();
            formulario.reset();
            document.getElementById('novo-cartao-checkout').open = false;
            return;
        }
        const resposta = await fetch(
            `/clientes/${cliente.id}/cartoes/checkout`,
            {
                method: "POST",
                body: dados
            }
        );

        const resultado = await resposta.json();

        if (!resposta.ok || !resultado.sucesso) {
            throw new Error(
                resultado.mensagem || "Erro ao cadastrar cartão."
            );
        }

        // Atualiza a lista de cartões sem sair do carrinho
        await carregarCartoesNoCarrinho();

        // Limpa o formulário
        formulario.reset();

        // Fecha o formulário de cadastro
        const detalhes = document.getElementById(
            "novo-cartao-checkout"
        );

        if (detalhes) {
            detalhes.open = false;
        }

        alert(
            "Cartão cadastrado com sucesso! " +
            "Selecione-o na lista para realizar o pagamento."
        );

    } catch (erro) {
        console.error("Erro ao cadastrar cartão:", erro);

        alert(
            "Não foi possível cadastrar o cartão: " +
            erro.message
        );
    }
}

// Trocas registradas no banco de dados (não usar localStorage).
async function abrirTrocaPedido(pedidoId, clienteId) {
    const area = document.getElementById(`troca-pedido-${pedidoId}`);
    if (!area) return;
    area.textContent = 'Carregando itens...';
    try {
        const r = await fetch(`/pedidos/${pedidoId}/itens`);
        if (!r.ok) throw new Error('Não foi possível consultar os livros do pedido.');
        const itens = await r.json();
        area.replaceChildren();
        const form = document.createElement('form');
        const titulo = document.createElement('p');
        titulo.textContent = 'Informe a quantidade de cada livro que deseja trocar (0 para não trocar):';
        form.append(titulo);
        for (const item of itens) {
            const linha = document.createElement('label');
            linha.style.cssText = 'display:flex;gap:12px;align-items:center;margin:8px 0;';
            const descricao = document.createElement('span');
            descricao.textContent = `${item.titulo} (comprados: ${item.quantidade})`;
            const input = document.createElement('input');
            input.type = 'number'; input.min = '0'; input.max = String(item.quantidade);
            input.step = '1'; input.value = '0'; input.style.width = '80px';
            input.dataset.itemPedidoId = String(item.itemPedidoId);
            linha.append(descricao, input); form.append(linha);
        }
        const enviar = document.createElement('button');
        enviar.type = 'submit'; enviar.textContent = 'Enviar solicitação de troca';
        enviar.style.cssText = 'width:auto;padding:9px 15px;background:#15803d;';
        form.append(enviar);
        form.addEventListener('submit', async (event) => {
            event.preventDefault();
            const selecionados = [];
            for (const input of form.querySelectorAll('input[data-item-pedido-id]')) {
                const quantidade = Number(input.value);
                if (!Number.isInteger(quantidade) || quantidade < 0 || quantidade > Number(input.max)) {
                    alert('Confira as quantidades informadas.'); return;
                }
                if (quantidade > 0) selecionados.push({itemPedidoId:Number(input.dataset.itemPedidoId), quantidade});
            }
            if (!selecionados.length) { alert('Selecione pelo menos um livro.'); return; }
            if (!confirm(`Confirmar solicitação de troca do pedido #${pedidoId}?`)) return;
            enviar.disabled = true;
            try {
                const resposta = await fetch(`/pedidos/${pedidoId}/troca`, {
                    method:'POST', headers:{'Content-Type':'application/json'},
                    body:JSON.stringify({clienteId, itens:selecionados})
                });
                const resultado = await resposta.json();
                if (!resposta.ok || !resultado.sucesso) throw new Error(resultado.mensagem || 'Falha ao solicitar troca.');
                alert('Troca solicitada. O administrador poderá analisar os itens.');
                location.reload();
            } catch (erro) { alert(erro.message); enviar.disabled = false; }
        });
        area.append(form);
    } catch (erro) { area.textContent = erro.message; }
}

async function visualizarItensTrocaAdmin(pedidoId) {
    try {
        const r = await fetch(`/pedidos/${pedidoId}/troca/itens`);
        if (!r.ok) throw new Error('Não foi possível consultar a troca.');
        const itens = await r.json();
        alert(itens.length ? `Itens solicitados para troca no pedido #${pedidoId}:\n` +
            itens.map(i => `${i.titulo}: ${i.quantidade} unidade(s)`).join('\n') :
            'Nenhum item de troca registrado.');
    } catch (erro) { alert(erro.message); }
}
