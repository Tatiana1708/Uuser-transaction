# transactions-app — Top clients

Application complète pour afficher les meilleurs clients à partir des transactions
réussies d'un fichier CSV.

- **Backend** : Spring Boot 3.3, Java 17, Apache Commons CSV + Commons IO (BOM).
- **Frontend** : React 18, Vite, TailwindCSS.
- **Données** : chargées une fois au démarrage dans un service `@Service`.
- **Déploiement** : Linux ou Windows, ou Docker Compose.

> Installation détaillée sur une autre machine (Debian/Ubuntu/Mint, Windows,
> Docker, service systemd, dépannage) : voir **[INSTALL.md](INSTALL.md)**.

---

## 1. Arborescence

```text
transactions-app/
├── backend/
│   ├── Dockerfile
│   ├── mvnw / mvnw.cmd
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/example/transactions/
│       │   │   ├── TransactionsApplication.java
│       │   │   ├── config/CorsConfig.java
│       │   │   ├── controller/ClientController.java
│       │   │   ├── dto/{TopClientDto,TopClientsResponse,SummaryResponse,WalletSummaryDto,HealthResponse}.java
│       │   │   ├── exception/{ApiError,GlobalExceptionHandler}.java
│       │   │   ├── model/Transaction.java
│       │   │   └── service/{TransactionCsvLoader,ClientNameNormalizer,TopClientsService}.java
│       │   └── resources/
│       │       ├── application.yml
│       │       └── data/transactions.csv
│       └── test/java/com/example/transactions/
│           ├── ClientNameNormalizerTest.java
│           └── TopClientsServiceTest.java
├── frontend/
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── index.html
│   ├── package.json
│   ├── postcss.config.js
│   ├── tailwind.config.js
│   ├── vite.config.js
│   └── src/
│       ├── App.jsx
│       ├── main.jsx
│       ├── index.css
│       ├── api/client.js
│       ├── components/{PeriodSelector,TopClientsTable,SummaryCards,LoadingSpinner}.jsx
│       └── utils/{dateRanges.js,format.js,dateRanges.test.js}
├── postman/collection.json
├── docker-compose.yml
└── README.md
```

---

## 2. Prérequis

### Linux (Debian / Ubuntu / Mint)

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk nodejs npm
```

Node.js fourni par Debian/Ubuntu est souvent trop ancien. Installez Node.js 20 avec
[nvm](https://github.com/nvm-sh/nvm) ou les paquets NodeSource :

```bash
curl -fsSL https://deb.nodesource.com/setup_20.x | sudo -E bash -
sudo apt install -y nodejs
```

Vérifiez :

```bash
java -version    # 17 ou plus
node -v          # v20.x
npm -v
```

### Windows

1. Installez **IntelliJ IDEA / Eclipse Temurin JDK 17** : https://adoptium.net/
2. Installez **Node.js 20 LTS** : https://nodejs.org/
3. Ouvrez un nouveau terminal (PowerShell ou cmd) et vérifiez :

```powershell
java -version
node -v
npm -v
```

Le wrapper Maven est inclus : inutile d'installer Maven. Sous Windows, utilisez
`mvnw.cmd` à la place de `./mvnw`.

---

## 3. Lancer le backend

```bash
cd backend
./mvnw spring-boot:run          # Linux / macOS
mvnw.cmd spring-boot:run        # Windows
```

Le serveur écoute sur **http://localhost:8080**.

```bash
curl "http://localhost:8080/api/health"
curl "http://localhost:8080/api/clients/top?start=2026-12-11&end=2026-12-11&limit=10"
curl "http://localhost:8080/api/clients/summary?start=2026-12-11&end=2026-12-11"
```

Tests backend :

```bash
./mvnw test
```

---

## 4. Lancer le frontend

```bash
cd frontend
npm install
npm run dev
```

Ouvrez **http://localhost:5173**. Vite redirige `/api` vers `localhost:8080`,
donc aucune configuration CORS n'est nécessaire en développement.

Filtres de l'interface :

- **Période** : Aujourd'hui, Hier, 7 derniers jours, 28 derniers jours ou plage
  personnalisée.
- **Nombre de clients** : Top 5, 10, 20, 50 ou 100. Le classement est limité aux
  N premiers clients de la période (paramètre `limit` de l'API, défaut 10).

Tests frontend (Vitest, utilitaires de dates) :

```bash
npm test
```

---

## 5. Build de production mono-port

Le frontend compilé est servi par Spring Boot sur le port 8080.

```bash
# 1. Construire le frontend
cd frontend
npm ci
npm run build

