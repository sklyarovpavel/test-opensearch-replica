Инструкция по запуску (Docker Compose, OpenSearch 2 ноды и Spring Boot)

1) Предпосылки:
   - Docker и Docker Compose установлены
   - Память на хосте: минимум ~4 ГБ свободно (OpenSearch чувствителен к памяти)

2) Сервисы:
   - OpenSearch кластер из 2 узлов (`opensearch-node1`, `opensearch-node2`) с отключенной безопасностью
   - OpenSearch Dashboards (`opensearch-dashboards`) на порту 5601
   - Приложение Spring Boot (`demo-app`) на порту 8080

3) Запуск:
   - В корне проекта выполните:
     docker compose up --build

   - Это соберет приложение и запустит все сервисы.
   - `opensearch-node1` доступен на `http://localhost:9200`
   - Dashboards: `http://localhost:5601`
   - Приложение: `http://localhost:8080`

4) API:
   - Создать документ:
     POST http://localhost:8080/api/items
     Body (JSON):
     {
       "title": "Пример",
       "content": "Тестовое содержимое"
     }
     Ответ:
     {
       "id": "<сгенерированный-id>"
     }

   - Получить по id:
     GET http://localhost:8080/api/items/{id}

   - Поиск:
     GET http://localhost:8080/api/items/search?q=текст

5) Индекс:
   - При старте приложения создается индекс `items` со схемой:
     - shards = 1
     - replicas = 1
   - Значит данные реплицируются между 2 узлами (одинаковые данные на узлах, не шардинг).

6) Переменные окружения (по умолчанию уже заданы в docker-compose.yml):
   - OPENSEARCH_HOST=opensearch-node1
   - OPENSEARCH_PORT=9200
   - APP_INDEX_NAME=items
   - APP_INDEX_SHARDS=1
   - APP_INDEX_REPLICAS=1

7) Остановка:
   - Ctrl+C (если запущено в foreground) или
     docker compose down

Примечания
- Для стабильности кластер ждет состояние как минимум yellow, после чего приложение стартует и создает индекс.
- OpenSearch запускается с `plugins.security.disabled=true` для упрощения локальной разработки. Не используйте это в продакшене.
надо сделать проект на java maven spring boot. нужно сделать docker compose файл со всей инфраструктурой. Нужно проверить работу opensearch, сделать 2 улза, в которых бьудут одинаковые данные, то есть это реплики, а не шарды. в java приложении надо сделать rest api для чтения данных и на наполнение данных, нужно чтобы сразу создавался индекс и рест апи на наполнение данных