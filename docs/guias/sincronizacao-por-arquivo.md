# Sincronização por arquivo na sua nuvem

[← Todos os guias](README.md)

<img src="../../app/src/test/screenshots/sync_ligada.png" width="260" alt="Tela: Sincronização ligada">

Guia da [spec 002](../../specs/002-sync-arquivo-nuvem/spec.md): usar os mesmos dados em mais de um aparelho, por um arquivo
cifrado no serviço que você já usa.

## Criar o arquivo

Em **Mais → Sincronização → Criar arquivo de sincronização**:
1. Crie uma senha de pelo menos 8 caracteres. **Ela não pode ser recuperada.**
2. Escolha onde salvar: Google Drive, OneDrive, Dropbox ou outro serviço instalado.

O app grava todos os dados cifrados, lê de volta para conferir e passa a sincronizar sozinho.

## Quando sincroniza

| Quando | O que acontece |
| --- | --- |
| Ao abrir o app | Busca as novidades e envia as suas |
| Depois de uma alteração | Envia alguns segundos depois |
| Com o app aberto | Confere as novidades a cada 45 segundos |
| Ao sair do app e em segundo plano | Envia o que faltou e confere cerca de uma vez por hora |
| Ao tocar em **Sincronizar agora** | Na hora |

O Android pode adiar o trabalho em segundo plano para poupar bateria. Quanto tempo leva para aparecer no outro aparelho
depende também do serviço escolhido.

## Situações

| Situação | O que significa | O que fazer |
| --- | --- | --- |
| **Sincronizado** | Tudo em dia | Nada |
| **Sincronizando…** | O arquivo está sendo lido ou gravado | Nada |
| **Pendente** | Há dados que ainda não foram para o arquivo, por exemplo sem internet | Nada: o app tenta de novo sozinho |
| **Precisa de atenção** | O arquivo sumiu, foi danificado ou a senha mudou em outro aparelho | Siga os botões da tela |

Nenhum problema apaga dados do aparelho. Se precisar de você, ou depois de 7 dias sem sincronizar, o **Início** mostra um
aviso.

## Proteção dos seus lançamentos

- **Os dados são somados, não substituídos.** Cada aparelho acrescenta o que falta; no mesmo registro vale a última ação,
  seja editar, excluir ou restaurar.
- **Muitas exclusões de uma vez.** Se o arquivo fosse apagar 5 ou mais lançamentos que sejam pelo menos um quarto do total,
  nada é apagado: você escolhe entre **Manter os lançamentos** e **Apagar aqui também**.
- **Versão do arquivo.** Uma versão antiga do app não lê nem grava um arquivo mais novo. Atualize todos os aparelhos.
- **Algo sumiu?** Use [Recuperar lançamentos excluídos](seguranca-e-backup.md#recuperar-lançamentos-excluídos).

## Trocar ou desligar

- **Trocar de arquivo**: cria outro ou usa um que já existe. O anterior continua no serviço.
- **Trocar a senha**: os outros aparelhos pedem a senha nova na próxima sincronização.
- **Desligar**: você escolhe entre manter o arquivo e apagá-lo do serviço. Os dados do aparelho sempre ficam.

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
- O arquivo é um backup `.contacerta` no formato 4: dados comprimidos (gzip) e depois cifrados, sem contagens no
  manifesto. A chave derivada da senha fica no aparelho, cifrada pelo Keystore; a senha não é guardada.
- Para juntar os dados, o conteúdo do arquivo é carregado em `RemotoEmMemoria` e passa pelo `SyncEngine`, numa
  transação só. Depois o banco é gravado no arquivo. Arquivo ilegível nunca é sobrescrito.
- O app não tem permissão de internet: quem envia e baixa o arquivo é o app do serviço.
- O arquivo só é gravado quando o aparelho tem algo que falta nele; com a data do arquivo igual e nada alterado, ele nem é
  baixado. Os gatilhos ficam em `SincronizacaoAutomatica` e `SincronizacaoWorker`.
- Cadastros que passam a ter o mesmo nome em aparelhos diferentes são unidos (`MesclaPorNome`), e quem ainda apontava para
  o que saiu é corrigido (`ReparoDeReferenciasDao`).
- `RelogioDeGravacao` nunca volta atrás: um aparelho com a hora atrasada não perde as próprias edições.
- Testes: `PerdaDeDadosTest`, `NomesRepetidosTest`, `SincronizacaoArquivoTest`, `LigarAparelhoTest`, `ConvergenciaArquivoTest` (100 ciclos com dois aparelhos) e `SincronizacaoScreenshotTest`.
