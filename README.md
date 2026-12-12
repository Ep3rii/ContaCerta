<div align="center">

<img src="docs/imagens/logo.svg" width="112" alt="Logo do ContaCerta">

# ContaCerta

**Suas finanças no celular, sem conta, sem anúncios e sem internet.**

App Android gratuito para registrar gastos, acompanhar contas e seguir a regra 50/30/20.

[![Versão](https://img.shields.io/github/v/release/Ep3rii/ContaCerta?label=vers%C3%A3o&color=0b7d3e)](https://github.com/Ep3rii/ContaCerta/releases)
[![CI](https://github.com/Ep3rii/ContaCerta/actions/workflows/ci.yml/badge.svg)](https://github.com/Ep3rii/ContaCerta/actions/workflows/ci.yml)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3ddc84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7f52ff?logo=kotlin&logoColor=white)
![Permissão de internet: nenhuma](https://img.shields.io/badge/permiss%C3%A3o%20de%20internet-nenhuma-0b2545)
[![Licença: PolyForm Noncommercial](https://img.shields.io/badge/licen%C3%A7a-PolyForm%20Noncommercial-f5a524)](LICENSE.md)

[**Baixar o APK**](https://github.com/Ep3rii/ContaCerta/releases/latest) ·
[Página do app](https://ep3rii.github.io/ContaCerta/) ·
[Guias de uso](docs/guias/README.md) ·
[Perguntas frequentes](docs/perguntas-frequentes.md) ·
[Roadmap](docs/roadmap.md) ·
[Pendências e decisões](pendencias.md) ·
[Documentação](docs/README.md)

</div>

| Início | Regra 50/30/20 | Relatórios | Contas |
| :---: | :---: | :---: | :---: |
| <img src="app/src/test/screenshots/inicio_escuro.png" width="200" alt="Início: saldo total, ações rápidas, regra 50/30/20 e últimos lançamentos"> | <img src="app/src/test/screenshots/regra_503020_escuro.png" width="200" alt="Regra 50/30/20: rosca com a renda em cada faixa e a meta de cada uma"> | <img src="docs/imagens/relatorios.png" width="200" alt="Relatórios: receitas, despesas, gráfico do período e maiores categorias"> | <img src="app/src/test/screenshots/contas_escuro.png" width="200" alt="Contas: saldo de cada conta, transferência e sincronização"> |

<sub>Imagens geradas pelos testes do próprio app, com dados fictícios. Mais telas nos [guias](docs/guias/README.md).</sub>

> [!NOTE]
> O ContaCerta está pronto para uso e chega em breve à **Google Play**, de graça. Enquanto isso, instale pelo APK da
> [versão mais recente](https://github.com/Ep3rii/ContaCerta/releases/latest). Cada versão explica o que mudou nas
> [notas de versão](docs/notas-de-versao/). Atualizar mantém seus dados.

## Por que usar

- **Seus dados são seus.** Ficam no aparelho, em um banco criptografado. O app nem tem permissão para acessar a internet.
- **Registro rápido.** Ele lembra a categoria do que você já lançou e repete as contas do mês.
- **Responde à pergunta certa.** Mostra se você gastou dentro do que podia, e não só quanto gastou.
- **Sem recomeçar do zero.** Importa sua planilha e exporta tudo quando você quiser.

## O que ele faz

| | Funcionalidade | Guia |
| :---: | --- | --- |
| 💸 | Entradas, saídas e transferências, com forma de transação, parcelas, cartão de crédito, repetição mensal (sem fim ou por N meses) e desfazer ao salvar e ao excluir | [Lançamentos](docs/guias/lancamentos.md) |
| 📊 | Receitas e despesas por semana, mês, ano ou datas escolhidas, com gráfico, comparação com o período anterior, maiores gastos, médias e compromissos futuros; relatório completo em PDF ou planilha; resumo de qualquer mês no Início | [Relatórios](docs/guias/visao-geral.md) |
| 🎯 | Regra 50/30/20 por categoria, dentro de Relatórios, com nomes e metas ajustáveis e alertas; guardar na poupança conta como Futuro | [Regra 50/30/20](docs/guias/regra-50-30-20.md) |
| 💳 | Cartão de crédito com faturas, pagamento total ou parcial e compras parceladas | [Contas e categorias](docs/guias/contas-e-cadastros.md) |
| 🏦 | Saldo de cada conta, extrato por banco com o saldo atual, categorias de entrada e de saída e subcategorias do seu jeito | [Contas e categorias](docs/guias/contas-e-cadastros.md) |
| 🔎 | Busca sem acentos, filtros combinados e totais do que foi encontrado | [Busca e filtros](docs/guias/consulta-e-filtros.md) |
| 📄 | Importar `.xlsx`, `.xls` e `.csv` do app, de bancos e de outros apps, em português ou inglês, com ajuste das colunas e revisão antes de gravar; exportar CSV e XLSX | [Planilhas](docs/guias/importacao-e-exportacao.md) |
| ☁️ | Vários aparelhos por um arquivo cifrado no seu Google Drive ou em outro serviço, automaticamente | [Sincronização](docs/guias/sincronizacao-por-arquivo.md) |
| 🔒 | Bloqueio por biometria, valores ocultos, backup com senha e recuperação de lançamentos excluídos | [Segurança e backup](docs/guias/seguranca-e-backup.md) |
| 📱 | Funciona em celular pequeno, celular deitado e tablet, e com a fonte do sistema ampliada até 200% | [Lançamentos](docs/guias/lancamentos.md) |

## Instalar

1. No celular (Android 8.0 ou mais novo), abra [Releases](https://github.com/Ep3rii/ContaCerta/releases) e baixe o
   arquivo `ContaCerta-vX.Y.Z.apk` mais recente.
2. Abra o arquivo e, quando o Android pedir, permita instalar apps desta origem.
3. Escolha **Usar lista sugerida** (você marca quais dos 10 bancos mais usados usa; 10 categorias vêm prontas para editar) ou
   **Começar vazio**.

Para atualizar, instale a versão nova por cima, **sem desinstalar**. Dúvidas? Veja as
[perguntas frequentes](docs/perguntas-frequentes.md).

## Privacidade

| O que | Como |
| --- | --- |
| Internet | O app não pede essa permissão: o Android bloqueia qualquer conexão |
| Banco de dados | Criptografado com SQLCipher; a chave é protegida pelo Android Keystore |
| Sincronização | Opcional. O arquivo é cifrado com a sua senha antes de ir para o serviço que você escolheu |
| Anúncios e rastreamento | Nenhum |

Texto completo: [política de privacidade](https://ep3rii.github.io/ContaCerta/privacidade/). Como isso foi conferido:
[verificação de privacidade](docs/guias/privacidade.md). Encontrou uma falha? Siga a
[política de segurança](SECURITY.md).

## Para desenvolvedores

Kotlin, Jetpack Compose, Hilt e Room, em três módulos: `domain` (regras puras), `data` (banco e arquivos) e `app`
(telas).

```bash
git clone https://github.com/Ep3rii/ContaCerta.git
cd ContaCerta
cp local.properties.example local.properties   # ajuste o sdk.dir
./gradlew assembleDebug                         # app/build/outputs/apk/debug/app-debug.apk
```

| Quero… | Documento |
| --- | --- |
| Preparar o ambiente e rodar os testes | [Desenvolvimento](docs/desenvolvimento.md) |
| Entender como o código se organiza | [Arquitetura](docs/arquitetura.md) |
| Saber por que algo foi decidido | [Decisões de arquitetura](docs/README.md#decisões-de-arquitetura) |
| Propor ou fazer uma mudança | [Como contribuir](CONTRIBUTING.md) |
| Ver o que mudou em cada versão | [Notas de versão](docs/notas-de-versao/) e [changelog](CHANGELOG.md) |
| Ver o que vem a seguir | [Roadmap](docs/roadmap.md) |
| Saber o estado atual e o que já deu certo ou errado | [Pendências e decisões](pendencias.md) |

## Participe

- **Algo não funciona?** [Relate o problema](https://github.com/Ep3rii/ContaCerta/issues/new?template=bug.yml), sem
  valores reais.
- **Tem uma ideia?** [Sugira uma funcionalidade](https://github.com/Ep3rii/ContaCerta/issues/new?template=feature.yml).

## Licença

O ContaCerta é gratuito e está sob a [PolyForm Noncommercial 1.0.0](LICENSE.md). O código é aberto para leitura e você
pode estudar, usar e modificar para fins pessoais e não comerciais, mantendo o aviso de copyright. Vender o app ou o
código, ou usá-lo num produto ou serviço comercial, depende de autorização do mantenedor. A versão oficial é a publicada
por Ep3rii, aqui e na Google Play.

As bibliotecas usadas pelo app mantêm as próprias licenças (Apache 2.0, BSD, MIT e SIL Open Font License 1.1).
