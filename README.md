# Tassi Java SDK

SDK Java officiel pour l'API Tassi - Solution complète de logistique et d'expédition.

> **Nouveau ?** Consultez le [Guide de démarrage rapide](QUICKSTART.md) pour une installation pas à pas.

## Table des matières

- [Installation](#installation)
- [Configuration](#configuration)
- [Utilisation](#utilisation)
- [Ressources disponibles](#ressources-disponibles)
- [Gestion des erreurs](#gestion-des-erreurs)
- [Tests](#tests)
- [Support](#support-et-contribution)

## Installation

### Prérequis

- Java 11 ou supérieur
- Maven 3.6+

### Via Maven

Ajoutez dans votre `pom.xml` :

```xml
<dependency>
    <groupId>com.tassi</groupId>
    <artifactId>tassi-sdk</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Via GitHub

```bash
# Cloner le repository
git clone https://github.com/Tassi-pro/tassi-java.git
cd tassi-java

# Installer dans le repository local Maven
mvn install
```

### Vérification

```java
import com.tassi.Tassi;

public class Main {
    public static void main(String[] args) {
        System.out.println("Version: " + Tassi.VERSION);
    }
}
```

## Configuration

```java
import com.tassi.Tassi;

// Configuration de base
Tassi.setApiKey("votre_cle_api");
Tassi.setEnvironment("sandbox"); // ou "live"
```

### Configuration avancée

```java
// Désactiver la vérification SSL (développement uniquement)
Tassi.setVerifySslCerts(false);

// URL de base personnalisée
Tassi.setApiBase("https://custom-api.example.com");
```

## Utilisation

### Créer et confirmer une expédition

```java
import com.tassi.*;
import com.google.gson.JsonArray;
import java.util.HashMap;
import java.util.Map;

Tassi.setApiKey("votre_cle_api");

// Préparer les données
Map<String, Object> customer = new HashMap<>();
customer.put("first_name", "John");
customer.put("last_name", "Doe");
customer.put("email", "john@example.com");
customer.put("address", "123 Main St");
customer.put("city", "Cotonou");
customer.put("country_code", "BJ");

Map<String, Object> pkg = new HashMap<>();
pkg.put("description", "Colis test");
pkg.put("weight", 5);
pkg.put("dimensions", "10x10x10");
pkg.put("declared_value", "100");
pkg.put("currency", "USD");

Map<String, Object> shipmentData = new HashMap<>();
shipmentData.put("marketplace_id", "1");
shipmentData.put("customer", customer);
shipmentData.put("pickup_point_id", 4);
shipmentData.put("package", pkg);

try {
    // Étape 1: Créer l'expédition
    TassiObject result = Shipment.create(shipmentData);

    JsonArray options = result.get("delivery_options").getAsJsonArray();
    System.out.println("Options disponibles:");
    for (int i = 0; i < options.size(); i++) {
        var option = options.get(i).getAsJsonObject();
        System.out.println("- " + option.get("option_type") + ": " + option.get("cost"));
    }

    // Étape 2: Confirmer avec la première option
    int routeId = options.get(0).getAsJsonObject()
            .get("route").getAsJsonObject()
            .get("id").getAsInt();

    TassiObject confirmation = Shipment.confirm(routeId);
    System.out.println("Message: " + confirmation.getString("message"));

} catch (Exception e) {
    System.err.println("Erreur: " + e.getMessage());
}
```

### Gérer les packages

```java
import com.tassi.*;
import com.google.gson.JsonArray;

// Lister tous les packages
TassiObject result = TassiPackage.all();
JsonArray packages = result.get("packages").getAsJsonArray();

System.out.println("Nombre de packages: " + packages.size());
for (int i = 0; i < packages.size(); i++) {
    var pkg = packages.get(i).getAsJsonObject();
    System.out.println("- " + pkg.get("tracking_number") + ": " + pkg.get("status"));
}

// Récupérer un package spécifique
TassiObject pkg = TassiPackage.retrieve(4);
System.out.println("Tracking: " + pkg.getString("tracking_number"));
System.out.println("Status: " + pkg.getString("status"));

// Mettre à jour un package
Map<String, Object> params = new HashMap<>();
params.put("description", "Nouvelle description");
params.put("weight", "15.0");

TassiObject updated = TassiPackage.update(4, params);
```

### Gérer les marketplaces

```java
import com.tassi.*;
import com.google.gson.JsonArray;

// Récupérer une marketplace
TassiObject marketplace = Marketplace.retrieve(1);
System.out.println("Marketplace: " + marketplace.getString("name"));
System.out.println("Active: " + marketplace.getBoolean("is_active"));

// Mettre à jour
Map<String, Object> params = new HashMap<>();
params.put("website", "nouveau-site.com");

TassiObject updated = Marketplace.update(1, params);

// Historique du wallet
Marketplace mp = new Marketplace(1);
TassiObject history = mp.getWalletHistory();
JsonArray movements = history.get("wallet_movements").getAsJsonArray();

System.out.println("Mouvements: " + movements.size());
for (int i = 0; i < movements.size(); i++) {
    var movement = movements.get(i).getAsJsonObject();
    System.out.println(movement.get("action") + ": " + movement.get("amount"));
}
```

## Ressources disponibles

### TassiPackage

> Note: Nommé `TassiPackage` pour éviter le conflit avec `java.lang.Package`

| Méthode | Description |
|---------|-------------|
| `TassiPackage.all()` | Liste tous les packages |
| `TassiPackage.all(params)` | Liste avec paramètres |
| `TassiPackage.retrieve(id)` | Récupère un package par ID |
| `TassiPackage.update(id, params)` | Met à jour un package |

### Shipment

| Méthode | Description |
|---------|-------------|
| `Shipment.create(params)` | Crée une expédition, retourne les options |
| `Shipment.confirm(routeId)` | Confirme l'expédition avec la route choisie |

### Marketplace

| Méthode | Description |
|---------|-------------|
| `Marketplace.retrieve(id)` | Récupère une marketplace |
| `Marketplace.update(id, params)` | Met à jour une marketplace |
| `marketplace.getWalletHistory()` | Historique du portefeuille |

## Gestion des erreurs

```java
import com.tassi.*;
import com.tassi.exception.*;

try {
    TassiObject pkg = TassiPackage.retrieve(99999);
} catch (InvalidRequestException e) {
    System.err.println("Paramètres invalides: " + e.getMessage());
} catch (NotFoundException e) {
    System.err.println("Package non trouvé: " + e.getMessage());
} catch (ApiConnectionException e) {
    System.err.println("Erreur API (" + e.getHttpStatus() + "): " + e.getMessage());
} catch (AuthenticationException e) {
    System.err.println("Erreur d'authentification: " + e.getMessage());
} catch (TassiException e) {
    System.err.println("Erreur Tassi: " + e.getMessage());
}
```

### Hiérarchie des exceptions

```
TassiException (base)
├── InvalidRequestException     # Paramètres invalides
├── ApiConnectionException      # Erreur HTTP
├── AuthenticationException     # Authentification échouée
├── NotFoundException          # Ressource non trouvée (404)
└── ValidationException        # Validation des données échouée
```

## Tests

```bash
# Lancer tous les tests
mvn test

# Tester une classe spécifique
mvn test -Dtest=PackageTest

# Tests avec couverture
mvn test jacoco:report
```

## Structure du projet

```
tassi-java/
├── pom.xml
├── src/
│   ├── main/java/com/tassi/
│   │   ├── Tassi.java
│   │   ├── TassiObject.java
│   │   ├── TassiResponse.java
│   │   ├── Resource.java
│   │   ├── Requestor.java
│   │   ├── Util.java
│   │   ├── TassiPackage.java
│   │   ├── Shipment.java
│   │   ├── Marketplace.java
│   │   └── exception/
│   │       ├── TassiException.java
│   │       ├── InvalidRequestException.java
│   │       ├── ApiConnectionException.java
│   │       ├── AuthenticationException.java
│   │       ├── NotFoundException.java
│   │       └── ValidationException.java
│   └── test/java/com/tassi/
│       ├── PackageTest.java
│       ├── ShipmentTest.java
│       └── MarketplaceTest.java
├── README.md
└── QUICKSTART.md
```

## Support et contribution

### Signaler un bug

Ouvrez une issue sur [GitHub Issues](https://github.com/Tassi-pro/tassi-java/issues)

### Contribution

1. Fork le projet
2. Créer une branche feature (`git checkout -b feature/nouvelle-fonctionnalite`)
3. Commit vos changements (`git commit -am 'Ajouter nouvelle fonctionnalité'`)
4. Push vers la branche (`git push origin feature/nouvelle-fonctionnalite`)
5. Créer une Pull Request

## Informations supplémentaires

- **Version** : 1.0.0
- **Java** : >= 11
- **URL de l'API** : https://api.tassi.pro - Live
- **URL de l'API** : https://sandbox-api.tassi.pro - Sandbox
- **Environnements** : sandbox, live

---

**Tassi Java SDK** - Simplifiez vos intégrations logistiques
