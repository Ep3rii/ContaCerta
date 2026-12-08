// Spec 005, FR-006: fora de ui/components, as telas só montam peças prontas.
// Telas antigas fora da regra ficam em config/codigo-limpo/telas-pendentes.txt, que só pode diminuir.

abstract class VerificarPecasVisuais : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val telas: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val pendentes: RegularFileProperty

    @get:Internal
    abstract val raiz: DirectoryProperty

    @TaskAction
    fun verificar() {
        val usos: Map<String, List<String>> =
            telas.files.associate { it.relativeTo(raiz.get().asFile).invariantSeparatorsPath to elementosDiretos(it) }.filterValues { it.isNotEmpty() }
        val conhecidas: Set<String> = pendentes.get().asFile.readLines().filter { it.isNotBlank() }.toSet()
        val novas: List<String> = (usos - conhecidas).map { (tela, elementos) -> "$tela: usa ${elementos.joinToString()}; crie ou use uma peça de ui/components" }
        val resolvidas: List<String> = (conhecidas - usos.keys).map { "$it: já cumpre a regra ou não existe; tire da lista de telas pendentes" }
        val erros: List<String> = (novas + resolvidas).sorted()
        if (erros.isNotEmpty()) throw GradleException("Peças visuais (spec 005, FR-006):\n" + erros.joinToString("\n"))
    }

    private fun elementosDiretos(tela: File): List<String> =
        tela.readLines().mapNotNull { ELEMENTO.find(it)?.groupValues?.get(1) }.filterNot { it in LIVRES || it.startsWith("Experimental") }

    private companion object {
        val ELEMENTO = Regex("""^import androidx\.compose\.(?:material3|foundation(?:\.text)?)\.(\w+|\*)$""")

        /** Tema, estrutura da tela e comportamento: não desenham nada sozinhos. */
        val LIVRES =
            setOf(
                "MaterialTheme", "Scaffold", "isSystemInDarkTheme", "SnackbarHostState", "SnackbarResult", "SnackbarDuration", "rememberModalBottomSheetState",
                "clickable", "verticalScroll", "horizontalScroll", "rememberScrollState", "KeyboardOptions", "KeyboardActions",
            )
    }
}

val verificarPecasVisuais =
    tasks.register<VerificarPecasVisuais>("verificarPecasVisuais") {
        group = "verification"
        description = "Confere se as telas só usam elementos visuais de ui/components."
        raiz.set(layout.projectDirectory)
        pendentes.set(layout.projectDirectory.file("config/codigo-limpo/telas-pendentes.txt"))
        telas.from(fileTree("app/src/main/kotlin") { include("**/*.kt"); exclude("**/ui/components/**", "**/ui/theme/**") })
    }

subprojects { tasks.matching { it.name == "detekt" }.configureEach { dependsOn(verificarPecasVisuais) } }
