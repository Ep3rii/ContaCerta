# Pendências, decisões e estado do ContaCerta

**Atualizado em 2026-12-12.** Este arquivo responde a três perguntas: como o app está, o que falta e o que já foi
decidido. A ordem das próximas implementações fica no [roadmap](docs/roadmap.md).

[Estado atual](#estado-atual) · [O que falta](#o-que-falta) · [Decisões certas](#decisões-certas) ·
[Decisões erradas](#decisões-erradas) · [Como atualizar](#como-atualizar)

## Estado atual

O app está na **versão 1.12**, depois de três auditorias visuais e de usabilidade (specs 015, 017 e 018) e da
reorganização das telas (specs 019 e 020). A versão mais recente está em
[Releases](https://github.com/Ep3rii/ContaCerta/releases).

| Área | Situação |
| --- | --- |
| Lançamentos, contas, categorias e relatórios | ✅ Pronto |
| Regra 50/30/20 por categoria | ✅ Pronto |
| Planilhas, backup e bloqueio por biometria | ✅ Pronto |
| Visual novo e elementos visuais em peças | ✅ Pronto |
| Relatórios por período, listas e calendário próprios, tela de abertura | ✅ Pronto (Entrega 4) |
| Formas de transação, parcelas, transferência sem categoria e cartão de crédito | ✅ Pronto (Entrega 5) |
| Faturas do cartão, filtro por forma e animações | ✅ Pronto (Entrega 6); spec 006 concluída |
| Polimento visual: transições, faturas, cartão, textos, extrato do banco, busca e telas grandes | ✅ Pronto (Entrega 7, spec 007) |
| Primeira abertura, lista sugerida nova, nomes da regra e parcelas só com números | ✅ Pronto (Entrega 8, spec 008) |
| Ajustes dos testadores: repetição com prazo, mês no Início, relatórios completos e exportação em PDF e planilha | ✅ Pronto (Entrega 9, spec 014) |
| Importar planilhas de bancos e outros apps, em português e inglês (nível 1) | ✅ Pronto (specs 009, 010 e 011: reconhecimento, ajuste das colunas e revisão antes de gravar) |
| Sincronização automática por arquivo | ✅ Corrigida em 2026-12-08 e aprovada pelo mantenedor nos aparelhos Android em 2026-12-10 |
| Desempenho com 10.000 lançamentos | 🟡 Medição pronta e conferida no emulador (abertura ~0,5 s, rolagem no prazo); falta o celular |
| Google Play | 🔴 Lançamento grátis em breve; licença PolyForm Noncommercial escolhida |

✅ pronto · 🟡 em parte · 🔴 falta · ⚪ fora do plano

## O que falta

### Depende do mantenedor

| O quê | Por que importa |
| --- | --- |
| Atualizar todos os aparelhos para a 1.12.0 | O arquivo de sincronização passou para o formato 7 (id das séries de repetição); a versão antiga pede atualização |
| Confirmar no celular que o Google Drive grava o arquivo com o aparelho parado por 20 minutos | Sem isso, não dá para confiar na sincronização em segundo plano |
| Testar a sincronização com OneDrive e Dropbox | Só o Google Drive foi testado |
| Conectar um celular por USB e rodar `node scripts/medir-desempenho.mjs` (T165) | O comando já está pronto; o emulador não dá números confiáveis |
| Publicar na Google Play: conta de desenvolvedor, ficha da loja e envio do AAB (a [política de privacidade](https://ep3rii.github.io/ContaCerta/privacidade/) já está no ar) | O app vai ser lançado de graça na loja |
| Decidir o que fazer com lançamentos importados que têm entrada e saída juntas | Hoje só podem ser excluídos, não editados |
| Testar com pessoas: registrar um gasto em até 15 segundos e importar uma planilha sem ajuda | São metas da [spec 001](specs/001-controle-financas-pessoais/spec.md) (SC-001 e SC-008) |

### Desenvolvimento

| O quê | Prioridade |
| --- | --- |
| Gradle 10: ainda não lançado (só versões de teste). No nosso código não há nada a trocar; o único bloqueio é o plugin do detekt 1.23.8, e o detekt 2.0 ainda está em alfa. Atualizar quando os dois saírem | Baixa |

## Decisões certas

Continuam valendo. Antes de mudar uma delas, leia o motivo.

| Data | Decisão | Por que deu certo |
| --- | --- | --- |
| 2026-12-04 | Guardar tudo no aparelho, com o banco criptografado | O app funciona sem internet e sem cadastro |
| 2026-12-12 | Repetições criadas de uma vez (prazo inteiro ou 12 meses), ligadas por um id de série | Para planejar, os meses futuros precisam existir; com a série ligada, editar e excluir perguntam o alcance, como nas parcelas |
| 2026-12-12 | Início sempre no mês de hoje, sem seletor | O seletor ficava entre o saldo de hoje e as receitas do mês escolhido, misturando dois tempos no mesmo cartão; outros meses ficam nas abas de consulta |
| 2026-12-12 | Datas personalizadas com campos De e Até, atalhos e "Aplicar" só com as duas datas | Com um calendário só e uma frase de ajuda, não dava para saber qual toque marcava o início ou o fim |
| 2026-12-12 | Aba Lançamentos no lugar da aba 50/30/20; a regra vira uma vista de Relatórios | A lista é a tela mais usada depois do registro e estava escondida atrás de "Ver todas"; a regra aparecia em três lugares |
| 2026-12-12 | Um período só para o app todo, o Início incluído, voltando ao mês atual ao abrir | No Início em Dezembro, "Ver todas" abria a lista em "Todo o período"; agora o que se vê numa tela é o que a próxima mostra |
| 2026-12-12 | Desfazer ao salvar só em lançamento novo, sem parcelas nem repetição | Desfazer uma edição exigiria guardar a versão anterior, e uma série inteira poderia apagar meses de lançamentos |
| 2026-12-12 | Extrato do banco em rota própria, com o id da conta | Com a lista virando aba, um pedido "abra filtrado por esta conta" guardado num objeto compartilhado podia ser atendido pela aba errada |
| 2026-12-12 | Rótulos lado a lado (barra inferior) com um tamanho só, calculado pelo maior | Com a fonte ampliada, cada rótulo encolhia por conta própria e "Início" ficava maior que "Relatórios" |
| 2026-12-12 | Na regra, alerta como ícone ao lado do percentual, e não como selo | O selo empurrava o percentual para baixo só na faixa estourada; com o ícone, o percentual fica sempre no mesmo lugar e o leitor de tela continua dizendo "acima da meta" |
| 2026-12-12 | KSP sem modo incremental (`ksp.incremental=false`) | O cache incremental do KSP quebrava o build ("Number of loaded files in snapshots differs") várias vezes por dia; o build fica um pouco mais lento e para de falhar |
| 2026-12-12 | Aviso "Pagar fatura" no Início só para fatura fechada, com algo a pagar, vencendo em até 5 dias ou vencida | Lembra na hora certa sem virar ruído permanente |
| 2026-12-12 | Prévia das 3 primeiras linhas no ajuste das colunas da importação | A pessoa confere o resultado (inclusive o sinal da fatura) em vez de decifrar cada seletor |
| 2026-12-12 | Formulário mostra aos poucos: faixa compacta quando a categoria já define, modalidade numa linha "Como" | Era o ponto de maior atrito da auditoria de UX; nada sumiu, tudo continua a um toque |
| 2026-12-12 | Faixa acima da meta no Início com o selo âmbar da aba 50/30/20, e a barra de Desejos em âmbar mais escuro no tema claro | O estouro aparece sem fazer conta, com a mesma linguagem nas duas telas; a barra passa a 3:1 (WCAG 1.4.11) |
| 2026-12-12 | Na lista por data, a linha não repete a data do cabeçalho do dia, e o detalhe usa até duas linhas | A conta era cortada quando a categoria era longa; nas listas por valor, sem cabeçalhos, a data continua |
| 2026-12-11 | Na lista sugerida, a pessoa escolhe os bancos que usa, e nenhum vem marcado | Com os 10 criados de uma vez, quem usa dois via oito contas paradas em Contas, no formulário e nos filtros |
| 2026-12-11 | Valor digitado a partir dos centavos em todos os campos de dinheiro, com foco no valor ao criar um lançamento | Na auditoria, "4590" virou R$ 4.590,00 sem aviso; é o jeito dos apps de banco e não precisa da vírgula |
| 2026-12-11 | Menu ≡ no topo de todas as abas, por um `CompositionLocal` da navegação | A tela Mais só era achada pelo Início; o local evita passar a ação por todas as telas |
| 2026-12-11 | Uma só peça de aviso de erro (fundo de erro e ícone) para as 16 mensagens do app | Os erros eram parágrafos vermelhos soltos, cada tela de um jeito |
| 2026-12-10 | Prazo da repetição guardado como data (`repetir_ate`), banco versão 7 e arquivo de sincronização formato 6 | O prazo sobrevive a meses sem abrir o app; um app antigo pede atualização em vez de fazer a repetição voltar a ser sem fim |
| 2026-12-10 | Relatório calculado no domínio a partir dos lançamentos, e o PDF e a planilha desenham o mesmo documento | A tela, o PDF e a planilha mostram os mesmos números; o PDF usa o `PdfDocument` do Android, sem biblioteca nova |
| 2026-12-10 | Mês do Início separado do período global | Trocar o mês no Início não muda os relatórios nem a lista, e o saldo total continua o de hoje |
| 2026-12-10 | `androidx.navigationevent` 1.2.0 fixado no app | Com a 1.1.2, o gesto de voltar com um menu aberto fechava o app (achado pelos testadores em Mais → Exportar) |
| 2026-12-10 | Página do app com a divisão 50/30/20 interativa, telas e fontes copiadas do app na publicação | Uma ideia central (a regra) em vez de uma vitrine genérica; as imagens acompanham os testes de tela sem cópia no git |
| 2026-12-10 | Kotlin 2.5 com o `kotlin-metadata-jvm` do processador do Hilt seguindo a versão do Kotlin | O Hilt 2.61 trazia a 2.3 dessa biblioteca, que não lê os metadados da 2.5; não foi preciso esperar um Hilt novo |
| 2026-12-10 | Apache POI 6, testado lendo `.xls` num emulador Android 8 | A falha antiga do PR #19 era o emulador do CI que não ligava, não o POI |
| 2026-12-10 | Notas detalhadas em cada release (`docs/notas-de-versao/vX.Y.Z.md`), com a lista do changelog embaixo | Pedido do mantenedor: quem atualiza precisa entender o que mudou |
| 2026-12-10 | Política de privacidade e página do app no GitHub Pages, sem fontes ou scripts de terceiros | A Google Play exige a política num endereço público; a página não rastreia quem a lê |
| 2026-12-10 | Licença PolyForm Noncommercial 1.0.0, com o código visível | O app é grátis: qualquer um pode estudar e usar para si, mas ninguém pode vender o app ou o código sem autorização; licenças abertas como MIT e GPL permitiriam a venda |
| 2026-12-10 | Campos de texto no estado próprio do Compose (TextFieldState), com um só ajudante que ignora o eco atrasado do ViewModel | Tirou os 52 avisos de APIs depreciadas sem trazer de volta as letras perdidas ao digitar rápido |
| 2026-12-09 | Escolher um cartão de crédito numa saída troca a forma para Crédito, e Crédito só existe na saída | A segunda auditoria achou compra no cartão marcada como Pix e transferência no crédito |
| 2026-12-09 | Versão 1.0.0 como lançamento oficial, sem a marca de pré-lançamento e com deployment registrado no ambiente de produção | Pedido do mantenedor depois da auditoria visual; o código e a assinatura não mudam, então quem já usa só atualiza |
| 2026-12-09 | Um só jeito de mostrar sinais ("+R$" e "−R$") e formulários sempre em linhas dentro de cartões | A auditoria achou três sinais diferentes e dois estilos de formulário |
| 2026-12-09 | Revisão antes de importar refaz a leitura do arquivo a cada correção, em vez de guardar o estado da leitura | Sem estado escondido entre telas; o arquivo já está no aparelho e a leitura é rápida |
| 2026-12-09 | Tela de ajuste das colunas só quando o app não tem certeza, com o ajuste guardado pelos títulos | Planilhas conhecidas seguem direto; fatura de cartão e planilhas sem título deixam de entrar erradas |
| 2026-12-09 | Importação reconhece sozinha cabeçalho, sinônimos em português e inglês, valor único e data pelo conteúdo | Extratos de banco entram sem a pessoa montar a planilha no modelo do app |
| 2026-12-09 | Lista sugerida com os 10 bancos mais usados e 5 + 5 categorias que cobrem as três faixas da regra | Quem começa já tem onde lançar e a regra funciona sem cadastrar nada |
| 2026-12-09 | Nomes das faixas guardados com as metas, sincronizados, e formato do arquivo 5 | Um app antigo não apaga os nomes ao regravar o arquivo |
| 2026-12-09 | Conteúdo com largura máxima de 720 dp e topo da lista rolando junto em telas baixas | Tablet e celular deitado ficam legíveis sem uma segunda versão de cada tela |
| 2026-12-09 | Faixa segmentada que mede os rótulos e só rola quando nada cabe | Os cinco períodos cabem em 360 dp sem cortar "Personalizado"; a mesma faixa serve ao tipo do lançamento, às formas e às categorias |
| 2026-12-04 | Dinheiro em centavos inteiros | Os totais batem ao centavo com a planilha original |
| 2026-12-04 | Não criar dados de exemplo | Ninguém precisa limpar lançamentos falsos |
| 2026-12-07 | Sincronizar por um arquivo cifrado na nuvem de cada pessoa | Não há servidor para pagar, manter ou proteger |
| 2026-12-07 | Mesma assinatura e migração testada em toda versão | Atualizar por cima mantém os dados |
| 2026-12-08 | Ligar a regra 50/30/20 direto à categoria | Uma escolha a menos em cada lançamento |
| 2026-12-08 | Guardar na poupança conta como Futuro | O dinheiro guardado deixou de parecer gasto |
| 2026-12-08 | Retirar a permissão de internet | A promessa de privacidade passou a ser garantida pelo Android |
| 2026-12-08 | Só gravar o arquivo de sincronização quando há novidade | Dois aparelhos abertos não ficam regravando o arquivo um para o outro |
| 2026-12-09 | O tamanho das barras do gráfico segue a duração do período, com uma regra só | Semana, mês, ano, tudo e datas escolhidas funcionam do mesmo jeito, sem caso especial |
| 2026-12-09 | Listas e calendário próprios, com o mesmo painel em todo o app | Os seletores do Material não seguiam o visual, e as listas longas ganharam busca |
| 2026-12-09 | Cartão de crédito é uma conta, e pagar a fatura é uma transferência para ela | A compra conta como despesa uma vez só, sem tabela nova nem regra especial |
| 2026-12-09 | Parcelas são lançamentos comuns ligados entre si | Relatórios, regra 50/30/20 e sincronização funcionam sem mudança |
| 2026-12-09 | Arquivo de sincronização no formato 4 | Um app antigo perderia forma, parcela e dias da fatura ao regravar; agora ele pede para atualizar |
| 2026-12-09 | Faturas calculadas a partir dos lançamentos, sem gravar nada | Não há o que sincronizar nem corrigir: mudar uma compra já muda a fatura |
| 2026-12-09 | Tempos das animações num só lugar, com até 300 ms | O app fica mais vivo sem ficar lento, e "Remover animações" do Android desliga tudo |
| 2026-12-09 | Usar só "lançamento", nunca "transação", para entradas, saídas e transferências | Um nome só para a mesma coisa; "forma de transação" continua sendo o meio de pagamento |
| 2026-12-09 | Fixar as ações do CI em commits exatos e ligar os alertas de dependências vulneráveis | Uma ação invadida não entra no CI, e o GitHub avisa de falhas conhecidas |
| 2026-12-08 | O build impede elementos visuais fora de `ui/components` | A regra não depende de alguém lembrar dela |

## Decisões erradas

Ficam registradas para não serem repetidas.

| O que foi decidido | O que deu errado | Como ficou | O que aprendemos |
| --- | --- | --- | --- |
| Exemplo "0,00" por cima do campo de valor vazio | O cursor piscava antes do "0,00", longe de onde os dígitos entram; ao passar o exemplo para antes do campo, o campo vazio ficou com largura zero e o cursor sumiu | O exemplo vem antes do campo, que tem largura mínima de 4dp | Conferir o cursor ao vivo no emulador: as telas de referência não mostram o cursor |
| Criar o próximo mês da repetição só quando a data chegava | Não dava para planejar: o mês seguinte só existia depois do dia do lançamento | Desde a spec 021, a série é criada de uma vez e anda para manter 12 meses à frente | Projeção é parte do controle: o que já se sabe que vem precisa aparecer |
| Seletor de mês no Início ligado ao período do app (spec 019) | Mudar o mês no Início mudava a lista e os relatórios, e o cartão misturava o saldo de hoje com as receitas de outro mês | Desde a spec 020, o Início fica no mês de hoje e só as abas de consulta mudam o período | Um painel do "agora" não deve navegar no tempo |
| Lembrar o período entre aberturas do app só nos relatórios, com o Início sempre no mês atual | Cada tela mostrava um período diferente, e "Ver todas" não abria no mês que a pessoa via | Desde a spec 019, um período só, que volta ao mês atual ao abrir o app | Estado que a pessoa vê em várias telas precisa ter uma fonte só |
| Mostrar o valor trocando o texto inteiro na exibição | Apagar um dígito zerava o valor, porque o campo tratava a exibição como um bloco só | A exibição só insere vírgula, pontos e zeros | Transformação de exibição deve inserir, não substituir: cada caractere digitado precisa continuar existindo |
| Pedir o foco do valor dentro da peça usada também nas fotos de teste | O teclado aberto no Robolectric deixava as fotos seguintes da mesma classe em branco | Quem pede o foco é a tela de verdade, por parâmetro | Efeitos que mexem na janela (foco, teclado) ficam fora do conteúdo usado nos screenshots |
| Conferir os testes instrumentados só compilando o código deles | Um módulo novo de injeção duplicou repositórios do módulo de teste; só o CI pegou, ao montar o APK de testes | O módulo de teste deixou de fornecer o que o `ConsultasModule` já fornece; o gate local monta o APK de testes | Compilar não roda o Hilt dos testes: montar o APK (`assembleDebugAndroidTest`) antes de enviar |
| Caixa de busca ligada direto ao texto do ViewModel | Ao digitar rápido, letras sumiam e o cursor voltava ao início, porque o valor voltava atrasado | A caixa guarda o próprio texto e só aceita o de fora sem foco | Campo de texto não deve depender de um valor que chega depois |
| "Limpar filtros" apagava também o banco do extrato | A tela saía do extrato e virava a lista geral | O extrato guarda o banco e o mantém ao limpar | Filtro que define a tela não é filtro da pessoa |
| Nuvem própria com Supabase e login | Muito código, testes e segurança para um serviço que nunca entrou no ar | Removida em 2026-12-08 | Validar como o serviço será mantido antes de construir |
| Mostrar "Grupos" além de categorias | 8 dos 9 grupos repetiam algo que já existia, e a regra podia ficar errada ao trocar de categoria | Os grupos saíram das telas em 2026-12-08 | Não levar para o app a estrutura da planilha sem questionar |
| Pedir que o dinheiro guardado fosse lançado como saída | Guardar aparecia como gasto | Transferir para Poupança ou Investimento conta como Futuro | Seguir como a pessoa pensa, e não como a conta é feita |
| Na sincronização, a exclusão sempre vencia | Lançamentos restaurados ou ativos em um aparelho eram apagados por marcas de exclusão antigas do outro | Desde 2026-12-08 vale a última ação, o app pergunta antes de apagar muitos e dá para recuperar excluídos | Na dúvida, nunca apagar dados da pessoa |
| Um commit feito com o e-mail pessoal | O endereço ficou público no histórico | Histórico reescrito em 2026-12-09, e o GitHub passou a bloquear esse envio | Ligar a privacidade do e-mail antes do primeiro envio |
| Auto-merge do GitHub | Todo PR esperava o CI completo, e o trabalho atrasava | Desativado em 2026-12-06; o merge é feito depois do CI verde | Automatizar só o que poupa tempo |
| Transições com esmaecer entre telas sem fundo próprio | Ao voltar, as duas telas apareciam sobrepostas e semitransparentes | Desde 2026-12-09, cada tela tem fundo e desliza inteira; só as abas esmaecem | Conferir animações em câmera lenta no emulador antes de publicar |
| Esperar aprovação a cada fatia e repetir todos os testes | Ritmo lento e testes sem relação com a mudança | Entregas de 5 implementações, testando só a área alterada | Testar tudo uma vez por entrega |
| Modularizar só os elementos visuais repetidos | Parte das telas continuaria fora do padrão | Todos viraram peças em 2026-12-08 | Confirmar o alcance de um pedido antes de planejar |
| Deixar este arquivo e o README sem atualização | Citavam versões e problemas antigos | Reescritos em 2026-12-08 | Atualizar junto com a mudança, e não depois |

## Como atualizar

Atualize este arquivo **a cada implementação**, no mesmo PR:

1. Mude a data no topo e a tabela **Estado atual**.
2. Tire de **O que falta** o que foi concluído e acrescente o que surgiu.
3. Registre as decisões novas. Se uma decisão certa for revertida, mova-a para **Decisões erradas** com o aprendizado.

Escreva para quem não conhece o código: frases curtas, sem nomes de classes.
