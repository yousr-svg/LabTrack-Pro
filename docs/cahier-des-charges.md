# Cahier des charges • Mini-projet 10

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
## 1. Finalité et acteurs

Le laboratoire universitaire prête du matériel informatique, des capteurs et des kits à plusieurs groupes. Lorsque deux postes enregistrent en parallèle des mouvements sur le même appareil, une liste locale ne suffit plus pour garantir la disponibilité. Le système doit répondre à trois questions opérationnelles. Où se trouve le matériel, qui doit le rendre et peut-il être prêté en sécurité ?

Le responsable tient le catalogue, gère les emprunteurs et fixe les conditions de prêt. Il approuve les demandes ou réalise une remise directe. Il vérifie chaque retour, déclenche le contrôle physique et analyse les écarts. Il doit pouvoir retrouver l’auteur et la cible des opérations sensibles.

L’étudiant ou l’enseignant recherche un appareil, consulte ses caractéristiques et sollicite un prêt. Il doit pouvoir connaître ses échéances, demander une prolongation et signaler un retour. Les dossiers des autres emprunteurs lui restent inaccessibles.

Le technicien suit les appareils indisponibles, renseigne les causes, consigne les travaux et enregistre les coûts. La remise en service suit un contrôle. L’utilisateur du poste de prêt doit voir l’évolution de la disponibilité sans redémarrer son application.

## 2. Exigences fonctionnelles

| Réf. | Résultat attendu | Critère d’acceptation |
|---|---|---|
| F1 | Inventorier le parc | Un code identifie une seule fiche avec catégorie, état et emplacement. Un doublon échoue. |
| F2 | Vérifier un prêt | Le compte est actif, non suspendu, sous son plafond et conforme aux règles de retard. La date prévue suit le début. |
| F3 | Empêcher le double prêt | Deux transactions lancées simultanément aboutissent à une seule ligne ouverte. |
| F4 | Enregistrer le retour | Le prêt disparaît des actifs. Un appareil endommagé reste indisponible. |
| F5 | Réparer | Une intervention ouverte exclut tout nouveau prêt. Les transitions sautant le contrôle sont refusées. |
| F6 | Inventorier physiquement | Les absences, prêts justifiés, scans répétés et codes inconnus sont distingués sans suppression du catalogue. |
| F7 | Échanger des fichiers | Quatre fichiers UTF-8 avec en-têtes. Un code de référence invalide annule le lot. |
| F8 | Analyser | Le tableau de bord expose les états, échéances, appareils demandés et fréquences d’utilisation à partir de la base. |

## 3. Contraintes techniques et exploitation

Le socle comporte un client JavaFX piloté par événements, un serveur de sockets sur le réseau local et une base relationnelle JDBC. Le projet utilise Java 21 et Maven. Les lectures réseau, la génération de fichiers et les opérations de base doivent rester hors du thread de rendu. Les erreurs métier deviennent des messages explicites. Les secrets ne figurent pas dans le journal applicatif.

La disponibilité ne doit pas être une copie modifiable de l’état physique. Par exemple, un ordinateur en bon état prêté lundi reste physiquement bon mardi mais ne peut pas être remis à une deuxième personne. Les opérations de prêt et retour ont une limite transactionnelle commune aux modifications métier et à l’audit.

Pour l’inventaire, le responsable choisit un laboratoire, une salle et une catégorie, éventuellement sans restriction. La session conserve les codes de référence au démarrage. Le lecteur peut agir comme un clavier, ou le responsable peut saisir et valider le code. Un appareil emprunté doit rester identifiable même si le scan manque. Une absence seule ne déclenche aucune déclaration de perte.

## 4. Réception

La démonstration utilise des données fictives et deux clients sur un serveur central. Le jury peut contrôler la cohérence en interrogeant les tables et en exécutant les tests JUnit. La livraison comprend les sources, scripts SQL et Windows, exemples CSV, diagrammes UML, manuel, protocole, rapport, vidéo et plan oral. La webcam, la rotation 3D et l’IA générative restent hors du périmètre démontré.
