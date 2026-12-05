# Política de segurança

O ContaCerta guarda dados financeiros pessoais. Levamos a sério qualquer falha que exponha esses dados.

## Versões com suporte

Só a versão mais recente publicada em *Releases* recebe correções de segurança.

## Como relatar uma vulnerabilidade

**Não abra uma issue pública.** Use o relato privado do GitHub:
aba *Security* → *Report a vulnerability* neste repositório.

Inclua, se possível:

- versão do app (em *Configurações do Android → Apps → ContaCerta*) e do Android;
- passos para reproduzir;
- impacto esperado (ex.: leitura do banco local sem a chave, acesso a dados de outra conta na nuvem).

Não envie dados financeiros reais, senhas ou tokens no relato. Use dados de teste.

O relato é analisado assim que possível; este é um projeto pessoal, sem prazo garantido. Depois de corrigida, a falha é descrita no
`CHANGELOG.md` da versão que a resolve, com crédito a quem relatou, se desejar.

## Escopo

Dentro do escopo: o app Android deste repositório, o esquema e as regras de acesso (RLS) em
[`supabase/`](supabase/) e os workflows em [`.github/`](.github/).

Fora do escopo: aparelhos com root ou com o sistema comprometido, e ataques que exigem o aparelho
desbloqueado nas mãos do atacante.

## Como o app protege os dados

- Banco local criptografado (SQLCipher), com a chave protegida pelo Android Keystore.
- Bloqueio por biometria ou PIN do aparelho e opção de ocultar valores (em desenvolvimento).
- Nenhum dado financeiro é enviado a terceiros. A sincronização opcional usa o Supabase do próprio
  projeto, com regras de acesso por usuário (RLS).
- Segredos (chaves de assinatura, tokens) ficam apenas em secrets do GitHub, nunca no repositório.

Decisões e detalhes: [constituição](.specify/memory/constitution.md) e [docs/adr](docs/adr/).
