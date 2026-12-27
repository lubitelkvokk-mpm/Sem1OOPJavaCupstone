# Отчет о контейнеризации Java-приложения и публикации Docker-образа

## Общая информация

- Проект: Finance CLI.
- Назначение: консольное приложение для регистрации пользователей, учета доходов и расходов, категорий и бюджетов.
- Язык и сборщик: Java 21 в Docker-среде, Maven.
- Репозиторий: https://github.com/lubitelkvokk-mpm/Sem1OOPJavaCupstone
- Docker Registry: Docker Hub.
- Базовое имя образа: `lubitelkvokk/finance-cli`.
- Теги: `latest` и полный SHA коммита `${{ github.sha }}`.
- Pipeline: GitHub Actions, workflow `.github/workflows/ci-cd.yml`.

## Выбор проекта

Finance CLI — консольное приложение на Java. Данные пользователей и кошельков сохраняются в CSV-файлы в каталоге `data/`.

Основные возможности:

- регистрация и вход пользователей;
- учет доходов и расходов;
- категории и бюджеты;
- статистика и история операций;
- экспорт и импорт данных;
- сохранение и загрузка кошелька.

Локальный запуск приложения до контейнеризации:

```bash
mvn package
java -jar target/finance-cli-1.0.0.jar
```

## Dockerfile

Текст Dockerfile:

```dockerfile
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
RUN mkdir -p /app/data && chown appuser:appgroup /app/data

COPY --from=builder --chown=appuser:appgroup /build/target/*.jar app.jar

USER appuser

ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Описание многоэтапной сборки

На первом этапе используется Maven и JDK для загрузки зависимостей и сборки исполняемого JAR-файла.

На втором этапе используется только JRE. Исходный код, Maven и инструменты сборки не копируются в runtime-образ.

Команда запуска задается через EXEC-форму `ENTRYPOINT`; Java-приложение становится основным процессом контейнера с PID 1.

## Pipeline GitHub Actions

Текст `.github/workflows/ci-cd.yml`:

```yaml
name: Docker CI/CD

on:
  push:
    branches: [main]
  pull_request:
    branches: [main]

jobs:
  build-and-publish:
    name: Build and Publish Docker Image
    runs-on: ubuntu-latest

    steps:
      - name: Checkout Source Code
        uses: actions/checkout@v4

      - name: Set up Docker Buildx
        uses: docker/setup-buildx-action@v3

      - name: Log in to Docker Hub
        if: github.event_name == 'push'
        uses: docker/login-action@v3
        with:
          username: ${{ secrets.DOCKER_USERNAME }}
          password: ${{ secrets.DOCKER_PASSWORD }}

      - name: Build Docker image and publish on main
        uses: docker/build-push-action@v6
        with:
          context: .
          push: ${{ github.event_name == 'push' }}
          tags: |
            ${{ secrets.DOCKER_USERNAME }}/finance-cli:latest
            ${{ secrets.DOCKER_USERNAME }}/finance-cli:${{ github.sha }}
```

### События запуска

- `push` в ветку `main`: сборка образа, вход в Docker Hub и публикация с тегами `latest` и SHA коммита.
- `pull_request` в ветку `main`: сборка образа с проверкой Dockerfile и возможности сборки, без публикации.

### Использованные Actions

- `actions/checkout@v4` получает исходный код.
- `docker/setup-buildx-action@v3` настраивает Docker Buildx.
- `docker/login-action@v3` выполняет авторизацию в Docker Hub только при push в `main`.
- `docker/build-push-action@v6` собирает Docker-образ из Dockerfile и отправляет его в Registry при push.

## Настройка секретов GitHub

В репозитории:

| Имя секрета | Значение |
|---|---|
| `DOCKER_USERNAME` | Логин Docker Hub, например `lubitelkvokk` |
| `DOCKER_PASSWORD` | Personal Access Token Docker Hub с разрешением на чтение/запись образов |

## Локальная проверка Dockerfile

Команды сборки и запуска:

```bash
docker build -t finance-cli .
docker run --rm -it \
  -v "$(pwd)/data:/app/data" \
  finance-cli
```

Проверенные команды CLI:

```text
help
register testuser testpassword
login testuser testpassword
stats
exit
```

## Проверка публикации образа

После успешного push в ветку `main` выполните:

```bash
docker pull lubitelkvokk/finance-cli:latest
docker run --rm -it \
  -v finance-cli-data:/app/data \
  lubitelkvokk/finance-cli:latest
```

Для запуска конкретной версии используйте SHA коммита:

```bash
docker pull lubitelkvokk/finance-cli:<COMMIT_SHA>
docker run --rm -it \
  -v finance-cli-data:/app/data \
  lubitelkvokk/finance-cli:<COMMIT_SHA>
```

Docker Hub URL: https://hub.docker.com/r/lubitelkvokk/finance-cli

## Результаты

В результате работы:

- Dockerfile реализован как multistage build;
- на build-stage выполняется сборка JAR с Maven;
- runtime-stage содержит только JRE и артефакт приложения;
- GitHub Actions собирает Docker-образ;
- образ публикуется в Docker Hub при push в ветку `main`;
- образу присваиваются теги `latest` и SHA коммита;
- Docker-образ загружается и запускается в интерактивном режиме;
- работа приложения проверена через CLI-команды.

## Скриншоты для отчета

![Настройка секретов](images/secret_settings.png)

![Успешный пайплайн](images/successfull_pipeline.png)

![Опубликованные теги образа](images/dockerhub_repo.png)

![Загрузка опубликованного образа](images/pull_image.png)

![Запуск контейнера](images/container_run.png)

![Состояние контейнера](images/container_status.png)
