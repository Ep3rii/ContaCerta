# Feature Specification: Sincronização por arquivo na nuvem da própria pessoa

**Feature Branch**: `002-sync-arquivo-nuvem`

**Created**: 2026-12-07

**Status**: Draft

**Input**: User description: "O banco fica por parte do usuário, ele escolhe qual banco de dados online usar."
Decisões do mantenedor em 2026-12-07: sincronizar por um arquivo cifrado na nuvem da própria pessoa;
aceitar qualquer serviço, pela escolha de um arquivo no aparelho; remover a sincronização por conta
Supabase (feature 001, US7) quando esta ficar pronta.

## Glossário

| Termo | Significado |
|-------|-------------|
| Serviço de arquivos | Aplicativo de nuvem que a pessoa já usa no aparelho, como Google Drive, OneDrive ou Dropbox |
| Arquivo de sincronização | Arquivo cifrado, guardado nesse serviço, por onde os aparelhos da pessoa trocam os dados |
| Senha de sincronização | Senha criada pela pessoa, que protege o arquivo; o app e o mantenedor não conseguem recuperá-la |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Guardar meus dados na nuvem que eu escolho (Priority: P1)

Como usuário, quero escolher onde meus dados ficam online e protegê-los com uma senha minha, sem criar
conta no ContaCerta nem depender de um servidor do dono do app.

**Why this priority**: é a base de tudo; mesmo com um só aparelho, já protege contra perda do celular.

**Independent Test**: ativar a sincronização criando um arquivo num serviço, registrar um lançamento e
confirmar que o arquivo foi atualizado e não pode ser lido sem a senha.

**Acceptance Scenarios**:

1. **Given** a sincronização desligada, **When** a pessoa escolhe "Criar arquivo de sincronização", define
   uma senha, digita-a duas vezes e escolhe onde salvar, **Then** o app grava todos os dados cifrados no
   arquivo e mostra "Sincronizado" com a data e a hora.
2. **Given** a criação do arquivo, **When** a pessoa define a senha, **Then** o app avisa que ela não pode
   ser recuperada e que será pedida em cada aparelho novo.
3. **Given** a sincronização ativa, **When** a pessoa altera algo sem internet, **Then** o app funciona
   normalmente, mostra "Pendente" e tenta de novo sozinho.
4. **Given** a sincronização ativa, **When** o app é reaberto ou o aparelho é reiniciado, **Then** a
   sincronização continua sem pedir o arquivo nem a senha de novo.

---

### User Story 2 - Usar os mesmos dados em outro aparelho (Priority: P1)

Como usuário, quero ligar outro aparelho ao mesmo arquivo e ver os mesmos dados nos dois, sem perder nem
duplicar nada.

**Why this priority**: é o motivo de sincronizar, e cobre também a troca de celular.

**Independent Test**: ligar um segundo aparelho ao arquivo, alterar dados nos dois (inclusive sem internet)
e conferir que ambos terminam iguais.

**Acceptance Scenarios**:

1. **Given** um arquivo existente, **When** a pessoa escolhe "Já tenho um arquivo", seleciona-o e digita a
   senha certa, **Then** todos os lançamentos, contas, categorias, subcategorias, grupos e metas aparecem.
2. **Given** um aparelho que já tem dados, **When** ele é ligado a um arquivo existente, **Then** os dados
   são somados, cadastros com o mesmo nome viram um só e nada é perdido nem duplicado.
3. **Given** a senha errada, **When** a pessoa confirma, **Then** o app avisa e nada muda no aparelho nem no
   arquivo.
4. **Given** o mesmo lançamento editado em dois aparelhos, **When** ambos sincronizam, **Then** vale a
   edição mais recente nos dois.
5. **Given** um lançamento excluído num aparelho, **When** ambos sincronizam, **Then** ele some no outro,
   a menos que tenha sido editado ou restaurado depois da exclusão.
6. **Given** dois aparelhos que gravam o arquivo quase ao mesmo tempo, **When** uma gravação cobre a outra,
   **Then** as alterações cobertas voltam ao arquivo nas sincronizações seguintes.

---

### User Story 3 - Saber que está funcionando e resolver problemas (Priority: P2)

Como usuário, quero ver se meus dados estão sincronizados e entender o que fazer quando algo falha.

**Why this priority**: o serviço é externo e pode atrasar ou falhar; sem aviso, a pessoa confiaria numa
cópia desatualizada.

**Independent Test**: apagar o arquivo, retirar o acesso e danificar o arquivo, um caso por vez, e conferir
que o app avisa, continua funcionando e oferece uma saída.

