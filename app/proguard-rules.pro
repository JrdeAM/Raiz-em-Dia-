# Regras do ProGuard/R8 específicas do projeto ficam aqui.

# Os dados do app são lidos/gravados por nome (Firestore em mapas, JSON no celular e enums por
# `valueOf`). Mantém as classes de dados intactas para nada quebrar no APK de release.
-keep class br.com.skala.app.data.** { *; }
-keepclassmembers enum br.com.skala.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# No release, tira do APK os logs de depuração e de informação (podem conter nome e celular
# de clientes). Avisos e erros (Log.w / Log.e) continuam.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Mantém número de linha nos relatórios de erro, sem mostrar o nome dos arquivos de código.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
