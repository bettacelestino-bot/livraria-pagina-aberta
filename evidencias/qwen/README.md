# Experimentos anteriores com Qwen

Os arquivos desta pasta registram as métricas e a evolução do treinamento das versões v1 e v2 com Qwen2.5-1.5B-Instruct e LoRA. As métricas são de treinamento.

## Como conferir o treinamento

- [v1](../../livraria_lora/) reúne as configurações LoRA e do tokenizer, as métricas e o histórico por passo. O adaptador v1 ficou local porque o corpus exato usado nessa execução não pôde ser confirmado.
- [v2](../../livraria_lora_v2/) reúne os mesmos tipos de configuração e registros, o adaptador em SafeTensors e o dataset revisado. O registro indica 14 exemplos, três épocas e 42 passos. Onze exemplos vieram de históricos simulados e três de feedback revisado. O dataset contém títulos, autores, categorias e preferências de leitura sem identificadores de clientes, contatos ou dados de pagamento.
- [Preparação do dataset](../../atualizar_dataset.py) é o script original que reúne dados do catálogo, vendas e feedback revisado. O script que executou o ajuste fino não foi localizado nesta cópia. Os relatórios agregados em [treinamento_dados](../../treinamento_dados/) preservam a evolução da preparação sem os CSVs de clientes, vendas e feedback.

O SHA-256 do corpus v2 corresponde ao registro local do treino. A regra em `.gitattributes` preserva os bytes do arquivo durante o checkout e o envio.

| Arquivo v2 | SHA-256 |
| --- | --- |
| `dataset_treinamento.jsonl` | `298c1dc5ec5fc89615238fa06609862cc0a2847587e3e46b3f4e276ffdef476d` |
| `adapter_model.safetensors` | `3061a123b603a2f39504feca13d75303e8235c703131b5443eb6a465c8b53f16` |

```powershell
Get-FileHash livraria_lora_v2/dataset_treinamento.jsonl,livraria_lora_v2/adapter_model.safetensors -Algorithm SHA256
```

O adaptador é um complemento do modelo base, com rank 16, alfa 32 e projeções `q_proj`, `k_proj`, `v_proj` e `o_proj`. Para carregar a v2 com PEFT em outro ambiente, obtenha o modelo base e o tokenizer de `Qwen/Qwen2.5-1.5B-Instruct` e aponte o PEFT para `livraria_lora_v2/`. Os vocabulários completos e os GGUF ficaram locais. Os `Modelfile` documentam a configuração histórica do Ollama.

Veja o [relatório da migração](../../RELATORIO_CHATBOT_OPENAI.md) para o contexto dos experimentos com Ollama e da adoção da OpenAI.
