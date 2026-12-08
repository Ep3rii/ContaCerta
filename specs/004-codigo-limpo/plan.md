# Plan: código limpo

- **Verificação**: tarefa Gradle `verificarCodigoLimpo` ([codigo-limpo.gradle.kts](../../gradle/codigo-limpo.gradle.kts)),
  executada junto com o detekt, que já está no CI. Sem biblioteca nova.
- **Aninhamento**: `NestedBlockDepth` do detekt acusa o terceiro nível.
- **Mover antes de mudar**: primeiro separar tipos em arquivos, no mesmo pacote e sem alterar a lógica; depois dividir
  os arquivos grandes; por último, erros e logs, com testes antes.
- **Risco**: o Room guarda esquemas em `data/schemas`; se algum mudar ao mover uma entidade, o PR está errado.
