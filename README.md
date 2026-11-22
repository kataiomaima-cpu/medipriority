# MediPriority — projet JEE (CHU Ibn Rochd)

Application web (Servlets / JSP / JPA-Hibernate / MySQL) déployée sur **WildFly 41**, JDK 25.
Principe : **l'IA extrait, le professionnel décide.**

## 1. Prérequis
- JDK 25, Maven 3.9+, MySQL, WildFly 41, Git.

## 2. Configurer la datasource MySQL dans WildFly (une seule fois)
1. Démarrer WildFly : `<WILDFLY_HOME>\bin\standalone.bat`
2. Dans un 2e terminal : `<WILDFLY_HOME>\bin\jboss-cli.bat --connect`
3. Exécuter (adapter le chemin du driver `mysql-connector-j-X.jar` et le mot de passe) :
```
module add --name=com.mysql --resources=C:\chemin\mysql-connector-j-X.jar --dependencies=jakarta.transaction.api
/subsystem=datasources/jdbc-driver=mysql:add(driver-name=mysql,driver-module-name=com.mysql,driver-class-name=com.mysql.cj.jdbc.Driver)
data-source add --name=MediPriorityDS --jndi-name=java:jboss/datasources/MediPriorityDS --driver-name=mysql --connection-url="jdbc:mysql://localhost:3306/medipriority?createDatabaseIfNotExist=true&serverTimezone=UTC" --user-name=root --password=VOTRE_MOT_DE_PASSE
```
> Ne jamais mettre le mot de passe dans Git. La datasource vit dans WildFly, pas dans le projet.
> Le nom JNDI `java:jboss/datasources/MediPriorityDS` est celui de `persistence.xml` : il doit être identique chez les 3 membres.

## 3. Construire et déployer
```
mvn clean package        # produit target/medipriority.war
copy target\medipriority.war <WILDFLY_HOME>\standalone\deployments\
```
Hibernate crée/met à jour les tables automatiquement (`hbm2ddl.auto=update`). Surveiller la console de WildFly : c'est là qu'apparaissent les vraies erreurs.

## 4. Tests
```
mvn test
```

## 5. Organisation
- Branches Git : `main`, `feature/patient`, `feature/professional`, `feature/admin`.
- **Ne pas modifier** les entités communes (`entity/`) sans accord des 3 membres.
- Voir `DATABASE_SCHEMA.md` (modèle de données) et `API_CONTRACTS.md` (qui fournit quoi à qui).

## 6. Module B (professionnel) — ce qui est fait
Entités, DAOs, analyse documentaire simulée, `ReviewService`, `PriorityAssessmentService`, tests unitaires.
Reste : contrôleur + JSP (voir `TODO.md`).
