# Manuel de prise en main

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
## Retrouver un appareil

Entrer un code dans la barre supérieure puis valider pour ouvrir une fiche. Une recherche partielle affiche le catalogue filtré. Ctrl+K ouvre le sélecteur de page. Le bouton de grille alterne entre cartes et tableau triable. Le bouton QR lit une image. Cliquer sur la photo de la fiche pour l’agrandir. Le code est exportable en PNG ou imprimable. Pour un lecteur clavier, placer le curseur dans le champ et configurer un suffixe Entrée.

## Prêter et récupérer un appareil

Avec m180@lab.test, choisir LAB-1001 si disponible et demander sept jours. Depuis un autre client responsable, ouvrir Demandes puis la flèche de la ligne. Accepter après vérification du matricule. Le serveur revérifie l’éligibilité au moment de l’approbation. Pour un prêt direct, choisir Nouveau prêt, code, matricule M155, dates et motif puis confirmer le récapitulatif.

Pour modifier une échéance, ouvrir la fiche du prêt. Un emprunteur propose la nouvelle date et le responsable décide dans À valider. Une déclaration de retour laisse le matériel indisponible jusqu’à validation. À réception, choisir Bon, Panne, Maintenance ou À contrôler. Consigner les accessoires manquants dans les observations et choisir À contrôler. Télécharger le bon avant ou après clôture depuis Fichiers dans la fiche.

## Atelier

Depuis Maintenance, créer une intervention sur le code indisponible. Choisir le technicien et le type. La création bloque immédiatement le prêt, même pour une intervention préventive future. Faire glisser la carte vers l’étape suivante ou ouvrir Suivi, renseigner le diagnostic, le coût en MAD et le bilan de contrôle. Utiliser le défilement horizontal pour atteindre Terminée. La clôture fixe un nouveau contrôle à six mois.

## Inventaire

Créer une session et laisser vides les filtres sans restriction. Le périmètre est figé au démarrage. Un prêt ouvert justifie l’absence physique. L’écran affiche les passages, dont les doublons, et la progression tient compte des prêts justifiés. Scanner deux fois LAB-1001 et une fois HORS-999. Comparer aux lignes absentes puis clôturer. Le menu Fichiers exporte le relevé complet, y compris les anomalies. Une session clôturée n’accepte aucun nouveau scan.

## Administration et échanges

Créer d’abord le dossier emprunteur puis le compte EMPRUNTEUR avec le même matricule. La suspension empêche un nouveau prêt. L’inversion d’accès concerne la connexion du compte. Dans les règles, 1 active le blocage en cas de retard, 0 le désactive. Le plafond effectif est le minimum des deux plafonds.

Importer les exemples de data dans l’ordre équipements, emprunteurs, prêts, maintenances. Adapter les dates à la journée de démonstration. Utiliser UTF-8, séparateur virgule et dates ISO. L’aperçu vérifie tout le fichier dans une transaction annulée. Après confirmation, le serveur recommence les contrôles. La première ligne en erreur interrompt le lot. Les imports de prêts visent les prêts ouverts et ceux de maintenance les nouveaux signalements. Les exports historiques sont des rapports et ne sont pas des sauvegardes à réimporter.
