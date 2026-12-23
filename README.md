# LabTrack Pro

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
EMSI · 4IIR6 · Java avancée · Mini-projet 10 · Pr. Yassine Rhazali

Client de bureau JavaFX 21 et serveur Java 21 sur TCP avec MySQL 8.4. Le catalogue, les prêts, les demandes et les interventions partagent une base centrale. [Voir la vidéo de présentation](docs/LabTrack.mp4) ou [ouvrir le manuel](docs/manuel.md).

![Tableau de bord de démonstration](docs/tableau-de-bord.jpg)

## Lancer sur ce poste Windows

**Double-cliquer sur LabTrack.bat** pour lancer le serveur au besoin et ouvrir le client. Pour lancer séparément les composants, suivre les étapes ci-dessous.

1. Ouvrir **scripts/start-server.bat** si le serveur n’est pas déjà actif. Attendre « LabTrack prêt ». Le script démarre MySQL portable sur 127.0.0.1 port 3357 puis le serveur sur le port TCP 5050. Garder sa console ouverte.
2. Ouvrir **target/LabTrack/LabTrack.exe** ou **scripts/start-client.bat**. Le premier contient sa JVM et doit rester avec ses répertoires app et runtime.
3. Utiliser un compte fictif ci-dessous. Le mot de passe de démonstration commun est **LabDemo!26**. Le champ de mémorisation conserve uniquement l’adresse.
4. Fermer les clients puis utiliser Ctrl+C dans la console du serveur. Pour arrêter aussi MySQL portable, utiliser le script stop-mysql.ps1 depuis PowerShell.

| Rôle | Compte | Parcours conseillé |
|---|---|---|
| Responsable | admin@lab.test | Créer, approuver, retourner et inventorier |
| Étudiante | m100@lab.test | Consulter un retard, déclarer un retour |
| Enseignante | m180@lab.test | Envoyer une nouvelle demande |
| Technicien | tech1@lab.test | Diagnostiquer, contrôler et clôturer |

Les données sont générées une fois. Le dossier .local contient la base et des secrets générés pour ce poste. Ne pas le publier ni le partager. Le répertoire target est régénérable. Le script reset.sql détruit la base et n’est jamais lancé automatiquement.

## Recompiler et tester

Prérequis pour le développement sous Windows 10/11 x64 : JDK 21, JAVA_HOME si nécessaire, java et javac dans PATH. Le wrapper Maven 3.9.9 utilise le cache utilisateur et peut télécharger les dépendances manquantes. Sur ce poste elles sont en cache.

```bat
scripts\setup.bat
mvnw.cmd -o test
mvnw.cmd -o package
powershell -NoProfile -File scripts\test-mysql.ps1
```

Les tests ordinaires utilisent H2 mémoire en mode MySQL. Le dernier script utilise la base distincte labtrack_tests et le compte local de démonstration. Il ne faut pas le diriger vers des données réelles. Pour produire le client autonome, lancer scripts/package.ps1 après package, avec un dossier cible target/LabTrack libre. Une reconstruction Maven ne remplace pas l’image autonome existante.

### Autre poste ou MySQL existant

Le dépôt source ne contient pas MySQL. Pour réutiliser le mode portable, extraire la distribution MySQL Community 8.4.11 Windows x64 dans .local/mysql-8.4.11-winx64. Le premier démarrage initialise .local/db et génère les secrets locaux. Protéger ce répertoire par les permissions du compte Windows.

Avec une instance existante, créer une base vide labtrack_db en utf8mb4, collation utf8mb4_bin, et un utilisateur ayant SELECT, INSERT, UPDATE, DELETE, CREATE et REFERENCES sur cette seule base. Dans le processus qui lance le serveur, définir LAB_URL (par exemple jdbc:mysql://127.0.0.1:3306/labtrack_db), LAB_USER et LAB_PASSWORD. Définir LAB_DEMO=true uniquement pour des données fictives. Sinon fournir LAB_ADMIN_PASSWORD au premier démarrage pour admin@lab.test. Les scripts SQL de création et d’initialisation sont intégrés au JAR. Ne pas rejouer seed.sql manuellement.

### Eclipse

Importer via File → Import → Maven → Existing Maven Projects, sélectionner le dossier contenant pom.xml. Régler le compilateur sur JavaSE-21, l’encodage UTF-8 et exécuter Maven → Update Project. Lancer le serveur via le script ou la classe com.labtrack.network.server.LabTrackServer avec les variables ci-dessus, puis com.labtrack.app.Main comme Java Application. Le FXML définit la structure, les vues dynamiques sont dans Desktop. Le lancement depuis Eclipse reste à vérifier. Un avertissement JavaFX sur le module anonyme peut apparaître avec le classpath.

### Diagnostic

- Connexion refusée ou interrompue : vérifier la console puis se reconnecter. Les opérations ne sont jamais rejouées automatiquement. Vérifier le journal avant de répéter une écriture.
- Port pris : contrôler les processus TCP sur 3357 et 5050. Utiliser LAB_PORT côté client et serveur pour changer 5050. Ne pas démarrer un deuxième serveur sur le même port.
- Erreur MySQL : lire .local/db/*.err et vérifier LAB_URL. Un mot de passe JDBC n’est pas le mot de passe du compte applicatif.
- Pour un réseau local, voir [le protocole TLS](docs/protocole-reseau.md). Les identifiants publics de démonstration sont réservés à la boucle locale.

## Dossier de remise

[Cahier des charges](docs/cahier-des-charges.md) · [Rapport](docs/rapport.md) · [Architecture](docs/architecture.md) · [UML](docs/uml/) · [MLD](docs/MLD.md) · [Dictionnaire](docs/dictionnaire.md) · [Tests](docs/plan-tests.md) · [Soutenance](docs/soutenance.md).

Les limites de la version sont consignées dans le rapport. Le jeu de démonstration et les images de synthèse illustrent les parcours. Les références commerciales des appareils sont indicatives.