**Acceptance Scenarios**:

1. **Given** a sincronização ativa, **When** a pessoa abre a tela de sincronização, **Then** vê o nome do
   arquivo, o serviço (quando informado), o estado (Sincronizado, Sincronizando, Pendente ou Erro), a data
   da última sincronização e o botão "Sincronizar agora".
2. **Given** o arquivo apagado, movido ou sem permissão de acesso, **When** o app tenta sincronizar,
   **Then** avisa e oferece escolher o arquivo de novo ou criar outro a partir dos dados do aparelho.
3. **Given** um arquivo danificado ou que não é do ContaCerta, **When** o app tenta ler, **Then** nada muda
   no aparelho, o arquivo não é sobrescrito sozinho e a pessoa pode recriá-lo após confirmar.
4. **Given** mais de 7 dias sem sincronizar com sucesso, **When** a pessoa abre o app, **Then** um aviso
   discreto leva à tela de sincronização.

---

### User Story 4 - Desligar, trocar de serviço ou de senha (Priority: P3)

Como usuário, quero parar de sincronizar, mudar de serviço ou trocar a senha sem perder meus dados.

**Why this priority**: garante controle sobre os próprios dados, mas é usado raramente.

**Independent Test**: desligar, ligar com outro arquivo e trocar a senha, conferindo os dados a cada passo.

**Acceptance Scenarios**:

1. **Given** a sincronização ativa, **When** a pessoa a desliga, **Then** os dados do aparelho são mantidos e
   ela escolhe se o arquivo continua no serviço ou é apagado, após confirmação.
2. **Given** a sincronização ativa, **When** a pessoa troca de arquivo, **Then** o app passa a usar o novo e
   mantém todos os dados.
3. **Given** a senha trocada num aparelho, **When** outro aparelho sincroniza, **Then** ele pede a senha nova
   e não perde as alterações pendentes.

### Edge Cases

- O serviço entrega uma versão antiga do arquivo: o app não desfaz alterações mais novas do aparelho.
- A gravação é interrompida (internet, bateria): os dados do aparelho continuam íntegros e o app consegue
  recuperar o arquivo.
- O serviço cria uma "cópia em conflito" do arquivo: o app continua usando o arquivo escolhido, e os dados
  da cópia voltam a ele pelo aparelho que os gravou.
- O serviço só permite leitura ou não mantém o acesso ao arquivo: o app percebe ao configurar e recusa,
  explicando o motivo.
- Arquivo gerado por uma versão mais nova do app: nada muda e o app pede a atualização.
- Serviço sem espaço livre: estado "Erro" com a explicação; o uso local continua.
- Relógio de um aparelho errado: nenhum registro é perdido, embora a edição escolhida possa não ser a última.
- "Restaurar backup" e "Apagar todos os dados deste aparelho" com a sincronização ativa: restaurar propaga o
  resultado; apagar desliga a sincronização e mantém o arquivo.

## Requirements *(mandatory)*

### Functional Requirements

**Configuração**

- **FR-001**: Usuários MUST poder ativar a sincronização criando um arquivo novo ou escolhendo um existente,
  em qualquer serviço de arquivos disponível no aparelho, sem criar conta no ContaCerta.
- **FR-002**: A sincronização MUST ser opcional; desligada, o app funciona por completo.
- **FR-003**: Ao configurar, o sistema MUST verificar que consegue gravar, ler de volta e manter o acesso ao
  arquivo; se não conseguir, MUST recusar com uma explicação.
- **FR-004**: O sistema MUST exigir uma senha de pelo menos 8 caracteres, digitada duas vezes na criação, e
  avisar que ela não pode ser recuperada.

**Proteção**

- **FR-005**: Todo o conteúdo financeiro do arquivo MUST ser cifrado antes de sair do aparelho; sem a senha,
  nem o serviço nem o mantenedor podem lê-lo.
- **FR-006**: O acesso guardado no aparelho para sincronizar sem pedir a senha MUST ficar protegido e fora de
  cópias de segurança automáticas.
- **FR-007**: O sistema MUST NOT enviar dados a nenhum servidor do mantenedor.

**Sincronização**

- **FR-008**: O sistema MUST sincronizar lançamentos, contas (com a ordem), categorias, subcategorias, grupos
  e metas. Tema, bloqueio, ocultar valores e período continuam sendo de cada aparelho.
- **FR-009**: O sistema MUST sincronizar ao abrir o app, após alterações, periodicamente em segundo plano e
  quando a pessoa pedir.
