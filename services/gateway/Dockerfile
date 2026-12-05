# gateway - imagen para Render (Web Service gratuito, contenedor Docker con JRE 21).
# Se construye desde la raíz del monorepositorio: docker build -f services/gateway/Dockerfile .
FROM maven:3.9-eclipse-temurin-21 AS construccion
WORKDIR /fuente
COPY . .
RUN mvn -B -q -ntp -pl services/gateway -am -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 bicisafe
COPY --from=construccion /fuente/services/gateway/target/gateway.jar app.jar
USER bicisafe
ENV PORT=8080 \
    JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
