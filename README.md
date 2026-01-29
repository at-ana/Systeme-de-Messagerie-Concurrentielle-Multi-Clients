# 💬 Java Chat Application - Client/Server

Application de messagerie en temps réel développée en Java, utilisant une architecture Client-Server avec sockets TCP.

## 📋 Description

Ce projet implémente un système de chat permettant à plusieurs utilisateurs de communiquer en temps réel. Il démontre les concepts fondamentaux de la programmation réseau, la sérialisation, le multithreading et le pattern producteur-consommateur.

## ✨ Fonctionnalités

- **Messagerie texte en temps réel** - Envoi de messages via numéro de téléphone
- **Partage d'images** - Envoi d'images (représentation ASCII art)
- **Accusés de lecture** - Notification quand les messages sont lus
- **Historique persistant** - Sauvegarde et restauration des conversations
- **File d'attente hors-ligne** - Messages délivrés à la reconnexion
- **Notifications système** - Alertes de connexion/déconnexion des utilisateurs

## 🏗️ Architecture

| Classe | Rôle |
|--------|------|
| `Server.java` | Serveur central gérant les connexions et le routage des messages |
| `Client.java` | Application console pour l'interaction utilisateur |
| `Message.java` | Conteneur générique sérialisable pour tous types de messages |
| `User.java` | Représente un utilisateur (nom + numéro de téléphone) |
| `ImageContent.java` | Wrapper pour le contenu image |

## 🚀 Installation et Exécution

### Prérequis

- Java JDK 8 ou supérieur

### Compilation

```bash
cd Code_Projet
javac *.java
```

### Lancement

**1. Démarrer le serveur :**
```bash
java Server
```

**2. Démarrer un ou plusieurs clients (dans des terminaux séparés) :**
```bash
java Client
```

## 📖 Utilisation

Une fois connecté, utilisez les commandes suivantes :

| Commande | Description | Exemple |
|----------|-------------|---------|
| `@numéro message` | Envoyer un message texte | `@0612345678 Bonjour !` |
| `/img numéro` | Envoyer une image | `/img 0612345678` |
| `/read` | Lire le prochain message en attente | `/read` |

## 🔧 Concepts Techniques

- **Programmation Socket** - Communication TCP client-serveur sur le port 12345
- **Sérialisation d'objets** - Transmission d'objets Java sur le réseau
- **Multithreading** - Gestion concurrente des clients
- **Pattern Producteur-Consommateur** - Traitement de la file de messages avec `BlockingQueue`
- **Generics Java** - `Message<T>` pour un contenu typé
- **Stockage persistant** - Fichiers `history.dat` et `users.dat`

## 📁 Structure du Projet

```
Code_Projet/
├── Client.java        # Client de messagerie
├── Server.java        # Serveur central
├── Message.java       # Classe générique pour les messages
├── User.java          # Classe représentant un utilisateur
├── ImageContent.java  # Contenu image sérialisable
└── README.md          # Documentation
```


