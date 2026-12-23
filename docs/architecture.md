# Architecture et choix techniques

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
Le client charge main.fxml dans Main.App. Desktop rend les pages, gère les formulaires et confie les requêtes bloquantes à un exécuteur. Platform.runLater applique la réponse sur le thread JavaFX. FilesIO écrit les tableaux, les documents PDF et les étiquettes. Les graphiques JavaFX sont recalculés à partir de la dernière réponse autorisée.

LabTrackClient sérialise les échanges sur une connexion persistante. Wire applique un cadrage binaire à JSON. LabTrackServer crée une tâche virtuelle par connexion, gère les sessions et le compteur de versions. Le planificateur vérifie les prêts proches de leur échéance ou en retard toutes les minutes. La contrainte unique_ref empêche de répéter un même rappel.

Lab sépare la lecture filtrée de l’exécution des commandes. Les règles et les requêtes paramétrées résident dans ce service et dans les classes serveur. Dao lie les paramètres JDBC et mappe les résultats en Row. Database.tx possède la connexion et garantit commit ou rollback. Les DTO Row circulent en JSON sans sérialisation Java native. Domain contient les projections typées utilisées pour les règles et les statistiques. Une partie des entités secondaires reste représentée par des lignes de données.

Le Map par code sert aux recherches de l’assistant. Les listes préservent l’ordre de consultation, le Set détecte les lignes répétées et ConcurrentHashMap suit les tentatives d’authentification. Les listes d’attente sont persistées et lues par ordre d’identifiant. Les Streams filtrent les retards, groupent les catégories, comptent les états et ordonnent les échéances. Le serveur décide seul de la validité d’une opération. Le bouton désactivé ou la visibilité d’un menu ne constitue pas une autorisation.

Le niveau JDBC est READ_COMMITTED. La création verrouille l’équipement puis l’emprunteur. Deux demandes de matériels différents pour la même personne sont ainsi soumises au même plafond. Un index unique sur actif_code protège aussi les écritures qui ne passeraient pas par le service. La disponibilité est dérivée par jointure. Un retour clôt le prêt et actualise l’état dans la même transaction.
