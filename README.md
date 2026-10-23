# Philosopher Project

This project is following the requirements of the projet.pdf document

Each milestone of the project are kept in the git repo to see the previous version.

Project Architecture:
src/main/java : App source code
src/main/resources : configurations such as application.properties.
src/test/java : automatic tests

Useful commands :

 To build the philosopher service: from the root do 
 mvn package -pl philosopher-service -am

 To run the service, do:
 mvn -pl philosopher-service spring-boot:run

 To check pom.xml validitie, do:
 mvn validate