// Gera a planilha de teste e os números "golden" a partir do PRÓPRIO protótipo (T011, research R12).
//
// Uso:  node scripts/gerar-golden.mjs
//
// O script executa, em uma VM do Node, o código do protótipo docs/referencia/financas-pessoal.html:
//   - a biblioteca SheetJS embutida nele grava a planilha de teste (.xlsx);
//   - a função importWorkbook() do protótipo lê a planilha de volta;
//   - agg/isTransf/semTransf/despesasPorCat/grupoTotais calculam os indicadores por período.
// Os números do protótipo vão em "prototipo"; os que o app deve produzir vão em "esperado", que só
// difere nos casos de divergência decididos em docs/referencia/README.md (D1). A combinação
// "mês + todos os anos" (D4) não é gerada. Valores em centavos.
//
// Saídas (dados de teste, nunca empacotados no app — FR-026):
//   domain/src/test/resources/fixtures/planilha-teste.xlsx
//   domain/src/test/resources/fixtures/planilha-teste.lancamentos.json
//   domain/src/test/resources/golden/resumos.json

import fs from 'node:fs'
import path from 'node:path'
import vm from 'node:vm'
import { fileURLToPath } from 'node:url'

const raiz = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const html = fs.readFileSync(path.join(raiz, 'docs/referencia/financas-pessoal.html'), 'utf8')
const scripts = [...html.matchAll(/<script[^>]*>([\s\S]*?)<\/script>/g)].map(m => m[1])

// 1) Biblioteca SheetJS do protótipo
const libSrc = scripts.find(s => s.includes('make_xlsx_lib'))
if (!libSrc) throw new Error('SheetJS não encontrado no protótipo')
const ctxLib = { exports: {}, console }
vm.createContext(ctxLib)
vm.runInContext(libSrc, ctxLib)
const XLSX = ctxLib.exports
if (!XLSX.utils) throw new Error('SheetJS não inicializou')

// 2) Funções do protótipo (extraídas pelo nome, com chaves balanceadas)
const appSrc = scripts.find(s => s.includes('function importWorkbook'))
function extrair(nome) {
  const ini = appSrc.indexOf(`function ${nome}(`)
  if (ini < 0) throw new Error(`função ${nome} não encontrada`)
  let i = appSrc.indexOf('{', ini)
  let nivel = 0
  for (; i < appSrc.length; i++) {
    if (appSrc[i] === '{') nivel++
    else if (appSrc[i] === '}' && --nivel === 0) break
  }
  return appSrc.slice(ini, i + 1)
}
function constante(nome) {
  const m = appSrc.match(new RegExp(`const ${nome}\\s*=\\s*([\\s\\S]*?);\\n`))
  if (!m) throw new Error(`constante ${nome} não encontrada`)
  return `const ${nome} = ${m[1]};`
}
const funcoes = ['pad', 'uid', 'parseValor', 'parseData', 'normGrupo', 'importWorkbook', 'agg', 'isTransf', 'semTransf', 'despesasPorCat', 'grupoTotais']
const ctxApp = { XLSX, console }
vm.createContext(ctxApp)
const temPad = appSrc.includes('function pad(')
const temUid = appSrc.includes('function uid(')
const codigo = [
  ...['CONTAS', 'CATEGORIAS', 'GRUPOS', 'GRUPO_50', 'MESES'].map(constante),
  temPad ? '' : 'const pad = n => String(n).padStart(2, "0");',
  temUid ? '' : 'let __n = 0; const uid = () => "id" + (++__n);',
  ...funcoes.filter(f => (f !== 'pad' || temPad) && (f !== 'uid' || temUid)).map(extrair),
  'globalThis.P = { CONTAS, CATEGORIAS, GRUPOS, GRUPO_50, MESES, importWorkbook, agg, isTransf, semTransf, despesasPorCat, grupoTotais };',
].join('\n')
vm.runInContext(codigo, ctxApp)
const P = ctxApp.P

