# ---------- Etapa 1: compilar el .jar (imagen con JDK y Maven Wrapper) ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Primero solo lo necesario para descargar dependencias.
# Docker guarda esta capa en caché: si solo cambias código, no se vuelven a bajar.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# Por si el archivo llega con saltos de línea de Windows (CRLF)
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw && ./mvnw -q dependency:go-offline

COPY src/ src/
# Los tests ya los pasa CI (necesitan Testcontainers); aquí solo empaquetamos
RUN ./mvnw -q package -DskipTests

# ---------- Etapa 2: ejecutar (imagen pequeña, solo JRE) ----------
FROM eclipse-temurin:21-jre
WORKDIR /app

# No ejecutar como root dentro del contenedor
RUN useradd --system --uid 1001 ensayo
COPY --from=build /app/target/*.jar app.jar
USER ensayo

EXPOSE 8080
# Que Java use como máximo el 75 % de la RAM que tenga el contenedor
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]