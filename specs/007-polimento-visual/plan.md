# Plan: polimento visual

- **Transições**: destinos de navegação com fundo opaco (`tela`), transições em `TransicoesDeTela`, tempos em `Movimento`.
- **Peças**: as correções ficam nas peças de `ui/components`; as telas só passam dados.
- **Testes**: screenshots das telas afetadas e verificação em câmera lenta no emulador (escala de animação 10).
- **Saldo do banco**: a lista recebe os saldos de `ResumoContasRepository.observarSaldos`, os mesmos da aba Contas; `ResumoDaConta` vira um cartão de destaque no visual do cartão de saldo do Início.
- **Modos de período**: `SeletorModoPeriodo` mede os rótulos; se couberem, divide a faixa e anima o indicador; senão, rola.
- **Busca**: `CampoBusca` reescrito sobre `BasicTextField`, sem mudar a assinatura.
- **Tamanhos de tela**: `LarguraDeLeitura` limita e centraliza o conteúdo em `tela()`; a barra inferior agrupa as abas; screenshots com qualificadores de celular pequeno, deitado e tablet.
