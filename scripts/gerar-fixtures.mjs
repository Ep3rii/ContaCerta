// Gera as planilhas de teste da importação (T084): dados fictícios, nunca empacotados no app (FR-026).
//
// Uso:
//   node scripts/gerar-fixtures.mjs                      # .xlsx (SheetJS) e os .csv
//   powershell -File scripts/converter-fixtures-excel.ps1 # .xlsx e .xls salvos pelo próprio Excel
//
// A planilha usa a biblioteca SheetJS embutida no protótipo (docs/referencia/financas-pessoal.html), como
// scripts/gerar-golden.mjs. As planilhas grandes (10.000 e 50.000 linhas) são geradas pelos próprios testes,
// em tempo de execução, para não inflar o repositório.
//
// Saída: data/src/test/resources/fixtures/importacao-*.{xlsx,csv}

import fs from 'node:fs'
import path from 'node:path'
import vm from 'node:vm'
import { fileURLToPath } from 'node:url'

const raiz = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')
const destino = path.join(raiz, 'data/src/test/resources/fixtures')
fs.mkdirSync(destino, { recursive: true })

const html = fs.readFileSync(path.join(raiz, 'docs/referencia/financas-pessoal.html'), 'utf8')
const libSrc = [...html.matchAll(/<script[^>]*>([\s\S]*?)<\/script>/g)].map(m => m[1]).find(s => s.includes('make_xlsx_lib'))
const ctx = { exports: {}, console }
vm.createContext(ctx)
vm.runInContext(libSrc, ctx)
const XLSX = ctx.exports

// Datas criadas com o Date da VM do SheetJS: um Date do Node não passa no `instanceof Date` de lá.
const DataVm = vm.runInContext('Date', ctx)
// Meia-noite no fuso local: o SheetJS converte datas para serial usando o fuso da máquina.
const d = (a, m, dia) => new DataVm(a, m - 1, dia)
const CABECALHO = ['Data', 'Conta', 'Descrição', 'Categoria', 'Subcategoria', 'Entrada', 'Saída',
  'Transf. Entrada', 'Transf. Saída', 'Conta Vinculada', 'Grupo 50/30/20']

// Cada linha documenta o caso que cobre. Resultado esperado está nos testes de :data (XlsxReaderTest etc.).
const lancamentos = [
  [d(2026, 1, 5), 'Banco do Brasil', 'Salário janeiro', 'Receitas', 'Salário', 8500, '', '', '', '', 'Receita'], // célula de data, número
  [d(2026, 1, 6), 'Nubank', 'Supermercado Pão de Açúcar', 'Alimentação', 'Mercado', '', 'R$ 487,30', '', '', '', 'Necessidades'], // R$ em texto
  ['10/01/2026', 'Nubank', 'Farmácia', 'Saúde', '', '', -45.9, '', '', '', 'Necessidades'], // data em texto, negativo
  [46037, 'Itaú', 'Transferência para Nubank', 'TRANSF SAIDA', '', '', '', '', '1.000,00', 'Nubank', 'Transferência'], // serial sem estilo = 15/01/2026
  ['15-01-26', 'Nubank', 'Transferência do Itaú', 'TRANSF ENTRADA', '', '', '', 1000, '', 'Itaú', 'Transferência'], // dd-mm-aa
  ['2026-01-20', 'Nubank', 'Ajuste', 'Despesas Gerais', '', 5, 7, '', '', '', 'A classificar'], // aaaa-mm-dd, misto
  ['', 'Nubank', 'Sem data', 'Alimentação', '', '', 10, '', '', '', 'Necessidades'], // sem data
  ['31/02/2026', 'Nubank', 'Data impossível', 'Alimentação', '', '', 10, '', '', '', 'Necessidades'], // sem data (inválida)
  [d(2026, 1, 21), 'Nubank', 'Sem valor', 'Alimentação', '', '', '', '', '', '', 'Necessidades'], // sem valor
  [d(2026, 1, 22), 'Nubank', 'Valor estranho', 'Alimentação', '', '', 'dez reais', '', '', '', 'Necessidades'], // inválida
  ['', '', '', '', '', '', '', '', '', '', ''], // linha vazia: pulada sem contar
  [d(2026, 1, 23), 'Nubank', 'Estorno', 'Alimentação', '', '', '(187,62)', '', '', '', 'Necessidades'], // parênteses
  [d(2026, 1, 24), 'Nubank', 'Duplicada', 'Alimentação', '', '', 20, '', '', '', 'Necessidades'],
  [d(2026, 1, 24), 'Nubank', 'Duplicada', 'Alimentação', '', '', 20, '', '', '', 'Necessidades'], // duplicada no arquivo
  [d(2026, 2, 1), 'Nubank', 'Cinema', 'Lazer e Bem-estar', '', '', 50, '', '', '', 'desejos'], // grupo em minúsculas
]

const carteira = [
  ['Data', 'Descrição', 'Categoria', 'Saída'], // sem Conta: conta = nome da aba
  [d(2026, 2, 3), 'Pipoca', 'Alimentação', 12.5],
  [d(2026, 2, 4), '', 'Alimentação', 3], // sem descrição
]

const resumo = [['Resumo de 2026'], [], ['Data', 'Descrição', 'Saída'], [d(2026, 1, 1), 'Não deve ser lido', 1]]

function planilha() {
  const wb = XLSX.utils.book_new()
  const aba = (linhas, nome) => XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(linhas, { dateNF: 'dd/mm/yyyy' }), nome)
  aba([CABECALHO, ...lancamentos], 'Lançamentos')
  aba(carteira, 'Carteira')
  aba(resumo, 'Resumo')
  aba([], 'Vazia')
  return wb
}

fs.writeFileSync(path.join(destino, 'importacao-sheetjs.xlsx'), XLSX.write(planilha(), { type: 'buffer', bookType: 'xlsx', bookSST: true }))

// CSV: mesma aba "Lançamentos", datas e valores como texto.
const texto = v => (v instanceof DataVm ? `${String(v.getDate()).padStart(2, '0')}/${String(v.getMonth() + 1).padStart(2, '0')}/${v.getFullYear()}` : typeof v === 'number' ? String(v).replace('.', ',') : v)
const linhasCsv = [CABECALHO, ...lancamentos].map(l => l.map(texto))
function csv(sep, aspasSempre = false) {
  const campo = c => (aspasSempre || c.includes(sep) || c.includes('"') || c.includes('\n') ? `"${c.replaceAll('"', '""')}"` : c)
  return linhasCsv.map(l => l.map(campo).join(sep)).join('\r\n') + '\r\n'
}
fs.writeFileSync(path.join(destino, 'importacao-ponto-e-virgula.csv'), '\uFEFF' + csv(';'))
fs.writeFileSync(path.join(destino, 'importacao-virgula.csv'), csv(',', true))
fs.writeFileSync(path.join(destino, 'importacao-tab.csv'), csv('\t'))
fs.writeFileSync(path.join(destino, 'importacao-windows-1252.csv'), Buffer.from(csv(';'), 'latin1'))
fs.writeFileSync(path.join(destino, 'importacao-sem-abas-validas.csv'), 'Nome;Valor\r\nFulano;10\r\n')
// Arquivo que não é planilha (ZIP corrompido).
fs.writeFileSync(path.join(destino, 'importacao-corrompido.xlsx'), Buffer.from('PK\u0003\u0004 isto não é uma planilha', 'latin1'))

console.log('fixtures geradas em', path.relative(raiz, destino))