# 2. Copier le build dans les ressources statiques du backend
rm -rf ../backend/src/main/resources/static
mkdir -p ../backend/src/main/resources/static
cp -r dist/* ../backend/src/main/resources/static/

# 3. Construire le jar (le frontend est inclus dedans)
cd ../backend
./mvnw clean package

# 4. Lancer
java -jar target/transactions-0.0.1-SNAPSHOT.jar
```

Windows (PowerShell) :

```powershell
cd frontend
npm ci
npm run build
Remove-Item -Recurse -Force ..\backend\src\main\resources\static -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force ..\backend\src\main\resources\static | Out-Null
Copy-Item -Recurse -Force dist\* ..\backend\src\main\resources\static\
cd ..\backend
.\mvnw.cmd clean package
java -jar target\transactions-0.0.1-SNAPSHOT.jar
```

Ouvrez **http://localhost:8080**. Une seule application à déployer.

> Après un changement du frontend, refaites la copie **avant** `package`,
> sinon le jar garde l'ancien build.

---

## 6. Docker Compose (optionnel)

```bash
docker compose up --build
```

- Frontend : http://localhost:5173
- API : http://localhost:8080

Nginx sert le frontend et redirige `/api` vers le conteneur backend.
Pour arrêter :

```bash
docker compose down
```

### Remplacer les données sans reconstruire l'image

Montez votre fichier dans le conteneur et pointez `app.csv.path` vers ce chemin :

```yaml
  backend:
    volumes:
      - ./transactions.csv:/data/transactions.csv:ro
    environment:
      APP_CSV_PATH: file:/data/transactions.csv
```

Puis `docker compose up -d --force-recreate backend`.

Pour le jar seul, la même variable fonctionne :

```bash
java -jar transactions.jar --app.csv.path=/var/lib/transactions/transactions.csv
```

**Données fournies.** Le fichier inclus contient **163 174 transactions** du
**2026-01-01** au **2026-12-11**. Les périodes « Aujourd'hui », « Hier »,
« 7 derniers jours » et « 28 derniers jours » affichent donc des données.

### L'interface reste vide après un changement de CSV

Maven copie les ressources dans `target/classes`. Si ce fichier copié est plus
récent que la source, Maven saute la copie et l'application lit l'ancien CSV.
Forcez la copie :

```bash
cd backend
./mvnw clean spring-boot:run
```

Vérifiez le nombre de lignes chargées : `curl http://localhost:8080/api/health`.
Le champ `transactionCount` doit correspondre à votre fichier.

---

## 8. Normalisation des clients — point délicat

Règle : `311`, `311 - PAPI CABLE` et `PAPI CABLE` désignent le même client.

Un simple remplacement regex ne suffit pas :

| Valeur brute        | Après retrait du préfixe |
|---------------------|--------------------------|
| `311 - PAPI CABLE`  | `PAPI CABLE`             |
| `PAPI CABLE`        | `PAPI CABLE`             |
| `311`               | `311` ← ne correspond pas |

La solution se fait en deux temps dans `ClientNameNormalizer` :

1. **Index d'alias** : pour chaque nom préfixé, on associe l'identifiant au nom de base.
   `311 -> PAPI CABLE`, `450 -> MBAPPE CABLE`.
2. **Résolution** : un `username` composé uniquement de chiffres passe par l'index.
   Les autres sont trimés, espaces compactés et passés en majuscules (`Locale.ROOT`).

Si un identifiant apparaît avec plusieurs noms, le nom le plus fréquent gagne
(égalité tranchée alphabétiquement, donc résultat stable).

L'index est construit sur **tout le fichier**, pas seulement sur la période demandée :
`316` reste associé à son nom même si la ligne préfixée est hors période.

---

## 9. API

### `GET /api/health`

```json
{
  "status": "UP",
  "transactionCount": 163174,
  "skippedRows": 0,
  "source": "class path resource [data/transactions.csv]",
  "loadedAt": "2026-12-11T10:00:00Z"
}
```

### `GET /api/clients/top?start=YYYY-MM-DD&end=YYYY-MM-DD&limit=10`

- `start`, `end` : inclusifs, format ISO.
- `limit` : 1 à 100, défaut 10.
- Tri : `totalAmount` décroissant, puis nom.

```json
{
  "start": "2026-12-11",
  "end": "2026-12-11",
  "limit": 10,
  "clients": [
    {
      "name": "ORBIT NETWORK",
      "totalAmount": 15000,
      "transactionCount": 1,
      "wallets": ["orange-money"]
    },
    {
      "name": "DINOSAT",
      "totalAmount": 11000,
      "transactionCount": 3,
      "wallets": ["mtn-momo", "orange-money"]
    }
  ],
  "totalAmount": 141278,
  "totalTransactions": 45,
  "uniqueClients": 40
}
```

`totalAmount`, `totalTransactions` et `uniqueClients` portent sur **toute la période**,
pas seulement sur les `limit` premiers clients.

### `GET /api/clients/summary?start=YYYY-MM-DD&end=YYYY-MM-DD`

```json
{
  "start": "2026-12-11",
  "end": "2026-12-11",
  "totalTransactions": 45,
  "totalAmount": 141278,
  "uniqueClients": 40,
  "wallets": [
    { "wallet": "orange-money", "totalAmount": 79278, "transactionCount": 27 },
    { "wallet": "mtn-momo", "totalAmount": 62000, "transactionCount": 18 }
  ]
}
```

### Erreurs

`400` pour `start > end`, date invalide, `limit` hors bornes ou paramètre manquant :

```json
{
  "timestamp": "2026-12-11T10:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "start must be before or equal to end",
  "path": "/api/clients/top"
}
```

Collection Postman : `postman/collection.json` (variable `baseUrl`, `start`, `end`, `limit`).

---

## 10. Règles de dates côté React

`utils/dateRanges.js` construit les dates avec les getters **locaux**
(`getFullYear`, `getMonth`, `getDate`). `toISOString()` est interdit ici : il convertit
en UTC et peut renvoyer la veille à 00:30 en UTC+1.

- Aujourd'hui : `start = end = today`
- Hier : `end = today - 1`, `start = end`
- 7 derniers jours : `end = today - 1`, `start = end - 6`
- 28 derniers jours : `end = today - 1`, `start = end - 27`

Les deux dernières plages **excluent aujourd'hui** et contiennent exactement 7 ou
28 jours complets. Ces règles sont couvertes par `src/utils/dateRanges.test.js`.
