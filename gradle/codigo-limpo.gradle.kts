// Princípio VIII da constituição: limite de linhas e um tipo de primeiro nível por arquivo.
// Arquivos antigos fora da regra ficam em config/codigo-limpo/pendentes.txt, que só pode diminuir.

abstract class VerificarCodigoLimpo : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val fontes: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val pendentes: RegularFileProperty

    @get:Internal
    abstract val raiz: DirectoryProperty

    @TaskAction
    fun verificar() {
        val problemas: Map<String, String> =
            fontes.files.mapNotNull { arquivo -> problemaDe(arquivo)?.let { caminhoDe(arquivo) to it } }.toMap()
        val conhecidos: Set<String> = pendentes.get().asFile.readLines().filter { it.isNotBlank() }.toSet()
        val novos: List<String> = (problemas - conhecidos).map { (caminho, problema) -> "$caminho: $problema" }
        val resolvidos: List<String> = (conhecidos - problemas.keys).map { "$it: já cumpre a regra ou não existe; tire da lista de pendentes" }
        val erros: List<String> = (novos + resolvidos).sorted()
        if (erros.isNotEmpty()) throw GradleException("Código limpo (constituição, VIII):\n" + erros.joinToString("\n"))
    }

    private fun caminhoDe(arquivo: File): String = arquivo.relativeTo(raiz.get().asFile).invariantSeparatorsPath

    private fun problemaDe(arquivo: File): String? {
        val linhas: List<String> = arquivo.readLines()
        val tipos: Int = linhas.count { TIPO_DE_PRIMEIRO_NIVEL.containsMatchIn(it) }
        return when {
            linhas.size > MAXIMO_DE_LINHAS -> "${linhas.size} linhas (máximo $MAXIMO_DE_LINHAS)"
            tipos > 1 -> "$tipos tipos de primeiro nível (máximo 1)"
            else -> null
        }
    }

    private companion object {
        const val MAXIMO_DE_LINHAS = 300
        val TIPO_DE_PRIMEIRO_NIVEL = Regex("""^(@\S+ )*([a-z]+ )*(class|interface|object) [A-Za-z]""")
    }
}

val verificarCodigoLimpo =
    tasks.register<VerificarCodigoLimpo>("verificarCodigoLimpo") {
        group = "verification"
        description = "Confere o tamanho dos arquivos e a regra de um tipo por arquivo."
        raiz.set(layout.projectDirectory)
        pendentes.set(layout.projectDirectory.file("config/codigo-limpo/pendentes.txt"))
        fontes.from(listOf("app", "benchmark", "data", "domain").map { modulo -> fileTree("$modulo/src") { include("**/*.kt") } })
    }

// O detekt já roda no CI e nos gates locais.
subprojects { tasks.matching { it.name == "detekt" }.configureEach { dependsOn(verificarCodigoLimpo) } }