// 3) Planilha de teste no modelo "Finanças Pessoal"
const CAB = ['Data', 'Conta', 'Descrição', 'Categoria', 'Subcategoria', 'Entrada', 'Saída', 'Transf. Entrada', 'Transf. Saída', 'Conta Vinculada', 'Grupo']
// [data, conta, descrição, categoria, subcategoria, entrada, saída, transfEntrada, transfSaída, contaVinculada, grupo]
const linhas = [
  ['05/01/2026', 'Banco do Brasil', 'Salário janeiro', 'Receitas', 'Salário', 'R$ 8.500,00', '', '', '', '', 'Receita'],
  ['06/01/2026', 'Nubank', 'Supermercado Pão de Açúcar', 'Alimentação', 'Mercado', '', '612,45', '', '', '', 'Necessidades'],
  ['08/01/2026', 'Nubank', 'Aluguel', 'Moradia', 'Aluguel', '', '2.100,00', '', '', '', 'Necessidades'],
  ['10/01/2026', 'Inter', 'Cinema', 'Lazer e Bem-estar', '', '', '84,90', '', '', '', 'Desejos'],
  ['12/01/2026', 'Banco do Brasil', 'Transferência enviada - Banco do Brasil', 'TRANSF SAIDA', '', '', '', '', '1.000,00', 'Inter', 'Transferência'],
  ['12/01/2026', 'Inter', 'Transferência recebida - Inter', 'TRANSF ENTRADA', '', '', '', '1.000,00', '', 'Banco do Brasil', 'Transferência'],
  ['15/01/2026', 'Inter', 'Aplicação Tesouro', 'Poupança e Investimentos', 'Tesouro', '', '800,00', '', '', '', 'Futuro financeiro'],
  ['20/01/2026', 'Nubank', 'Prestação carro', 'Dívidas e Ônus Reais', 'Financiamento', '', '950,00', '', '', '', 'Dívida'],
  ['25/01/2026', 'Nubank', 'Farmácia', 'Saúde', 'Remédios', '', '73,18', '', '', '', 'Necessidades'],
  ['05/02/2026', 'Banco do Brasil', 'Salário fevereiro', 'Receitas', 'Salário', '8500', '', '', '', '', 'Receita'],
  ['07/02/2026', 'Nubank', 'Supermercado Pão de Açúcar', 'Alimentação', 'Mercado', '', '1.034,7', '', '', '', 'Necessidades'],
  ['08/02/2026', 'Nubank', 'Aluguel', 'Moradia', 'Aluguel', '', '2100', '', '', '', 'Necessidades'],
  ['14/02/2026', 'Inter', 'Jantar fora', 'Lazer e Bem-estar', 'Restaurante', '', '230,00', '', '', '', 'Desejos'],
  ['18/02/2026', 'Mercado Pago', 'Pix recebido - reembolso viagem', 'Reembolsos', '', '420,00', '', '', '', '', 'Reembolso'],
  ['20/02/2026', 'Nubank', 'Prestação carro', 'Dívidas e Ônus Reais', 'Financiamento', '', '950,00', '', '', '', 'Dívida'],
  ['22/02/2026', 'Itaú', 'Tarifa pacote de serviços', 'Despesas Bancárias', '', '', '39,90', '', '', '', 'Necessidades'],
  ['28/02/2026', 'Nubank', 'Compra roupa', 'Compras Pessoais', 'Vestuário', '', '359,99', '', '', '', 'Desejos'],
  ['05/03/2026', 'Banco do Brasil', 'Salário março', 'Receitas', 'Salário', '8.500,00', '', '', '', '', 'Receita'],
  ['06/03/2026', 'Banco do Brasil', 'Bônus', 'Receitas', 'Bônus', '1.500,00', '', '', '', '', 'Receita'],
  ['08/03/2026', 'Nubank', 'Aluguel', 'Moradia', 'Aluguel', '', '2.100,00', '', '', '', 'Necessidades'],
  ['10/03/2026', 'Nubank', 'Supermercado', 'Alimentação', 'Mercado', '', '487,30', '', '', '', 'Necessidades'],
  ['11/03/2026', 'Nubank', 'Uber', 'Transporte', 'Aplicativo', '', '42,15', '', '', '', 'Necessidades'],
  ['12/03/2026', 'Inter', 'Transferência enviada - Inter', 'TRANSF SAIDA', '', '', '', '', '500,00', 'Banco do Brasil', 'Transferência'],
  ['12/03/2026', 'Banco do Brasil', 'Transferência recebida - Banco do Brasil', 'TRANSF ENTRADA', '', '', '', '500,00', '', 'Inter', 'Transferência'],
  // D1: categoria de transferência com valor na coluna Entrada (protótipo ignora no Transferido; o app soma)
  ['13/03/2026', 'Nubank', 'Pix entre contas recebido', 'TRANSF ENTRADA', '', '250,00', '', '', '', 'Inter', 'Transferência'],
  ['14/03/2026', 'Inter', 'Show', 'Lazer e Bem-estar', 'Eventos', '', '1.200,00', '', '', '', 'Desejos'],
  ['15/03/2026', 'Inter', 'Aplicação CDB', 'Poupança e Investimentos', 'CDB', '', '1.000,00', '', '', '', 'Futuro financeiro'],
  ['18/03/2026', 'Nubank', 'Escola inglês', 'Educação', 'Cursos', '', '389,00', '', '', '', 'Necessidades'],
  ['20/03/2026', 'Nubank', 'Prestação carro', 'Dívidas e Ônus Reais', 'Financiamento', '', '950,00', '', '', '', 'Dívida'],
  ['22/03/2026', 'C6 Bank', 'Conta de luz', 'Contas Essenciais', 'Energia', '', '187,62', '', '', '', 'Necessidades'],
  ['23/03/2026', 'Sicredi', 'IPVA parcela', 'Impostos e Taxas', 'IPVA', '', '-312,40', '', '', '', 'Necessidades'],
  ['25/03/2026', 'Mercado Pago', 'Venda usado e taxa', 'Pagamentos a Terceiros', '', '150,00', '12,50', '', '', '', 'A classificar'],
  ['27/03/2026', 'Nubank', 'Presente aniversário', 'Doações e Ajuda Familiar', '', '', '180,00', '', '', '', 'Desejos'],
  ['28/03/2026', 'CEF 1', 'Saque', 'Saques', '', '', '300,00', '', '', '', 'A classificar'],
  ['29/03/2026', 'Honda', 'Revisão moto', 'Transporte', 'Manutenção', '', '640,00', '', '', '', 'Necessidades'],
  ['30/03/2026', 'Itaú', 'Despesa sem grupo', 'Despesas Gerais', '', '', '25,00', '', '', '', ''],
  ['15/12/2025', 'Banco do Brasil', 'Décimo terceiro', 'Receitas', 'Salário', '4.250,00', '', '', '', '', 'Receita'],
  ['20/12/2025', 'Nubank', 'Ceia de Natal', 'Alimentação', 'Mercado', '', '945,30', '', '', '', 'Necessidades'],
  ['29/02/2028', 'Nubank', 'Data bissexta futura', 'Alimentação', '', '', '10,00', '', '', '', 'Necessidades'],
  // linhas ignoradas pela importação (contadas no resumo)
  ['', 'Nubank', 'Linha sem data', 'Alimentação', '', '', '15,00', '', '', '', 'Necessidades'],
  ['31/03/2026', 'Nubank', 'Linha sem valor', 'Alimentação', '', '', '', '', '', '', 'Necessidades'],
]
// Aba sem coluna Conta: a conta vem do nome da aba (US4-2)
const abaCarteira = [
  ['Data', 'Descrição', 'Categoria', 'Saída', 'Grupo'],
  ['16/03/2026', 'Feira', 'Alimentação', '64,20', 'Necessidades'],
  ['17/03/2026', 'Padaria', 'Alimentação', '18,90', 'Necessidades'],
]
// Aba de resumo: sem "Data"/"Descrição" na 1ª linha → ignorada (US4-1)
const abaResumo = [['Resumo anual'], ['Total', 12345]]

