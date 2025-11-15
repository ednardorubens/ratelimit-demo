# RATE LIMIT
Projeto desenvolvido utilizando:
- **[Spring Boot](https://spring.io/projects/spring-boot)**
- **[Spring Cache](https://docs.spring.io/spring-boot/reference/io/caching.html)**
- **[Spring Actuator](https://docs.spring.io/spring-boot/reference/actuator/index.html)**
- **[Caffeine](https://github.com/ben-manes/caffeine)**
- **[Lombok](https://projectlombok.org/)**
- **[JaCoCo](https://www.eclemma.org/jacoco/)**
- **[JUnit5](https://junit.org/junit5/docs/current/user-guide/)**

# Requisitos para executar o projeto
- [Git](https://git-scm.com/)
- [JDK 17+](https://www.oracle.com/br/java/technologies/javase/jdk17-archive-downloads.html)

# Como executar o projeto
- Clone o projeto.
```bash
  git clone https://github.com/ednardorubens/ratelimit-demo.git
```
- Entre na pasta do projeto.
```bash
  cd ratelimit-demo
```
- Execute o comando abaixo para compilar o projeto.
```bash
  ./gradlew clean build
```
- Execute o comando abaixo para iniciar o banco de dados Mysql no docker e subir o projeto.
```bash
  ./gradlew bootRunDev
```
- Acesse o swagger do projeto em http://localhost:8080/swagger-ui.html.

# Descrição
Aplicação de exemplo de bloqueio de múltiplas requisições.
