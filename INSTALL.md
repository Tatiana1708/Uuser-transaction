# Guide d'installation — environnement externe

Ce guide explique comment installer et exécuter l'application **Top Clients** sur une
machine Debian / Ubuntu / Linux Mint ou Windows, en dehors de la machine de
développement.

L'application n'a pas de base de données. Le fichier
`backend/src/main/resources/data/transactions.csv` est lu une seule fois au démarrage.

---

## 1. Contenu et architecture

| Élément | Rôle | Port |
|---|---|---|
| `backend/` | API Spring Boot (Java 17), lit le CSV | 8080 |
| `frontend/` | Interface React + Vite (ou nginx en Docker) | 5173 |
| `docker-compose.yml` | Lance les deux services | 5173 et 8080 |

Trois façons d'exécuter la solution :

1. **Développement** : backend et frontend séparés (deux terminaux).
2. **Production mono-port** : un seul fichier `.jar` qui contient l'interface et l'API,
   servi sur le port 8080.
3. **Docker Compose** : deux conteneurs, sans installer Java ni Node.

Pour un serveur, préférez l'option 2 ou 3.

### Prérequis par option

| Option | Logiciels nécessaires |
|---|---|
| Développement | Java 17 (JDK), Node.js 20, npm |
| Mono-port | Java 17 (JRE suffit pour lancer le jar) |
| Docker | Docker Engine + plugin Compose (Linux) ou Docker Desktop (Windows) |

Le wrapper Maven (`mvnw` / `mvnw.cmd`) est fourni : **Maven n'est pas à installer**.

Une connexion Internet est nécessaire pour `apt`, `npm install` et le premier build
Maven (téléchargement des dépendances). L'application elle-même fonctionne ensuite
hors ligne.

Taille des données : le CSV fourni pèse environ 47 Mo (163 174 transactions). Le jar
final pèse environ 32 Mo. Prévoyez 1 Go d'espace libre pour les dépendances et les
builds.

---

## 2. Copier le projet sur la machine cible

Copiez le dossier complet `transactions-app/` (archive ZIP, clé USB, `scp`, `git clone`).
Ne copiez pas seulement `backend/` ou `frontend/` : les deux sont nécessaires pour
l'option développement.

Exemple avec `scp` depuis une autre machine :

```bash
scp -r transactions-app utilisateur@serveur:/home/utilisateur/
```

Sur Windows, utilisez l'Explorateur, WinSCP ou `scp` (fourni avec Windows 10/11).

Ensuite, ouvrez un terminal **dans le dossier `transactions-app`** :

```bash
cd transactions-app
```

---

## 3. Installation des prérequis

### 3.1 Debian / Ubuntu / Linux Mint

Ouvrez un terminal.

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk curl unzip
```

Vérifiez Java :

```bash
java -version
```

Résultat attendu : une ligne `openjdk version "17..."`. Si la machine a déjà Java 21,
cela fonctionne aussi : le projet est compilé pour Java 17 et tourne sur une version
plus récente.

**Node.js 20.** Le paquet `nodejs` de Debian/Ubuntu est souvent trop ancien. Utilisez
NodeSource :

```bash
curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash -
sudo apt install -y nodejs
node -v    # doit afficher v20.x
npm -v
```

Alternative sans droits root : [nvm](https://github.com/nvm-sh/nvm), puis
`nvm install 20 && nvm use 20`.

**Droits d'exécution du wrapper Maven.** Après une copie depuis une archive ZIP ou
Windows, le fichier peut perdre ses droits :

```bash
chmod +x backend/mvnw
```

**Pare-feu.** Si vous voulez accéder à l'application depuis une autre machine du
réseau, ouvrez le port utilisé :

```bash
sudo ufw allow 8080/tcp    # API ou application mono-port
sudo ufw allow 5173/tcp    # interface de développement
```

Pour une machine de bureau locale, ne modifiez pas le pare-feu : `localhost` suffit.

### 3.2 Windows 10 / 11

1. **Java 17** : installez Eclipse Temurin 17 (JDK) depuis
   <https://adoptium.net/>. Gardez l'option « Set JAVA_HOME » cochée.
2. **Node.js 20 LTS** : installez depuis <https://nodejs.org/> (fichier `.msi`).
3. **Docker** (option 3 seulement) : Docker Desktop avec le backend WSL 2.

Fermez les anciens terminaux, puis ouvrez **PowerShell** et vérifiez :

```powershell
java -version
node -v
npm -v
```

Si `java` n'est pas reconnu, rouvrez une session (le `PATH` est mis à jour à
l'ouverture d'un nouveau terminal) ou vérifiez que `JAVA_HOME` pointe vers le dossier
du JDK.

Dans PowerShell, utilisez `.\mvnw.cmd` (avec `.\`) et `mvnw.cmd` dans `cmd.exe`.
Autorisez l'accès réseau si Windows Defender demande : cochez « Réseaux privés ».

---

## 4. Option 1 — Exécution en développement (deux terminaux)

Cette option sert à travailler sur le code. Vite recharge la page à chaque
modification.

### 4.1 Terminal 1 : le backend

```bash
cd backend
./mvnw clean spring-boot:run
```

Windows (PowerShell ou cmd) :

```powershell
cd backend
.\mvnw.cmd clean spring-boot:run
```

Le premier lancement télécharge les dépendances : comptez 1 à 5 minutes. Attendez la
ligne `Started TransactionsApplication`. Le CSV est chargé à ce moment (quelques
secondes pour 47 Mo).

Vérifiez dans un autre terminal :

```bash
curl "http://localhost:8080/api/health"
```

Windows PowerShell :

```powershell
Invoke-RestMethod "http://localhost:8080/api/health"
```

Le champ `transactionCount` doit être `163174` et `skippedRows` proche de `0`.

### 4.2 Terminal 2 : le frontend

```bash
cd frontend
npm install
npm run dev
```

Windows : mêmes commandes dans PowerShell.

`npm install` prend 1 à 3 minutes. Ouvrez ensuite **http://localhost:5173**.

Vite redirige automatiquement les appels `/api` vers `localhost:8080` : le backend doit
donc rester démarré dans le premier terminal.

### 4.3 Tests

```bash
cd backend
./mvnw test          # 13 tests JUnit

