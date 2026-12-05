# Regras de R8 que o módulo :data repassa ao app.

# Apache POI (só HSSF, para .xls — ADR 0003) e o log4j-api que ele usa referenciam classes que não existem
# no Android (java.awt, OSGi, anotações de build). A leitura de .xls não passa por esses caminhos.
-dontwarn java.awt.**
-dontwarn javax.imageio.**
-dontwarn javax.swing.**
-dontwarn javax.xml.stream.**
-dontwarn org.osgi.**
-dontwarn aQute.bnd.annotation.**
-dontwarn edu.umd.cs.findbugs.annotations.**
-dontwarn com.github.luben.zstd.**
-dontwarn org.apache.logging.log4j.**

# POI instancia registros e funções por reflexão; manter o pacote evita falhas que só apareceriam em release.
-keep class org.apache.poi.** { *; }
-keep class org.apache.logging.log4j.** { *; }
