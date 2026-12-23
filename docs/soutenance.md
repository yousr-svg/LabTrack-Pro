# Soutenance et scénario vidéo

Oussama EL ALLIOUI • DINA ABOUSSALAH • MOHAMED YOUSR AOUANE
## Présentation orale de huit minutes

| Temps | Intervenant proposé | Démonstration |
|---|---|---|
| 0–1 min | Oussama | Partir du risque de prêter deux fois un appareil. Présenter l’équipement, le prêt et la clé calculée. |
| 1–3 min | Dina | Montrer le tableau de bord, filtrer le catalogue, ouvrir une fiche QR et créer une demande avec m180. |
| 3–4 min | Dina | Accepter sur le poste responsable, enregistrer un retour endommagé puis expliquer la remise en service. |
| 4–6 min | Mohamed Yousr | Montrer le cadrage JSON et exécuter LabTest.concurrent. Relire le compteur SQL et expliquer le rollback. |
| 6–7 min | Mohamed Yousr | Scanner un code inconnu deux fois et afficher l’écart. Provoquer l’échec d’un import. |
| 7–8 min | Ensemble | Justifier les choix, présenter les résultats et distinguer les vérifications locales des essais restant sur site. |

## Vidéo fournie

LabTrack.mp4 est une visite silencieuse de 68 secondes. Elle montre des captures réelles espacées de quatre secondes, avec une légende par écran. De 0 à 16 s, connexion, indicateurs, catalogue et prêts. De 16 à 32 s, demandes, personnes, atelier et inventaire. De 32 à 56 s, calendrier, rappels, audit, configuration, recherche et crédits. Les douze dernières secondes montrent le verrou, la transaction et la barrière JUnit.

Pour la démonstration interactive, conserver deux sessions ouvertes. Montrer la différence entre demande et prêt, puis constater que la colonne actif_code devient NULL au retour. Le scénario de concurrence peut être rejoué avec mvnw.cmd "-Dtest=LabTest#concurrent" test.
