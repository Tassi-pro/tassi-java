# Guide de démarrage rapide - Tassi Java SDK

Ce guide vous accompagne pas à pas pour installer et utiliser le SDK Tassi.

## Étape 1 : Installer Java et Maven

### Windows

1. Téléchargez le JDK depuis [adoptium.net](https://adoptium.net/)
2. Installez Maven depuis [maven.apache.org](https://maven.apache.org/download.cgi)
3. Ajoutez les binaires au PATH

### Linux (Ubuntu/Debian)

```bash
sudo apt update
sudo apt install -y openjdk-11-jdk maven
```

### macOS

```bash
brew install openjdk@11 maven
```

### Vérifier l'installation

```bash
java -version
mvn -version
```

## Étape 2 : Créer votre projet

```bash
# Créer la structure du projet
mkdir -p mon-projet-tassi/src/main/java/com/monprojet
cd mon-projet-tassi
```

## Étape 3 : Créer le fichier pom.xml

Créez le fichier `pom.xml` à la racine :

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.monprojet</groupId>
    <artifactId>mon-projet-tassi</artifactId>
    <version>1.0.0</version>

    <properties>
        <maven.compiler.source>11</maven.compiler.source>
        <maven.compiler.target>11</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>com.tassi</groupId>
            <artifactId>tassi-sdk</artifactId>
            <version>1.0.0</version>
        </dependency>
    </dependencies>
</project>
```

## Étape 4 : Installer Tassi

### Option A : Via Maven Central (quand publié)

```bash
mvn install
```

### Option B : Via référence locale

```bash
# Cloner le SDK
git clone https://github.com/Tassi-pro/tassi-java.git

# Installer dans le repo local Maven
cd tassi-java
mvn install

# Revenir à votre projet
cd ../mon-projet-tassi
```

## Étape 5 : Créer votre application

Créez le fichier `src/main/java/com/monprojet/App.java` :

```java
package com.monprojet;

import com.tassi.*;
import com.google.gson.JsonArray;

public class App {
    public static void main(String[] args) {
        // Configuration
        Tassi.setApiKey("votre_cle_api_ici");
        Tassi.setEnvironment("sandbox");

        System.out.println("Tassi SDK version: " + Tassi.VERSION);

        try {
            // Test de connexion
            TassiObject result = TassiPackage.all();
            JsonArray packages = result.get("packages").getAsJsonArray();

            System.out.println("Connexion réussie!");
            System.out.println("Nombre de packages: " + packages.size());

        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
        }
    }
}
```

## Étape 6 : Exécuter

```bash
mvn compile exec:java -Dexec.mainClass="com.monprojet.App"
```

**Sortie attendue :**
```
Tassi SDK version: 1.0.0
Connexion réussie!
Nombre de packages: 5
```

## Exemples d'utilisation

### Exemple 1 : Lister les packages

```java
package com.monprojet;

import com.tassi.*;
import com.google.gson.JsonArray;

public class ListPackages {
    public static void main(String[] args) {
        Tassi.setApiKey("votre_cle");
        Tassi.setEnvironment("sandbox");

        try {
            TassiObject result = TassiPackage.all();
            JsonArray packages = result.get("packages").getAsJsonArray();

            for (int i = 0; i < packages.size(); i++) {
                var pkg = packages.get(i).getAsJsonObject();
                System.out.println("Package " + pkg.get("id") + ":");
                System.out.println("  - Tracking: " + pkg.get("tracking_number"));
                System.out.println("  - Status: " + pkg.get("status"));
                System.out.println("  - Description: " + pkg.get("description"));
                System.out.println();
            }

        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
        }
    }
}
```

### Exemple 2 : Créer et confirmer une expédition

```java
package com.monprojet;

import com.tassi.*;
import com.google.gson.JsonArray;
import java.util.HashMap;
import java.util.Map;

public class CreateShipment {
    public static void main(String[] args) {
        Tassi.setApiKey("votre_cle");
        Tassi.setEnvironment("sandbox");

        // Préparer les données
        Map<String, Object> customer = new HashMap<>();
        customer.put("first_name", "John");
        customer.put("last_name", "Doe");
        customer.put("email", "john@example.com");
        customer.put("address", "123 Main St");
        customer.put("city", "Cotonou");
        customer.put("country_code", "BJ");

        Map<String, Object> pkg = new HashMap<>();
        pkg.put("description", "Test package");
        pkg.put("weight", 2.5);
        pkg.put("dimensions", "20x15x10");
        pkg.put("declared_value", "50");
        pkg.put("currency", "XOF");

        Map<String, Object> shipmentData = new HashMap<>();
        shipmentData.put("marketplace_id", "1");
        shipmentData.put("customer", customer);
        shipmentData.put("pickup_point_id", 4);
        shipmentData.put("package", pkg);

        try {
            // Étape 1: Créer l'expédition
            TassiObject result = Shipment.create(shipmentData);
            JsonArray options = result.get("delivery_options").getAsJsonArray();

            System.out.println("Options de livraison:");
            for (int i = 0; i < options.size(); i++) {
                var option = options.get(i).getAsJsonObject();
                System.out.println("  - " + option.get("option_type") + ": " + option.get("cost"));
            }

            // Étape 2: Confirmer avec la première option
            int routeId = options.get(0).getAsJsonObject()
                    .get("route").getAsJsonObject()
                    .get("id").getAsInt();

            TassiObject confirmation = Shipment.confirm(routeId);
            System.out.println("\nExpédition confirmée!");
            System.out.println("Message: " + confirmation.getString("message"));

        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
        }
    }
}
```

### Exemple 3 : Gérer une marketplace

```java
package com.monprojet;

import com.tassi.*;
import com.google.gson.JsonArray;

public class ManageMarketplace {
    public static void main(String[] args) {
        Tassi.setApiKey("votre_cle");
        Tassi.setEnvironment("sandbox");

        try {
            // Récupérer une marketplace
            TassiObject marketplace = Marketplace.retrieve(1);
            System.out.println("Marketplace: " + marketplace.getString("name"));
            System.out.println("Active: " + marketplace.getBoolean("is_active"));

            // Historique du wallet
            Marketplace mp = new Marketplace(1);
            TassiObject history = mp.getWalletHistory();
            JsonArray movements = history.get("wallet_movements").getAsJsonArray();

            System.out.println("Mouvements: " + movements.size());
            for (int i = 0; i < movements.size(); i++) {
                var movement = movements.get(i).getAsJsonObject();
                System.out.println("  - " + movement.get("action") + ": " + movement.get("amount"));
            }

        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
        }
    }
}
```

## Structure recommandée du projet

```
mon-projet-tassi/
├── pom.xml
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── monprojet/
│       │           └── App.java
│       └── resources/
│           └── config.properties
└── .gitignore
```

### config.properties

```properties
tassi.api_key=votre_cle_api
tassi.environment=sandbox
```

### Charger la configuration

```java
import java.io.InputStream;
import java.util.Properties;

Properties props = new Properties();
try (InputStream input = App.class.getClassLoader().getResourceAsStream("config.properties")) {
    props.load(input);
    Tassi.setApiKey(props.getProperty("tassi.api_key"));
    Tassi.setEnvironment(props.getProperty("tassi.environment"));
}
```

### .gitignore

```
target/
*.class
*.jar
*.log
.idea/
*.iml
.vscode/
config.properties
```

## Gestion des erreurs

```java
import com.tassi.*;
import com.tassi.exception.*;

try {
    TassiObject pkg = TassiPackage.retrieve(999999);
} catch (NotFoundException e) {
    System.out.println("Package non trouvé");
} catch (ApiConnectionException e) {
    System.out.println("Erreur HTTP " + e.getHttpStatus() + ": " + e.getMessage());
} catch (InvalidRequestException e) {
    System.out.println("Paramètres invalides: " + e.getMessage());
} catch (TassiException e) {
    System.out.println("Erreur Tassi: " + e.getMessage());
}
```

## Récapitulatif des méthodes

| Ressource | Méthode | Description |
|-----------|---------|-------------|
| **TassiPackage** | `all()` | Lister les packages |
| | `retrieve(id)` | Récupérer un package |
| | `update(id, params)` | Mettre à jour un package |
| **Shipment** | `create(params)` | Créer, obtenir options |
| | `confirm(routeId)` | Confirmer l'expédition |
| **Marketplace** | `retrieve(id)` | Récupérer une marketplace |
| | `update(id, params)` | Mettre à jour |
| | `getWalletHistory()` | Historique wallet |

## Commandes Maven utiles

```bash
# Compiler
mvn compile

# Lancer les tests
mvn test

# Créer le JAR
mvn package

# Installer dans le repo local
mvn install

# Nettoyer
mvn clean

# Exécuter une classe
mvn exec:java -Dexec.mainClass="com.monprojet.App"
```

## Prochaines étapes

1. **Lire la documentation complète** : [README.md](README.md)
2. **Explorer les tests** : Voir les fichiers dans `src/test/`
3. **Rejoindre la communauté** : [GitHub Issues](https://github.com/Tassi-pro/tassi-java/issues)

## Besoin d'aide ?

- **Documentation** : [README.md](README.md)
- **Issues** : [GitHub Issues](https://github.com/Tassi-pro/tassi-java/issues)

---

Vous êtes maintenant prêt à utiliser le SDK Tassi Java ! 🚀