FROM eclipse-temurin:25-jdk AS compilacion
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline
COPY src/ src/
RUN ./mvnw -B -ntp clean package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --create-home --uid 10001 aplicacion
COPY --from=compilacion /app/target/*.jar /app/academic-api.jar
RUN chown aplicacion:aplicacion /app/academic-api.jar
USER aplicacion
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/academic-api.jar"]
