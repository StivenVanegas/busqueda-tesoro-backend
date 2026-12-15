# Etapa 1: compila el .jar con el wrapper de Maven
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Primero solo lo necesario para bajar dependencias: así Docker las reutiliza
# mientras no cambie el pom.xml
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline

COPY src src
RUN ./mvnw -B -q package -DskipTests

# Etapa 2: solo el JRE y el .jar
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system --no-create-home app
COPY --from=build /app/target/*.jar app.jar
USER app

# El plan gratis de Render tiene 512 MB: Java usa como máximo el 75 % para el heap
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -Xss512k"

# Render define PORT; application.yaml lo usa (8080 por defecto)
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
