# Sincronização por arquivo na sua nuvem

Guia da [spec 002](../../specs/002-sync-arquivo-nuvem/spec.md), entregue em fatias. **Nesta versão** o app cria e
atualiza o arquivo; ligar outro aparelho e sincronizar sozinho vêm depois.

## Criar o arquivo

Em **Mais → Sincronização → Criar arquivo de sincronização**:
1. Crie uma senha de pelo menos 8 caracteres. **Ela não pode ser recuperada.**
2. Escolha onde salvar: Google Drive, OneDrive, Dropbox ou outro serviço instalado.

O app grava todos os dados cifrados, lê de volta para conferir e mostra o serviço, o nome do arquivo e a hora.
Para gravar mudanças novas, toque em **Atualizar arquivo agora**. **Desligar** mantém os dados no aparelho e o
arquivo na nuvem.

O arquivo também pode ser aberto em **Segurança e backup → Restaurar backup**, com a mesma senha.

## Serviços testados

| Serviço | Resultado |
| --- | --- |
| Google Drive | Aprovado em 2026-12-08 (Android 17): mantém o acesso, grava em segundo plano, envia ao site e recebe em menos de 1 minuto uma versão enviada pelo computador |
| OneDrive, Dropbox | Ainda não testados |

## Para desenvolvedores

- `data/.../arquivonuvem/`: `SincronizacaoArquivo`, `ArquivoSaf` (Storage Access Framework) e `VinculoCifrado`.
- O arquivo é um backup `.contacerta` no formato 2: dados comprimidos (gzip) e depois cifrados, sem contagens no
  manifesto. A chave derivada da senha fica no aparelho, cifrada pelo Keystore; a senha não é guardada.
- Builds com `SUPABASE_URL` ainda abrem a conta antiga; ela sai na última fatia.
- Testes: `SincronizacaoArquivoTest` e `SincronizacaoScreenshotTest`.
