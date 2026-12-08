# Plan: categorias ligadas à regra 50/30/20

- **Grupo interno**: o lançamento continua com `grupoId`, e a faixa vem do grupo. `GrupoInterno` diz qual grupo
  representa cada opção da tela; `GarantirGrupos` cria os que faltarem. Sem migração de banco. Aparelhos diferentes
  criam grupos com o mesmo nome, e a sincronização já junta cadastros pelo nome.
- **Grupos próprios antigos**: continuam nos lançamentos que os usam, com a faixa que tinham.
- **Peças visuais**: todas em `ui/components`, uma por arquivo. As das telas redesenhadas saem na fatia da tela; as
  demais, em C8 a C10. Sem módulo Gradle novo.
- **Verificação**: `verificarCodigoLimpo` passa a acusar, fora de `ui/components`, o uso direto de elementos do Material
  e de `Canvas`. Layout (`Column`, `Row`, `LazyColumn`) continua livre nas telas. Entra em C2, para nenhuma tela nova
  nascer fora da regra.
- **Testes**: regras no domínio, ViewModel, screenshots e fluxos instrumentados já existentes.
