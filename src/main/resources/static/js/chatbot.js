const $=id=>document.getElementById(id);const status=t=>$('status').textContent=t;
async function api(path, data) {
    const r = await fetch('/api/chatbot/' + path, data === undefined ? {} : {
        method: 'POST',
        headers: {'Content-Type': 'application/json; charset=UTF-8'},
        body: JSON.stringify(data)
    });
    if (!r.ok) {
        const erro = await r.json().catch(() => null);
        throw Error(erro?.mensagem || 'Falha na operação. Tente novamente.');
    }
    const texto = await r.text();
    return texto ? JSON.parse(texto) : null;
}
try{$('email').value=JSON.parse(localStorage.getItem('clienteLogado')||'{}').email||'';}catch(e){}
$('login').onsubmit=async e=>{e.preventDefault();try{const r=await api('login',{email:$('email').value});$('nome').textContent='Olá, '+r.nome;$('preferencias').value=(await api('preferencias')).preferencias;$('chat').hidden=false;$('auth').hidden=true;status('');}catch(e){status(e.message);}};
$('sair').onclick=async()=>{try{await api('sair',{});location.reload();}catch(e){status(e.message);}};
$('prefs').onsubmit=async e=>{e.preventDefault();try{await api('preferencias',{preferencias:$('preferencias').value});status('Preferências salvas.');}catch(e){status(e.message);}};
function msg(t,user){const d=document.createElement('div');d.className='msg'+(user?' user':'');d.textContent=t;$('mensagens').append(d);d.scrollIntoView({block:'nearest'});return d;}
$('perguntar').onsubmit=async e=>{e.preventDefault();const p=$('pergunta').value.trim();if(!p)return;msg(p,true);$('pergunta').value='';$('enviar').disabled=true;status('Consultando catálogo e gerando resposta...');try{const r=await api('pergunta',{pergunta:p});const d=msg(r.resposta,false);const area=document.createElement('div');d.append(area);for(const [label,util] of [['Útil',true],['Não útil',false]]){const b=document.createElement('button');b.textContent=label;b.onclick=async()=>{try{await api('feedback/'+r.id,{util});area.textContent='Avaliação registrada: '+label;}catch(e){status(e.message);}};area.append(b);}status('');}catch(e){status(e.message);}finally{$('enviar').disabled=false;}};
if ($('email').value) $('login').requestSubmit();
