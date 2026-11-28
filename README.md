# Philosopher Project

This project is following the requirements of the projet.pdf document

Each milestone of the project are kept in the git repo to see the previous version.

Project Architecture:
src/main/java : App source code
src/main/resources : configurations such as application.properties.
src/test/java : automatic tests

Useful commands :

To build and run the philosopher service: from the root do

(port 8080)
mvn package -pl philosopher-service -am
mvn -pl philosopher-service spring-boot:run

(port 8081)
mvn package -pl monitor-service -am
mvn -pl monitor-service spring-boot:run

To run the service, do:
mvn -pl philosopher-service spring-boot:run
mvn -pl monitor-service spring-boot:run

To check pom.xml validitie, do:
mvn validate

# To test the project

The selected service :
mvn -pl service-name test

To test everything :
mvn test

# TO DO

Gérer les cas où le philosophe crash de manière impromtues sans signaler son arrêt au gestionnaire d'identifiant
