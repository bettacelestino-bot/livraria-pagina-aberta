import csv
import json
import hashlib
from collections import defaultdict, Counter
from datetime import datetime
from pathlib import Path
import pyodbc

BASE = Path(__file__).resolve().parent
OUT = BASE / 'treinamento_dados' / datetime.now().strftime('%Y%m%d_%H%M%S_%f')
CONEXAO = r'DRIVER={ODBC Driver 18 for SQL Server};SERVER=localhost\SQLEXPRESS;DATABASE=sistema_livraria;Trusted_Connection=yes;TrustServerCertificate=yes;'
SYSTEM = 'Você é o assistente literário da Livraria Página Aberta. Recomende apenas livros do catálogo disponível, respeitando preferências e evitando repetir compras.'

def consultar(conn, sql):
    cur = conn.cursor().execute(sql)
    cols = [c[0] for c in cur.description]
    return [dict(zip(cols, row)) for row in cur.fetchall()]

def salvar_csv(nome, rows, campos):
    with (OUT / nome).open('w', encoding='utf-8-sig', newline='') as f:
        w = csv.DictWriter(f, fieldnames=campos, delimiter=';')
        w.writeheader()
        w.writerows(rows)

def exemplo(pergunta, resposta, origem):
    return {'messages': [{'role':'system','content':SYSTEM}, {'role':'user','content':pergunta}, {'role':'assistant','content':resposta}], 'origem':origem}

def main():
    conn = pyodbc.connect(CONEXAO, timeout=10)
    try:
        vendas = consultar(conn, '''SELECT p.cliente_id,p.id AS pedido_id,p.data_pedido,l.id AS livro_id,l.titulo,l.autor,l.categoria,i.quantidade FROM dbo.pedidos p JOIN dbo.itens_pedido i ON i.pedido_id=p.id JOIN dbo.livros l ON l.id=i.livro_id WHERE p.status='ENTREGUE' ORDER BY p.cliente_id,p.data_pedido,p.id,i.id''')
        feedback = consultar(conn, '''SELECT id,cliente_id,contexto,pergunta,resposta,util FROM dbo.chatbot_interacoes WHERE util IS NOT NULL ORDER BY id''')
        catalogo = consultar(conn, '''SELECT l.id AS livro_id,l.titulo,l.autor,l.categoria,l.preco,COALESCE(e.quantidade,0) AS estoque FROM dbo.livros l LEFT JOIN (SELECT livro_id,SUM(quantidade) AS quantidade FROM dbo.estoques GROUP BY livro_id) e ON e.livro_id=l.id ORDER BY l.id''')
    finally:
        conn.close()
    OUT.mkdir(parents=True)
    salvar_csv('vendas_treinamento.csv', vendas, ['cliente_id','pedido_id','data_pedido','livro_id','titulo','autor','categoria','quantidade'])
    salvar_csv('feedback_treinamento.csv', feedback, ['id','cliente_id','contexto','pergunta','resposta','util'])
    salvar_csv('catalogo_treinamento.csv', catalogo, ['livro_id','titulo','autor','categoria','preco','estoque'])
    historicos = defaultdict(list)
    for v in vendas:
        historicos[v['cliente_id']].append(v)
    disponiveis = [l for l in catalogo if l['estoque'] > 0]
    dados = []
    for compras in historicos.values():
        ids = {v['livro_id'] for v in compras}
        categorias = Counter()
        for v in compras:
            if v['categoria']:
                categorias[v['categoria']] += int(v['quantidade'])
        candidatos = [l for l in disponiveis if l['livro_id'] not in ids and l['categoria'] in categorias]
        candidatos.sort(key=lambda l: (-categorias[l['categoria']], l['livro_id']))
        if not candidatos:
            continue
        historico = '; '.join(sorted({str(v['titulo']) for v in compras}))
        lista = '; '.join(f"{l['titulo']} ({l['categoria']})" for l in candidatos)
        pergunta = f'Histórico de compras: {historico}. Categorias compradas: {", ".join(categorias)}. Catálogo disponível das categorias: {lista}. Recomende até três livros ainda não comprados.'
        resposta = 'Considerando seu histórico de compras, recomendo: ' + '; '.join(f"{l['titulo']} – {l['autor']}, da categoria {l['categoria']}" for l in candidatos[:3]) + '.'
        dados.append(exemplo(pergunta, resposta, 'vendas_regra_heuristica'))
    # Feedback livre exige revisão humana para evitar ensinar erros ou dados pessoais.
    # Arquivo opcional: feedback_revisado.jsonl, com id, pergunta e resposta_corrigida.
    revisados = BASE / 'feedback_revisado.jsonl'
    por_id = {f['id']: f for f in feedback}
    incorporados = set()
    if revisados.exists():
        for linha in revisados.read_text(encoding='utf-8-sig').splitlines():
            if not linha.strip():
                continue
            r = json.loads(linha)
            fid = int(r['id'])
            if fid not in por_id or fid in incorporados:
                raise ValueError(f'Feedback inexistente ou duplicado: {fid}')
            pergunta = r['pergunta'].strip()
            resposta = r['resposta_corrigida'].strip()
            if not pergunta or not resposta:
                raise ValueError(f'Feedback revisado vazio: {fid}')
            origem = 'feedback_positivo_revisado' if por_id[fid]['util'] else 'feedback_negativo_corrigido'
            dados.append(exemplo(pergunta, resposta, origem))
            incorporados.add(fid)
    pendentes = [f for f in feedback if f['id'] not in incorporados]
    salvar_csv('feedback_pendente_revisao.csv', pendentes, ['id','cliente_id','contexto','pergunta','resposta','util'])
    if not dados:
        raise ValueError('Nenhum exemplo de treinamento gerado.')
    # Remove exemplos idênticos sem alterar a ordem.
    unicos = {}
    for d in dados:
        chave = json.dumps(d['messages'], ensure_ascii=False, sort_keys=True)
        unicos.setdefault(chave, d)
    dados = list(unicos.values())
    arquivo = OUT / 'dataset_treinamento.jsonl'
    with arquivo.open('w', encoding='utf-8') as f:
        for d in dados:
            f.write(json.dumps(d, ensure_ascii=False) + '\n')
    relatorio = {'data': datetime.now().isoformat(), 'linhas_vendas':len(vendas), 'clientes_com_vendas':len(historicos), 'livros_catalogo':len(catalogo), 'feedback_positivo':sum(bool(f['util']) for f in feedback), 'feedback_negativo':sum(not f['util'] for f in feedback), 'feedback_revisado_ids':sorted(incorporados), 'feedback_pendente_ids':[f['id'] for f in pendentes], 'exemplos_total':len(dados), 'exemplos_por_origem':dict(Counter(d['origem'] for d in dados)), 'sha256_dataset':hashlib.sha256(arquivo.read_bytes()).hexdigest()}
    (OUT / 'relatorio_dataset.json').write_text(json.dumps(relatorio, ensure_ascii=False, indent=2), encoding='utf-8')
    print(json.dumps(relatorio, ensure_ascii=False, indent=2))
    print('Arquivos gerados em:', OUT)
    print('Dataset:', arquivo)

if __name__ == '__main__':
    main()
