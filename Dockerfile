# Etapa 1: Build con Gradle
FROM gradle:8.10-jdk21 AS build

# Copiar solo los archivos de Gradle primero para aprovechar el cache
COPY gradle gradle
COPY build.gradle.kts settings.gradle.kts gradlew gradle.properties ./
RUN chmod +x gradlew

# Copiar el código fuente
COPY alba-core alba-core
COPY alba-app alba-app

# Build el JAR del backend (sin tests para ahorrar tiempo)
RUN ./gradlew :alba-app:bootJar --no-daemon

# Etapa 2: Runtime con Eclipse Temurin (ligero)
FROM eclipse-temurin:21-jre-alpine

# Usuario no-root por seguridad
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Puerto del servidor
EXPOSE 8080

# Flags JVM optimizados para 512MB de RAM en Render
ENV JAVA_OPTS="-Xmx256m -XX:+UseSerialGC -XX:+UseCompressedOops -XX:-OmitStackTraceInFastThrow"

# Copiar el JAR del stage de build (Gradle image usa /home/gradle como working dir)
COPY --from=build /home/gradle/alba-app/build/libs/alba-app-0.0.1-SNAPSHOT.jar app.jar

# Comando de inicio
ENTRYPOINT ["sh", "-c", "java ${JAVA_OPTS} -jar app.jar"]
