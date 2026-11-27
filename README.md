# assemblee-cngei

`docker-compose up -d` per avviare il database Postgres
`./mvnw spring-boot:run` per lanciare l'applicativo su `localhost:8080`

La configurazione per il database e l'autenticazione e' in `application.yml`

## Risultati pubblici

`GET /assemblea/{id}/votazione/ultima/risultati` mostra, anche senza autenticazione, i risultati aggregati della votazione conclusa con l’ID più alto per l’assemblea indicata.
