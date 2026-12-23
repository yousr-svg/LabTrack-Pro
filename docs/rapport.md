# LabTrack Pro • Rapport technique

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
**École Marocaine des Sciences de l’Ingénieur**  
Ingénierie Informatique et Réseaux • 4IIR6 • Java avancée  
Mini-projet 10 • Gestion des équipements et prêts d’un laboratoire  
Encadrement • Pr. Yassine Rhazali

![Interface du responsable](tableau-de-bord.jpg)

## Remerciements

Nous remercions notre encadrant pour le cadre pédagogique qui relie modélisation, gestion des données et concurrence à une situation de laboratoire.

## Introduction et problématique

Un appareil possède une identité durable, mais son état physique et son usage changent plusieurs fois au cours du semestre. Un tableur recopié sur deux postes peut annoncer deux fois la disponibilité du même oscilloscope. Une seconde difficulté apparaît pendant l’inventaire. Une salle vide ne suffit pas à prouver la disparition d’un appareil prêté.

LabTrack Pro centralise la décision d’attribution et conserve les mouvements. L’objectif vérifiable est qu’un appareil n’ait à aucun instant deux prêts ouverts. Une autre exigence est de conserver les anomalies constatées au contrôle sans modifier l’identité des équipements.

## Analyse des besoins et cahier des charges

Le responsable gère les ressources, les utilisateurs et les règles. L’étudiant ou enseignant suit son dossier et demande une remise ou un retour. Le technicien consigne les interventions. Ces trois points de vue partagent un catalogue mais reçoivent des données différentes. Les critères F1 à F8 sont développés dans le [cahier des charges](cahier-des-charges.md).

Exemple de parcours nominal : une enseignante trouve le code LAB-1001, propose une échéance à sept jours et attend une décision. L’approbation crée un prêt si les conditions restent satisfaites. Au retour, un câble absent entraîne le classement À contrôler. Le matériel reste indisponible jusqu’à vérification. La liste d’attente permet d’avertir les personnes intéressées lors d’un retour conforme.

## Conception UML et base relationnelle

Le [diagramme des cas d’utilisation](uml/diagramme-cas-utilisation.puml) décrit les acteurs et le [diagramme de classes](uml/diagramme-classes.puml) relie les projections principales au service. Les séquences distinguent le [succès](uml/sequence-creation-pret.puml), le [refus](uml/sequence-pret-refuse.puml), la [concurrence](uml/sequence-pret-concurrent.puml), le [retour](uml/sequence-retour.puml) et l’authentification. Les diagrammes d’activité complètent la lecture du Kanban et de l’inventaire.

Le modèle comporte quinze tables InnoDB. Le code d’inventaire sert de clé naturelle et de contenu QR. Le matricule identifie le dossier d’emprunt, indépendamment de l’adresse du compte. Un prêt possède un identifiant technique distinct, ce qui autorise plusieurs prêts successifs du même exemplaire à la même personne. La date de retour NULL indique un prêt ouvert. L’index unique porte sur le code uniquement dans ce cas.

Le [MLD](MLD.md) précise les clés. Le [dictionnaire](dictionnaire.md) a été extrait du catalogue MySQL de la démonstration. L’absence volontaire de référence obligatoire pour le code observé permet d’enregistrer des objets inconnus.

## Architecture technique et réalisation

La structure MVC s’appuie sur un squelette FXML, un contrôleur JavaFX, des objets du domaine, un service et un DAO JDBC. Les [composants](uml/diagramme-composants.puml) et le [déploiement](uml/diagramme-deploiement.puml) localisent la frontière réseau. Les requêtes de lecture sont filtrées selon le profil. Un étudiant ne reçoit pas le journal ni les prêts d’autres personnes.

Les quatre références visuelles ont guidé les indicateurs sur fond bleu nuit, les cartes illustrées, les tableaux de circulation et le suivi en colonnes de l’atelier. Les images sont générées et stockées en local. Les indicateurs de disponibilité et le diagramme circulaire décrivent l’état présent. Le sélecteur temporel agit sur le graphique d’évolution. Les couleurs de statut sont complétées par des libellés.

La fréquence d’utilisation est le nombre de prêts conservés pour chaque code. Le classement additionne prêts et demandes visibles. Une demande acceptée apparaît donc dans les deux compteurs. Le score de santé du responsable part de 100 et retire 6 points par intervention, 1 par prêt, 3 par année révolue, 15 pour un contrôle dépassé et 25 pour un état physique différent de Bon. Le minimum est zéro. Cette heuristique n’est pas une prévision de panne.

## Collections, Streams et concurrence

Les lignes JDBC sont converties en dictionnaires ordonnés pour maintenir les colonnes lors de l’export. Les projections typées évitent les comparaisons textuelles des dates. La recherche d’un code utilise un index Map. L’analyse par catégorie associe groupingBy et counting. Le calcul d’utilisation divise le nombre de prêts ouverts par le nombre de fiches non archivées. Les retards sont détectés avec LocalDate et les retours sont triés par échéance.

