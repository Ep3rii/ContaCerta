# Plan: importar planilhas em outros formatos (nível 1)

- `SinonimosColunas`: nomes em português e inglês por campo; `CampoPlanilha` ganha VALOR e TIPO.
- `MapeamentoColunas`: reconhece com os sinônimos, guarda se o cabeçalho é inglês e diz se a aba é utilizável.
- `DetectorDeCabecalho`: lê as 20 primeiras linhas e mais 10 de amostra, acha o cabeçalho, a coluna de data pelo
  conteúdo e a ordem da data (`OrdemData`).
- `DataFlexivel` e `ValorFlexivel`: interpretam datas e valores dos dois idiomas; `SentidoDoValor` lê D/C e Tipo.
- `ParserLinha` separa a coluna de valor única em entrada e saída. `LeituraArquivo` usa o detector.
- Testes em `domain` com planilhas de exemplo de bancos (cabeçalhos inventados, sem dados reais).
