# Feature Specification: código limpo

**Created**: 2026-12-08 · **Status**: concluída (v0.16.1)

**Input**: "Aplique rigorosamente uma política de Clean Code neste projeto", com 13 regras, hoje no Princípio VIII da
[constituição](../../.specify/memory/constitution.md).

## User Scenarios & Testing

1. **Given** um arquivo novo com mais de 300 linhas ou mais de um tipo de primeiro nível, **When** o build roda o
   detekt, **Then** ele falha e mostra o arquivo.
2. **Given** um arquivo da lista de pendentes que passou a cumprir a regra, **Then** o build pede para tirá-lo da lista.
3. **Given** qualquer PR desta spec, **Then** o app se comporta como antes, e os dados da pessoa não mudam.

## Requirements

- **FR-001**: A lista de pendentes MUST só diminuir, até ficar vazia.
- **FR-002**: Mover código MUST NOT mudar nomes gravados: tabelas, colunas, chaves de preferências, formatos de backup
  e de sincronização.
- **FR-003**: Erros MUST dizer o que falhou, o recebido (quando seguro) e o esperado.
- **FR-004**: Logs MUST ter nome de evento e campos `chave=valor`, sem dados da pessoa. A versão publicada continua
  descartando textos livres.

## Success Criteria

- **SC-001**: Nenhum arquivo pendente.
- **SC-002**: Nenhum teste removido; screenshots iguais.