const wb = XLSX.utils.book_new()
XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet([CAB, ...linhas]), 'Lançamentos')
XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(abaCarteira), 'Carteira')
XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(abaResumo), 'Resumo')
const fixtures = path.join(raiz, 'domain/src/test/resources/fixtures')
fs.mkdirSync(fixtures, { recursive: true })
const xlsxPath = path.join(fixtures, 'planilha-teste.xlsx')
fs.writeFileSync(xlsxPath, XLSX.write(wb, { type: 'buffer', bookType: 'xlsx' }))

// 4) Importa de volta com a função do protótipo
const lido = XLSX.read(fs.readFileSync(xlsxPath), { type: 'buffer', cellDates: false })
const imp = P.importWorkbook(lido)
const lancs = imp.importados
const c = v => Math.round(v * 100)

fs.writeFileSync(
  path.join(fixtures, 'planilha-teste.lancamentos.json'),
  JSON.stringify(
    {
      origem: 'importWorkbook() do protótipo sobre planilha-teste.xlsx',
      abasLidas: imp.lidas,
      linhasSemData: imp.semCab,
      lancamentos: lancs.map(l => ({
        data: l.data,
        conta: l.conta,
        descricao: l.descricao,
        categoria: l.categoria,
        subcategoria: l.subcategoria,
        grupo: l.grupo,
        entrada: c(l.entrada),
        saida: c(l.saida),
        transfEntrada: c(l.transfEntrada),
        transfSaida: c(l.transfSaida),
        contaVinculada: l.contaVinculada,
        ehTransferencia: P.isTransf(l),
      })),
    },
    null,
    2,
  ) + '\n',
)

