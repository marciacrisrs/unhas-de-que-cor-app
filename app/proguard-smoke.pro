# Só para o build releaseSmoke (CI, nunca publicado).
# O runner de testes instrumentados roda no processo do app e precisa destas
# bibliotecas, que o R8 tira do release. O resto (MediaPipe, protobuf, código
# do app) passa pelas mesmas regras do release.
-keep class kotlin.** { *; }
-keep class kotlinx.** { *; }
-keep class androidx.tracing.** { *; }
-keep class androidx.test.** { *; }
-keep class br.com.unhasdequecor.data.vision.MediaPipeHandNailDetector { public *; }
