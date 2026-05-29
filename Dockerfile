# =============================================================================
# Build multi-stage do Centimeter-X
# Estágio 1: compila e empacota com Maven + JDK 21.
# Estágio 2: imagem enxuta com JRE 21, usuário não-root e healthcheck.
# =============================================================================

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Cache de dependências: copia só o pom primeiro.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B -DskipTests clean package

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

# Usuário não-root (boa prática de segurança de container).
RUN useradd --system --uid 1001 --create-home appuser
COPY --from=build /app/target/centimeter-x-api-*.jar app.jar
# Diretórios de dados (H2 em arquivo e uploads) com permissão para o usuário.
RUN mkdir -p /app/data && chown -R appuser:appuser /app
USER appuser

EXPOSE 8080
ENV JAVA_OPTS=""

HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
