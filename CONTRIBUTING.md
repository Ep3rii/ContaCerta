# Como contribuir

Obrigado pelo interesse no ContaCerta! Relatos de problemas e ideias ajudam tanto quanto código.

| Quero… | Faça assim |
| --- | --- |
| Relatar um problema | [Abra um relato](https://github.com/Ep3rii/ContaCerta/issues/new?template=bug.yml), sem dados financeiros reais |
| Sugerir algo | [Abra uma sugestão](https://github.com/Ep3rii/ContaCerta/issues/new?template=feature.yml) contando o problema que ela resolve |
| Relatar uma falha de segurança | Siga a [política de segurança](SECURITY.md); não abra uma issue pública |
| Enviar código | Combine antes em uma issue e siga os passos abaixo |

O projeto ainda não tem licença definida. Por isso, combine com o mantenedor antes de enviar código.

## Passo a passo

1. [Prepare o ambiente](docs/desenvolvimento.md) e conheça a [arquitetura](docs/arquitetura.md).
2. Crie uma branch a partir da `main`: `feat/nome`, `fix/nome` ou `docs/nome`.
3. Escreva primeiro o teste que falha e depois o código.
4. Atualize a documentação no mesmo PR. Se a mudança for visível, inclua as imagens das telas.
5. Rode a [verificação completa](docs/desenvolvimento.md#comandos).
6. Abra o PR com o título no formato abaixo. Ele entra por squash, depois do CI verde.

### Título do PR e commits

Usamos [Conventional Commits](https://www.conventionalcommits.org/pt-br/), em português e com letra minúscula. O título
vira a linha do [changelog](CHANGELOG.md).

```text
feat: adicionar filtro por faixa da regra
fix: corrigir arredondamento no total de saídas
docs: explicar a importação de planilhas
```

## Regras que não mudam

O texto completo está na [constituição](.specify/memory/constitution.md).

1. **Dinheiro em centavos** (`Long`), nunca `Double` ou `Float`.
2. **Testes primeiro**, com pelo menos 90% de cobertura no domínio e 70% no total.
3. **Domínio puro**: cálculos não dependem de Android, Room ou Compose.
4. **Tudo funciona sem internet**, e nenhum dado da pessoa vai para logs ou terceiros.
5. **Português e acessibilidade**: textos em `strings.xml`, TalkBack, contraste e toques de pelo menos 48 dp.
6. **Código limpo**: até 300 linhas e um tipo por arquivo; telas só montam peças de `ui/components`.
7. **Atualizar não pode apagar dados**: mudança no banco exige migração testada.

## Funcionalidades novas

Nenhuma funcionalidade começa pelo código. O projeto usa o [GitHub Spec Kit](https://github.com/github/spec-kit):

| Etapa | Comando | Resultado |
| --- | --- | --- |
| Especificar | `/speckit-specify` | `spec.md`: o quê e por quê |
| Esclarecer (opcional) | `/speckit-clarify` | Dúvidas respondidas na spec |
| Planejar | `/speckit-plan` | `plan.md`: como |
| Dividir | `/speckit-tasks` | `tasks.md`: tarefas pequenas |
| Implementar | `/speckit-implement` | Código e testes |

As specs ficam em [`specs/`](specs), e a ordem de entrega, no [roadmap](docs/roadmap.md). Decisões difíceis de reverter
viram um registro em [`docs/adr/`](docs/adr), com contexto, decisão, alternativas e consequências.
