# ms-incidentes - imagen para Render (Web Service gratuito, contenedor Docker con JRE 21).
# Se construye desde la raíz del monorepositorio: docker build -f services/ms-incidentes/Dockerfile .
FROM maven:3.9-eclipse-temurin-21 AS construccion
WORKDIR /fuente
COPY . .
RUN mvn -B -q -ntp -pl services/ms-incidentes -am -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 bicisafe
COPY --from=construccion /fuente/services/ms-incidentes/target/ms-incidentes.jar app.jar
USER bicisafe
ENV PORT=8083 \
    JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"
EXPOSE 8083
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
