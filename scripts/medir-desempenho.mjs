#!/usr/bin/env node
// Mede o desempenho com 10.000 lançamentos (T165, SC-005) e compara com as metas.
//
//   node scripts/medir-desempenho.mjs              celular conectado por USB (números válidos)
//   node scripts/medir-desempenho.mjs --emulador   só para conferir o roteiro; números de emulador não valem
//
// Precisa de um aparelho com Android 9 ou mais novo, depuração USB ligada e a tela desbloqueada. O app de medição
// (build benchmarkRelease) é instalado pelo Gradle; o semeador de 10.000 lançamentos só existe nesse build.
import { execFileSync, spawnSync } from 'node:child_process'
import { existsSync, readdirSync, readFileSync, statSync } from 'node:fs'
import { join } from 'node:path'
import { fileURLToPath } from 'node:url'

const emulador = process.argv.includes('--emulador')
const raiz = fileURLToPath(new URL('..', import.meta.url))
const sdk = process.env.ANDROID_HOME || process.env.ANDROID_SDK_ROOT || join(process.env.LOCALAPPDATA ?? '', 'Android', 'Sdk')
const adb = join(sdk, 'platform-tools', process.platform === 'win32' ? 'adb.exe' : 'adb')

function aparelhos() {
  const saida = execFileSync(adb, ['devices'], { encoding: 'utf8' })
  return saida.split('\n').slice(1).map((l) => l.trim().split(/\s+/)).filter(([id, estado]) => id && estado === 'device').map(([id]) => id)
}

const lista = aparelhos().filter((id) => emulador === id.startsWith('emulator-'))
if (lista.length === 0) {
  console.error(emulador ? 'Nenhum emulador ligado.' : 'Nenhum celular conectado por USB (adb devices). Ligue a depuração USB e desbloqueie a tela.')
  process.exit(1)
}
const serial = lista[0]
console.log(`Medindo em ${serial}${emulador ? ' (emulador: números só de referência)' : ''}…`)

const gradlew = join(raiz, process.platform === 'win32' ? 'gradlew.bat' : 'gradlew')
const argumentos = [':benchmark:connectedBenchmarkReleaseAndroidTest']
if (emulador) argumentos.push('-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR,LOW-BATTERY')
const execucao = spawnSync(process.platform === 'win32' ? `"${gradlew}"` : gradlew, argumentos, { cwd: raiz, stdio: 'inherit', shell: process.platform === 'win32', env: { ...process.env, ANDROID_SERIAL: serial } })
if (execucao.status !== 0) {
  console.error(`A medição falhou (${execucao.error?.message ?? `código ${execucao.status}`}).`)
  process.exit(execucao.status ?? 1)
}

function ultimoResultado(pasta) {
  if (!existsSync(pasta)) return null
  const arquivos = []
  const visitar = (dir) => readdirSync(dir).forEach((n) => {
    const p = join(dir, n)
    if (statSync(p).isDirectory()) visitar(p)
    else if (n.endsWith('benchmarkData.json')) arquivos.push(p)
  })
  visitar(pasta)
  return arquivos.sort((a, b) => statSync(b).mtimeMs - statSync(a).mtimeMs)[0] ?? null
}

const arquivo = ultimoResultado(join(raiz, 'benchmark', 'build', 'outputs', 'connected_android_test_additional_output'))
if (!arquivo) {
  console.error('A medição terminou, mas o arquivo de resultados não foi encontrado.')
  process.exit(1)
}
const medidas = Object.fromEntries(JSON.parse(readFileSync(arquivo, 'utf8')).benchmarks.map((b) => [b.name, b]))
const metrica = (teste, nome) => medidas[teste]?.metrics?.[nome]?.median
const amostra = (teste, nome, p) => medidas[teste]?.sampledMetrics?.[nome]?.[p]

// Metas da SC-005: abertura a frio < 2 s; rolagem sem travar (quadros dentro do prazo da tela); filtro < 300 ms.
const linhas = [
  ['Abertura a frio, com Baseline Profile (mediana)', metrica('aberturaAFrioComBaselineProfile', 'timeToInitialDisplayMs'), 2000, 'ms'],
  ['Abertura a frio, sem profile (mediana)', metrica('aberturaAFrioSemProfile', 'timeToInitialDisplayMs'), 2000, 'ms'],
  ['Rolagem: atraso dos quadros (P90, negativo = no prazo)', amostra('rolarListaCom10Mil', 'frameOverrunMs', 'P90'), 0, 'ms'],
  ['Busca: quadro mais lento (P99)', amostra('filtrarPelaBuscaCom10Mil', 'frameDurationCpuMs', 'P99'), 300, 'ms'],
]
console.log('\nResultado (SC-005)')
let falhou = false
for (const [nome, valor, meta, unidade] of linhas) {
  const ok = typeof valor === 'number' && valor < meta
  falhou ||= !ok
  const texto = typeof valor === 'number' ? `${valor.toFixed(1)} ${unidade}` : 'sem dado'
  console.log(`${ok ? 'OK    ' : 'FALHOU'} ${nome}: ${texto} (meta < ${meta} ${unidade})`)
}
console.log(`\nDetalhes: ${arquivo}`)
if (emulador) console.log('Emulador: use os números só para conferir o roteiro. A medição oficial é num celular.')
process.exit(falhou && !emulador ? 1 : 0)
