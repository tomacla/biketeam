# Déploiement

Chaque environnement (`production`, `staging`) est un projet Docker Compose sur le serveur :
l'application, son PostgreSQL et son RabbitMQ, plus le serveur de tuiles en production.
L'image de l'application est construite sur le serveur à partir du clone du dépôt.

## Organisation sur le serveur

```
/home/biketeam/
├─ mbtiles/france.mbtiles      tuiles servies par le service tiles (production)
├─ production/                 projet biketeam-production, branche master, port 127.0.0.1:8081
│  ├─ src/                     clone du dépôt
│  ├─ .env                     configuration de l'application (.env.template)
│  ├─ compose.env              variables compose (deploy/compose.env.example)
│  └─ data/ archives/ cache/ logs/
└─ staging/                    projet biketeam-staging, branche develop, port 127.0.0.1:8083
```

Dans le conteneur, `POSTGRES_HOST` et `RABBITMQ_HOST` sont imposés (`postgres`, `rabbitmq`).
Les dossiers `data/`, `archives/`, `cache/` et `logs/` sont montés au même chemin que sur l'hôte :
les chemins du `.env` restent valables. La JVM tourne en UTC (ne pas définir `TZ`).

## Commandes

```sh
~/production/src/deploy/compose.sh production ps
~/production/src/deploy/compose.sh production logs -f app
~/production/src/deploy/compose.sh production restart app
~/production/src/deploy/compose.sh production exec postgres psql -U biketeam biketeam_production
```

Déploiement manuel (identique à celui de la CI) :

```sh
~/deploy.sh staging            # tête de develop
~/deploy.sh production <sha>   # un commit précis de master
```

## Déploiement depuis GitHub Actions

Après les tests, la CI se connecte en SSH avec une clé qui ne peut lancer que `deploy.sh`.
`~biketeam/deploy.sh` est une copie de `deploy/deploy.sh` (pas un lien : le script ne doit
pas être réécrit par le `git reset` qu'il lance). Dans `~biketeam/.ssh/authorized_keys` :

```
command="/home/biketeam/deploy.sh",no-pty,no-port-forwarding,no-agent-forwarding,no-X11-forwarding ssh-ed25519 AAAA... github-actions
```

Secrets des environnements GitHub `Production` et `Staging` :

| Secret | Valeur |
|---|---|
| `SERVER_HOST` | adresse du serveur |
| `SERVER_PORT` | port SSH (22 si vide) |
| `SERVER_USER` | `biketeam` |
| `SSH_KEY` | clé privée de déploiement |
| `SSH_KNOWN_HOSTS` | sortie de `ssh-keyscan <serveur>`, vérifiée |