// 5) Indicadores por período
const filtra = (mes, ano) => l => {
  const [y, m] = l.data.split('-')
  return (ano === 0 || +y === ano) && (mes === 0 || +m === mes)
}
const anos = [...new Set(lancs.map(l => +l.data.slice(0, 4)))].sort((a, b) => b - a)
const periodos = [{ mes: 0, ano: 0 }]
for (const ano of anos) {
  periodos.push({ mes: 0, ano })
  for (let mes = 1; mes <= 12; mes++) if (lancs.some(filtra(mes, ano))) periodos.push({ mes, ano })
}

function indicadoresPrototipo(lista, anoGrafico) {
  const a = P.agg(P.semTransf(lista))
  const t = P.agg(lista.filter(P.isTransf))
  const g = P.grupoTotais(lista)
  const cats = P.despesasPorCat(lista)
  const meses = Array.from({ length: 12 }, (_, i) => {
    const ls = lancs.filter(l => +l.data.slice(0, 4) === anoGrafico && +l.data.slice(5, 7) === i + 1 && !P.isTransf(l))
    const x = P.agg(ls)
    return { mes: i + 1, receitas: c(x.ent), despesas: c(x.sai) }
  })
  const contas = [...new Set(lancs.map(l => l.conta))].sort().map(conta => {
    const ls = lista.filter(l => l.conta === conta)
    const base = P.agg(P.semTransf(ls))
    return {
      conta,
      entradas: c(base.ent),
      saidas: c(base.sai),
      resultado: c(base.saldo),
      transfRecebidas: c(ls.reduce((s, l) => s + l.transfEntrada, 0)),
      transfEnviadas: c(ls.reduce((s, l) => s + l.transfSaida, 0)),
      quantidade: ls.length,
    }
  })
  return {
    receitas: c(a.ent),
    despesas: c(a.sai),
    resultado: c(a.saldo),
    transferido: c(t.transfEnt),
    quantidade: lista.length,
    regra: { necessidades: c(g.Necessidades), desejos: c(g.Desejos), futuro: c(g.Futuro) },
    categorias: cats.map(x => ({ nome: x.nome, valor: c(x.valor) })),
    graficoMensal: { ano: anoGrafico, meses },
    contas,
  }
}

// D1: no app, Entrada/Saída de lançamentos de transferência contam como recebido/enviado (regra T2).
function aplicarDivergencias(proto, lista) {
  const esperado = structuredClone(proto)
  const transf = lista.filter(P.isTransf)
  esperado.transferido = proto.transferido + transf.reduce((s, l) => s + c(l.entrada), 0)
  for (const ct of esperado.contas) {
    const ls = transf.filter(l => l.conta === ct.conta)
    ct.transfRecebidas += ls.reduce((s, l) => s + c(l.entrada), 0)
    ct.transfEnviadas += ls.reduce((s, l) => s + c(l.saida), 0)
  }
  return esperado
}

const resultado = periodos.map(({ mes, ano }) => {
  const lista = lancs.filter(filtra(mes, ano))
  const anoGrafico = ano === 0 ? anos[0] : ano
  const prototipo = indicadoresPrototipo(lista, anoGrafico)
  return { mes, ano, prototipo, esperado: aplicarDivergencias(prototipo, lista) }
})

const golden = path.join(raiz, 'domain/src/test/resources/golden')
fs.mkdirSync(golden, { recursive: true })
fs.writeFileSync(
  path.join(golden, 'resumos.json'),
  JSON.stringify(
    {
      gerador: 'scripts/gerar-golden.mjs',
      fonte: 'docs/referencia/financas-pessoal.html',
      divergencias: 'docs/referencia/README.md (D1 aplicada em "esperado"; D4 não gerada)',
      unidade: 'centavos',
      periodos: resultado,
    },
    null,
    2,
  ) + '\n',
)

console.log(`abas lidas: ${imp.lidas.join(', ')} | lançamentos: ${lancs.length} | sem data: ${imp.semCab} | períodos: ${resultado.length}`)
const marco = resultado.find(p => p.mes === 3 && p.ano === 2026)
console.log('Março/2026 protótipo:', JSON.stringify({ r: marco.prototipo.receitas, d: marco.prototipo.despesas, res: marco.prototipo.resultado, tr: marco.prototipo.transferido, q: marco.prototipo.quantidade }))
console.log('Março/2026 esperado :', JSON.stringify({ tr: marco.esperado.transferido }))