- **FR-010**: Conflitos MUST ser resolvidos por registro, valendo a alteração mais recente, inclusive entre excluir,
  editar e restaurar (mudado em 2026-12-08: antes a exclusão sempre vencia, e isso apagou lançamentos). Se o arquivo
  for apagar 5 ou mais lançamentos que sejam pelo menos um quarto do total, o app MUST perguntar antes, sem mudar
  nada; ao ligar um aparelho, MUST mantê-los.
- **FR-010a**: O sistema MUST permitir recuperar lançamentos excluídos, inclusive por uma sincronização.
- **FR-011**: Cadastros com o mesmo nome (sem diferenciar maiúsculas, acentos e espaços nas pontas) MUST ser
  unidos, e seus lançamentos reapontados, sem perda nem duplicação.
- **FR-012**: Nenhuma alteração pode se perder de forma definitiva quando dois aparelhos gravam o arquivo ao
  mesmo tempo ou quando o serviço entrega uma versão antiga.
- **FR-013**: O sistema MUST validar o arquivo inteiro antes de mudar qualquer dado do aparelho e aplicar o
  resultado por completo ou não aplicar nada.
- **FR-014**: O sistema MUST NOT sobrescrever sozinho um arquivo que não conseguiu ler.

**Estado e controle**

- **FR-015**: O sistema MUST mostrar o estado, a data da última sincronização e, em caso de erro, o motivo e
  o que fazer.
- **FR-016**: O app MUST avisar quando passar mais de 7 dias sem sincronizar com sucesso.
- **FR-017**: Usuários MUST poder desligar a sincronização, trocar de arquivo e trocar a senha sem perder os
  dados do aparelho, e MUST poder apagar o arquivo do serviço.
- **FR-018**: O app MUST explicar que o tempo de atualização entre aparelhos depende do serviço escolhido, e
  a documentação MUST listar os serviços testados e suas limitações.

**Substituição da sincronização anterior**

- **FR-019**: Quando esta feature estiver pronta, o sistema MUST deixar de oferecer o login por e-mail ou
  Google e a exclusão de conta na nuvem, e o projeto MUST remover o que só servia a eles.
- **FR-020**: A remoção MUST preservar todos os dados locais de quem atualizar o app.

### Key Entities

- **Arquivo de sincronização**: cópia cifrada de todos os dados sincronizados, inclusive as marcas de
  exclusão; tem versão de formato e fica no serviço da pessoa.
- **Vínculo de sincronização**: ligação de um aparelho a um arquivo: qual arquivo, acesso protegido, estado,
  última sincronização e último erro. Não é sincronizado.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Uma pessoa ativa a sincronização em até 2 minutos, sem ajuda.
- **SC-002**: Nenhuma perda ou duplicação em 100 ciclos automatizados com dois aparelhos, incluindo edição
  sem internet, conflito, exclusão, gravação simultânea e versão antiga do arquivo.
- **SC-003**: Com 10.000 lançamentos, cada sincronização termina em até 15 segundos num aparelho
  intermediário, fora o tempo de transferência do serviço, e o app continua utilizável enquanto isso.
- **SC-004**: Depois que o serviço disponibiliza o arquivo novo no outro aparelho, as alterações aparecem em
  até 1 minuto com o app aberto e imediatamente ao abri-lo.
- **SC-005**: Em 100% dos casos de senha errada, arquivo danificado ou acesso perdido, nenhum dado do
  aparelho muda e a pessoa vê o que fazer.
- **SC-006**: A sincronização é verificada em pelo menos três serviços (Google Drive, OneDrive e Dropbox), com
  o resultado de cada um documentado, inclusive se algum não for compatível.
- **SC-007**: Quem atualiza a partir de uma versão anterior mantém 100% dos dados locais.

## Assumptions

- A pessoa já usa um serviço de arquivos, com o aplicativo dele instalado e conectado no aparelho.
- O mantenedor aceitou que a velocidade e a confiabilidade dependem do serviço escolhido e que alguns
  serviços podem não ser compatíveis.
- Antes de construir as telas, um teste curto com os três serviços do SC-006 confirma que a abordagem é
  viável. Se o Google Drive não passar, a escolha do caminho volta ao mantenedor.
- Cada arquivo é de uma pessoa; compartilhar com outra pessoa (casal, família) está fora do escopo.
- O backup manual da feature 001 continua existindo e é independente da sincronização.
- Não há dados a migrar da nuvem anterior, porque ela nunca esteve ativa no app publicado.
- A constituição exige isolamento por registro na nuvem (Princípio I), regra feita para um banco central. Ela
  precisa de uma emenda, num PR próprio, antes da implementação: aqui a proteção vem da cifra com a senha da
  pessoa.
