FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src


RUN mkdir -p src/main/resources && cat > src/main/resources/application.properties << 'EOF'
spring.application.name=journalApp
spring.data.mongodb.uri=${MONGO_URI}
jwt.secret=${JWT_SECRET}
jwt.expiration=86400000
app.cors.allowed-origins=${APP_CORS_ALLOWED_ORIGINS}
app.rate-limit.max-tracked-keys=${RATE_LIMIT_MAX_TRACKED_KEYS:10000}
app.rate-limit.auth.requests-per-window=${AUTH_RATE_LIMIT_REQUESTS:10}
app.rate-limit.auth.window=${AUTH_RATE_LIMIT_WINDOW:1m}
app.rate-limit.reflections.requests-per-window=${REFLECTION_RATE_LIMIT_REQUESTS:5}
app.rate-limit.reflections.window=${REFLECTION_RATE_LIMIT_WINDOW:1h}
app.rate-limit.trusted-proxies=${APP_RATE_LIMIT_TRUSTED_PROXIES:}
ai.reflection.api-key=${AI_API_KEY:}
ai.reflection.model=${AI_MODEL:gpt-4o-mini}
EOF

RUN mvn package -DskipTests=true -B

FROM eclipse-temurin:21-jre-alpine AS runtime
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-Djava.security.egd=file:/dev/./urandom", "-jar", "app.jar"]