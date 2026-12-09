# Sincronização por arquivo na sua nuvem

[← Todos os guias](README.md)

<img src="../../app/src/test/screenshots/sync_ligada.png" width="260" alt="Tela: Sincronização ligada">

Guia da [spec 002](../../specs/002-sync-arquivo-nuvem/spec.md), entregue em fatias. **Nesta versão** o app cria o
arquivo, liga outros aparelhos a ele e o atualiza a pedido; sincronizar sozinho vem depois.

## Criar o arquivo

Em **Mais → Sincronização → Criar arquivo de sincronização**:
1. Crie uma senha de pelo menos 8 caracteres. **Ela não pode ser recuperada.**
2. Escolha onde salvar: Google Drive, OneDrive, Dropbox ou outro serviço instalado.

O app grava todos os dados cifrados, lê de volta para conferir e mostra o serviço, o nome do arquivo e a hora.
Em **Atualizar arquivo agora**, o app junta as novidades do arquivo e grava as deste aparelho. **Desligar** mantém os dados no aparelho e o
arquivo na nuvem.

O arquivo também pode ser aberto em **Segurança e backup → Restaurar backup**, com a mesma senha.

## Ligar outro aparelho

1. Instale o ContaCerta e, na primeira abertura, escolha começar vazio.
2. Em **Mais → Sincronização**, toque em **Já tenho um arquivo** e escolha o arquivo na sua nuvem.
3. Digite a senha criada no primeiro aparelho.

Se o aparelho já tinha dados, os dois lados são juntados: cadastros com o mesmo nome viram um só, e no mesmo
registro vale a alteração mais recente. Lançamentos digitados à mão nos dois aparelhos ficam repetidos, porque o
app não tem como saber se são o mesmo gasto. Com a senha errada ou um arquivo desconhecido, nada muda. Um backup
comum não serve aqui: abra-o em **Restaurar backup**.

## Serviços testados

| Serviço | Resultado |
| --- | --- |
| Google Drive | Aprovado em 2026-12-08 (Android 17): mantém o acesso, grava em segundo plano, envia ao site e recebe em menos de 1 minuto uma versão enviada pelo computador |
| OneDrive, Dropbox | Ainda não testados |

## Para desenvolvedores

- `data/.../arquivonuvem/`: `SincronizacaoArquivo`, `ArquivoSaf` (Storage Access Framework) e `VinculoCifrado`.
- O arquivo é um backup `.contacerta` no formato 2: dados comprimidos (gzip) e depois cifrados, sem contagens no
  manifesto. A chave derivada da senha fica no aparelho, cifrada pelo Keystore; a senha não é guardada.
- Para juntar os dados, o conteúdo do arquivo é carregado em `RemotoEmMemoria` e passa pelo `SyncEngine`, numa
  transação só. Depois o banco é gravado no arquivo. Arquivo ilegível nunca é sobrescrito.
- O app não tem permissão de internet: quem envia e baixa o arquivo é o app do serviço.
- Testes: `SincronizacaoArquivoTest`, `LigarAparelhoTest`, `ConvergenciaArquivoTest` (100 ciclos com dois aparelhos) e `SincronizacaoScreenshotTest`.
