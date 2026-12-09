# Documentação do ContaCerta

Escolha por onde começar:

| Você quer… | Comece por |
| --- | --- |
| Usar o app | [Guias de uso](guias/README.md) |
| Tirar uma dúvida rápida | [Perguntas frequentes](perguntas-frequentes.md) |
| Rodar o projeto | [Desenvolvimento](desenvolvimento.md) |
| Entender o código | [Arquitetura](arquitetura.md) |
| Contribuir | [Como contribuir](../CONTRIBUTING.md) |
| Saber o que vem a seguir | [Roadmap](roadmap.md) |
| Ver o estado atual e o histórico de decisões | [Pendências e decisões](../pendencias.md) |

## Guias de uso

- [Primeira abertura e lançamentos](guias/lancamentos.md)
- [Início e relatórios](guias/visao-geral.md)
- [Busca e filtros](guias/consulta-e-filtros.md)
- [Contas e categorias](guias/contas-e-cadastros.md)
- [Regra 50/30/20 e alertas](guias/regra-50-30-20.md)
- [Importar e exportar planilhas](guias/importacao-e-exportacao.md)
- [Sincronização por arquivo](guias/sincronizacao-por-arquivo.md)
- [Segurança, backup e apagar dados](guias/seguranca-e-backup.md)
- [Privacidade](guias/privacidade.md)

## Especificações

Toda funcionalidade nasce de uma especificação.

| Spec | Assunto |
| --- | --- |
| [001](../specs/001-controle-financas-pessoais/spec.md) | Controle de finanças pessoais: a base do app |
| [002](../specs/002-sync-arquivo-nuvem/spec.md) | Sincronização por arquivo na nuvem da própria pessoa |
| [003](../specs/003-visual-novo/spec.md) | Visual novo |
| [004](../specs/004-codigo-limpo/spec.md) | Código limpo |
| [005](../specs/005-categorias-e-regra/spec.md) | Categorias ligadas à regra 50/30/20 e elementos visuais em peças |

As regras que valem para todas estão na [constituição](../.specify/memory/constitution.md).

## Decisões de arquitetura

- [0001: Android nativo com Kotlin e Compose](adr/0001-android-nativo-kotlin-compose.md)
- [0002: dados no aparelho, com sincronização](adr/0002-dados-locais-com-sincronizacao.md)
- [0003: leitura e escrita de planilhas](adr/0003-leitura-escrita-de-planilhas.md)
- [0004: criptografia e backup](adr/0004-criptografia-e-backup.md)

## Processo

- [Automação do GitHub](processo/automacao-github.md): do push ao merge
- [Releases](processo/releases-e-deploy.md): como uma versão nasce e chega ao celular
- [Etapas automáticas do Spec Kit](processo/etapas-automaticas.md)
- [Protótipo de referência](referencia/README.md): de onde vieram os cálculos e onde o app difere dele
- [Política de segurança](../SECURITY.md)
