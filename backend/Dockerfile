FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw .
COPY pom.xml .

RUN chmod +x mvnw
RUN ./mvnw dependency:go-offline

COPY src src

RUN ./mvnw clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# CA bundle for outbound HTTPS (Nominatim, Stripe, Resend, etc.)
RUN apk add --no-cache ca-certificates tzdata \
    && update-ca-certificates

RUN addgroup -S app && adduser -S app -G app

COPY --from=build /workspace/target/*.jar app.jar

USER app

EXPOSE 8080

ENTRYPOINT ["java","-Djava.net.preferIPv4Stack=true","-jar","app.jar"]