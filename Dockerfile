# ==============================================================================
# Stage 1: Build (Компиляция и сборка артефакта)
# ==============================================================================
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /build

# Сначала копируем ТОЛЬКО pom.xml
COPY pom.xml .
# Скачиваем все зависимости проекта в отдельный слой
RUN mvn dependency:go-offline -B
# Копируем исходный код
COPY src ./src
# Собираем исполняемый JAR-архив вместе с тестами
RUN mvn package

# ==============================================================================
# Stage 2: Runtime (Запуск приложения)
# ==============================================================================
# Берем минимальный образ с JRE для запуска
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Создаем системную группу и пользователя без root-прав
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
RUN mkdir -p /app/data && chown appuser:appgroup /app/data

# Копируем артефакт из этапа "builder"
COPY --from=builder --chown=appuser:appgroup /build/target/*.jar app.jar

# Переключаемся на безопасного пользователя
USER appuser

ENTRYPOINT ["java", "-jar", "app.jar"]


