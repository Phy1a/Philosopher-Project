# Philosopher Project

This project is following the requirements of the projet.pdf document

Each milestone of the project are kept in the git repo to see the previous version.

Project Architecture:
src/main/java : App source code
src/main/resources : configurations such as application.properties.
src/test/java : automatic tests

Useful commands :

## Build the entire project through Docker Compose and start 5 philosophers:
```
mvn clean package
docker compose down
docker compose up -d --build --scale philosopher=5
```

To print the logs:
docker compose logs -f

To build and run the philosopher service: from the root do

(port 8081) Must be started first
```
mvn package -pl monitor-service -am
mvn -pl monitor-service spring-boot:run
```

(port 8090) Supervisor giving the forks (part 2), must be started before the philosophers
```
mvn package -pl supervisor-service -am
mvn -pl supervisor-service spring-boot:run
```

(port 8080)
```
mvn package -pl philosopher-service -am
mvn -pl philosopher-service spring-boot:run
```

To  simply run the services, without compilation do:
```
mvn -pl monitor-service spring-boot:run
mvn -pl supervisor-service spring-boot:run
mvn -pl philosopher-service spring-boot:run
```

Exec with Docker :
```
docker rm monitor
mvn package -pl monitor-service -am 
docker build -t monitor-service ./monitor-service
docker run --name monitor --network philosopher-network -p 8081:8081 monitor-service

docker rm philosopher
mvn package -pl philosopher-service -am 
docker build -t philosopher-service ./philosopher-service
docker run --name philosopher --network philosopher-network -e MONITOR_URL=http://monitor:8081 philosopher-service
```
## To see the dash board :
http://localhost:8081/

To check pom.xml validitie, do:
```
mvn validate
```
## To test the project

The selected service :
```
mvn -pl service-name test
```

To test everything :
```
mvn test
```

### TO DO

Gérer les cas où le philosophe crash de manière impromtues sans signaler son arrêt au gestionnaire d'identifiant