cd ../frontend
npm test             # 10 tests Vitest
```

Windows : `.\mvnw.cmd test` et `npm test`.

### 4.4 Arrêter

Dans chaque terminal : `Ctrl + C`.

---

## 5. Option 2 — Production mono-port (jar)

Un seul processus sert l'interface et l'API sur le port 8080. C'est l'option la plus
simple pour une machine qui n'a que Java.

### 5.1 Construire le jar

**Linux / macOS :**

```bash
cd frontend
npm ci
npm run build

cd ..
rm -rf backend/src/main/resources/static
mkdir -p backend/src/main/resources/static
cp -r frontend/dist/* backend/src/main/resources/static/

cd backend
./mvnw clean package
```

**Windows PowerShell :**

```powershell
cd frontend
npm ci
npm run build

cd ..
Remove-Item -Recurse -Force backend\src\main\resources\static -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force backend\src\main\resources\static | Out-Null
Copy-Item -Recurse -Force frontend\dist\* backend\src\main\resources\static\

cd backend
.\mvnw.cmd clean package
```

Si `npm ci` échoue parce que `package-lock.json` manque, utilisez `npm install`.

Résultat : `backend/target/transactions-0.0.1-SNAPSHOT.jar` (environ 32 Mo, frontend
inclus).

> **Important** : refaites la copie de `dist/` **avant** `package`. Sinon le jar garde
> l'ancienne interface.

### 5.2 Lancer sur la machine cible

Il suffit de copier le jar : Java 17 est la seule dépendance.

```bash
java -jar transactions-0.0.1-SNAPSHOT.jar
```

Windows :

```powershell
java -jar transactions-0.0.1-SNAPSHOT.jar
```

Ouvrez **http://localhost:8080**.

### 5.3 Accès depuis le réseau local

L'application écoute sur toutes les interfaces. Depuis une autre machine, utilisez
l'adresse IP du serveur :

```text
http://192.168.1.50:8080
```

Trouvez l'adresse IP :

```bash
hostname -I                 # Linux
ipconfig                    # Windows
```

Le pare-feu du serveur doit autoriser le port 8080 (voir section 3.1).

---

## 6. Option 3 — Docker Compose

Cette option n'installe ni Java ni Node sur la machine.

### 6.1 Installer Docker

**Debian / Ubuntu / Mint :**

```bash
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker "$USER"
```

Déconnectez-vous puis reconnectez-vous pour appliquer le groupe `docker`.
Vérifiez : `docker compose version`.

**Windows :** installez Docker Desktop (<https://www.docker.com/products/docker-desktop/>)
et démarrez-le. Vérifiez dans PowerShell : `docker compose version`.

### 6.2 Construire et démarrer

Depuis le dossier `transactions-app` :

```bash
docker compose up --build -d
```

Le premier build télécharge les images de base et compile les deux projets : comptez
5 à 15 minutes selon la connexion.

Vérifiez l'état :

```bash
docker compose ps
curl "http://localhost:8080/api/health"
```

- Interface : <http://localhost:5173>
- API : <http://localhost:8080>

Le conteneur frontend attend que le backend soit sain (`healthy`) avant de démarrer.

Journaux et arrêt :

```bash
docker compose logs -f backend
docker compose down
```

### 6.3 Utiliser un autre CSV sans reconstruire l'image

Placez votre fichier à côté de `docker-compose.yml`, puis modifiez le service
`backend` :

```yaml
  backend:
    volumes:
      - ./transactions.csv:/data/transactions.csv:ro
    environment:
      APP_CSV_PATH: file:/data/transactions.csv
```

Redémarrez :

```bash
docker compose up -d --force-recreate backend
```

Contrôlez le chargement :

```bash
curl "http://localhost:8080/api/health"
```

---

## 7. Remplacer le fichier CSV

Le fichier doit respecter le format fourni :

- séparateur `;`, encodage UTF-8 (le BOM UTF-8 est accepté) ;
- colonnes `created_on`, `status`, `username`, `amount`, `wallet`, entre autres ;
- seule la valeur `Success` (sans tenir compte de la casse) est comptée.

Deux méthodes :

1. **Remplacer le fichier** : écrasez
   `backend/src/main/resources/data/transactions.csv`, puis relancez avec
   `./mvnw clean spring-boot:run` ou reconstruisez le jar. Le `clean` est
   **indispensable** : sans lui, Maven peut garder l'ancienne copie dans
   `target/classes`.
2. **Pointer vers un fichier externe** : gardez le CSV hors du projet et lancez :

   ```bash
   java -jar transactions-0.0.1-SNAPSHOT.jar --app.csv.path=/var/lib/transactions/transactions.csv
   ```

   Le chemin peut aussi être relatif. Vérifiez ensuite `transactionCount` dans
   `/api/health`.

---

## 8. Vérifier l'installation

| Contrôle | Commande | Résultat attendu |
|---|---|---|
| Version Java | `java -version` | 17 ou plus |
| Version Node | `node -v` | v20.x (option développement) |
| API vivante | `curl localhost:8080/api/health` | `"status":"UP"`, `transactionCount` = nombre de lignes du CSV |
| Données du jour | `curl "localhost:8080/api/clients/top?start=2026-12-11&end=2026-12-11&limit=5"` | liste de clients triée par montant |
| Interface | navigateur sur 5173 (dev/Docker) ou 8080 (jar) | tableau + cartes de résumé |
| Filtre nombre de clients | menu « Nombre de clients » | le tableau affiche Top 5, 10, 20, 50 ou 100 lignes |

Remplacez les dates par une période présente dans votre CSV. Sans données sur la
période, l'interface affiche « Aucune transaction sur cette période » : c'est normal.

---

## 9. Dépannage

### « Port 8080 already in use »

Un autre processus utilise le port. Identifiez-le :

```bash
sudo lsof -i :8080          # Linux
```

```powershell
netstat -ano | findstr :8080
```

Arrêtez-le, ou démarrez sur un autre port :

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments=--server.port=9090
java -jar transactions-0.0.1-SNAPSHOT.jar --server.port=9090
```

Dans ce cas, changez aussi la cible du proxy dans `frontend/vite.config.js` (dev) ou
`frontend/nginx.conf` (Docker).

### « Permission denied: ./mvnw »

```bash
chmod +x backend/mvnw
```

### Maven échoue avec « invalid target release: 17 »

Le JDK est plus ancien que 17. Installez Java 17 (section 3) et vérifiez `JAVA_HOME`.

### `npm install` échoue avec « Unsupported engine » ou des erreurs de syntaxe

Node.js est trop ancien. Installez Node.js 20 et vérifiez `node -v`.

### L'interface ne charge pas les données (dev)

1. Le backend tourne-t-il sur 8080 ? `curl localhost:8080/api/health`
2. Le frontend a-t-il été démarré avec `npm run dev` ?
3. Message « Impossible de joindre l'API » : le backend est arrêté ou le proxy Vite a
   été modifié.
4. Message CORS : vous ouvrez peut-être l'interface sur une autre adresse que
   `localhost:5173`. Utilisez `localhost`, pas l'adresse IP, en mode développement.

### L'interface affiche zéro transaction après un changement de CSV

Maven n'a pas recopié la ressource. Relancez depuis `backend/` :

```bash
./mvnw clean spring-boot:run
```

Puis comparez `transactionCount` avec le nombre de lignes du fichier.

### Docker : le backend reste « unhealthy »

```bash
docker compose logs backend
```

Causes fréquentes : premier démarrage encore en cours (attendez 30 s), mémoire
insuffisante pour la JVM (2 Go minimum pour Docker Desktop), ou CSV absent de
`backend/src/main/resources/data/`.

### Docker : le port 5173 est déjà pris

Modifiez `docker-compose.yml` :

```yaml
  frontend:
    ports:
      - "8081:80"
```

Puis `docker compose up -d`.

### Rien ne s'affiche après `npm run build` sans `npm ci`

Utilisez `npm ci` (reproductible) ou `npm install`. Vérifiez que `frontend/dist/` a été
copié dans `backend/src/main/resources/static/` avant `package`.
