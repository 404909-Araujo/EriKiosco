# Imagen de EriKiosco para la nube: la app web (Angular) y la API (Spring Boot) en un solo contenedor.
#   docker build -t erikiosco .
# La configuración va por variables de entorno (ver application-prod.properties): DB_URL, DB_USER, DB_PASSWORD
# y, opcionalmente, JWT_SECRET. Si falta, se genera sola en logs/jwt-secret.txt. El primer ADMIN se crea
# desde la pantalla de entrada (o con ADMIN_NOMBRE / ADMIN_CONTRASENA).

# 1) Aplicación web
FROM node:22-alpine AS web
WORKDIR /app/frontend
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY frontend/ ./
RUN npm run build

# 2) Backend (los tests se corren antes, en la máquina de desarrollo: necesitan las bases de datos)
FROM eclipse-temurin:21-jdk-alpine AS api
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# (por si el repositorio se clonó en Windows con fines de línea CRLF)
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src/ src/
COPY --from=web /app/frontend/dist/frontend/browser/ frontend/dist/frontend/browser/
RUN ./mvnw -q -B package -DskipTests && cp target/EriKiosco-*.jar /app/erikiosco.jar

# 3) Imagen final: solo el runtime de Java y el jar, con un usuario sin privilegios
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S kiosco && adduser -S kiosco -G kiosco
WORKDIR /app
COPY --from=api /app/erikiosco.jar ./erikiosco.jar
# El log se escribe en ./logs: la carpeta tiene que existir y ser del usuario sin privilegios.
RUN mkdir -p /app/logs && chown -R kiosco:kiosco /app/logs
USER kiosco
ENV SPRING_PROFILES_ACTIVE=prod \
    TZ=America/Argentina/Buenos_Aires \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s CMD wget -qO- http://localhost:${PORT:-8080}/estado || exit 1
ENTRYPOINT ["java", "-jar", "/app/erikiosco.jar"]
