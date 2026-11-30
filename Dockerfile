# Etapa 1: compila e empacota (o cache das dependências fica numa camada separada)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q package -DskipTests

# Etapa 2: só o JRE e o jar, rodando sem root
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 portaria
COPY --from=build /app/target/portaria-api-*.jar app.jar
USER portaria
EXPOSE 8080
# opções da JVM por variável, para cada ambiente ajustar (o render.yaml usa valores menores)
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "app.jar"]