Une vérification effectuée pendant le formulaire peut devenir obsolète avant le clic final. La transaction de création répète les contrôles, verrouille l’équipement puis le dossier et ne libère les verrous qu’après la décision. Si deux threads atteignent la barrière JUnit, le second obtient le verrou après la validation du premier. Il constate alors la présence du prêt. Un test indépendant tente de contourner le service par JDBC et vérifie le rejet de l’insertion par MySQL.

La clôture verrouille un prêt encore ouvert. Elle renseigne la date, les observations et l’état physique, puis émet les notifications dans la même transaction. Une seconde clôture ne trouve plus de ligne admissible. Le rapprochement d’inventaire verrouille de son côté la session pour sérialiser les scans et la fermeture.

## Réseau, sécurité et fichiers

Le [protocole](protocole-reseau.md) utilise des trames JSON de longueur préfixée et des requêtes corrélées. Chaque socket possède une identité temporaire. Les rôles et la propriété des prêts sont contrôlés dans le service. BCrypt protège les secrets applicatifs en base. Les requêtes préparées lient les valeurs. Les noms de tables sont choisis dans des listes fixes. La configuration locale n’est pas destinée à une publication.

Le serveur traite les connexions dans des threads virtuels. Un compteur atomique signale les changements aux clients lors de leur interrogation périodique. Une tâche planifiée produit les rappels d’échéance. L’import CSV valide les en-têtes et les champs, puis passe par les règles métier. Une simulation transactionnelle annulée précède l’import confirmé. Les exports utilisent Commons CSV, Apache POI et PDFBox.

## Tests et difficultés

Les [16 tests](plan-tests.md) ont réussi sur H2 et MySQL. Le premier passage H2 a mis en évidence un écart de pilote. La lecture systématique des clés générées comme nombres échouait lorsqu’une clé textuelle était renvoyée. Le DAO vérifie désormais le type de la clé avant conversion. Les tests ciblent aussi l’isolation d’un compte, le cycle complet d’une réparation, les fichiers d’exemple et l’annulation d’une erreur SQL.

L’environnement Windows disposait de Java et du cache Maven. Le serveur MySQL portable a été extrait sans installation de service. L’outil jpackage du JDK 21 a produit une image applicative et son ouverture a été contrôlée. La [vidéo](LabTrack.mp4) présente les écrans et trois extraits du code sur 68 secondes.

## Répartition proposée

Oussama EL ALLIOUI présente l’architecture, le modèle et les transactions. DINA ABOUSSALAH présente les contrôleurs, les thèmes et la navigation. MOHAMED YOUSR AOUANE présente les sockets, la synchronisation, les échanges CSV et les tests. L’intégration et la soutenance sont communes. Cette répartition est une proposition de présentation, pas un relevé de contributions individuelles.

## Limites et perspectives

- Les listes autorisées sont renvoyées en bloc. Le volume maximal et l’interrogation toutes les trois secondes conviennent à la démonstration. Pour un parc plus grand, prévoir pagination serveur et diffusion des seuls changements.
- L’import initial ouvre des prêts et des interventions. Il ne restaure pas des historiques clôturés. Les erreurs sont signalées une par une. Le PDF présente des lignes de texte paginées. Les rapports avancés avec identité graphique, bilan mensuel dédié et graphiques imprimés restent à développer.
- La galerie utilise une illustration par famille. La webcam, les modèles 3D, les favoris persistants, la recherche conversationnelle libre, les écrans de chargement détaillés et certaines animations ne sont pas inclus. Les catégories et salles sont créables, sans éditeur de renommage dédié. L’interface de prêt vérifie les conditions après le choix des dates et avant la confirmation.
- Les rappels automatiques couvrent les échéances. Plusieurs événements métier produisent également des messages. Les contrôles techniques apparaissent dans le calendrier et le tableau de bord. Les erreurs de connexion sont signalées dans l’interface.
- Les exceptions métier passent par ValidationException. Une évolution possible est de spécialiser les erreurs et de découper Desktop et Lab par domaine. Les vérifications n’ont pas couvert tous les formulaires, le matériel réel, l’impression, Eclipse, le réseau TLS ni toutes les résolutions. Les diagrammes sont livrés en sources PlantUML.

## Conclusion générale

Le résultat central est vérifiable par deux mécanismes indépendants. Le service sérialise l’attribution et la base impose l’unicité. Les tests de retour et d’inventaire complètent cette preuve en vérifiant le changement d’état et la conservation des écarts. La prochaine étape avant usage réel est une recette multi-postes sur le réseau de l’établissement avec des comptes propres et une politique de sauvegarde.
